package life.shizune.mistinn.shore;

import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;

/** Sets flocks of mist finches down in the treetops round a hunter, by day and in the dry. */
public final class FinchSpawner {
	private static final int EVERY = 160;
	private static final float CHANCE = 0.4F;
	/** At most this many this close round a hunter, and how many come together. */
	public static final int CAP = 7;
	public static final double NEAR = 56.0;
	private static final int FEWEST = 3;
	private static final int MOST = 5;
	private static final int CLOSEST = 20;
	private static final int FARTHEST = 38;

	private FinchSpawner() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(FinchSpawner::tick);
	}

	private static void tick(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		if (server.getTickCount() % EVERY != 0 || !level.getGameRules().get(GameRules.SPAWN_MOBS) || !level.isBrightOutside() || level.isRaining()) {
			return;
		}
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			if (hunter.level() == level && !hunter.isSpectator() && hunter.getRandom().nextFloat() < CHANCE) {
				tryOnce(hunter);
			}
		}
	}

	/** One try at a flock somewhere round the hunter; how many birds came down (also a test hook). */
	public static int tryOnce(final ServerPlayer hunter) {
		ServerLevel level = hunter.level();
		if (level.getEntitiesOfClass(MistFinch.class, hunter.getBoundingBox().inflate(NEAR)).size() + FEWEST > CAP) {
			return 0;
		}
		RandomSource random = hunter.getRandom();
		for (int attempt = 0; attempt < 10; attempt++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double far = CLOSEST + random.nextDouble() * (FARTHEST - CLOSEST);
			BlockPos column = BlockPos.containing(hunter.getX() + Math.cos(angle) * far, 0.0, hunter.getZ() + Math.sin(angle) * far);
			if (level.hasChunkAt(column)) {
				BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
				if (level.getBlockState(top.below()).is(BlockTags.LEAVES)) {
					return flock(level, top, FEWEST + random.nextInt(MOST - FEWEST + 1), random);
				}
			}
		}
		return 0;
	}

	/** Sets a flock down in one treetop, each bird on a spot of its own. */
	public static int flock(final ServerLevel level, final BlockPos top, final int birds, final RandomSource random) {
		int down = 0;
		for (int i = 0; i < birds * 3 && down < birds; i++) {
			BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, top.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2));
			MistFinch finch = Math.abs(at.getY() - top.getY()) > 3 || !MistFinch.perch(level, at) ? null : MistinnEntities.MIST_FINCH.create(level, EntitySpawnReason.EVENT);
			if (finch != null) {
				finch.snapTo(at.getX() + 0.3 + random.nextDouble() * 0.4, at.getY(), at.getZ() + 0.3 + random.nextDouble() * 0.4, random.nextFloat() * 360.0F, 0.0F);
				level.addFreshEntity(finch);
				down++;
			}
		}
		return down;
	}
}
