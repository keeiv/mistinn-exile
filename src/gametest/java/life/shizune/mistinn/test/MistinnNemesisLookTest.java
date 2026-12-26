package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.bounty.BountyService;
import life.shizune.mistinn.client.death.DeathScene;
import life.shizune.mistinn.client.death.MissionEndScreen;
import life.shizune.mistinn.client.worldmap.ExploredMapScreen;
import life.shizune.mistinn.nemesis.NemesisMark;
import life.shizune.mistinn.nemesis.NemesisService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.block.Blocks;

/** What a hunter sees of their nemesis: its red bar and what it counts, its name, and its skull on both maps. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnNemesisLookTest implements FabricClientGameTest {
	private static final Path DIR = Path.of("nemesis");
	private static final int Y = 200;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set noon");
			int[] ids = new int[3];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos p = player.blockPosition().atY(Y);
				for (BlockPos pos : BlockPos.betweenClosed(p.offset(-10, -1, -10), p.offset(10, -1, 12))) {
					level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
				}
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, 5.0F, true);
				Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
				zombie.snapTo(p.getX() + 0.5, Y, p.getZ() + 5.5, 180.0F, 0.0F);
				zombie.setNoAi(true);
				level.addFreshEntity(zombie);
				NemesisService.felled(player, zombie);
				NemesisService.felled(player, zombie);
				zombie.setTarget(player);
				ids[0] = zombie.getId();
				// one with a bounty on it, and one of the many, in the same sun
				for (int i = 1; i <= 2; i++) {
					Zombie other = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
					other.snapTo(p.getX() + 0.5 + (i == 1 ? -5 : 5), Y, p.getZ() + 9.5, 180.0F, 0.0F);
					other.setNoAi(true);
					level.addFreshEntity(other);
					if (i == 1) {
						other.setAttached(BountyService.WANTED, true);
					}
					ids[i] = other.getId();
				}
			});
			// the sun lights one about every second and a half: long enough that any would be
			context.waitTicks(200);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				check(!level.getEntity(ids[0]).isOnFire(), "the sun does not set it alight");
				check(!level.getEntity(ids[1]).isOnFire(), "nor one with a bounty on it");
				check(level.getEntity(ids[2]) == null || level.getEntity(ids[2]).isOnFire(), "as it does any other");
			});
			check(context.computeOnClient(mc -> mc.player.hasAttached(NemesisMark.MARK)), "the client is told where it is");
			context.takeScreenshot(TestScreenshotOptions.of("bar").disableCounterPrefix().withDestinationDir(DIR));
			context.setScreen(() -> new ExploredMapScreen());
			context.waitTicks(10);
			context.takeScreenshot(TestScreenshotOptions.of("map").disableCounterPrefix().withDestinationDir(DIR));
			context.setScreen(() -> null);
			felled(context, world, ids[0]);
		}
	}

	/** The screen they lie under says who did it and how often by now; the one who gets up is told nothing of it. */
	private static void felled(final ClientGameTestContext context, final TestSingleplayerContext world, final int nemesis) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ServerLevel level = player.level();
			player.hurtServer(level, level.damageSources().mobAttack((Zombie) level.getEntity(nemesis)), 100_000.0F);
		});
		context.waitFor(mc -> mc.gui.screen() instanceof MissionEndScreen, 100);
		// the scene, then the words as they come up
		context.waitTicks((int) (DeathScene.SCREEN * 20.0F) + 80);
		String line = context.computeOnClient(mc -> MissionEndScreen.nemesis(mc.player) == null ? "" : MissionEndScreen.nemesis(mc.player).getString());
		check(line.contains("3"), "the death screen says it has felled them three times now: " + line);
		context.takeScreenshot(TestScreenshotOptions.of("death").disableCounterPrefix().withDestinationDir(DIR));
		context.runOnClient(mc -> mc.player.respawn());
		context.waitFor(mc -> mc.player != null && mc.player.isAlive() && !(mc.gui.screen() instanceof MissionEndScreen), 200);
		context.waitTicks(10);
		check(context.computeOnClient(mc -> MissionEndScreen.nemesis(mc.player) == null), "back on their feet, that is over");
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn nemesis] ok: {}", what);
	}
}
