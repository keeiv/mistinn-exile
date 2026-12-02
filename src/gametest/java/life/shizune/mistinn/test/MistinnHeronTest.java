package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.shore.HeronSpawner;
import life.shizune.mistinn.shore.MistHeron;
import life.shizune.mistinn.shore.SaltCorpse;
import life.shizune.mistinn.world.Builder;
import life.shizune.mistinn.world.Lighthouse;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The mist heron: it sees a hunter walking from well off, one creeping up crouched only close by; seen, it goes up
 * crying, the fog hears and the herons near it go up too; it goes up the same way at one of the mist's creatures;
 * struck and still alive it cries, brought down at once before it cried it makes no sound and that is remembered; and
 * the shore sets herons down in the mist, a few at a time.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnHeronTest implements FabricClientGameTest {
	/** The stage the hunter and the herons stand on: its height, and how far east it runs. */
	private static final int STAGE_Y = 200;
	private static final int STAGE = 40;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("difficulty normal");

			// how far it sees a hunter, as they move
			world.getServer().runOnServer(server -> {
				ServerPlayer player = ground(server);
				player.setGameMode(GameType.SURVIVAL);
				check(MistHeron.reach(player) == MistHeron.WALK_REACH, "a heron sees a hunter walking from well off");
				player.setShiftKeyDown(true);
				player.setPose(net.minecraft.world.entity.Pose.CROUCHING);
				check(MistHeron.reach(player) == MistHeron.CREEP_REACH, "one creeping up crouched only close by");
				player.setShiftKeyDown(false);
				player.setPose(net.minecraft.world.entity.Pose.STANDING);
				player.setSprinting(true);
				check(MistHeron.reach(player) == MistHeron.RUN_REACH, "and one running from further still");
				player.setSprinting(false);
				player.setGameMode(GameType.CREATIVE);
				check(MistHeron.reach(player) == 0.0, "a hunter out of play is not watched");
				player.setGameMode(GameType.SURVIVAL);
			});

			// a hunter walking up: it goes up crying, and the heron beside it goes up too
			int[] ids = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				ServerLevel level = server.overworld();
				MistHeron near = heron(level, player, 6.0, 0.0);
				MistHeron beside = heron(level, player, 6.0 + MistHeron.FLOCK - 2.0, 0.0);
				player.setPose(net.minecraft.world.entity.Pose.STANDING);
				return new int[] {near.getId(), beside.getId()};
			});
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				MistHeron near = (MistHeron) level.getEntity(ids[0]);
				MistHeron beside = (MistHeron) level.getEntity(ids[1]);
				check(near != null && near.flying(), "a hunter walking up within its sight sets a heron flying");
				check(beside != null && beside.flying(), "and the heron near it goes up too");
			});
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				MistHeron near = (MistHeron) server.overworld().getEntity(ids[0]);
				check(near != null && near.getY() > player.getY() + 2.0 && near.distanceTo(player) > 8.0, "it flies up and away from the hunter");
				near.discard();
				MistHeron beside = (MistHeron) server.overworld().getEntity(ids[1]);
				if (beside != null) {
					beside.discard();
				}
			});

			// its cry carries into the fog: what hunts by ear there comes to look
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(GameType.CREATIVE);
				ServerLevel level = server.overworld();
				MistHeron heron = heron(level, player, 6.0, 0.0);
				SaltCorpse listener = MistinnEntities.SALT_CORPSE.create(level, EntitySpawnReason.COMMAND);
				listener.snapTo(heron.getX() - (MistHeron.CRY - 4.0), heron.getY(), heron.getZ(), 0.0F, 0.0F);
				level.addFreshEntity(listener);
				heron.startle(level, player.position());
				check(NoiseService.heard(listener) != null, "its cry carries into the fog, and what hunts by ear comes to look");
				listener.discard();
				heron.discard();
				player.setGameMode(GameType.SURVIVAL);
			});

			// creeping up crouched, it does not see the hunter until close
			int creep = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				player.setShiftKeyDown(true);
				player.setPose(net.minecraft.world.entity.Pose.CROUCHING);
				return heron(server.overworld(), player, 6.0, 0.0).getId();
			});
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				ServerLevel level = server.overworld();
				MistHeron heron = (MistHeron) level.getEntity(creep);
				check(heron != null && !heron.flying(), "a hunter creeping up crouched six blocks off is not seen");
				// struck and still alive, it cries and goes up
				heron.hurtServer(level, player.damageSources().playerAttack(player), 1.0F);
				check(heron.flying(), "struck and still alive, it goes up crying");
				check(!AchievementService.has(player, Achievement.SILENT_HERON), "a heron that cried is no silent kill");
				heron.discard();
				// brought down at once before it cried: no sound, and remembered
				MistHeron quiet = heron(level, player, 5.0, 0.0);
				quiet.hurtServer(level, player.damageSources().playerAttack(player), 100.0F);
				check(!quiet.isAlive() && !quiet.flying(), "brought down by one blow, it falls before it can cry");
				check(AchievementService.has(player, Achievement.SILENT_HERON), "and bringing it down without a sound is remembered");
				player.setShiftKeyDown(false);
				player.setPose(net.minecraft.world.entity.Pose.STANDING);
			});

			// one of the mist's creatures coming close sets it going too, warning the hunter
			int warned = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(GameType.CREATIVE);
				ServerLevel level = server.overworld();
				MistHeron heron = heron(level, player, 30.0, 0.0);
				SaltCorpse corpse = MistinnEntities.SALT_CORPSE.create(level, EntitySpawnReason.COMMAND);
				corpse.snapTo(heron.getX() + 4.0, heron.getY(), heron.getZ(), 0.0F, 0.0F);
				corpse.setNoAi(true);
				level.addFreshEntity(corpse);
				return heron.getId();
			});
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				MistHeron heron = (MistHeron) server.overworld().getEntity(warned);
				check(heron != null && heron.flying(), "one of the mist's creatures coming close sets a heron going: something is coming");
				heron.discard();
				server.overworld().getEntitiesOfClass(SaltCorpse.class, player(server).getBoundingBox().inflate(48.0)).forEach(SaltCorpse::discard);
			});

			// the shore sets herons down in a lighthouse's mist, a few at a time
			BlockPos lighthouse = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				ServerLevel level = server.overworld();
				int x = player.getBlockX() + 260;
				int z = player.getBlockZ();
				level.getChunk(x >> 4, z >> 4);
				BlockPos floor = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
				return Lighthouse.lighthouse(new Builder(level, floor, RandomSource.create(5L)));
			});
			context.waitTicks(4);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				ServerLevel level = server.overworld();
				int x = lighthouse.getX() - 50;
				int z = lighthouse.getZ();
				level.getChunk(x >> 4, z >> 4);
				player.teleportTo(level, x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				ServerLevel level = server.overworld();
				level.getEntitiesOfClass(MistHeron.class, player.getBoundingBox().inflate(HeronSpawner.NEAR)).forEach(MistHeron::discard);
				int set = 0;
				for (int i = 0; i < 30; i++) {
					MistHeron heron = HeronSpawner.tryOnce(player);
					if (heron != null) {
						set++;
						heron.setNoAi(true);
						double distance = heron.distanceTo(player);
						check(distance >= HeronSpawner.CLOSEST - 1 && distance <= HeronSpawner.FARTHEST + 2, "a heron is set down out at the edge of sight");
					}
				}
				check(set == HeronSpawner.CAP, "the shore sets herons down in the mist, no more than a few round a hunter");
				level.getEntitiesOfClass(MistHeron.class, player.getBoundingBox().inflate(HeronSpawner.NEAR)).forEach(MistHeron::discard);
			});
		}
	}

	/** A heron set down at this offset from the hunter, on the ground there. */
	private static MistHeron heron(final ServerLevel level, final ServerPlayer player, final double dx, final double dz) {
		MistHeron heron = MistinnEntities.MIST_HERON.create(level, EntitySpawnReason.COMMAND);
		heron.snapTo(Math.floor(player.getX() + dx) + 0.5, player.getY(), Math.floor(player.getZ() + dz) + 0.5, 90.0F, 0.0F);
		level.addFreshEntity(heron);
		return heron;
	}

	/** The hunter, set down on a flat open stage high above the ground, so no tree or hill hides a heron. */
	private static ServerPlayer ground(final MinecraftServer server) {
		ServerPlayer player = player(server);
		ServerLevel level = server.overworld();
		int x = player.getBlockX();
		int z = player.getBlockZ();
		for (int dx = -STAGE / 2; dx <= STAGE; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				level.setBlockAndUpdate(new BlockPos(x + dx, STAGE_Y, z + dz), Blocks.STONE.defaultBlockState());
				for (int dy = 1; dy <= 4; dy++) {
					level.setBlockAndUpdate(new BlockPos(x + dx, STAGE_Y + dy, z + dz), Blocks.AIR.defaultBlockState());
				}
			}
		}
		player.teleportTo(level, x + 0.5, STAGE_Y + 1, z + 0.5, Set.of(), 0.0F, 0.0F, true);
		return player;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn heron] ok: " + what);
	}
}
