package life.shizune.mistinn.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.medical.TreatmentClient;
import life.shizune.mistinn.client.view.OwnArms;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.gear.LanternHold;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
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
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * 提灯: a lantern in a hunter's off hand is held out level in front of them by the ring at its top, and drawn as the
 * thing itself, hanging straight down from the fist however the arm is turned, swinging a little as they walk. The arm
 * gives way to anything else that wants it (not to what the other hand does alone: eating, a shield raised): a swim, a glide,
 * sleep, a weapon that takes both hands, a heavy blow, a wound being treated, and (posed after this) a roll, a fall or being carried.
 */
public final class LanternArm {
	/** How far the arm is raised: level, and a touch below it so the fist is not in front of the eye. */
	private static final float LEVEL = -1.5F;
	/** How far in toward the middle the arm is turned, so the light is ahead of the body and not beside it. */
	private static final float IN = 0.12F;
	/**
	 * In the hunter's own view the fist is held at one place out in front of them, whatever the body under it does: turning
	 * about, running or crouching it stays there, and it does not follow the eye up or down, so a look down never takes it
	 * into the chest. These are from the eye as it looks level (down -z, y up, in blocks), for the left arm; the right mirrors x.
	 */
	private static final Vector3fc OWN_FIST = new Vector3f(-0.64F, -0.04F, -1.08F);
	/** Which way the arm comes to it from its shoulder: in from the corner of the view. */
	private static final Vector3fc OWN_WAY = new Vector3f(0.66F, 0.3F, -0.62F);
	private static final float OWN_SIZE = 0.56F;
	/** Where their own fist closes on it: higher up the chain, so the lantern hangs clear of the arm. */
	private static final float OWN_RING = 17.5F / 16.0F;
	/** How far round the lantern is turned in their own view, so two of its sides are seen, and how much less it swings there. */
	private static final float OWN_TURN = 0.45F;
	private static final float OWN_SWING = 0.35F;
	/**
	 * How far around the eye a block is in the way of the arm, in blocks, across and down and up; and how far off the nearest
	 * one can be, the hunter up against it. With one that near, arm and lantern are drawn small and close to the eye instead: they
	 * look no different from there, and are out of the wall.
	 */
	private static final double CLEAR = 1.45;
	private static final double CLEAR_DOWN = 0.7;
	private static final double CLEAR_UP = 0.3;
	private static final float WALL = 0.28F;
	/** How far in front of the fist the lantern's own front is, in their own view. */
	private static final float DEEP = 0.2F;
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

	/** Set with {@link OwnBody#KEY}: where the eye is and which way it faces, for the fist to be held still in front of it. */
	public static final RenderStateDataKey<Steady> STEADY = RenderStateDataKey.create(() -> "mistinn:lantern_steady");

	/**
	 * The place in front of a hunter to hold something still in: from the space of their eye turned as it is but looking
	 * level, the bob of their walk taken out, to their body model's; and how much nearer the eye a thing is held to look as large and as far to the side as it would
	 * at a field of view of 70 degrees, so the widening of a sprint does not move it. {@code near} is how small and how close to the
	 * eye it is all drawn, against its own size and place: 1 in the open, less with a block in the way.
	 */
	public record Steady(Matrix4f toModel, float depth, float near) {
		private static final float PLAIN = 1.428148F;

		public static Steady of(final CameraRenderState camera, final Matrix4fc toView) {
			Matrix4f toModel = new Matrix4f(toView).invert();
			if (Minecraft.getInstance().options.bobView().get() && camera.entityRenderState.isPlayer) {
				// as the game sways the view with each step, undone
				float walked = camera.entityRenderState.backwardsInterpolatedWalkDistance * Mth.PI;
				float bob = camera.entityRenderState.bob;
				toModel.mul(new Matrix4f().translation(Mth.sin(walked) * bob * 0.5F, -Math.abs(Mth.cos(walked) * bob), 0.0F)
					.rotateZ(Mth.sin(walked) * bob * 3.0F * Mth.DEG_TO_RAD)
					.rotateX(Math.abs(Mth.cos(walked - 0.2F) * bob) * 5.0F * Mth.DEG_TO_RAD).invert());
			}
			// as far as the eye looks down or up, undone
			Vector3f ahead = new Matrix4f(camera.viewRotationMatrix).invert().transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
			toModel.rotateX((float) -Math.asin(Mth.clamp(ahead.y, -1.0F, 1.0F)));
			float depth = Mth.clamp(Math.abs(camera.projectionMatrix.m11()) / PLAIN, 0.5F, 1.5F);
			return new Steady(toModel, depth, blocked(camera.pos) ? Math.min(WALL, WALL / (DEEP - OWN_FIST.z() * depth)) : 1.0F);
		}

		/** Whether any block with a shape to it is where the arm or the lantern could be. */
		private static boolean blocked(final Vec3 eye) {
			Level level = Minecraft.getInstance().level;
			if (level == null) {
				return false;
			}
			for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(eye.x - CLEAR, eye.y - CLEAR_DOWN, eye.z - CLEAR),
				BlockPos.containing(eye.x + CLEAR, eye.y + CLEAR_UP, eye.z + CLEAR))) {
				if (!level.getBlockState(pos).getShape(level, pos).isEmpty()) {
					return true;
				}
			}
			return false;
		}
	}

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
		ModelPart part = model.getArm(arm);
		part.xRot = raise(state);
		part.yRot = turn(arm);
		part.zRot = 0.0F;
	}

	/**
	 * Holds the raised arm's fist still in front of the hunter in their own view. Called once every other pose has had its turn, and
	 * only if the arm is still as {@link #pose} left it: an arm something else has taken stays at its shoulder.
	 */
	public static void reach(final HumanoidModel<?> model, final HumanoidRenderState state) {
		HumanoidArm arm = held(state);
		Steady steady = steady(state);
		if (arm == null || steady == null) {
			return;
		}
		ModelPart part = model.getArm(arm);
		if (Math.abs(part.xRot - raise(state)) > 1.0E-4F || Math.abs(part.yRot - turn(arm)) > 1.0E-4F || part.zRot != 0.0F) {
			return;
		}
		int side = arm == HumanoidArm.LEFT ? 1 : -1;
		float near = steady.near();
		Vector3f fist = steady.toModel().transformPosition(new Vector3f(side * OWN_FIST.x(), OWN_FIST.y(), OWN_FIST.z() * steady.depth()).mul(near));
		Vector3f way = steady.toModel().transformDirection(new Vector3f(side * OWN_WAY.x(), OWN_WAY.y(), OWN_WAY.z())).normalize();
		Vector3f up = steady.toModel().transformDirection(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
		Vector3f shoulder = new Vector3f(part.x, part.y, part.z).div(16.0F);
		Vector3f now = OwnArms.aim(part, -side, way.add(shoulder), new Vector3f(0.0F, 0.0F, -1.0F), up, 1.0F);
		// the shoulder goes wherever puts the fist there
		now.sub(shoulder).mul(near);
		part.xScale = near;
		part.yScale = near;
		part.zScale = near;
		part.setPos((fist.x - now.x) * 16.0F, (fist.y - now.y) * 16.0F, (fist.z - now.z) * 16.0F);
	}

	/** The arm that holds a lantern out now; null when none does, or something else has the arm. */
	private static @Nullable HumanoidArm held(final HumanoidRenderState state) {
		HumanoidArm arm = state.mainArm.getOpposite();
		ItemStack stack = arm == HumanoidArm.LEFT ? state.leftHandItemStack : state.rightHandItemStack;
		return carries(state, arm, stack) && !busy(state) ? arm : null;
	}

	/** Whether this arm holds a lantern out, and so is not raised to whatever the other hand is doing. */
	public static boolean holds(final HumanoidRenderState state, final HumanoidArm arm) {
		return held(state) == arm;
	}

	/** What the fist is held still by; null for a body seen from outside. */
	private static @Nullable Steady steady(final ArmedEntityRenderState state) {
		return Boolean.TRUE.equals(state.getData(OwnBody.KEY)) ? state.getData(STEADY) : null;
	}

	private static float raise(final HumanoidRenderState state) {
		float stride = Mth.cos(state.walkAnimationPos * 0.6662F) * STRIDE * Math.min(state.walkAnimationSpeed, 1.0F);
		return LEVEL + stride + (state.isCrouching ? 0.25F : 0.0F);
	}

	private static float turn(final HumanoidArm arm) {
		return (arm == HumanoidArm.LEFT ? 1 : -1) * IN;
	}

	private static boolean busy(final HumanoidRenderState state) {
		return !upright(state) || state.getArmPose(state.mainArm).isTwoHanded() || state.getArmPose(state.mainArm).affectsOffhandPose()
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
		Steady steady = steady(state);
		if (steady != null && steady.near() != 1.0F && state instanceof AvatarRenderState body && body.skin.model() == PlayerModelType.SLIM) {
			// the game moves a slim arm's held thing half a pixel over, full size whatever the arm's
			poseStack.translate((arm == HumanoidArm.RIGHT ? 0.5F : -0.5F) / 16.0F * (1.0F - 1.0F / steady.near()), 0.0F, 0.0F);
		}
		float swing = SWING * Math.min(state.walkAnimationSpeed, 1.0F) * (steady == null ? 1.0F : OWN_SWING);
		Quaternionf sway = new Quaternionf().rotationX(Mth.sin(state.walkAnimationPos * 0.6662F) * swing).rotateZ(Mth.cos(state.walkAnimationPos * 0.3331F) * swing * 0.4F);
		if (steady != null) {
			// turned about with the eye, not with the body under it
			poseStack.rotate(steady.toModel().getNormalizedRotation(new Quaternionf()).mul(sway).rotateY(OWN_TURN));
			poseStack.scale(OWN_SIZE, OWN_SIZE, OWN_SIZE);
		} else {
			poseStack.rotate(sway);
			// a body's model has its feet up: turned over, the ring at the fist
			poseStack.scale(-SIZE, -SIZE, SIZE);
		}
		poseStack.translate(-0.5F, steady == null ? -RING : -OWN_RING, -0.5F);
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
