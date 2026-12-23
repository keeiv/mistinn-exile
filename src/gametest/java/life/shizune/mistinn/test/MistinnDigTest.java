package life.shizune.mistinn.test;

import com.mojang.authlib.GameProfile;
import java.nio.file.Path;
import java.util.UUID;
import life.shizune.mistinn.client.anim.DigPose;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;

/** A pick, an axe and a shovel are each worked in their own way, for as long as the work goes on. */
@SuppressWarnings({"UnstableApiUsage", "unchecked"})
public final class MistinnDigTest implements FabricClientGameTest {
	private static final int Y = 120;
	private static final int BODY = 990_001;
	private static final Item[] TOOLS = {Items.IRON_PICKAXE, Items.IRON_AXE, Items.IRON_SHOVEL};
	private static final float[] STROKES = {0.0F, 0.28F, 0.4F, 0.6F, 0.75F, 0.88F};

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("gamemode spectator @a");
			BlockPos at = world.getServer().computeOnServer(server -> build(player(server)));
			context.runOnClient(mc -> mc.gui.hud.toggle());
			for (int view = 0; view < 2; view++) {
				boolean front = view == 1;
				world.getServer().runOnServer(server -> player(server).teleportTo(player(server).level(), at.getX() + (front ? 2.4 : 0.5), Y - 0.5,
					at.getZ() + (front ? 1.2 : 2.6), java.util.Set.of(), front ? 132.0F : 180.0F, 10.0F, true));
				context.waitTicks(10);
				for (int stance = 0; stance < TOOLS.length * STROKES.length; stance++) {
					int which = stance;
					context.runOnClient(mc -> {
						DigPose.preview = STROKES[which % STROKES.length];
						pose(mc.level, at, which / STROKES.length);
					});
					context.waitTicks(3);
					context.takeScreenshot(TestScreenshotOptions.of(view + "-" + stance).disableCounterPrefix().withDestinationDir(Path.of("dig")));
					context.runOnClient(mc -> mc.level.removeEntity(BODY, Entity.RemovalReason.DISCARDED));
				}
			}
			context.runOnClient(mc -> {
				mc.gui.hud.toggle();
				DigPose.preview = -1.0F;
				pose(mc.level, at, 0);
			});
			float landed = 0.0F;
			float raised = 0.0F;
			for (int tick = 0; tick < 24; tick++) {
				context.runOnClient(mc -> ((RemotePlayer) mc.level.getEntity(BODY)).swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false));
				context.waitTick();
				float pitch = context.computeOnClient(MistinnDigTest::pitch);
				landed = Math.max(landed, pitch);
				raised = Math.min(raised, pitch);
			}
			if (!(raised < -2.2F && landed > -1.5F)) {
				throw new AssertionError("the pick goes right up and comes right down: " + raised + " to " + landed);
			}
			context.waitTicks(12);
			float rest = context.computeOnClient(MistinnDigTest::pitch);
			if (Math.abs(rest) > 0.4F) {
				throw new AssertionError("and is let down when the work is done: " + rest);
			}
		}
	}

	/** How the arm that works is turned. */
	private static float pitch(final Minecraft mc) {
		RemotePlayer body = (RemotePlayer) mc.level.getEntity(BODY);
		AvatarRenderer<RemotePlayer> renderer = (AvatarRenderer<RemotePlayer>) (Object) mc.getEntityRenderDispatcher().getRenderer(body);
		AvatarRenderState state = renderer.createRenderState(body, 1.0F);
		renderer.getModel().setupAnim(state);
		return renderer.getModel().rightArm.xRot;
	}

	private static void pose(final ClientLevel level, final BlockPos at, final int tool) {
		RemotePlayer body = new RemotePlayer(level, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {1}), "body"));
		body.setId(BODY);
		body.snapTo(at.getX() + 0.5, Y, at.getZ() - 0.5, -90.0F, tool == 2 ? 50.0F : 10.0F);
		body.setNoGravity(true);
		body.setYHeadRot(-90.0F);
		body.yHeadRotO = -90.0F;
		body.yBodyRot = -90.0F;
		body.yBodyRotO = -90.0F;
		body.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TOOLS[tool]));
		level.addEntity(body);
	}

	private static BlockPos build(final ServerPlayer player) {
		ServerLevel level = player.level();
		BlockPos p = player.blockPosition().atY(Y);
		for (BlockPos pos : BlockPos.betweenClosed(p.offset(-9, -1, -6), p.offset(9, 6, 5))) {
			boolean wall = pos.getY() == Y - 1 || pos.getZ() == p.getZ() - 6;
			level.setBlock(pos, (wall ? Blocks.SMOOTH_SANDSTONE : Blocks.AIR).defaultBlockState(), 2);
		}
		return p;
	}

	private static ServerPlayer player(final net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
