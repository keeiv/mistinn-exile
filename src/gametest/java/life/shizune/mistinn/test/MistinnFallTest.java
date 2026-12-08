package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.enemy.FallService;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** A creature struck down goes over the way the blow came, whichever way it faced. Pictures of a row of them going down, from the first tick to the last. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnFallTest implements FabricClientGameTest {
	private static final List<EntityType<? extends Mob>> KINDS = List.of(EntityTypes.HUSK, EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.PILLAGER, EntityTypes.ENDERMAN,
		MistinnEntities.LAMP_THRALL, EntityTypes.VINDICATOR, EntityTypes.DROWNED);

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 12900");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule mob_drops false");
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			Mob[] row = new Mob[KINDS.size()];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos floor = player.blockPosition().atY(200);
				for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-14, -1, -14), floor.offset(14, -1, 14))) {
					level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				player.setGameMode(GameType.SPECTATOR);
				player.teleportTo(level, floor.getX() + 0.5, 203.0, floor.getZ() + 0.5, Set.of(), 0.0F, 34.0F, true);
				for (int i = 0; i < row.length; i++) {
					Mob mob = KINDS.get(i).create(level, EntitySpawnReason.COMMAND);
					// each faces another way: towards the hunter, aside, away
					float yaw = 180.0F + i * 90.0F;
					mob.snapTo(floor.getX() + 0.5 + (i - 3.5) * 1.7, 200.0, floor.getZ() + 6.5, yaw, 0.0F);
					mob.setYBodyRot(yaw);
					mob.setYHeadRot(yaw);
					mob.setNoAi(true);
					mob.setPersistenceRequired();
					level.addFreshEntity(mob);
					row[i] = mob;
				}
			});
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				for (Mob mob : row) {
					mob.hurtServer(server.overworld(), server.overworld().damageSources().playerAttack(player), 1000.0F);
				}
			});
			for (int t = 0; t < 10; t++) {
				context.waitTick();
				context.takeScreenshot(TestScreenshotOptions.of("fall-" + t).disableCounterPrefix());
				if (t == 1) {
					for (Mob mob : row) {
						float off = context.computeOnClient(mc -> {
							Float way = mc.level.getEntity(mob.getId()).getAttached(FallService.FALL);
							double away = Math.toDegrees(Math.atan2(-(mob.getX() - mc.player.getX()), mob.getZ() - mc.player.getZ()));
							return way == null ? 180.0F : Math.abs(Mth.wrapDegrees(way - (float) away));
						});
						check(off < 12.0F, mob.getType().toShortString() + " falls away from the blow: " + off + " degrees off");
					}
				}
			}
			context.waitTicks(20);
			check(world.getServer().computeOnServer(server -> List.of(row).stream().allMatch(Mob::isRemoved)), "and is gone as soon as it ever was");
		}
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn fall] ok: " + what);
	}
}
