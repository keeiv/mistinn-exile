package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.keeper.Keeper;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** A keeper staggered in the middle of a blow goes over from that blow into its reeling: no arm of it is in two places in two ticks. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnKeeperCutOffTest implements FabricClientGameTest {
	/** The most an arm may turn in a tick as the blow is knocked out of it, in degrees. */
	private static final float MOST = 36.0F;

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
			cutOff(context, world, MistinnEntities.SNUFFER, "overhead", 5.5);
			cutOff(context, world, MistinnEntities.SUNKEN_BELL, "clapper_smash", 5.5);
			cutOff(context, world, MistinnEntities.RUST_WHEEL, "chain_lash", 7.5);
		}
	}

	private static void cutOff(final ClientGameTestContext context, final TestSingleplayerContext world, final EntityType<? extends Keeper> type, final String blow, final double far) {
		Keeper[] one = new Keeper[1];
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			BlockPos floor = player.blockPosition().atY(200);
			for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-8, -1, -8), floor.offset(16, -1, 8))) {
				level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
			}
			Keeper keeper = type.create(level, EntitySpawnReason.COMMAND);
			keeper.snapTo(floor.getX() + 0.5 + far, 200.0, floor.getZ() + 0.5, 0.0F, 0.0F);
			keeper.setYBodyRot(0.0F);
			keeper.setYHeadRot(0.0F);
			level.addFreshEntity(keeper);
			one[0] = keeper;
			player.setGameMode(GameType.SPECTATOR);
			player.teleportTo(level, floor.getX() + 0.5, 200.2, floor.getZ() + 0.5, Set.of(), -90.0F, 2.0F, true);
		});
		context.waitTicks(30);
		String name = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
		world.getServer().runOnServer(server -> one[0].perform(blow));
		context.waitTicks(world.getServer().computeOnServer(server -> Math.max(4, one[0].currentMove().windup() - 2)));
		float[] before = arms(context, one[0].getId());
		world.getServer().runOnServer(server -> one[0].perform("stagger"));
		int age = age(context, one[0].getId());
		float most = 0.0F;
		for (int t = 0; t < 12; t++) {
			context.takeScreenshot(TestScreenshotOptions.of("cutoff-" + name + "-" + (t < 10 ? "0" : "") + t).disableCounterPrefix());
			context.waitTick();
			float[] now = arms(context, one[0].getId());
			int then = age;
			age = age(context, one[0].getId());
			for (int i = 0; i < now.length; i++) {
				most = Math.max(most, Math.abs(Mth.wrapDegrees((now[i] - before[i]) * Mth.RAD_TO_DEG)) / Math.max(1, age - then));
			}
			before = now;
		}
		world.getServer().runOnServer(server -> one[0].discard());
		check(most <= MOST, name + " knocked out of its " + blow + ": no arm turns more than " + most + " degrees a tick");
		context.waitTicks(5);
	}

	private static int age(final ClientGameTestContext context, final int id) {
		return context.computeOnClient(mc -> mc.level.getEntity(id).tickCount);
	}

	/** How the keeper's arms are turned as it is drawn this tick. */
	private static float[] arms(final ClientGameTestContext context, final int id) {
		return context.computeOnClient(mc -> arms(mc, mc.level.getEntity(id)));
	}

	@SuppressWarnings("unchecked")
	private static <E extends Entity> float[] arms(final Minecraft mc, final E entity) {
		LivingEntityRenderState state = (LivingEntityRenderState) mc.getEntityRenderDispatcher().getRenderer(entity).createRenderState(entity, 1.0F);
		EntityModel<LivingEntityRenderState> model = (EntityModel<LivingEntityRenderState>) ((LivingEntityRenderer<?, ?, ?>) (Object) mc.getEntityRenderDispatcher().getRenderer(entity)).getModel();
		model.setupAnim(state);
		float[] turned = new float[2];
		int i = 0;
		for (String side : new String[] {"right_arm", "left_arm"}) {
			turned[i++] = model.root().createPartLookup().apply(side).xRot;
		}
		return turned;
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn cut off] ok: " + what);
	}
}
