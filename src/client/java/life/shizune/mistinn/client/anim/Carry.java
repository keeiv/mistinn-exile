package life.shizune.mistinn.client.anim;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.death.DeathScene;
import life.shizune.mistinn.client.duel.DuelStage;
import life.shizune.mistinn.client.enemy.ExecutionView;
import life.shizune.mistinn.client.gear.DetectorClient;
import life.shizune.mistinn.client.medical.TreatmentClient;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.client.path.BoundPose;
import life.shizune.mistinn.client.skytow.SkytowPose;
import life.shizune.mistinn.client.team.AidPose;
import life.shizune.mistinn.client.team.DownPose;
import life.shizune.mistinn.client.team.DragPose;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.client.view.RunPose;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 拿法: how a hunter carries their weapon while nothing is being done with it, seen from outside: a greatsword over the
 * shoulder, a spear upright, a hammer hung beside the leg ({@code anim/carry/<branch>.json}). Only the weapon arm and
 * the weapon in its fist are posed, so the walk is still the walk; a blow or a guard sets out from here and comes back
 * to it, and whatever else needs the arms has them.
 */
public final class Carry {
	/** The branch carried and how much of the pose is its own, 0 to 1. */
	public record State(WeaponStyle style, float weight) {
	}

	public static final RenderStateDataKey<State> KEY = RenderStateDataKey.create(() -> "mistinn:carry");
	/** Seconds the arm takes to come to it, and to leave it. */
	private static final float EASE = 0.2F;
	/** An arm with something in its hand hangs this far forward in the game's own pose, in radians. */
	private static final float LADEN = Mth.PI / 10.0F;

	private static final class Arm {
		private @Nullable WeaponStyle style;
		private float amount;
		private long last = System.nanoTime();
	}

	private static final Map<Integer, Arm> ARMS = new HashMap<>();

	private Carry() {
	}

	/** Leaving a world: nothing carries over to whoever has the same id in the next. */
	public static void forgetAll() {
		ARMS.clear();
	}

	/** How this body carries what it holds now, eased by the clock; null when it carries nothing its own way. */
	public static @Nullable State sample(final Avatar entity, final HumanoidRenderState state) {
		if (Boolean.TRUE.equals(state.getData(OwnBody.KEY)) || state.getData(DuelStage.KEY) != null) {
			return null;
		}
		if (ARMS.size() > 256) {
			ARMS.clear();
		}
		Arm arm = ARMS.computeIfAbsent(entity.getId(), id -> new Arm());
		long now = System.nanoTime();
		float dt = Mth.clamp((now - arm.last) / 1.0E9F, 0.0F, 0.1F);
		arm.last = now;
		WeaponStyle held = WeaponStyle.of(entity.getMainHandItem());
		boolean free = held != null && !busy(entity, state);
		if (held != null && held != arm.style) {
			arm.style = held;
			arm.amount = 0.0F;
		}
		arm.amount = held == null ? 0.0F : Mth.clamp(arm.amount + (free ? dt : -dt) / EASE, 0.0F, 1.0F);
		Float run = state.getData(RunPose.KEY);
		// a sprint's arms pump, whatever is in them
		float weight = Blow.smooth(arm.amount) * (1.0F - (run == null ? 0.0F : run));
		return arm.style == null || weight <= 0.0F ? null : new State(arm.style, weight);
	}

	private static boolean busy(final Avatar entity, final HumanoidRenderState state) {
		Pose pose = entity.getPose();
		return pose != Pose.STANDING && pose != Pose.CROUCHING || entity.isUsingItem() || state.swimAmount > 0.0F || state.isFallFlying
			|| state.getData(RollClient.KEY) != null || state.getData(ExecutionView.KEY) != null || state.getData(TreatmentClient.KEY) != null
			|| state.getData(DeathScene.KEY) != null || state.getData(DownPose.KEY) != null || state.getData(BoundPose.KEY) != null
			|| state.getData(AidPose.KEY) != null || state.getData(DragPose.KEY) != null || state.getData(SkytowPose.KEY) != null
			|| state.getData(ThrowClient.KEY) != null || state.getData(DetectorClient.KEY) != null;
	}

	/** Lays the weapon arm as the branch is carried, a little of the walk's own swing left in it. */
	public static void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		State carried = state.getData(KEY);
		if (carried == null) {
			return;
		}
		Clip clip = clip(carried.style());
		int side = state.mainArm == HumanoidArm.RIGHT ? 1 : -1;
		ModelPart arm = side > 0 ? model.rightArm : model.leftArm;
		float swing = (arm.xRot + LADEN) * clip.number("sway", 0.5F);
		Quaternionf to = new Quaternionf().rotationX(swing)
			.rotateZ(side * clip.rad("third_person.arm_z", 0.0F)).rotateY(side * clip.rad("third_person.arm_y", 0.0F)).rotateX(clip.rad("third_person.arm_x", 0.0F));
		Vector3f turned = new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot).slerp(to, carried.weight()).getEulerAnglesZYX(new Vector3f());
		arm.setRotation(turned.x, turned.y, turned.z);
	}

	/** How the weapon is turned in the fist as it is carried. */
	public static Quaternionf grip(final HumanoidRenderState state) {
		State carried = state.getData(KEY);
		if (carried == null) {
			return new Quaternionf();
		}
		Clip clip = clip(carried.style());
		int side = state.mainArm == HumanoidArm.RIGHT ? 1 : -1;
		return new Quaternionf().slerp(new Quaternionf().rotationX(clip.rad("third_person.item_x", 0.0F))
			.rotateY(side * clip.rad("third_person.item_roll", 0.0F)), carried.weight());
	}

	private static Clip clip(final WeaponStyle style) {
		return Clip.get("carry/" + style.id);
	}
}
