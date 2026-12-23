package life.shizune.mistinn.dev;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/** Where there is to go: the galleries and grounds of the developer world, its ordinary land, and every other world the mod has. */
final class DevPlaces {
	/** A place in the developer world: where one stands, and which way they face. */
	record Place(String id, int x, int y, int z, float yaw) {
	}

	static final List<Place> PLACES = List.of(
		new Place("hub", 0, DevGround.FLOOR + 1, 8, 180.0F),
		new Place("creatures", DevGalleries.CREATURES_X - 3, DevGround.FLOOR + 1, DevGalleries.GALLERY_NORTH + 4, -90.0F),
		new Place("blocks", -DevGalleries.CREATURES_X + 3, DevGround.FLOOR + 1, DevGalleries.GALLERY_NORTH + 4, 90.0F),
		new Place("items", 0, DevGround.FLOOR + 1, DevGalleries.ITEMS_SOUTH + 6, 180.0F),
		new Place("builds", 0, DevGround.FLOOR + 1, DevGalleries.BUILDS_SOUTH + 40, 180.0F),
		new Place("proving", 0, DevGround.FLOOR + 1, 30, 0.0F),
		new Place("dark_room", DevProving.DARK.getX() + 6, DevGround.FLOOR + 1, DevProving.DARK.getZ() - 3, 0.0F),
		new Place("pool", DevProving.POOL.getX() + 6, DevGround.FLOOR + 1, DevProving.POOL.getZ() - 3, 0.0F),
		new Place("tower", DevProving.TOWER.getX(), DevGround.FLOOR + 1 + DevProving.TOWER_TOP, DevProving.TOWER.getZ(), 180.0F),
		new Place("shore", 0, DevGround.FLOOR + 1, DevGround.SHORE - 2, 0.0F),
		new Place("hills", 0, 0, DevGround.HILLS - 110, 180.0F));

	/** How many chunks round a developer are there before a thing is called up: as far off as the farthest beast sets out. */
	private static final int READY = 4;
	/** How high one hangs in a world with nothing to stand on. */
	private static final int HOVER = 80;

	private DevPlaces() {
	}

	static void fill() {
		DevCatalog.page(DevCatalog.PLACES, DevPlaces::fill);
	}

	private static void fill(final MinecraftServer server, final DevCatalog.Page page) {
		for (Place place : PLACES) {
			page.add("place_" + place.id(), (player, count) -> {
				go(player, server.overworld(), place.x(), place.y(), place.z(), place.yaw());
				return null;
			});
		}
		for (ResourceKey<Level> key : server.levelKeys().stream().sorted((a, b) -> a.identifier().compareTo(b.identifier())).toList()) {
			if (key == Level.OVERWORLD) {
				continue;
			}
			Identifier id = key.identifier();
			Component title = Component.translatableWithFallback("dev.mistinn.world." + id.getPath(), id.toString());
			page.add(id, title, Component.empty(), "", (player, count) -> {
				ServerLevel there = server.getLevel(key);
				if (there == null) {
					return DevCatalog.failed("no_world", title);
				}
				BlockPos stand = stand(there, there.dimension() == Level.END ? new BlockPos(100, 0, 0) : BlockPos.ZERO);
				if (stand == null) {
					if (!player.getAbilities().mayfly) {
						return DevCatalog.failed("no_ground", title);
					}
					// a world laid only as someone sets out for it: seen from the air
					go(player, there, 0, HOVER, 0, player.getYRot());
					player.getAbilities().flying = true;
					player.onUpdateAbilities();
					return DevCatalog.said("hovering", title);
				}
				go(player, there, stand.getX(), stand.getY(), stand.getZ(), player.getYRot());
				return null;
			});
		}
	}

	/** Takes a player there; a height of nothing is the ground's own. */
	static void go(final ServerPlayer player, final ServerLevel level, final int x, final int y, final int z, final float yaw) {
		level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
		int feet = y != 0 ? y : level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
		player.stopRiding();
		player.teleportTo(level, x + 0.5, feet, z + 0.5, Set.of(), yaw, 0.0F, true);
	}

	/** Sees that the land round a player is there: just arrived, or seeing no farther than a few chunks, nothing far off has ground to stand on. */
	static void ready(final ServerPlayer player) {
		ChunkPos.rangeClosed(player.chunkPosition(), READY).forEach(chunk -> player.level().getChunk(chunk.x(), chunk.z()));
	}

	/** Somewhere near to stand in a world the developer has not been to: dry ground with air over it, or null. */
	private static @Nullable BlockPos stand(final ServerLevel level, final BlockPos near) {
		boolean roofed = level.dimensionType().hasCeiling();
		for (int ring = 0; ring < 8; ring++) {
			for (int side = 0; side < (ring == 0 ? 1 : 4); side++) {
				int x = near.getX() + (side == 0 ? ring : side == 1 ? -ring : 0) * 24;
				int z = near.getZ() + (side == 2 ? ring : side == 3 ? -ring : 0) * 24;
				level.getChunk(x >> 4, z >> 4);
				int top = roofed ? level.getMinY() + level.dimensionType().logicalHeight() - 8 : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
				BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, top, z);
				for (int y = top; y > level.getMinY(); y--) {
					boolean clear = level.getBlockState(at.setY(y)).isAir() && level.getBlockState(at.setY(y + 1)).isAir();
					if (clear && level.getBlockState(at.setY(y - 1)).isFaceSturdy(level, at, net.minecraft.core.Direction.UP)) {
						return new BlockPos(x, y, z);
					}
				}
			}
		}
		return null;
	}
}
