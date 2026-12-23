package life.shizune.mistinn.shore;

import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * Herons stand about the misted shore, a few at a time, out at the edge of sight: on the ground where it meets water
 * when there is any near, else on the open flats. They are the shore's own and not the mist's dead, so they keep a
 * count of their own and take nothing from {@link ShoreSpawner}'s.
 */
public final class HeronSpawner {
	private static final int EVERY = 200;
	private static final float CHANCE = 0.35F;
	/** At most this many herons this close round a hunter. */
	public static final int CAP = 2;
	public static final double NEAR = 48.0;
	/** Out at the edge of sight: far enough that a careful hunter can still creep up. */
	public static final int CLOSEST = 16;
	public static final int FARTHEST = 30;

	private HeronSpawner() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(HeronSpawner::tick);
	}

	private static void tick(final MinecraftServer server) {
		if (server.getTickCount() % EVERY != 0) {
			return;
		}
		ServerLevel overworld = server.overworld();
		if (!overworld.getGameRules().get(GameRules.SPAWN_MOBS)) {
			return;
		}
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			if (hunter.level() == overworld && !hunter.isSpectator() && !hunter.isCreative() && hunter.getRandom().nextFloat() < CHANCE) {
				tryOnce(hunter);
			}
		}
	}

	/** One try at setting a heron down in the mist round the hunter (also a test hook); the heron, or null. */
	public static @Nullable MistHeron tryOnce(final ServerPlayer hunter) {
		ServerLevel level = hunter.level();
		if (!level.dimension().equals(Level.OVERWORLD) || !ShoreSpawner.inMist(level, hunter.getX(), hunter.getZ())) {
			return null;
		}
		if (level.getEntitiesOfClass(MistHeron.class, hunter.getBoundingBox().inflate(NEAR)).size() >= CAP) {
			return null;
		}
		RandomSource random = hunter.getRandom();
		BlockPos fallback = null;
		for (int attempt = 0; attempt < 12; attempt++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double distance = CLOSEST + random.nextDouble() * (FARTHEST - CLOSEST);
			int x = (int) Math.floor(hunter.getX() + Math.cos(angle) * distance);
			int z = (int) Math.floor(hunter.getZ() + Math.sin(angle) * distance);
			if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
				continue;
			}
			BlockPos feet = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			if (!standable(level, feet)) {
				continue;
			}
			if (byWater(level, feet)) {
				return place(level, feet, random);
			}
			if (fallback == null) {
				fallback = feet;
			}
		}
		return fallback != null ? place(level, fallback, random) : null;
	}

	private static boolean standable(final ServerLevel level, final BlockPos feet) {
		return level.getFluidState(feet).isEmpty() && level.getFluidState(feet.below()).isEmpty()
			&& level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
			&& level.noCollision(MistinnEntities.MIST_HERON.getSpawnAABB(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5));
	}

	/** Whether water lies beside the ground it would stand on. */
	private static boolean byWater(final ServerLevel level, final BlockPos feet) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (!level.getFluidState(feet.below().relative(side)).isEmpty() || !level.getFluidState(feet.relative(side)).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	private static @Nullable MistHeron place(final ServerLevel level, final BlockPos feet, final RandomSource random) {
		MistHeron heron = MistinnEntities.MIST_HERON.create(level, EntitySpawnReason.EVENT);
		if (heron == null) {
			return null;
		}
		heron.snapTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
		level.addFreshEntity(heron);
		return heron;
	}
}
