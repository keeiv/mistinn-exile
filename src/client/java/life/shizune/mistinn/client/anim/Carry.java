package life.shizune.mistinn.client.anim;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.combat.ParryClient;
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
import life.shizune.mistinn.enemy.WindupService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Item;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 拿法: how a hunter carries their weapon while nothing is being done with it, seen from outside: a greatsword over the
 * shoulder, a spear upright, a hammer hung beside the leg ({@code anim/carry/<branch>.json}, whose first key is at a
 * walk and whose last is at a sprint: a blade trailed behind, a spear levelled at the hip), and low, clear of the
 * ground, by one who crouches ({@code anim/carry/low/<branch>.json}). Only the weapon arm and the
 * weapon in its fist are posed, so the walk is still the walk; a blow or a guard sets out from here and comes back to
 * it, and whatever else needs the arms has them. Other people carry theirs the same way ({@link PeopleArms}).
 *
 * <p>A weapon newly taken in hand is drawn first ({@code anim/carry/draw/<branch>.json}): the hand goes back over the
 * shoulder for it, or for a dagger to the small of the back, and brings it out into the way it is carried.
 */
public final class Carry {
	/**
	 * The branch carried, how much of the pose is its own, how much of a sprint it is carried at and how low, all 0 to 1; then
	 * how far it is drawn: from -1 to 0 the empty hand goes back for it, letting go of {@code was}, from 0 to 1 it comes out.
	 */
	public record State(WeaponStyle style, float weight, float run, float low, float drawn, @Nullable WeaponStyle was) {
		public State(final WeaponStyle style, final float weight, final float run) {
			this(style, weight, run, 0.0F, 1.0F, null);
		}
	}

	public static final RenderStateDataKey<State> KEY = RenderStateDataKey.create(() -> "mistinn:carry");
	/** Ticks the arm takes to come to it, and to leave it. */
	private static final float EASE = 4.0F;
	/** An arm with something in its hand hangs this far forward in the game's own pose, in radians. */
	private static final float LADEN = Mth.PI / 10.0F;

	/** How much further forward the game has the arms of a body that crouches. */
	private static final float CROUCHED = 0.4F;

	/** Ticks the empty hand takes to go back to the hilt. */
	private static final float REACH = 2.0F;
	/** A body not seen for this many ticks is taken as it stands: what it changed meanwhile it does not draw now. */
	private static final float UNSEEN = 5.0F;

	/** A draw held at one moment for a picture, from -1 to 1; not a number when nothing is filmed. */
	public static float preview = Float.NaN;

	private static final class Arm {
		private @Nullable WeaponStyle style;
		private @Nullable WeaponStyle was;
		private @Nullable Item item;
		private float amount;
		/** How far down into a crouch the weapon has come. */
		private float low;
		/** Put away while the hands have hold of something ({@link Grasp}). */
		private boolean stowed;
		/** Ticks since the hand went back for the weapon it holds. */
		private float since = Float.MAX_VALUE;
		private float last;
	}

	private static final Map<Integer, Arm> ARMS = new HashMap<>();

	private Carry() {
	}

	/** Leaving a world: nothing carries over to whoever has the same id in the next. */
	public static void forgetAll() {
		ARMS.clear();
	}

	/** How this body carries what it holds now, eased by its own ticks; null when it carries nothing its own way. */
	public static @Nullable State sample(final LivingEntity entity, final HumanoidRenderState state) {
		if (Boolean.TRUE.equals(state.getData(OwnBody.KEY)) || state.getData(DuelStage.KEY) != null) {
			return null;
		}
		if (ARMS.size() > 256) {
			ARMS.clear();
		}
		Arm arm = ARMS.computeIfAbsent(entity.getId(), id -> new Arm());
		float gone = state.ageInTicks - arm.last;
		float dt = Mth.clamp(gone, 0.0F, 2.0F);
		// the portrait in the inventory is drawn a part of a tick ahead of the world: only what is new since either counts
		if (gone > 0.0F || gone < -UNSEEN) {
			arm.last = state.ageInTicks;
		}
		WeaponStyle held = WeaponStyle.of(entity.getMainHandItem());
		boolean stowed = Grasp.stowed(state);
		boolean free = held != null && !stowed && !occupied(entity, state) && (!entity.isUsingItem() || MealPose.aside(entity));
		arm.since += dt;
		if (entity.getMainHandItem().getItem() != arm.item) {
			// a body come back from death counts its ticks from nothing again
			boolean seen = arm.item != null && Math.abs(gone) < UNSEEN;
			arm.item = entity.getMainHandItem().getItem();
			arm.was = arm.amount > 0.0F ? arm.style : null;
			arm.style = held;
			arm.since = seen && free ? 0.0F : Float.MAX_VALUE;
			arm.amount = seen && free ? 1.0F : 0.0F;
		}
		if (stowed) {
			arm.stowed = held != null;
		} else if (arm.stowed) {
			// put away for the hands to take hold of something, it is drawn again
			arm.stowed = false;
			if (free) {
				arm.was = null;
				arm.since = 0.0F;
				arm.amount = 1.0F;
			}
		}
		arm.amount = held == null ? 0.0F : Mth.clamp(arm.amount + (free ? dt : -dt) / EASE, 0.0F, 1.0F);
		arm.low = Mth.clamp(arm.low + (state.isCrouching ? dt : -dt) / EASE, 0.0F, 1.0F);
		Float run = state.getData(RunPose.KEY);
		return arm.style == null || arm.amount <= 0.0F ? null : new State(arm.style, Blow.smooth(arm.amount), run == null ? 0.0F : Blow.smooth(run),
			Blow.smooth(arm.low), Float.isNaN(preview) ? drawn(arm.style, arm.since) : preview, arm.was);
	}

	private static float drawn(final WeaponStyle style, final float since) {
		return since < REACH ? since / REACH - 1.0F : Math.min(1.0F, (since - REACH) / draw(style).number("length", 7.0F));
	}

	/** Whether the hand is still on its way to the hilt, and so has nothing in it yet; a blow or a guard has the weapon out at once. */
	public static boolean reaching(final HumanoidRenderState state) {
		State carried = state.getData(KEY);
		return carried != null && carried.drawn() < 0.0F && state.getData(Blow.KEY) == null && state.getData(HeavyClient.KEY) == null
			&& state.getData(ParryClient.KEY) == null;
	}

	/** How far the scabbard at the hip comes round to meet the hand that draws from it, 0 to 1. */
	public static float scabbard(final HumanoidRenderState state) {
		State carried = state.getData(KEY);
		if (carried == null || carried.drawn() >= 1.0F) {
			return 0.0F;
		}
		float ready = draw(carried.style()).at("sheath.ready", Math.max(0.0F, carried.drawn()));
		return carried.drawn() < 0.0F ? ready * Blow.smooth(1.0F + carried.drawn()) : ready;
	}

	/** Whether the arms have other work than carrying a weapon now. */
	static boolean busy(final LivingEntity entity, final HumanoidRenderState state) {
		return entity.isUsingItem() || occupied(entity, state);
	}

	/** Whether the whole body, not a hand alone, has other work now. */
	static boolean occupied(final LivingEntity entity, final HumanoidRenderState state) {
		Pose pose = entity.getPose();
		return pose != Pose.STANDING && pose != Pose.CROUCHING || state.swimAmount > 0.0F || state.isFallFlying
			|| state.getData(RollClient.KEY) != null || state.getData(ExecutionView.KEY) != null || state.getData(TreatmentClient.KEY) != null
			|| state.getData(DeathScene.KEY) != null || state.getData(DownPose.KEY) != null || state.getData(BoundPose.KEY) != null
			|| state.getData(AidPose.KEY) != null || state.getData(DragPose.KEY) != null || state.getData(SkytowPose.KEY) != null
			|| state.getData(ThrowClient.KEY) != null || state.getData(DetectorClient.KEY) != null
			|| entity.getAttached(WindupService.WINDUP) != null;
	}

	/** Lays the weapon arm as the branch is carried, a little of the walk's own swing left in it, or of the run's pump. */
	public static void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		State carried = state.getData(KEY);
		if (carried == null) {
			return;
		}
		int side = state.mainArm == HumanoidArm.RIGHT ? 1 : -1;
		ModelPart arm = side > 0 ? model.rightArm : model.leftArm;
		Quaternionf here = new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot);
		Quaternionf to;
		if (carried.drawn() < 0.0F) {
			to = (carried.was() == null ? new Quaternionf(here) : carried(state, arm, carried.was(), carried, side))
				.slerp(held(draw(carried.style()), 0.0F, 0.0F, side), Blow.smooth(1.0F + carried.drawn()));
		} else {
			to = carried(state, arm, carried.style(), carried, side);
			if (carried.drawn() < 1.0F) {
				to = held(draw(carried.style()), carried.drawn(), 0.0F, side).slerp(to, settled(carried.drawn()));
			}
		}
		Vector3f turned = here.slerp(to, carried.weight()).getEulerAnglesZYX(new Vector3f());
		arm.setRotation(turned.x, turned.y, turned.z);
	}

	/** How much of the last half of a draw is the carry's own already, with the step and the sprint in it. */
	private static float settled(final float drawn) {
		return Blow.smooth(drawn * 2.0F - 1.0F);
	}

	private static Quaternionf carried(final HumanoidRenderState state, final ModelPart arm, final WeaponStyle style, final State how, final int side) {
		Clip clip = clip(style);
		// a crouch has its arms further forward to begin with
		float step = arm.xRot + LADEN - (state.isCrouching ? CROUCHED : 0.0F);
		float walk = step * clip.number("sway", 0.5F);
		float pump = Mth.cos(RunPose.phase(state) + (side > 0 ? Mth.PI : 0.0F)) * RunPose.ARM_PUMP * RunPose.LADEN * clip.number("run_sway", 0.5F);
		Quaternionf to = held(clip, 0.0F, walk, side);
		if (how.run() > 0.0F) {
			to.slerp(held(clip, 1.0F, pump, side), how.run());
		}
		return how.low() > 0.0F ? to.slerp(held(low(style), 0.0F, step * low(style).number("sway", 0.5F), side), how.low()) : to;
	}

	/** The arm at one end of the clip, swung about the shoulder by {@code swing}. */
	private static Quaternionf held(final Clip clip, final float at, final float swing, final int side) {
		return new Quaternionf().rotationX(swing).rotateZ(side * clip.rad("third_person.arm_z", at)).rotateY(side * clip.rad("third_person.arm_y", at))
			.rotateX(clip.rad("third_person.arm_x", at));
	}

	private static Quaternionf turned(final Clip clip, final float at, final int side) {
		return new Quaternionf().rotationX(clip.rad("third_person.item_x", at)).rotateY(side * clip.rad("third_person.item_roll", at));
	}

	/** How the weapon is turned in the fist as it is carried. */
	public static Quaternionf grip(final HumanoidRenderState state) {
		State carried = state.getData(KEY);
		if (carried == null) {
			return new Quaternionf();
		}
		Clip clip = clip(carried.style());
		int side = state.mainArm == HumanoidArm.RIGHT ? 1 : -1;
		Quaternionf to = turned(clip, 0.0F, side).slerp(turned(clip, 1.0F, side), carried.run())
			.slerp(turned(low(carried.style()), 0.0F, side), carried.low());
		if (carried.drawn() < 1.0F) {
			float drawn = Math.max(0.0F, carried.drawn());
			to = turned(draw(carried.style()), drawn, side).slerp(to, settled(drawn));
		}
		return new Quaternionf().slerp(to, carried.weight());
	}

	private static Clip draw(final WeaponStyle style) {
		return Clip.get("carry/draw/" + style.id);
	}

	private static Clip low(final WeaponStyle style) {
		return Clip.get("carry/low/" + style.id);
	}

	private static Clip clip(final WeaponStyle style) {
		return Clip.get("carry/" + style.id);
	}
}
