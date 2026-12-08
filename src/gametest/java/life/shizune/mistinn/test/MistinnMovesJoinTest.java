package life.shizune.mistinn.test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.rift.RiftChild;
import life.shizune.mistinn.rift.RiftHerald;
import life.shizune.mistinn.rift.RiftWalker;
import life.shizune.mistinn.shore.MistHeron;
import life.shizune.mistinn.terra.CrystalElder;
import life.shizune.mistinn.terra.GateSentry;
import life.shizune.mistinn.wild.OchreVulture;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * The great creatures of the rift and of Terra, the vulture and the heron go from each move into the next without a jump: each is taken through its
 * moves as long as they last in a fight, and no arm, wing or neck turns faster than it would in a blow. A rift
 * walker's leap shows to those who watch it. Pictures of the start of each move.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnMovesJoinTest implements FabricClientGameTest {
	/** The most any limb may turn in a tick as one move gives way to another, in degrees. */
	private static final float MOST = 30.0F;

	/** Blows, quick in themselves. */
	private static final Set<Enum<?>> QUICK = Set.of(RiftChild.Move.SWEEP, GateSentry.Move.SLAM);
	/** What is watched of a body: its legs run. */
	private static final List<String> LIMBS = List.of("body", "head", "arm_right", "arm_left", "rib_right", "neck_lower", "wing_upper_right", "wing_upper_left", "wing_right",
		"wing_left", "neck", "tail");

	/** A heron's wings. */
	private enum Wings {
		FOLDED, SPREAD
	}

	/** One move and how long it lasts. */
	private record Step(Enum<?> move, int ticks) {
	}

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
			through(context, world, MistinnEntities.RIFT_CHILD, RiftChild.class, "DATA_MOVE", 9.0, List.of(new Step(RiftChild.Move.SWEEP_WINDUP, RiftChild.SWEEP_WINDUP),
				new Step(RiftChild.Move.SWEEP, RiftChild.SWEEP_TIME), new Step(RiftChild.Move.NONE, 12), new Step(RiftChild.Move.PULL_WINDUP, RiftChild.PULL_WINDUP),
				new Step(RiftChild.Move.PULL, RiftChild.PULL_TIME), new Step(RiftChild.Move.SPENT, RiftChild.SPENT), new Step(RiftChild.Move.NONE, 12)));
			through(context, world, MistinnEntities.GATE_SENTRY, GateSentry.class, "DATA_MOVE", 7.0, List.of(new Step(GateSentry.Move.RUSH_WINDUP, GateSentry.RUSH_WINDUP),
				new Step(GateSentry.Move.RUSH, 12), new Step(GateSentry.Move.RECOVER, GateSentry.RUSH_RECOVER), new Step(GateSentry.Move.NONE, 12),
				new Step(GateSentry.Move.SLAM_WINDUP, GateSentry.SLAM_WINDUP), new Step(GateSentry.Move.SLAM, GateSentry.SLAM_DOWN), new Step(GateSentry.Move.RECOVER, GateSentry.RECOVER),
				new Step(GateSentry.Move.NONE, 12)));
			through(context, world, MistinnEntities.CRYSTAL_ELDER, CrystalElder.class, "DATA_MOVE", 14.0, List.of(new Step(CrystalElder.Move.CHARGE_WINDUP, CrystalElder.CHARGE_WINDUP),
				new Step(CrystalElder.Move.CHARGE, 12), new Step(CrystalElder.Move.STUNNED, 24), new Step(CrystalElder.Move.NONE, 14),
				new Step(CrystalElder.Move.CHARGE_WINDUP, CrystalElder.CHARGE_WINDUP), new Step(CrystalElder.Move.CHARGE, 12), new Step(CrystalElder.Move.RECOVER, 14)));
			through(context, world, MistinnEntities.RIFT_HERALD, RiftHerald.class, "DATA_CAST", 6.0, List.of(new Step(RiftHerald.Cast.DRAG, 12), new Step(RiftHerald.Cast.MARK, 12),
				new Step(RiftHerald.Cast.NONE, 12)));
			through(context, world, MistinnEntities.OCHRE_VULTURE, OchreVulture.class, "DATA_MODE", 4.0, List.of(new Step(OchreVulture.Mode.PERCH, 14), new Step(OchreVulture.Mode.SOAR, 14),
				new Step(OchreVulture.Mode.DIVE, 12), new Step(OchreVulture.Mode.SOAR, 14), new Step(OchreVulture.Mode.PERCH, 14)));
			through(context, world, MistinnEntities.MIST_HERON, MistHeron.class, "FLYING", 4.0, List.of(new Step(Wings.SPREAD, 14), new Step(Wings.FOLDED, 14)));
			leap(context, world);
		}
	}

	private static void through(final ClientGameTestContext context, final TestSingleplayerContext world, final EntityType<? extends Mob> type, final Class<?> owner, final String data,
		final double far, final List<Step> steps) {
		Mob mob = stand(context, world, type, far);
		mob(world, mob, true);
		context.waitTicks(30);
		String name = EntityType.getKey(type).getPath();
		float worst = 0.0F;
		StringBuilder all = new StringBuilder();
		float[] before = limbs(context, mob.getId());
		int age = age(context, mob.getId());
		int picture = 0;
		for (Step step : steps) {
			world.getServer().runOnServer(server -> set(mob, owner, data, step.move()));
			float most = 0.0F;
			int until = age + step.ticks();
			for (int look = 0; age < until; look++) {
				if (look < 6) {
					context.takeScreenshot(TestScreenshotOptions.of("join-" + name + "-" + (picture < 10 ? "0" : "") + picture++).disableCounterPrefix());
				}
				context.waitTick();
				int then = age;
				age = age(context, mob.getId());
				float[] now = limbs(context, mob.getId());
				for (int i = 0; !QUICK.contains(step.move()) && i < now.length; i++) {
					most = Math.max(most, Math.abs(Mth.wrapDegrees((now[i] - before[i]) * Mth.RAD_TO_DEG)) / Math.max(1, age - then));
				}
				before = now;
			}
			all.append(' ').append(step.move()).append(' ').append(Math.round(most));
			worst = Math.max(worst, most);
		}
		world.getServer().runOnServer(server -> mob.discard());
		check(worst <= MOST, name + " goes from each move into the next without a jump, degrees a tick:" + all);
		context.waitTicks(5);
	}

	/** A walker let loose on a hunter a few blocks off stretches out when it leaps. */
	private static void leap(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Mob walker = stand(context, world, MistinnEntities.RIFT_WALKER, 6.0);
		float most = 0.0F;
		for (int t = 0; t < 400 && most < 1.0F; t++) {
			if (t % 40 == 0) {
				world.getServer().runOnServer(server -> {
					ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
					player.setGameMode(GameType.SURVIVAL);
					player.setHealth(player.getMaxHealth());
					walker.setDeltaMovement(0.0, 0.0, 0.0);
					walker.snapTo(player.getX() + 5.0, player.getY(), player.getZ(), 90.0F, 0.0F);
					walker.setTarget(player);
				});
			}
			context.waitTick();
			most = Math.max(most, context.computeOnClient(mc -> mc.level.getEntity(walker.getId()) instanceof RiftWalker seen ? seen.leap(1.0F) : 0.0F));
		}
		context.takeScreenshot(TestScreenshotOptions.of("join-rift_walker-leap").disableCounterPrefix());
		check(most >= 1.0F, "a rift walker's leap is seen: stretched out " + most);
		check(eventually(context, walker.getId()), "and it is back on its feet after it");
		world.getServer().runOnServer(server -> walker.discard());
	}

	private static boolean eventually(final ClientGameTestContext context, final int id) {
		for (int t = 0; t < 60; t++) {
			if (context.computeOnClient(mc -> mc.level.getEntity(id) instanceof RiftWalker seen && seen.leap(1.0F) <= 0.0F)) {
				return true;
			}
			context.waitTick();
		}
		return false;
	}

	private static Mob stand(final ClientGameTestContext context, final TestSingleplayerContext world, final EntityType<? extends Mob> type, final double far) {
		Mob[] one = new Mob[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			BlockPos floor = player.blockPosition().atY(200);
			for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-8, -1, -12), floor.offset(24, -1, 12))) {
				level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
			}
			Mob mob = type.create(level, EntitySpawnReason.COMMAND);
			mob.snapTo(floor.getX() + 0.5 + far, 200.0, floor.getZ() + 0.5, 45.0F, 0.0F);
			mob.setYBodyRot(45.0F);
			mob.setYHeadRot(45.0F);
			level.addFreshEntity(mob);
			one[0] = mob;
			player.setGameMode(GameType.SPECTATOR);
			player.teleportTo(level, floor.getX() + 0.5, 200.2, floor.getZ() + 0.5, Set.of(), -90.0F, 0.0F, true);
		});
		return one[0];
	}

	private static void mob(final TestSingleplayerContext world, final Mob mob, final boolean still) {
		world.getServer().runOnServer(server -> {
			mob.setNoAi(still);
			if (mob instanceof GateSentry sentry) {
				sentry.wake(server.overworld());
			}
		});
	}

	@SuppressWarnings("unchecked")
	private static void set(final Mob mob, final Class<?> owner, final String data, final Enum<?> to) {
		try {
			Field field = owner.getDeclaredField(data);
			field.setAccessible(true);
			if (to instanceof Wings) {
				mob.getEntityData().set((EntityDataAccessor<Boolean>) field.get(null), to == Wings.SPREAD);
			} else if (to instanceof RiftHerald.Cast) {
				mob.getEntityData().set((EntityDataAccessor<Byte>) field.get(null), (byte) to.ordinal());
			} else {
				mob.getEntityData().set((EntityDataAccessor<Integer>) field.get(null), to.ordinal());
			}
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static int age(final ClientGameTestContext context, final int id) {
		return context.computeOnClient(mc -> mc.level.getEntity(id).tickCount);
	}

	/** How every limb is turned as the creature is drawn this tick. */
	private static float[] limbs(final ClientGameTestContext context, final int id) {
		return context.computeOnClient(mc -> limbs(mc, mc.level.getEntity(id)));
	}

	@SuppressWarnings("unchecked")
	private static <E extends Entity> float[] limbs(final Minecraft mc, final E entity) {
		LivingEntityRenderState state = (LivingEntityRenderState) mc.getEntityRenderDispatcher().getRenderer(entity).createRenderState(entity, 1.0F);
		EntityModel<LivingEntityRenderState> model = (EntityModel<LivingEntityRenderState>) ((LivingEntityRenderer<?, ?, ?>) (Object) mc.getEntityRenderDispatcher().getRenderer(entity)).getModel();
		model.setupAnim(state);
		List<ModelPart> parts = LIMBS.stream().map(model.root().createPartLookup()).filter(Objects::nonNull).toList();
		float[] turned = new float[parts.size() * 3];
		for (int i = 0; i < parts.size(); i++) {
			turned[i * 3] = parts.get(i).xRot;
			turned[i * 3 + 1] = parts.get(i).yRot;
			turned[i * 3 + 2] = parts.get(i).zRot;
		}
		return turned;
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn join] ok: " + what);
	}
}
