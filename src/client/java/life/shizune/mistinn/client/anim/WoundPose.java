package life.shizune.mistinn.client.anim;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.FeltWounds;
import life.shizune.mistinn.client.combat.ParryClient;
import life.shizune.mistinn.client.duel.DuelStage;
import life.shizune.mistinn.client.path.ApostleWounds;
import life.shizune.mistinn.client.view.OwnBody;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import org.jspecify.annotations.Nullable;

/**
 * 帶傷的樣子: how a hunter carries their wounds, seen from outside, as 3412 carries theirs ({@link ApostleWounds}). They stand
 * off a leg that is felt and limp on it; an empty hand is held in against the ribs, and one with something in it hangs; a
 * struck head hangs and wanders; a struck chest is hunched over and breathes hard. The view through their own eyes has its
 * own ways of telling them.
 */
public final class WoundPose {
	/** How much of each part is felt by {@link BodyPart#ordinal()}, 0 to 1, as much as shows through whatever else the body does; and the body's age. */
	public record State(float[] felt, float age) {
		float of(final BodyPart part) {
			return this.felt[part.ordinal()];
		}
	}

	public static final RenderStateDataKey<State> KEY = RenderStateDataKey.create(() -> "mistinn:wounds");
	/** Ticks a wound takes to come into the way they stand, and ticks another move takes to cover it. */
	private static final float EASE = 8.0F;
	private static final float COVER = 4.0F;
	/** How much of it shows through a blow or a guard. */
	private static final float IN_A_MOVE = 0.35F;
	/** How much a part badly hurt shows beside one that has given out. */
	private static final float BAD = 0.55F;
	/** A body whose ticks have gone back by this many counts them from nothing again, and one unseen as long is seen as it is. */
	private static final float UNSEEN = 5.0F;
	/** The walk's turn of the stride for each step of its position. */
	private static final float CYCLE = 0.6662F;
	/** The arms (radians): one that holds something hangs lower by this; an empty one is held in across the ribs. */
	private static final float DROOP = 0.45F;
	private static final float HELD_X = -0.95F;
	private static final float HELD_Y = 1.0F;
	private static final float HELD_Z = 0.12F;
	/** The chest: what share of a crouch it is hunched to, and how much each breath adds. */
	private static final float HUNCH = 0.62F;
	private static final float BREATH = 0.12F;
	/** The head: how far it hangs, for itself and for the chest (radians), and how far it wanders. */
	private static final float HANG = 0.38F;
	private static final float BOWED = 0.2F;
	private static final float WANDER = 0.08F;
	/** The legs: how far out a hurt one is set (radians), and how much of its swing it loses. */
	private static final float SET_OUT = 0.13F;
	private static final float SHORT = 0.3F;
	/** The whole body: degrees it stands off the leg, then the drop (blocks) and the tip onto it at a step. */
	private static final float LEAN = 5.0F;
	private static final float DROP = 0.085F;
	private static final float TIP = 9.0F;

	/** For pictures: when not negative, every hunter is drawn feeling this. */
	public static int preview = -1;

	private static final class Body {
		private final float[] felt = new float[BodyPart.values().length];
		private float shown = 1.0F;
		private float last = Float.NaN;
	}

	private static final Map<Integer, Body> BODIES = new HashMap<>();

	private WoundPose() {
	}

	/** Leaving a world: nothing carries over to whoever has the same id in the next. */
	public static void forgetAll() {
		BODIES.clear();
	}

	/** What shows of this body's wounds now, eased by its own ticks, its stride bent to a limp; null when nothing does. */
	public static @Nullable State sample(final Avatar entity, final HumanoidRenderState state) {
		int told = preview >= 0 ? preview : entity.getAttachedOrElse(FeltWounds.FELT, 0);
		if (told == 0 && !BODIES.containsKey(entity.getId()) || Boolean.TRUE.equals(state.getData(OwnBody.KEY)) || state.getData(DuelStage.KEY) != null) {
			return null;
		}
		if (BODIES.size() > 256) {
			BODIES.clear();
		}
		Body body = BODIES.computeIfAbsent(entity.getId(), id -> new Body());
		float gone = state.ageInTicks - body.last;
		boolean first = !(Math.abs(gone) < UNSEEN);
		float dt = first ? EASE : Mth.clamp(gone, 0.0F, 2.0F);
		// the portrait in the inventory is drawn a part of a tick ahead of the world: only what is new since either counts
		if (first || gone > 0.0F) {
			body.last = state.ageInTicks;
		}
		boolean moving = Blow.of(state) != null || state.getData(HeavyClient.KEY) != null || state.getData(ParryClient.KEY) != null;
		float show = Carry.occupied(entity, state) ? 0.0F : moving ? IN_A_MOVE : 1.0F;
		body.shown = first ? show : body.shown + Mth.clamp(show - body.shown, -dt / COVER, dt / COVER);
		boolean afoot = !entity.isPassenger() && !entity.onClimbable();
		float[] felt = new float[body.felt.length];
		float most = 0.0F;
		for (BodyPart part : BodyPart.values()) {
			int i = part.ordinal();
			float want = (told >> i + FeltWounds.OUT & 1) != 0 ? 1.0F : (told >> i & 1) != 0 ? BAD : 0.0F;
			body.felt[i] += Mth.clamp(want - body.felt[i], -dt / EASE, dt / EASE);
			most = Math.max(most, body.felt[i]);
			felt[i] = part.isLeg() && !afoot ? 0.0F : Blow.smooth(body.felt[i]) * body.shown;
		}
		if (most <= 0.0F) {
			BODIES.remove(entity.getId());
			return null;
		}
		state.walkAnimationPos = ApostleWounds.stride(state.walkAnimationPos, felt);
		return new State(felt, state.ageInTicks);
	}

	/** Lays the wounds over the way they stand or walk. */
	public static void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		State wounds = state.getData(KEY);
		if (wounds == null) {
			return;
		}
		for (HumanoidArm hand : HumanoidArm.values()) {
			boolean right = hand == HumanoidArm.RIGHT;
			int side = right ? 1 : -1;
			ModelPart arm = right ? model.rightArm : model.leftArm;
			ModelPart leg = right ? model.rightLeg : model.leftLeg;
			float hurt = state.isUsingItem ? 0.0F : wounds.of(right ? BodyPart.RIGHT_ARM : BodyPart.LEFT_ARM);
			if ((right ? state.rightHandItemStack : state.leftHandItemStack).isEmpty()) {
				arm.xRot = Mth.lerp(hurt, arm.xRot, HELD_X);
				arm.yRot = Mth.lerp(hurt, arm.yRot, -side * HELD_Y);
				arm.zRot = Mth.lerp(hurt, arm.zRot, side * HELD_Z);
			} else {
				arm.xRot += DROOP * hurt;
			}
			float lame = wounds.of(right ? BodyPart.RIGHT_LEG : BodyPart.LEFT_LEG);
			leg.xRot *= 1.0F - SHORT * lame;
			leg.zRot += side * SET_OUT * lame;
		}
		float chest = wounds.of(BodyPart.TORSO);
		float head = wounds.of(BodyPart.HEAD);
		AirPose.bend(model, (state.isCrouching ? 0.0F : chest) * (HUNCH + BREATH * Mth.sin(wounds.age() * 0.34F)));
		model.head.xRot += HANG * head + BOWED * chest;
		model.head.zRot += WANDER * Mth.sin(wounds.age() * 0.09F) * head;
		model.head.yRot += WANDER * Mth.sin(wounds.age() * 0.053F + 1.3F) * head;
	}

	/** How far the whole body leans over its feet (degrees, toward the left) and how far it is let down (blocks): off a hurt leg while it stands, onto it at every step it takes. */
	public static float[] root(final HumanoidRenderState state, final State wounds) {
		float left = wounds.of(BodyPart.LEFT_LEG);
		float right = wounds.of(BodyPart.RIGHT_LEG);
		float pace = Math.min(1.0F, state.walkAnimationSpeed * 1.5F);
		float phase = state.walkAnimationPos * CYCLE;
		float hitch = (left * Math.max(0.0F, Mth.sin(phase)) + right * Math.max(0.0F, -Mth.sin(phase))) * pace;
		return new float[] {LEAN * (right - left) - TIP * hitch * (right >= left ? 1.0F : -1.0F), 0.02F * (left + right) + DROP * hitch};
	}
}
