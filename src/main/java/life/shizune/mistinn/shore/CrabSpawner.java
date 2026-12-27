package life.shizune.mistinn.shore;

import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;

/** Salt crabs come up out of the sand on beaches and along the misted shore, two or three together, by day and by night. */
public final class CrabSpawner {
	private static final int EVERY = 200;
	private static final float CHANCE = 0.4F;
	/** At most this many this close round a hunter. */
	public static final int CAP = 5;
	public static final double NEAR = 48.0;
	private static final int FEWEST = 2;
	private static final int CLOSEST = 14;
	private static final int FARTHEST = 32;

	private CrabSpawner() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(CrabSpawner::tick);
	}

	private static void tick(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		if (server.getTickCount() % EVERY != 0 || !level.getGameRules().get(GameRules.SPAWN_MOBS)) {
			return;
		}
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			if (hunter.level() == level && !hunter.isSpectator() && hunter.getRandom().nextFloat() < CHANCE) {
				tryOnce(hunter);
			}
		}
	}

	/** One try at a few crabs somewhere on the sand round the hunter; how many came up (also a test hook). */
	public static int tryOnce(final ServerPlayer hunter) {
		ServerLevel level = hunter.level();
		if (level.getEntitiesOfClass(SaltCrab.class, hunter.getBoundingBox().inflate(NEAR)).size() + FEWEST > CAP) {
			return 0;
		}
		RandomSource random = hunter.getRandom();
		for (int attempt = 0; attempt < 12; attempt++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double far = CLOSEST + random.nextDouble() * (FARTHEST - CLOSEST);
			BlockPos column = BlockPos.containing(hunter.getX() + Math.cos(angle) * far, 0.0, hunter.getZ() + Math.sin(angle) * far);
			if (level.hasChunkAt(column) && sandy(level, column)) {
				return few(level, column, FEWEST + random.nextInt(2), random);
			}
		}
		return 0;
	}

	/** Whether the open ground here is sand of the coast. */
	private static boolean sandy(final ServerLevel level, final BlockPos column) {
		BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
		return level.getBlockState(feet.below()).is(SaltCrab.DIGS) && level.getFluidState(feet).isEmpty()
			&& (level.getBiome(feet).is(BiomeTags.IS_BEACH) || ShoreSpawner.inMist(level, feet.getX(), feet.getZ()));
	}

	/** Sets a few down about one spot; how many found room. */
	public static int few(final ServerLevel level, final BlockPos about, final int crabs, final RandomSource random) {
		int up = 0;
		for (int i = 0; i < crabs * 3 && up < crabs; i++) {
			BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, about.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2));
			if (!level.getBlockState(feet.below()).is(SaltCrab.DIGS) || !level.getFluidState(feet).isEmpty()) {
				continue;
			}
			SaltCrab crab = MistinnEntities.SALT_CRAB.create(level, EntitySpawnReason.EVENT);
			if (crab != null) {
				crab.snapTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
				level.addFreshEntity(crab);
				up++;
			}
		}
		return up;
	}
}
