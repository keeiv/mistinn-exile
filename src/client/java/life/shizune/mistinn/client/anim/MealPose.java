package life.shizune.mistinn.client.anim;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.duel.DuelStage;
import life.shizune.mistinn.client.medical.TreatmentClient;
import life.shizune.mistinn.client.view.OwnBody;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemUseAnimation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 進食: a hunter at food or drink, seen from outside. The hand brings it up to the mouth, wherever the head is turned; food
 * goes to it again and again as they chew, and a drink is tipped further back the longer they are at it.
 */
public final class MealPose {
	/** How far up the hand is, 0 to 1; which hand, 1 for the right; whether it is a drink; and how many ticks they have been at it. */
	public record State(float weight, int side, boolean drink, float ticks) {
	}

	public static final RenderStateDataKey<State> KEY = RenderStateDataKey.create(() -> "mistinn:meal");
	/** Ticks the hand takes up to the mouth, and down again. */
	private static final float EASE = 5.0F;
	/** A body whose ticks have gone back by this many counts them from nothing again. */
	private static final float UNSEEN = 5.0F;
	/** Where the fist is held, from the head's own pivot in its pixels: under the mouth and before it. */
	private static final Vector3f MOUTH = new Vector3f(0.5F, 2.5F, -7.5F);
	/** The lowest the head is held meanwhile (radians). */
	private static final float LOWEST = 0.3F;
	/** Ticks from one bite to the next; how far the hand comes away between them, in pixels; and the nod that goes with it (radians). */
	private static final float BITE = 5.0F;
	private static final float AWAY = 1.4F;
	private static final float NOD = 0.07F;
	/** How far back the head goes with a drink, how far the drink is tipped, and the ticks both take. */
	private static final float BACK = -0.4F;
	private static final float TIP = 0.7F;
	private static final float TIPPING = 22.0F;

	private static final class Meal {
		private float weight;
		private int side = 1;
		private boolean drink;
		private float ticks;
		private float last;
	}

	private static final Map<Integer, Meal> MEALS = new HashMap<>();

	private MealPose() {
	}

	/** Leaving a world: nothing carries over to whoever has the same id in the next. */
	public static void forgetAll() {
		MEALS.clear();
	}

	/** What this body eats or drinks now, eased by its own ticks; null when nothing. */
	public static @Nullable State sample(final Avatar entity, final HumanoidRenderState state) {
		if (Boolean.TRUE.equals(state.getData(OwnBody.KEY)) || state.getData(DuelStage.KEY) != null) {
			return null;
		}
		if (MEALS.size() > 256) {
			MEALS.clear();
		}
		Meal meal = MEALS.computeIfAbsent(entity.getId(), id -> new Meal());
		float gone = state.ageInTicks - meal.last;
		float dt = Mth.clamp(gone, 0.0F, 2.0F);
		// the portrait in the inventory is drawn a part of a tick ahead of the world: only what is new since either counts
		if (gone > 0.0F || gone < -UNSEEN) {
			meal.last = state.ageInTicks;
		}
		boolean eating = eats(entity) && state.getData(TreatmentClient.KEY) == null;
		if (eating) {
			meal.side = entity.getUsedItemHand().asArm(state.mainArm) == HumanoidArm.RIGHT ? 1 : -1;
			meal.drink = entity.getUseItem().getUseAnimation() == ItemUseAnimation.DRINK;
			meal.ticks = state.ticksUsingItem;
		}
		meal.weight = Mth.clamp(meal.weight + (eating ? dt : -dt) / EASE, 0.0F, 1.0F);
		return meal.weight <= 0.0F ? null : new State(Blow.smooth(meal.weight), meal.side, meal.drink, meal.ticks);
	}

	private static boolean eats(final LivingEntity entity) {
		ItemUseAnimation use = entity.isUsingItem() ? entity.getUseItem().getUseAnimation() : ItemUseAnimation.NONE;
		return use == ItemUseAnimation.EAT || use == ItemUseAnimation.DRINK;
	}

	/** Whether this body eats or drinks from its off hand, and so has the other free for its weapon. */
	static boolean aside(final LivingEntity entity) {
		return eats(entity) && entity.getUsedItemHand() == InteractionHand.OFF_HAND;
	}

	private static float tipped(final State meal) {
		return meal.drink() ? Blow.smooth(Mth.clamp(meal.ticks() / TIPPING, 0.0F, 1.0F)) * meal.weight() : 0.0F;
	}

	/** Brings the hand to the mouth and moves the head with it. */
	public static void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		State meal = state.getData(KEY);
		if (meal == null) {
			return;
		}
		// the head comes up from what lies at their feet, so the hand has room before it
		model.head.xRot = Mth.lerp(meal.weight(), model.head.xRot, Math.min(model.head.xRot, LOWEST));
		// 1 at the bite, 0 half way between two of them
		float bite = 0.5F + 0.5F * Mth.cos(meal.ticks() / BITE * Mth.TWO_PI);
		model.head.xRot += meal.drink() ? BACK * tipped(meal) : NOD * bite * meal.weight();
		ModelPart arm = meal.side() > 0 ? model.rightArm : model.leftArm;
		Vector3f fist = new Vector3f(-meal.side() * MOUTH.x, MOUTH.y, MOUTH.z);
		if (!meal.drink()) {
			fist.add(0.0F, AWAY * (1.0F - bite), -AWAY * 0.5F * (1.0F - bite));
		}
		fist.rotate(new Quaternionf().rotationZYX(model.head.zRot, model.head.yRot, model.head.xRot)).add(model.head.x, model.head.y, model.head.z)
			.sub(arm.x, arm.y, arm.z).normalize();
		// down the arm is its own y axis: turned about the upright first, then lifted, so the fist stays level
		Quaternionf to = new Quaternionf().rotationY((float) Math.atan2(-fist.x, -fist.z)).rotateX((float) -Math.acos(Mth.clamp(fist.y, -1.0F, 1.0F)));
		Vector3f turned = new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot).slerp(to, meal.weight()).getEulerAnglesZYX(new Vector3f());
		arm.setRotation(turned.x, turned.y, turned.z);
	}

	/** How what is in this hand is turned in it; null when it is not the hand at the mouth. */
	public static @Nullable Quaternionf grip(final HumanoidRenderState state, final HumanoidArm arm) {
		State meal = state.getData(KEY);
		return meal == null || !meal.drink() || meal.side() > 0 != (arm == HumanoidArm.RIGHT) ? null : new Quaternionf().rotationX(TIP * tipped(meal));
	}
}
