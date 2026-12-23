package life.shizune.mistinn.client.anim;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.combat.ParryClient;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.client.view.ViewMotion;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import org.jspecify.annotations.Nullable;

/**
 * 騰空與落地: a hunter off the ground, seen from outside. They go up off one leg with the other knee raised, higher at a
 * run; coming down, the legs gather under them and the arms go out, and beat the air in a long fall; and they land on
 * bent legs, the deeper the further they fell. The view through their own eyes has its own landing ({@link ViewMotion}).
 */
public final class AirPose {
	/**
	 * How far the body is in its rise, in its fall and in its landing, each 0 to 1; which leg leads, 1 for the right; and
	 * where the arms are in their beating, with how much of it there is (radians, 0 to 1).
	 */
	public record State(float rise, float fall, float landing, int lead, float beat, float flail) {
	}

	public static final RenderStateDataKey<State> KEY = RenderStateDataKey.create(() -> "mistinn:air");
	/** Blocks a tick at which a rise, and a fall, have their whole pose. */
	private static final float RISING = 0.18F;
	private static final float FALLING = 0.45F;
	/** Ticks off the ground, and blocks down unless it was a jump, before a fall shows, so that a stair taken at a run is no fall. */
	private static final float STAIR = 7.0F;
	private static final float STEP = 0.6F;
	/** How much of the rise is kept at the top of a jump, until the fall has the body. */
	private static final float HANG = 0.8F;
	/** Ticks the poses take to come in and to go. */
	private static final float EASE = 2.0F;
	/** A body whose ticks have gone back by this many counts them from nothing again. */
	private static final float UNSEEN = 5.0F;
	/** A landing: ticks down, and ticks up again; and how deep the shallowest is. */
	private static final float DOWN = 1.5F;
	private static final float UP = 6.0F;
	private static final float LIGHT = 0.22F;
	/** Blocks fallen from which the arms beat, and over which they come to beat their hardest; and how fast they do (radians a tick). */
	private static final float LONG_FALL = 5.0F;
	private static final float LONGER = 6.0F;
	private static final float BEAT = 0.55F;

	/** The leading and the trailing leg going up, from a stand and what a run adds, then coming down (radians). */
	private static final float LEAD_UP = -0.35F;
	private static final float LEAD_RUN = -0.65F;
	private static final float TRAIL_UP = 0.12F;
	private static final float TRAIL_RUN = 0.4F;
	private static final float LEAD_FALL = -0.5F;
	private static final float TRAIL_FALL = 0.18F;
	/** The arms: drawn back as the body goes up, held out as it comes down, and how far they beat. */
	private static final float ARMS_UP = 0.35F;
	private static final float OUT_UP = 0.22F;
	private static final float ARMS_FALL = -0.35F;
	private static final float OUT_FALL = 0.95F;
	private static final float ARMS_BEAT = 0.55F;
	/** A crouch as the game has it, which a landing is a share of: the torso's lean, the arms' swing, and how far each part is moved (pixels). */
	private static final float LEAN = 0.5F;
	private static final float SWING = 0.4F;
	private static final float TORSO = 3.2F;
	private static final float HEAD = 4.2F;
	private static final float HIPS = 4.0F;

	private static final class Body {
		private boolean airborne;
		private float aloft;
		private double peak;
		private boolean jumped;
		private float rise;
		private float fall;
		private float fallen;
		private int lead = 1;
		private float landed = Float.MAX_VALUE;
		private float impact;
		private float beat;
		private float last;
	}

	private static final Map<Integer, Body> BODIES = new HashMap<>();

	private AirPose() {
	}

	/** Leaving a world: nothing carries over to whoever has the same id in the next. */
	public static void forgetAll() {
		BODIES.clear();
	}

	/** Where this body is in a jump, a fall or a landing, eased by its own ticks; null when it stands. */
	public static @Nullable State sample(final Avatar entity, final HumanoidRenderState state) {
		if (BODIES.size() > 256) {
			BODIES.clear();
		}
		Body body = BODIES.computeIfAbsent(entity.getId(), id -> new Body());
		float gone = state.ageInTicks - body.last;
		float dt = Mth.clamp(gone, 0.0F, 2.0F);
		// the portrait in the inventory is drawn a part of a tick ahead of the world: only what is new since either counts
		if (gone > 0.0F || gone < -UNSEEN) {
			body.last = state.ageInTicks;
		}
		boolean busy = Boolean.TRUE.equals(state.getData(OwnBody.KEY)) || Carry.busy(entity, state) || entity.isPassenger() || entity.isInWater()
			|| entity.onClimbable() || Blow.of(state) != null || state.getData(HeavyClient.KEY) != null || state.getData(ParryClient.KEY) != null;
		boolean airborne = !entity.onGround() && !entity.isPassenger() && !entity.isInWater() && !entity.onClimbable() && !state.isFallFlying;
		float speed = (float) (entity.getY() - entity.yOld);
		if (airborne && !body.airborne) {
			body.aloft = 0.0F;
			body.peak = entity.getY();
			body.jumped = false;
			body.lead = Mth.cos(state.walkAnimationPos * 0.6662F) <= 0.0F ? 1 : -1;
		} else if (!airborne && body.airborne) {
			body.impact = entity.onGround() ? impact((float) (body.peak - entity.getY())) : 0.0F;
			body.landed = 0.0F;
		}
		body.airborne = airborne;
		body.aloft = airborne ? body.aloft + dt : 0.0F;
		body.landed += dt;
		body.peak = Math.max(body.peak, entity.getY());
		body.fallen = airborne ? (float) (body.peak - entity.getY()) : 0.0F;
		body.beat += dt * BEAT;
		body.jumped |= airborne && speed > RISING;
		body.rise = eased(body.rise, airborne && !busy ? Mth.clamp(speed / RISING, body.jumped ? HANG : 0.0F, 1.0F) : 0.0F, dt);
		body.fall = eased(body.fall, airborne && !busy && body.aloft > STAIR && (body.jumped || body.fallen > STEP) ? Mth.clamp(-speed / FALLING, 0.0F, 1.0F) : 0.0F, dt);
		float landing = busy || state.isCrouching ? 0.0F : body.impact * dip(body.landed);
		if (body.rise <= 0.0F && body.fall <= 0.0F && landing <= 0.0F) {
			return null;
		}
		return new State(Blow.smooth(body.rise), Blow.smooth(body.fall), landing, body.lead, body.beat, Mth.clamp((body.fallen - LONG_FALL) / LONGER, 0.0F, 1.0F));
	}

	private static float eased(final float from, final float to, final float dt) {
		return from + Mth.clamp(to - from, -dt / EASE, dt / EASE);
	}

	/** How deep a landing bends the legs after a fall of so many blocks: a little for a jump, a full crouch for a hard fall. */
	public static float impact(final float blocks) {
		return blocks < 0.6F ? 0.0F : LIGHT + (1.0F - LIGHT) * Mth.clamp((blocks - 1.0F) / (ViewMotion.HARD_FALL - 1.0F), 0.0F, 1.0F);
	}

	/** How far down in its landing a body is, 0 to 1, so many ticks after it: down fast, and slower up. */
	private static float dip(final float since) {
		return since < DOWN ? since / DOWN : 1.0F - Blow.smooth(Mth.clamp((since - DOWN) / UP, 0.0F, 1.0F));
	}

	/** Lays the legs and arms, before anything that has work for them. */
	public static void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		State air = state.getData(KEY);
		if (air == null) {
			return;
		}
		float run = Mth.clamp(state.walkAnimationSpeed, 0.0F, 1.0F);
		for (int side = -1; side <= 1; side += 2) {
			ModelPart arm = side > 0 ? model.rightArm : model.leftArm;
			ModelPart leg = side > 0 ? model.rightLeg : model.leftLeg;
			boolean lead = side == air.lead();
			leg.xRot = Mth.lerp(air.rise(), leg.xRot, lead ? LEAD_UP + LEAD_RUN * run : TRAIL_UP + TRAIL_RUN * run);
			leg.xRot = Mth.lerp(air.fall(), leg.xRot, lead ? LEAD_FALL : TRAIL_FALL);
			// the arm across from the raised knee swings up with it
			arm.xRot = Mth.lerp(air.rise(), arm.xRot, lead ? ARMS_UP : -ARMS_UP - run * 0.4F);
			arm.zRot = Mth.lerp(air.rise(), arm.zRot, side * OUT_UP);
			arm.xRot = Mth.lerp(air.fall(), arm.xRot, ARMS_FALL + Mth.sin(air.beat() + (lead ? 0.0F : 2.0F)) * ARMS_BEAT * air.flail());
			arm.zRot = Mth.lerp(air.fall(), arm.zRot, side * (OUT_FALL + Mth.cos(air.beat() + (lead ? 0.0F : 2.0F)) * 0.35F * air.flail()));
		}
		bend(model, air.landing());
	}

	/** Bends the body as a crouch does, by a share of one. */
	static void bend(final HumanoidModel<?> model, final float share) {
		for (ModelPart arm : new ModelPart[] {model.rightArm, model.leftArm}) {
			arm.xRot += SWING * share;
			arm.y += TORSO * share;
		}
		model.rightLeg.z += HIPS * share;
		model.leftLeg.z += HIPS * share;
		model.body.xRot += LEAN * share;
		model.body.y += TORSO * share;
		model.head.y += HEAD * share;
	}
}
