package life.shizune.mistinn.client.worldmap;

import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.map.MinimapTexture;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import org.jspecify.annotations.Nullable;

/**
 * The land the hunter has seen, remembered on this computer for each world: the overworld drawn a
 * pixel a block, coloured as the minimap colours it, in regions of 512 by 512 kept as pictures
 * under the config folder. Chunks are drawn as they arrive and again now and then round the
 * hunter, so the map keeps up with what changes.
 */
public final class ExploredMap {
	public static final int REGION = 512;
	private static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("mistinn-maps");
	/** How many waiting chunks are drawn each tick, and how often the regions are written out. */
	private static final int PER_TICK = 6;
	private static final int SAVE_EVERY = 600;
	/** A world younger than this many ticks has not been played before. */
	private static final int NEW_WORLD = 1200;
	/** The pictures of far regions are read from disk at least this many nanoseconds apart, so that a wide view fills in instead of stalling. */
	private static final long BETWEEN_READS = 8_000_000L;
	private static long read;
	/**
	 * A region not used for this many ticks, and not next to the hunter's, is written out and let go (each holds a
	 * megabyte, and a long journey would otherwise keep every one it passed); it is read back when wanted again.
	 */
	private static final int IDLE = 1200;

	/** One region: its picture, and the texture the map draws it with (made when first shown). */
	private static final class Region {
		final int rx;
		final int rz;
		final NativeImage pixels;
		@Nullable DynamicTexture texture;
		boolean dirty;
		boolean stale;
		/** The tick it was last drawn on, shown or read. */
		int used;

		Region(final int rx, final int rz, final NativeImage pixels) {
			this.rx = rx;
			this.rz = rz;
			this.pixels = pixels;
		}

		Identifier id() {
			return Mistinn.id("explored/" + key(this.rx) + "_" + key(this.rz));
		}

		private static String key(final int v) {
			return v < 0 ? "m" + -v : String.valueOf(v);
		}
	}

	private static final Map<Long, Region> REGIONS = new HashMap<>();
	private static final LongLinkedOpenHashSet WAITING = new LongLinkedOpenHashSet();
	/** Regions known to have no picture yet (until one of their chunks is drawn). */
	private static final it.unimi.dsi.fastutil.longs.LongOpenHashSet UNSEEN = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
	/**
	 * The pictures being written out, one after another off the render thread: encoding a region takes long enough to
	 * be seen as a stall in the frame. A region read back in waits for them, so it never reads a half-written picture.
	 */
	private static CompletableFuture<Void> writing = CompletableFuture.completedFuture(null);
	private static @Nullable Path folder;
	private static @Nullable ClientLevel seen;
	private static int ticks;

	private ExploredMap() {
	}

	/** A chunk has arrived: it will be drawn. */
	public static void arrived(final ClientLevel level, final ChunkPos pos) {
		if (level.dimension() == Level.OVERWORLD) {
			WAITING.add(pos.pack());
		}
	}

	public static void tick(final Minecraft mc) {
		ClientLevel level = mc.level;
		if (level != seen) {
			// a different world (or none): the last one's map is written out and put away
			forget(mc);
			seen = level;
			folder = level == null ? null : folderOf(mc);
		}
		if (level == null || mc.player == null || level.dimension() != Level.OVERWORLD) {
			return;
		}
		ticks++;
		if (ticks % 20 == 0) {
			ChunkPos here = ChunkPos.containing(mc.player.blockPosition());
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					WAITING.add(ChunkPos.pack(here.x() + dx, here.z() + dz));
				}
			}
		}
		for (int i = 0; i < PER_TICK && !WAITING.isEmpty(); i++) {
			long packed = WAITING.removeFirstLong();
			draw(level, ChunkPos.getX(packed), ChunkPos.getZ(packed));
		}
		if (ticks % SAVE_EVERY == 0) {
			save();
		}
		if (ticks % 200 == 0) {
			letGo(mc, Math.floorDiv(mc.player.getBlockX(), REGION), Math.floorDiv(mc.player.getBlockZ(), REGION));
		}
	}

	/** Writes out and lets go of the regions long unused, away from the one the hunter stands in. */
	private static void letGo(final Minecraft mc, final int rx, final int rz) {
		List<Region> idle = new ArrayList<>();
		for (Region region : REGIONS.values()) {
			if (ticks - region.used > IDLE && (Math.abs(region.rx - rx) > 1 || Math.abs(region.rz - rz) > 1)) {
				idle.add(region);
			}
		}
		if (idle.isEmpty()) {
			return;
		}
		// what is let go is copied out for writing first, so its picture can be closed at once
		save();
		for (Region region : idle) {
			REGIONS.remove(ChunkPos.pack(region.rx, region.rz));
			close(mc, region);
		}
	}

	private static void close(final Minecraft mc, final Region region) {
		if (region.texture != null) {
			mc.getTextureManager().release(region.id());
		} else {
			region.pixels.close();
		}
	}

	/**
	 * The folder of this world's map. A world played here keeps the name of its folder in its own save, so that another
	 * world made later under the same name does not open with its map.
	 */
	private static Path folderOf(final Minecraft mc) {
		String plain = worldName(mc);
		String name = plain.replaceAll("[^A-Za-z0-9_.-]", "_");
		if (plain.chars().anyMatch(c -> c > 127)) {
			// names in other scripts all come out as underscores: told apart by what they were
			String own = name + "_" + Integer.toHexString(plain.hashCode());
			move(ROOT.resolve(name), ROOT.resolve(own));
			name = own;
		}
		net.minecraft.client.server.IntegratedServer server = mc.getSingleplayerServer();
		if (server == null) {
			return ROOT.resolve(name);
		}
		Path note = server.getWorldPath(LevelResource.ROOT).resolve("mistinn-map.txt");
		try {
			if (Files.exists(note)) {
				return ROOT.resolve(Files.readString(note).strip().replaceAll("[^A-Za-z0-9_.-]", "_"));
			}
			if (server.overworld().getGameTime() < NEW_WORLD && Files.exists(ROOT.resolve(name))) {
				// left by a world of this name that is gone
				name += "_" + Long.toHexString(System.currentTimeMillis());
			}
			Files.writeString(note, name);
		} catch (IOException e) {
			Mistinn.LOGGER.warn("Could not keep which explored map is this world's", e);
		}
		return ROOT.resolve(name);
	}

	private static void move(final Path from, final Path to) {
		if (!Files.exists(from) || Files.exists(to)) {
			return;
		}
		try {
			Files.move(from, to);
		} catch (IOException e) {
			Mistinn.LOGGER.warn("Could not move the explored map {}", from, e);
		}
	}

	private static String worldName(final Minecraft mc) {
		String name;
		if (mc.getSingleplayerServer() != null) {
			name = "local_" + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).normalize().getFileName();
		} else if (mc.getCurrentServer() != null) {
			name = "server_" + mc.getCurrentServer().ip;
		} else {
			name = "world";
		}
		return name;
	}

	/** Draws one chunk's columns into its region, shaded against the column to the north. */
	private static void draw(final ClientLevel level, final int cx, final int cz) {
		if (!level.getChunkSource().hasChunk(cx, cz)) {
			return;
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int x0 = cx << 4;
		int z0 = cz << 4;
		Region region = region(Math.floorDiv(x0, REGION), Math.floorDiv(z0, REGION));
		UNSEEN.remove(ChunkPos.pack(region.rx, region.rz));
		boolean changed = false;
		for (int x = x0; x < x0 + 16; x++) {
			int northY = level.getChunkSource().hasChunk(cx, (z0 - 1) >> 4) ? level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z0 - 1) - 1 : Integer.MIN_VALUE;
			for (int z = z0; z < z0 + 16; z++) {
				int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
				int colour = MinimapTexture.colour(level, pos.set(x, y, z), y, northY);
				int px = Math.floorMod(x, REGION);
				int pz = Math.floorMod(z, REGION);
				if (region.pixels.getPixel(px, pz) != colour) {
					region.pixels.setPixel(px, pz, colour);
					changed = true;
				}
				northY = y;
			}
		}
		// the land round the hunter is drawn again every second: only a change is written out or sent to the map
		if (changed) {
			region.dirty = true;
			region.stale = true;
		}
	}

	/** A region in memory, read back in from its picture if there is one, or else empty. */
	private static Region region(final int rx, final int rz) {
		long key = ChunkPos.pack(rx, rz);
		Region region = REGIONS.get(key);
		if (region != null) {
			region.used = ticks;
			return region;
		}
		NativeImage pixels = null;
		Path file = file(rx, rz);
		if (file != null && Files.exists(file)) {
			writing.join();
			try (InputStream in = Files.newInputStream(file)) {
				pixels = NativeImage.read(in);
			} catch (IOException e) {
				Mistinn.LOGGER.warn("Could not read the explored map {}", file, e);
			}
		}
		if (pixels == null || pixels.getWidth() != REGION || pixels.getHeight() != REGION) {
			pixels = new NativeImage(REGION, REGION, true);
		}
		region = new Region(rx, rz, pixels);
		region.used = ticks;
		REGIONS.put(key, region);
		return region;
	}

	/** The texture for a region the map shows, or null if nothing of it has been seen (or remembered). */
	public static @Nullable Identifier texture(final int rx, final int rz) {
		long key = ChunkPos.pack(rx, rz);
		Region region = REGIONS.get(key);
		if (region == null) {
			if (folder == null || UNSEEN.contains(key) || System.nanoTime() - read < BETWEEN_READS) {
				return null;
			}
			if (!Files.exists(file(rx, rz))) {
				if (writing.isDone()) {
					UNSEEN.add(key);
				}
				return null;
			}
			region = region(rx, rz);
			read = System.nanoTime();
		}
		region.used = ticks;
		if (region.texture == null) {
			region.texture = new DynamicTexture(() -> "mistinn explored map", region.pixels);
			Minecraft.getInstance().getTextureManager().register(region.id(), region.texture);
			region.stale = false;
		} else if (region.stale) {
			region.texture.upload();
			region.stale = false;
		}
		return region.id();
	}

	/** Whether the region holding this column is held in memory now (for tests). */
	public static boolean held(final int x, final int z) {
		return REGIONS.containsKey(ChunkPos.pack(Math.floorDiv(x, REGION), Math.floorDiv(z, REGION)));
	}

	/** Whether this column has been seen. */
	public static boolean seen(final int x, final int z) {
		return colourAt(x, z) != 0;
	}

	/** The colour this column was last seen in (opaque), or 0 if it has not been seen. */
	public static int colourAt(final int x, final int z) {
		Region region = remembered(Math.floorDiv(x, REGION), Math.floorDiv(z, REGION));
		if (region == null) {
			return 0;
		}
		int pixel = region.pixels.getPixel(Math.floorMod(x, REGION), Math.floorMod(z, REGION));
		return (pixel >>> 24) == 0 ? 0 : pixel;
	}

	/**
	 * A region in memory, or read back in if it was ever written out; null when nothing of it has been seen. It is asked for
	 * many columns at a time, every frame the map is open, so whether there is a picture of it on disk is looked up once.
	 */
	private static @Nullable Region remembered(final int rx, final int rz) {
		long key = ChunkPos.pack(rx, rz);
		Region region = REGIONS.get(key);
		if (region == null) {
			if (folder == null || UNSEEN.contains(key)) {
				return null;
			}
			if (!Files.exists(file(rx, rz))) {
				// one still being written out for the first time is not there yet, and will be
				if (writing.isDone()) {
					UNSEEN.add(key);
				}
				return null;
			}
			region = region(rx, rz);
		}
		region.used = ticks;
		return region;
	}

	private static @Nullable Path file(final int rx, final int rz) {
		return folder == null ? null : folder.resolve("r." + rx + "." + rz + ".png");
	}

	/**
	 * Writes out every region drawn on since it was last written: each is copied as it stands (quick) and written off the
	 * render thread, to a file beside it first and then put in place, so a picture cut off midway never replaces one.
	 */
	public static void save() {
		Path into = folder;
		if (into == null) {
			return;
		}
		for (Region region : REGIONS.values()) {
			if (!region.dirty) {
				continue;
			}
			NativeImage copy = new NativeImage(REGION, REGION, false);
			copy.copyFrom(region.pixels);
			region.dirty = false;
			Path file = into.resolve("r." + region.rx + "." + region.rz + ".png");
			writing = writing.thenRunAsync(() -> write(copy, file), Util.ioPool());
		}
	}

	private static void write(final NativeImage picture, final Path file) {
		try (picture) {
			Files.createDirectories(file.getParent());
			Path part = file.resolveSibling(file.getFileName() + ".part");
			picture.writeToFile(part);
			Files.move(part, file, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			Mistinn.LOGGER.warn("Could not write the explored map {}", file, e);
		}
	}

	/** The game is closing: what is not yet on disk is written before it goes. */
	public static void finish() {
		save();
		writing.join();
	}

	private static void forget(final Minecraft mc) {
		save();
		for (Region region : REGIONS.values()) {
			close(mc, region);
		}
		REGIONS.clear();
		WAITING.clear();
		UNSEEN.clear();
	}
}
