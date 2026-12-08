package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.enemy.GreatDeath;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Each great creature dies its own death and takes its time over it, then is gone. Pictures of every one, every few ticks. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnGreatDeathTest implements FabricClientGameTest {
	/** Who, how high above the floor it is killed, and how far off it is watched from. */
	private record Case(String name, EntityType<? extends Mob> type, double up, double away) {
	}

	private static final List<Case> CASES = List.of(
		new Case("drake", MistinnEntities.CRYSTAL_DRAKE, 14.0, 4.0),
		new Case("elder", MistinnEntities.CRYSTAL_ELDER, 5.0, 7.0),
		new Case("sentry", MistinnEntities.GATE_SENTRY, 0.0, 3.8),
		new Case("herald", MistinnEntities.RIFT_HERALD, 0.0, 3.0),
		new Case("child", MistinnEntities.RIFT_CHILD, 0.0, 9.0),
		new Case("snuffer", MistinnEntities.SNUFFER, 0.0, 4.5),
		new Case("bell", MistinnEntities.SUNKEN_BELL, 0.0, 4.5),
		new Case("wheel", MistinnEntities.RUST_WHEEL, 0.0, 5.5));
	private static BlockPos floor;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule spawn_mobs false");
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				floor = server.getPlayerList().getPlayers().getFirst().blockPosition().atY(200);
				for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-24, -1, -24), floor.offset(24, -1, 24))) {
					level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
				}
			});
			for (Case each : CASES) {
				this.watch(context, world, each);
			}
		}
	}

	private void watch(final ClientGameTestContext context, final TestSingleplayerContext world, final Case each) {
		Mob mob = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.setGameMode(GameType.SPECTATOR);
			player.teleportTo(level, floor.getX() + 0.5, 200.0 + each.away * 0.45, floor.getZ() + 0.5 - each.away, Set.of(), 0.0F, 18.0F, true);
			Mob made = each.type.create(level, EntitySpawnReason.COMMAND);
			made.snapTo(floor.getX() + 0.5, 200.0 + each.up, floor.getZ() + 0.5, 140.0F, 0.0F);
			made.setYBodyRot(140.0F);
			made.setYHeadRot(140.0F);
			made.setPersistenceRequired();
			made.setNoAi(true);
			level.addFreshEntity(made);
			return made;
		});
		context.waitTicks(12);
		world.getServer().runOnServer(server -> {
			mob.setNoAi(false);
			mob.kill(server.overworld());
		});
		int length = GreatDeath.length(mob);
		int shot = 0;
		for (int i = 0; i < 200 && !mob.isRemoved(); i++) {
			context.waitTick();
			if (mob.deathTime >= shot * 4) {
				context.takeScreenshot(TestScreenshotOptions.of(String.format("death-%s-%02d", each.name, shot)).disableCounterPrefix());
				shot = mob.deathTime / 4 + 1;
			}
		}
		check(mob.isRemoved() && mob.deathTime == length, each.name + " takes " + length + " ticks to die, and is gone: " + mob.deathTime);
		context.waitTicks(5);
		check(context.computeOnClient(mc -> mc.level.getEntity(mob.getId()) == null), each.name + " is gone from sight too");
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn great death] ok: " + what);
	}
}
