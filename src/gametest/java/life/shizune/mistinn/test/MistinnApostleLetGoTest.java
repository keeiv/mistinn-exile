package life.shizune.mistinn.test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;
import life.shizune.mistinn.client.path.ApostleRenderState;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** 3412 lets go of a wind-up: the arms come down over some ticks, and nothing of the body is in two places in two frames. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnApostleLetGoTest implements FabricClientGameTest {
	/** The most the weapon arm may turn in one tick as it comes back, in degrees. */
	private static final float MOST = 45.0F;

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
			RustApostle[] one = new RustApostle[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos floor = player.blockPosition().above(30);
				for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-2, -1, -6), floor.offset(10, -1, 6))) {
					level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				RustApostle apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
				apostle.snapTo(floor.getX() + 4.0, floor.getY(), floor.getZ() + 0.5, 60.0F, 0.0F);
				apostle.setYBodyRot(60.0F);
				apostle.setYHeadRot(60.0F);
				apostle.setNoAi(true);
				level.addFreshEntity(apostle);
				call(apostle, "draw");
				one[0] = apostle;
				player.setGameMode(GameType.SPECTATOR);
				player.teleportTo(level, floor.getX() + 0.5, floor.getY() - 0.2, floor.getZ() + 0.5, Set.of(), -90.0F, 4.0F, true);
			});
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			context.waitTicks(40);
			for (ApostleMove move : new ApostleMove[] {ApostleMove.CROSS_CUT, ApostleMove.SPIN_CLEAVE, ApostleMove.LEAP_CLEAVE}) {
				world.getServer().runOnServer(server -> call(one[0], "begin", move));
				context.waitTicks(move.lock);
				float[] before = pose(context);
				world.getServer().runOnServer(server -> drop(one[0]));
				float most = 0.0F;
				for (int t = 0; t < 12; t++) {
					context.takeScreenshot(TestScreenshotOptions.of("letgo-" + move.id + "-" + (t < 10 ? "0" : "") + t).disableCounterPrefix());
					context.waitTick();
					float[] now = pose(context);
					for (int i = 0; i < 3; i++) {
						most = Math.max(most, Math.abs(Mth.wrapDegrees(now[i] - before[i])));
					}
					before = now;
				}
				check(most <= MOST, move.id + " let go at its height: the arm never turns more than " + most + " degrees in a tick");
				context.waitTicks(20);
			}
		}
	}

	/** The weapon arm as it is drawn this tick. */
	private static float[] pose(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			for (Entity entity : mc.level.entitiesForRendering()) {
				if (entity instanceof RustApostle apostle) {
					ApostleRenderState state = (ApostleRenderState) mc.getEntityRenderDispatcher().getRenderer(apostle).createRenderState(apostle, 1.0F);
					return state.arms.clone();
				}
			}
			throw new AssertionError("no apostle to be seen");
		});
	}

	/** The move let go of, with nothing begun after it. */
	@SuppressWarnings("unchecked")
	private static void drop(final RustApostle apostle) {
		try {
			Field move = RustApostle.class.getDeclaredField("move");
			move.setAccessible(true);
			move.set(apostle, null);
			Field told = RustApostle.class.getDeclaredField("DATA_MOVE");
			told.setAccessible(true);
			apostle.getEntityData().set((EntityDataAccessor<Byte>) told.get(null), (byte) 0);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	/** Calls one of their own doings, which only they call in play. */
	private static void call(final RustApostle apostle, final String name, final Object... with) {
		try {
			Method method = with.length == 0 ? RustApostle.class.getDeclaredMethod(name) : RustApostle.class.getDeclaredMethod(name, ApostleMove.class);
			method.setAccessible(true);
			method.invoke(apostle, with);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn let go] ok: " + what);
	}
}
