package life.shizune.mistinn.test;

import com.mojang.authlib.GameProfile;
import java.nio.file.Path;
import java.util.UUID;
import life.shizune.mistinn.client.anim.Carry;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** A crouched hunter keeps the weapon low and close. */
@SuppressWarnings({"UnstableApiUsage", "unchecked"})
public final class MistinnCrouchTest implements FabricClientGameTest {
	private static final int Y = 120;
	private static final int BODY = 990_001;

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
				for (WeaponStyle style : WeaponStyle.values()) {
					for (int stance = 0; stance < 3; stance++) {
						int which = stance;
						context.runOnClient(mc -> pose(mc.level, at, style, which));
						context.waitTicks(16);
						String fault = context.computeOnClient(mc -> fault(mc, which));
						if (fault != null) {
							throw new AssertionError(style + ": " + fault);
						}
						context.takeScreenshot(TestScreenshotOptions.of(view + "-" + style.ordinal() + "-" + stance).disableCounterPrefix()
							.withDestinationDir(Path.of("crouch")));
						context.runOnClient(mc -> mc.level.removeEntity(BODY, Entity.RemovalReason.DISCARDED));
					}
				}
			}
			context.runOnClient(mc -> mc.gui.hud.toggle());
		}
	}

	/** What is wrong with how the weapon is carried; null when nothing is. */
	private static @Nullable String fault(final Minecraft mc, final int stance) {
		if (!(mc.level.getEntity(BODY) instanceof RemotePlayer body)) {
			return "nobody is there";
		}
		AvatarRenderer<RemotePlayer> renderer = (AvatarRenderer<RemotePlayer>) (Object) mc.getEntityRenderDispatcher().getRenderer(body);
		AvatarRenderState state = renderer.createRenderState(body, 1.0F);
		Carry.State carried = state.getData(Carry.KEY);
		if (carried == null || carried.low() != (stance > 0 ? 1.0F : 0.0F)) {
			return "it is low only in a crouch: " + carried;
		}
		if (stance == 0) {
			return null;
		}
		renderer.getModel().setupAnim(state);
		ModelPart arm = renderer.getModel().rightArm;
		Vector3f way = Carry.grip(state).transform(new Vector3f(0.0F, 1.0F, 0.0F));
		way.rotateY(Mth.PI).rotateX(-Mth.HALF_PI).rotate(new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot));
		return Math.abs(way.y) < 0.3F ? null : "it lies level, neither in the ground nor up over the grass, not " + way;
	}

	/** Stance 0 stands, 1 crouches, 2 creeps. */
	private static void pose(final ClientLevel level, final BlockPos at, final WeaponStyle style, final int stance) {
		RemotePlayer body = new RemotePlayer(level, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {1}), "body"));
		body.setId(BODY);
		body.snapTo(at.getX() + 0.5, Y, at.getZ() - 0.5, -90.0F, 0.0F);
		body.setNoGravity(true);
		body.setYHeadRot(-90.0F);
		body.yHeadRotO = -90.0F;
		body.yBodyRot = -90.0F;
		body.yBodyRotO = -90.0F;
		body.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(style).get(WeaponMaterial.IRON)));
		level.addEntity(body);
		if (stance > 0) {
			body.setShiftKeyDown(true);
			body.setPose(Pose.CROUCHING);
		}
		if (stance == 2) {
			for (int i = 0; i < 5; i++) {
				body.walkAnimation.update(0.5F, 1.0F, 1.0F);
			}
		}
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
