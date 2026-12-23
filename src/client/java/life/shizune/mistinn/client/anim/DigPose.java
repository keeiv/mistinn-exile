package life.shizune.mistinn.client.anim;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.duel.DuelStage;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 掘: a hunter at work with a tool, seen from outside. A pick (or a hoe) goes up over the shoulder and comes down into the
 * block; an axe is swung in from the side, the shoulders behind it; a shovel is driven in, levered up and emptied to the
 * side. Both hands are on it when the other is free. The work goes at its own steady pace for as long as they are at it,
 * not at the game's own quick tapping, and at whatever they look at. The view through their own eyes is as it was.
 */
public final class DigPose {
	/** What the work is done with. */
	public enum Tool {
		PICK, AXE, SHOVEL
	}

	/** How much of the pose shows, 0 to 1; which hand the tool is in, 1 for the right; what it is; where in a stroke; and whether the other hand is on it too. */
	public record State(float weight, int side, Tool tool, float stroke, boolean both) {
	}

	public static final RenderStateDataKey<State> KEY = RenderStateDataKey.create(() -> "mistinn:dig");
	/** Ticks one stroke takes: two of the game's own knocks on a block. */
	private static final float STROKE = 8.0F;
	/** Ticks to take up the pose and to let it go, and ticks between two swings that are still one piece of work. */
	private static final float EASE = 2.5F;
	private static final float GAP = 2.5F;
	private static final float UNSEEN = 5.0F;
	/** When in a stroke the tool lands, and when it is taken back. */
	private static final float LANDS = 0.4F;
	private static final float BACK = 0.52F;
	/** An arm held straight at what they look at. */
	private static final float AHEAD = -Mth.HALF_PI;
	/** No arm goes further up and back than this. */
	private static final float HIGHEST = -2.9F;
	/** From the shoulder to the middle of the fist, in the model's pixels. */
	private static final float FIST = 10.0F;

	/** For pictures: when not negative, everyone with a tool is drawn at this point of a stroke. */
	public static float preview = -1.0F;

	private static final class Work {
		private float weight;
		private float stroke;
		private float idle = Float.MAX_VALUE;
		private int side = 1;
		private Tool tool = Tool.PICK;
		private float last = Float.NaN;
	}

	private static final Map<Integer, Work> WORKS = new HashMap<>();

	private DigPose() {
	}

	/** Leaving a world: nothing carries over to whoever has the same id in the next. */
	public static void forgetAll() {
		WORKS.clear();
	}

	/** What a stack is worked with as; null for a weapon, and for what is no tool. */
	public static @Nullable Tool tool(final ItemStack stack) {
		if (stack.isEmpty() || WeaponStyle.of(stack) != null) {
			return null;
		}
		return stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.HOES) ? Tool.PICK : stack.is(ItemTags.AXES) ? Tool.AXE : stack.is(ItemTags.SHOVELS) ? Tool.SHOVEL : null;
	}

	/** Where this body is in its work, by its own ticks; null when it is at none. */
	public static @Nullable State sample(final Avatar entity, final HumanoidRenderState state) {
		if (Boolean.TRUE.equals(state.getData(OwnBody.KEY)) || state.getData(DuelStage.KEY) != null) {
			return null;
		}
		HumanoidArm arm = state.currentSwing == null ? state.mainArm : state.currentSwing.hand().asArm(state.mainArm);
		Tool tool = tool(arm == HumanoidArm.RIGHT ? state.rightHandItemStack : state.leftHandItemStack);
		if (preview >= 0.0F && tool != null) {
			return new State(1.0F, arm == HumanoidArm.RIGHT ? 1 : -1, tool, preview, (arm == HumanoidArm.RIGHT ? state.leftHandItemStack : state.rightHandItemStack).isEmpty());
		}
		boolean swung = tool != null && state.currentSwing != null && state.swingAnimation > 0.0F && !Carry.busy(entity, state);
		Work work = WORKS.get(entity.getId());
		if (work == null) {
			if (!swung) {
				return null;
			}
			if (WORKS.size() > 256) {
				WORKS.clear();
			}
			work = new Work();
			WORKS.put(entity.getId(), work);
		}
		float gone = state.ageInTicks - work.last;
		boolean first = !(Math.abs(gone) < UNSEEN);
		float dt = first ? 0.0F : Mth.clamp(gone, 0.0F, 2.0F);
		// the portrait in the inventory is drawn a part of a tick ahead of the world: only what is new since either counts
		if (first || gone > 0.0F) {
			work.last = state.ageInTicks;
		}
		if (swung) {
			if (work.idle > GAP) {
				work.stroke = 0.0F;
			}
			work.idle = 0.0F;
			work.side = arm == HumanoidArm.RIGHT ? 1 : -1;
			work.tool = tool;
		} else {
			work.idle += dt;
		}
		work.stroke = (work.stroke + dt / STROKE) % 1.0F;
		boolean on = work.idle <= GAP && tool == work.tool && !Carry.busy(entity, state);
		work.weight = Mth.clamp(work.weight + (on ? dt : -dt) / EASE, 0.0F, 1.0F);
		if (work.weight <= 0.0F && !on) {
			WORKS.remove(entity.getId());
			return null;
		}
		boolean both = (work.side > 0 ? state.leftHandItemStack : state.rightHandItemStack).isEmpty();
		return new State(Blow.smooth(work.weight), work.side, work.tool, work.stroke, both);
	}

	/** How far down in its stroke the tool is: 0 raised, 1 landed; down fast, held a moment, up slowly. */
	private static float down(final float stroke) {
		float t = stroke / LANDS;
		return stroke < LANDS ? t * t * t : 1.0F - Blow.smooth(Mth.clamp((stroke - BACK) / (1.0F - BACK), 0.0F, 1.0F));
	}

	/** Lays the arms, the torso and the feet into the work. */
	public static void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		State dig = state.getData(KEY);
		if (dig == null) {
			return;
		}
		int side = dig.side();
		float w = dig.weight();
		float s = down(dig.stroke());
		float look = model.head.xRot;
		float pitch;
		float yaw;
		float roll = 0.0F;
		float twist;
		float bend;
		float reach = 0.0F;
		switch (dig.tool()) {
			case PICK -> {
				pitch = Mth.lerp(s, look - 1.25F, look + 0.3F);
				yaw = Mth.lerp(s, 0.1F, -0.3F);
				twist = Mth.lerp(s, 0.22F, -0.2F);
				bend = Mth.lerp(s, 0.05F, 0.6F);
			}
			case AXE -> {
				pitch = Mth.lerp(s, look - 0.45F, look + 0.2F);
				yaw = Mth.lerp(s, 0.75F, -0.5F);
				roll = -0.95F;
				twist = Mth.lerp(s, 0.5F, -0.35F);
				bend = Mth.lerp(s, 0.05F, 0.35F);
			}
			default -> {
				// driven in, then levered up as it is taken back, and emptied to the side at the top
				float lift = dig.stroke() < LANDS ? 0.0F : Mth.sin(Mth.PI * (dig.stroke() - LANDS) / (1.0F - LANDS));
				pitch = look + 0.75F - 0.3F * s - 0.75F * lift;
				yaw = -0.3F + 0.75F * lift * lift;
				twist = Mth.lerp(s, 0.3F, -0.15F) + 0.25F * lift;
				bend = Mth.lerp(s, 0.35F, 0.75F) - 0.3F * lift;
				reach = 2.5F * s;
			}
		}
		if (!state.isCrouching) {
			AirPose.bend(model, bend * w);
		}
		// the shoulders go round with the torso
		float turn = side * twist * w;
		model.body.yRot += turn;
		model.rightArm.z += Mth.sin(turn) * 5.0F;
		model.leftArm.z -= Mth.sin(turn) * 5.0F;
		ModelPart arm = side > 0 ? model.rightArm : model.leftArm;
		ModelPart other = side > 0 ? model.leftArm : model.rightArm;
		arm.z -= reach * w;
		Quaternionf to = new Quaternionf().rotationY(model.head.yRot + side * yaw).rotateX(Math.max(HIGHEST, AHEAD + pitch)).rotateY(side * roll);
		Vector3f fist = to.transform(new Vector3f(0.0F, FIST, 0.0F)).add(arm.x, arm.y, arm.z);
		Vector3f turned = new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot).slerp(to, w).getEulerAnglesZYX(new Vector3f());
		arm.setRotation(turned.x, turned.y, turned.z);
		if (dig.both()) {
			Grasp.hold(other, fist, w);
		}
		// the feet are set apart for it, unless they walk
		float set = 0.22F * w * (1.0F - Mth.clamp(state.walkAnimationSpeed * 2.0F, 0.0F, 1.0F));
		(side > 0 ? model.rightLeg : model.leftLeg).xRot += set;
		(side > 0 ? model.leftLeg : model.rightLeg).xRot -= set;
	}

	/** How the tool is turned in the hand that works with it; null when that hand is at no work. */
	public static @Nullable Quaternionf grip(final HumanoidRenderState state, final HumanoidArm arm) {
		State dig = state.getData(KEY);
		if (dig == null || dig.side() > 0 != (arm == HumanoidArm.RIGHT)) {
			return null;
		}
		float s = down(dig.stroke());
		float tilt = switch (dig.tool()) {
			case PICK -> Mth.lerp(s, 0.35F, -0.45F);
			case AXE -> Mth.lerp(s, 0.3F, -0.6F);
			case SHOVEL -> -1.0F;
		};
		return new Quaternionf().rotationX(tilt * dig.weight());
	}
}
