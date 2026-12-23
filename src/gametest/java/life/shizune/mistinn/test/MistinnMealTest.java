package life.shizune.mistinn.test;

import com.mojang.authlib.GameProfile;
import java.nio.file.Path;
import java.util.UUID;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** A hand at food or drink is at the mouth, wherever the head is turned. */
@SuppressWarnings({"UnstableApiUsage", "unchecked"})
public final class MistinnMealTest implements FabricClientGameTest {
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
				for (int stance = 0; stance < 6; stance++) {
					int which = stance;
					context.runOnClient(mc -> pose(mc.level, at, which));
					context.waitTicks(which % 2 == 0 ? 11 : 28);
					String fault = context.computeOnClient(mc -> fault(mc, which));
					if (fault != null) {
						throw new AssertionError(fault);
					}
					context.takeScreenshot(TestScreenshotOptions.of(view + "-" + stance).disableCounterPrefix().withDestinationDir(Path.of("meal")));
					context.runOnClient(mc -> mc.level.removeEntity(BODY, Entity.RemovalReason.DISCARDED));
				}
			}
			context.runOnClient(mc -> mc.gui.hud.toggle());
		}
	}

	/** What is wrong with where the hand is; null when nothing is. */
	private static @Nullable String fault(final Minecraft mc, final int stance) {
		if (!(mc.level.getEntity(BODY) instanceof RemotePlayer body)) {
			return "nobody is there";
		}
		AvatarRenderer<RemotePlayer> renderer = (AvatarRenderer<RemotePlayer>) (Object) mc.getEntityRenderDispatcher().getRenderer(body);
		AvatarRenderState state = renderer.createRenderState(body, 1.0F);
		renderer.getModel().setupAnim(state);
		ModelPart arm = hand(stance) == InteractionHand.MAIN_HAND ? renderer.getModel().rightArm : renderer.getModel().leftArm;
		ModelPart head = renderer.getModel().head;
		Vector3f fist = new Vector3f(0.0F, 9.0F, 0.0F).rotate(new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot)).add(arm.x, arm.y, arm.z);
		Vector3f mouth = new Vector3f(0.0F, -1.5F, -4.0F).rotate(new Quaternionf().rotationZYX(head.zRot, head.yRot, head.xRot)).add(head.x, head.y, head.z);
		return fist.distance(mouth) < 7.0F ? null : "stance " + stance + ": the hand is at the mouth, not " + fist + " from " + mouth;
	}

	private static InteractionHand hand(final int stance) {
		return stance == 4 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
	}

	/** Stances 0 and 1 eat, 2 looks down at it, 3 drinks, 4 eats from the off hand with a blade in the other, 5 drinks crouched. */
	private static void pose(final ClientLevel level, final BlockPos at, final int stance) {
		ItemStack meal = new ItemStack(stance == 3 || stance == 5 ? Items.HONEY_BOTTLE : Items.APPLE);
		RemotePlayer body = new RemotePlayer(level, new GameProfile(UUID.nameUUIDFromBytes(new byte[] {1}), "body")) {
			@Override
			public boolean isUsingItem() {
				return true;
			}

			@Override
			public ItemStack getUseItem() {
				return meal;
			}

			@Override
			public InteractionHand getUsedItemHand() {
				return hand(stance);
			}

			@Override
			public int getTicksUsingItem() {
				return this.tickCount;
			}

			@Override
			public float getTicksUsingItem(final float partial) {
				return this.tickCount + partial;
			}
		};
		body.setId(BODY);
		body.snapTo(at.getX() + 0.5, Y, at.getZ() - 0.5, -90.0F, stance == 2 ? 50.0F : 0.0F);
		body.setNoGravity(true);
		body.setYHeadRot(-90.0F);
		body.yHeadRotO = -90.0F;
		body.yBodyRot = -90.0F;
		body.yBodyRotO = -90.0F;
		body.setItemInHand(hand(stance), meal);
		if (stance == 4) {
			body.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)));
		}
		level.addEntity(body);
		if (stance == 5) {
			body.setShiftKeyDown(true);
			body.setPose(Pose.CROUCHING);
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
