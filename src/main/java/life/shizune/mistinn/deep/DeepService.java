package life.shizune.mistinn.deep;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.domain.ChunkGate;
import life.shizune.mistinn.terra.TerraLake;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Brings the Salt Embers and the Rust Reef to the ground as their chunks load, in new worlds and old alike: each chunk a
 * place touches is shaped once (its version kept on the chunk), a few a tick. A chunk someone has lived in for half an
 * hour keeps its ground and takes only the place's air, and nothing is changed within a few blocks of a block entity.
 */
public final class DeepService {
	/** Which shaping a chunk has had; raised when the places change, so older chunks take the new. */
	static final int VERSION = 1;
	public static final AttachmentType<Integer> SHAPED = AttachmentRegistry.<Integer>builder()
		.persistent(Codec.INT)
		.buildAndRegister(Mistinn.id("deep_shaped"));

	private static final int KEEP_CLEAR = 6;
	private static final int PER_TICK = 6;
	private static final long BUDGET = 8_000_000L;
	private static final Map<ResourceKey<Level>, LongLinkedOpenHashSet> WAITING = new HashMap<>();

	private DeepService() {
	}

	public static void register() {
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
			if (touches(level, chunk.getPos()) && chunk.getAttachedOrElse(SHAPED, 0) < VERSION) {
				WAITING.computeIfAbsent(level.dimension(), d -> new LongLinkedOpenHashSet()).add(chunk.getPos().pack());
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(DeepService::tick);
		ChunkGate.register(new ChunkGate.Work() {
			@Override
			public boolean waits(final ServerLevel level, final LevelChunk chunk) {
				return !shaped(chunk) && touches(level, chunk.getPos());
			}

			@Override
			public void hurry(final ServerLevel level, final LevelChunk chunk) {
				WAITING.computeIfAbsent(level.dimension(), d -> new LongLinkedOpenHashSet()).addAndMoveToFirst(chunk.getPos().pack());
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> WAITING.clear());
	}

	/** The place a column of this level lies in, if any. */
	public static DeepPlaces.Place at(final Level level, final double x, final double z) {
		MinecraftServer server = level.getServer();
		return server == null ? null : DeepPlaces.at(server.overworld().getSeed(), level.dimension(), x, z);
	}

	/** Whether a chunk has been shaped as far as the places now go. */
	public static boolean shaped(final LevelChunk chunk) {
		return chunk.getAttachedOrElse(SHAPED, 0) >= VERSION;
	}

	/** How many chunks are waiting to be shaped. */
	public static int waiting() {
		return WAITING.values().stream().mapToInt(LongLinkedOpenHashSet::size).sum();
	}

	private static void tick(final MinecraftServer server) {
		long start = System.nanoTime();
		for (Map.Entry<ResourceKey<Level>, LongLinkedOpenHashSet> entry : WAITING.entrySet()) {
			ServerLevel level = server.getLevel(entry.getKey());
			LongLinkedOpenHashSet queue = entry.getValue();
			for (int i = 0; level != null && i < PER_TICK && !queue.isEmpty() && (i == 0 || System.nanoTime() - start < BUDGET);) {
				long packed = queue.removeFirstLong();
				LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(packed), ChunkPos.getZ(packed));
				// (one let go here is asked after again when it is next to be seen)
				if (chunk != null && !shaped(chunk) && ChunkGate.surrounded(level, chunk.getPos())) {
					shape(level, chunk);
					i++;
				}
			}
		}
	}

	private static boolean touches(final ServerLevel level, final ChunkPos pos) {
		if (level.dimension() != Level.NETHER && level.dimension() != Level.END) {
			return false;
		}
		long seed = level.getServer().overworld().getSeed();
		double cx = pos.getMiddleBlockX();
		double cz = pos.getMiddleBlockZ();
		for (DeepPlaces.Place place : DeepPlaces.all(seed)) {
			if (place.kind().dimension() == level.dimension() && place.distance(cx, cz) <= place.radius() + 12) {
				return true;
			}
		}
		return false;
	}

	/** Shapes a chunk for every place it touches, sets their air over it and marks it done. */
	static void shape(final ServerLevel level, final LevelChunk chunk) {
		long seed = level.getServer().overworld().getSeed();
		boolean lived = chunk.getInhabitedTime() > TerraLake.LIVED_IN;
		LongArrayList kept = kept(level, chunk);
		int x0 = chunk.getPos().getMinBlockX();
		int z0 = chunk.getPos().getMinBlockZ();
		for (DeepPlaces.Place place : DeepPlaces.all(seed)) {
			if (place.kind().dimension() != level.dimension() || place.distance(x0 + 8, z0 + 8) > place.radius() + 12) {
				continue;
			}
			if (!lived) {
				for (int x = x0; x < x0 + 16; x++) {
					for (int z = z0; z < z0 + 16; z++) {
						if (place.distance(x, z) > edge(place, seed, x, z) || near(kept, x, z)) {
							continue;
						}
						if (place.kind() == DeepPlaces.Kind.SALT_EMBERS) {
							DeepShaper.embers(level, chunk, place, seed, x, z);
						} else {
							DeepShaper.reef(level, chunk, seed, x, z);
						}
					}
				}
				if (place.kind() == DeepPlaces.Kind.RUST_REEF) {
					if (place == DeepPlaces.anchorReef(seed)) {
						DeepShaper.islands(level, chunk, place, seed);
					} else {
						DeepShaper.pillar(level, chunk, seed);
					}
				}
			}
			biome(level, chunk, place, seed);
		}
		chunk.setAttached(SHAPED, VERSION);
		chunk.markUnsaved();
		level.getChunkSource().chunkMap.resendBiomesForChunks(List.<ChunkAccess>of(chunk));
	}

	/** How far out a place reaches at this column: a little more or less, so its edge is not a perfect circle. */
	static double edge(final DeepPlaces.Place place, final long seed, final int x, final int z) {
		double angle = Math.atan2(z - place.z(), x - place.x());
		double wobble = Math.sin(angle * 3.0 + (seed & 0xFF)) * 0.06 + Math.sin(angle * 7.0 + (seed >> 8 & 0xFF)) * 0.04;
		return place.radius() * (0.92 + wobble) + (DeepShaper.roll(seed, x, 3, z) - 0.5) * 3.0;
	}

	private static void biome(final ServerLevel level, final LevelChunk chunk, final DeepPlaces.Place place, final long seed) {
		Holder<Biome> air = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(place.kind().biome());
		chunk.fillBiomesFromNoise((qx, qy, qz) -> {
			int x = (qx << 2) + 2;
			int z = (qz << 2) + 2;
			return place.distance(x, z) <= edge(place, seed, x, z) ? air : chunk.getNoiseBiome(qx, qy, qz);
		});
	}

	private static LongArrayList kept(final ServerLevel level, final LevelChunk chunk) {
		LongArrayList kept = new LongArrayList();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				LevelChunk near = level.getChunkSource().getChunkNow(chunk.getPos().x() + dx, chunk.getPos().z() + dz);
				if (near != null) {
					for (BlockEntity entity : near.getBlockEntities().values()) {
						kept.add(entity.getBlockPos().asLong());
					}
				}
			}
		}
		return kept;
	}

	private static boolean near(final LongArrayList kept, final int x, final int z) {
		for (int i = 0; i < kept.size(); i++) {
			long at = kept.getLong(i);
			if (Math.abs(BlockPos.getX(at) - x) <= KEEP_CLEAR && Math.abs(BlockPos.getZ(at) - z) <= KEEP_CLEAR) {
				return true;
			}
		}
		return false;
	}
}
