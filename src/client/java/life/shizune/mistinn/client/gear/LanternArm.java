package life.shizune.mistinn.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.medical.TreatmentClient;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.gear.LanternHold;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * 提灯: a lantern in a hunter's off hand is held out level in front of them by the ring at its top, and drawn as the
 * thing itself, hanging straight down from the fist however the arm is turned, swinging a little as they walk. The arm
 * gives way to anything else that wants it: a swim, a glide, sleep, a weapon that takes both hands, a heavy blow, a
 * wound being treated, and (posed after this) a roll, a fall or being carried.
 */
public final class LanternArm {
	/** How far the arm is raised: level, and a touch below it so the fist is not in front of the eye. */
	private static final float LEVEL = -1.5F;
	/** How far in toward the middle the arm is turned, so the light is ahead of the body and not beside it. */
	private static final float IN = 0.12F;
	/**
	 * In the hunter's own view the body stands behind the eye, and an arm held level from its shoulder would hide what
	 * hangs from it: looking ahead, the arm is reached out further in front, lifted a little and turned in, so the
	 * lantern hangs in the lower corner of the view; it is drawn smaller for being so near the eye. Looking down at
	 * themselves the arm is back at its shoulder, where it belongs.
	 */
	private static final float OWN_LEVEL = -1.57F;
	private static final float OWN_IN = 0.61F;
	private static final float OWN_SIZE = 0.5F;
	/** How far out and up the arm is reached in their own view, in the model's sixteenths. */
	private static final float OWN_OUT = 12.0F;
	private static final float OWN_UP = 4.5F;
	private static final float OWN_WIDE = 5.0F;
	/** The look, in degrees down, at which the arm begins to come back to its shoulder, and at which it is there. */
	private static final float OWN_NEAR = 20.0F;
	private static final float OWN_HOME = 50.0F;
	/** How much of the stride still shows in the raised arm. */
	private static final float STRIDE = 0.06F;
	/** How far the lantern swings at a full walk, in radians each way. */
	private static final float SWING = 0.16F;
	/** How large it is drawn against one set down. */
	private static final float SIZE = 0.8F;
	/** Where the fist closes on it, up from its foot, in a block's sixteenths: the ring of the chain it hangs by. */
	private static final float RING = 14.5F / 16.0F;

	private static final BlockDisplayContext CONTEXT = BlockDisplayContext.create();
	private static final Map<Block, BlockModelRenderState> MODELS = new HashMap<>();
	private static @Nullable BlockModelResolver resolver;

	private LanternArm() {
	}

	/** Whether this arm of this body carries a lantern the way a hunter does: their off arm, and only a hunter's. */
	public static boolean carries(final ArmedEntityRenderState state, final HumanoidArm arm, final ItemStack stack) {
		return state instanceof AvatarRenderState && arm != state.mainArm && LanternHold.lantern(stack);
	}

	/** Raises the off arm to hold its lantern out, unless something else has the arm. */
	public static void pose(final HumanoidModel<?> model, final HumanoidRenderState state) {
		HumanoidArm arm = held(state);
		if (arm == null) {
			return;
		}
		float own = own(state);
		ModelPart part = model.getArm(arm);
		part.xRot = raise(state, own);
		part.yRot = turn(arm, own);
		part.zRot = 0.0F;
	}

	/**
	 * Reaches the raised arm out in front for the hunter's own eye. Called once every other pose has had its turn, and
	 * only if the arm is still as {@link #pose} left it: an arm something else has taken stays at its shoulder.
	 */
	public static void reach(final HumanoidModel<?> model, final HumanoidRenderState state) {
		HumanoidArm arm = held(state);
		float own = arm == null ? 0.0F : own(state);
		if (arm == null || own <= 0.0F) {
			return;
		}
		ModelPart part = model.getArm(arm);
		if (Math.abs(part.xRot - raise(state, own)) > 1.0E-4F || Math.abs(part.yRot - turn(arm, own)) > 1.0E-4F || part.zRot != 0.0F) {
			return;
		}
		part.z -= OWN_OUT * own;
		part.y -= OWN_UP * own;
		part.x += (arm == HumanoidArm.LEFT ? 1 : -1) * OWN_WIDE * own;
	}

	/** The arm that holds a lantern out now; null when none does, or something else has the arm. */
	private static @Nullable HumanoidArm held(final HumanoidRenderState state) {
		HumanoidArm arm = state.mainArm.getOpposite();
		ItemStack stack = arm == HumanoidArm.LEFT ? state.leftHandItemStack : state.rightHandItemStack;
		return carries(state, arm, stack) && !busy(state) ? arm : null;
	}

	/** How far the arm is reached out for their own eye: all the way looking ahead, not at all looking down, and never seen from outside. */
	private static float own(final HumanoidRenderState state) {
		return Boolean.TRUE.equals(state.getData(OwnBody.KEY)) ? Mth.clamp((OWN_HOME - state.xRot) / (OWN_HOME - OWN_NEAR), 0.0F, 1.0F) : 0.0F;
	}

	private static float raise(final HumanoidRenderState state, final float own) {
		float stride = Mth.cos(state.walkAnimationPos * 0.6662F) * STRIDE * Math.min(state.walkAnimationSpeed, 1.0F);
		return Mth.lerp(own, LEVEL, OWN_LEVEL) + stride + (state.isCrouching ? 0.25F : 0.0F);
	}

	private static float turn(final HumanoidArm arm, final float own) {
		return (arm == HumanoidArm.LEFT ? 1 : -1) * Mth.lerp(own, IN, OWN_IN);
	}

	private static boolean busy(final HumanoidRenderState state) {
		return !upright(state) || state.isUsingItem || state.getArmPose(state.mainArm).isTwoHanded() || state.getArmPose(state.mainArm).affectsOffhandPose()
			|| state.getData(HeavyClient.KEY) != null || state.getData(TreatmentClient.KEY) != null;
	}

	/** Whether the body stands on its feet: swimming, gliding, spinning through the air or asleep, it does not. */
	private static boolean upright(final HumanoidRenderState state) {
		return state.swimAmount <= 0.0F && !state.isFallFlying && !state.isAutoSpinAttack && !state.hasPose(Pose.SLEEPING);
	}

	/**
	 * Draws the lantern hanging from the fist, in place of the flat thing the game would put in the hand; the pose stack
	 * is where the game has the hand's held thing. False when it is not a lantern carried so, or the body is not on its feet
	 * (down would not be down), and the game draws its own.
	 */
	public static boolean hang(
		final HumanoidModel<?> model,
		final ArmedEntityRenderState state,
		final HumanoidArm arm,
		final ItemStack stack,
		final PoseStack poseStack,
		final SubmitNodeCollector collector,
		final int light
	) {
		if (!carries(state, arm, stack) || !(stack.getItem() instanceof BlockItem item) || state instanceof HumanoidRenderState body && !upright(body)) {
			return false;
		}
		BlockModelRenderState lantern = model(item.getBlock());
		if (lantern.isEmpty()) {
			return false;
		}
		ModelPart part = model.getArm(arm);
		poseStack.pushPose();
		// from the front of the fist to the middle of it
		poseStack.translate(0.0F, -2.0F / 16.0F, 1.0F / 16.0F);
		// the arm's own turn is taken out again: it hangs by its weight, not by the wrist
		poseStack.rotate(new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot).rotateX(-Mth.HALF_PI).rotateY(Mth.PI).invert());
		float pace = Math.min(state.walkAnimationSpeed, 1.0F);
		poseStack.rotate(new Quaternionf().rotationX(Mth.sin(state.walkAnimationPos * 0.6662F) * SWING * pace)
			.rotateZ(Mth.cos(state.walkAnimationPos * 0.3331F) * SWING * 0.4F * pace));
		// a body's model has its feet up: turned over, the ring at the fist
		float size = Boolean.TRUE.equals(state.getData(OwnBody.KEY)) ? OWN_SIZE : SIZE;
		poseStack.scale(-size, -size, size);
		poseStack.translate(-0.5F, -RING, -0.5F);
		lantern.submit(poseStack, collector, LightCoordsUtil.max(light, lantern.blockLightCoords), OverlayTexture.NO_OVERLAY, state.outlineColor);
		poseStack.popPose();
		return true;
	}

	/** The lantern as it hangs under a ceiling, looked up afresh each time so a change of resource pack is taken in. */
	private static BlockModelRenderState model(final Block block) {
		if (resolver == null) {
			resolver = new BlockModelResolver(Minecraft.getInstance().getModelManager());
		}
		BlockModelRenderState state = MODELS.computeIfAbsent(block, b -> new BlockModelRenderState());
		resolver.update(state, block.defaultBlockState().setValue(LanternBlock.HANGING, true), CONTEXT);
		return state;
	}
}
