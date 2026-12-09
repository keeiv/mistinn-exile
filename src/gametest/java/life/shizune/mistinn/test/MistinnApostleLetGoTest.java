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
import net.minecraft.world.phys.Vec3;

/**
 * 3412 lets go of a wind-up: the arms come down over some ticks, and nothing of the body is in two places in two frames. A bound,
 * a lunge or a barge given up because the other is no longer there is stopped with the feet, 踏み止め, and that too is
 * one body from frame to frame.
 */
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
				// timed from the last tick the move is still drawn: a strike tick the client hears of late is the move's own, not the letting go
				for (int wait = 0; wait < 5 && drawn(context); wait++) {
					before = pose(context);
					context.waitTick();
				}
				float most = 0.0F;
				for (int t = 0; t < 12; t++) {
					context.takeScreenshot(TestScreenshotOptions.of("letgo-" + move.id + "-" + (t < 10 ? "0" : "") + t).disableCounterPrefix());
					float[] now = pose(context);
					for (int i = 0; i < 3; i++) {
						most = Math.max(most, Math.abs(Mth.wrapDegrees(now[i] - before[i])));
					}
					before = now;
					context.waitTick();
				}
				check(most <= MOST, move.id + " let go at its height: the arm never turns more than " + most + " degrees in a tick");
				context.waitTicks(20);
			}
			// what the mind does with a reach that finds nobody: the weight is stopped, then the next is chosen at once
			world.getServer().runOnServer(server -> {
				Object mind = field(one[0], "mind");
				Vec3 forward = Vec3.directionFromRotation(0.0F, one[0].getYRot());
				boolean given = (boolean) invoke(mind, "letsGo", new Class<?>[] {ApostleMove.class, int.class, Vec3.class, Vec3.class, double.class},
					ApostleMove.SPEAR_LUNGE, ApostleMove.SPEAR_LUNGE.lock, forward.scale(20.0), forward, 0.0);
				check(given, "a lunge at someone twenty blocks off is given up as it was to go");
				Object then = invoke(mind, "after", new Class<?>[] {ApostleMove.class, boolean.class, boolean.class}, ApostleMove.SPEAR_LUNGE, false, false);
				check(then == ApostleMove.LET_GO, "and the weight it had sent is stopped with the feet: " + then);
				Object next = invoke(mind, "after", new Class<?>[] {ApostleMove.class, boolean.class, boolean.class}, ApostleMove.LET_GO, false, false);
				int pause = (int) field(mind, "pause");
				check(next == null && pause <= 3, "and once stopped, the next is chosen within " + pause + " ticks");
			});
			// watched from the side, where a weight going forward and stopped can be seen
			world.getServer().runOnServer(server -> {
				RustApostle apostle = one[0];
				Vec3 forward = Vec3.directionFromRotation(0.0F, apostle.getYRot());
				Vec3 from = apostle.position().add(-forward.z * 5.0, 0.0, forward.x * 5.0);
				float yaw = (float) Math.toDegrees(Math.atan2(-(apostle.getX() - from.x), apostle.getZ() - from.z));
				server.getPlayerList().getPlayers().getFirst().teleportTo(server.overworld(), from.x, from.y + 0.4, from.z, Set.of(), yaw, 8.0F, true);
			});
			context.waitTicks(10);
			for (ApostleMove move : new ApostleMove[] {ApostleMove.LEAP_CLEAVE, ApostleMove.SPEAR_LUNGE, ApostleMove.BARGE}) {
				world.getServer().runOnServer(server -> call(one[0], "begin", move));
				int at = move == ApostleMove.BARGE ? move.impulses.getFirst().tick() : move.lock;
				context.waitTicks(at);
				float[] arms = pose(context);
				float[] limbs = limbs(context);
				world.getServer().runOnServer(server -> call(one[0], "begin", ApostleMove.LET_GO));
				float most = 0.0F;
				float legs = 0.0F;
				for (int t = 0; t < ApostleMove.LET_GO.length + 2; t++) {
					context.takeScreenshot(TestScreenshotOptions.of("stopped-" + move.id + "-" + (t < 10 ? "0" : "") + t).disableCounterPrefix());
					context.waitTick();
					float[] nowArms = pose(context);
					float[] nowLimbs = limbs(context);
					for (int i = 0; i < 3; i++) {
						most = Math.max(most, Math.abs(Mth.wrapDegrees(nowArms[i] - arms[i])));
					}
					for (int i = 0; i < nowLimbs.length; i++) {
						legs = Math.max(legs, Math.abs(Mth.wrapDegrees(nowLimbs[i] - limbs[i])));
					}
					arms = nowArms;
					limbs = nowLimbs;
				}
				check(most <= MOST && legs <= MOST, move.id + " stopped with the feet: the arm turns at most " + most + " and the body " + legs + " degrees in a tick");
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

	/** Whether the apostle is still drawn in a move. */
	private static boolean drawn(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			for (Entity entity : mc.level.entitiesForRendering()) {
				if (entity instanceof RustApostle apostle) {
					return ((ApostleRenderState) mc.getEntityRenderDispatcher().getRenderer(apostle).createRenderState(apostle, 1.0F)).move != null;
				}
			}
			throw new AssertionError("no apostle to be seen");
		});
	}

	/** The body and legs as they are drawn this tick. */
	private static float[] limbs(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> {
			for (Entity entity : mc.level.entitiesForRendering()) {
				if (entity instanceof RustApostle apostle) {
					ApostleRenderState state = (ApostleRenderState) mc.getEntityRenderDispatcher().getRenderer(apostle).createRenderState(apostle, 1.0F);
					return state.limbs.clone();
				}
			}
			throw new AssertionError("no apostle to be seen");
		});
	}

	private static Object field(final Object of, final String name) {
		try {
			Field field = of.getClass().getDeclaredField(name);
			field.setAccessible(true);
			return field.get(of);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static Object invoke(final Object on, final String name, final Class<?>[] types, final Object... with) {
		try {
			Method method = on.getClass().getDeclaredMethod(name, types);
			method.setAccessible(true);
			return method.invoke(on, with);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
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
