package life.shizune.mistinn.client.anim;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.combat.ParryClient;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 抓握: hands that have hold of something to move by. On a ladder or a vine they go up it hand over hand, the legs after
 * them, by the height climbed, so a hunter who stops hangs where they are; in a boat they are on its oars, and go round
 * with them. A weapon is put away meanwhile, and drawn again ({@link Carry}) once the hands are free; a blow has it out at
 * once.
 */
public final class Grasp {
	/**
	 * How firmly the hands have hold, 0 to 1; how far round one pull after the other the climb is (radians); and where the
	 * left and the right oar's grips are, in the body model's own pixels, or null on a ladder.
	 */
	public record State(float weight, float climb, Vector3f @Nullable [] oars) {
	}

	public static final RenderStateDataKey<State> KEY = RenderStateDataKey.create(() -> "mistinn:grasp");
	/** Seconds the hands take to get hold, and to let go. */
	private static final float EASE = 0.18F;
	/** Seconds the hands stay on the oars once they rest. */
	private static final float REST = 0.7F;
	/** Radians of the climb to a block of height: a hand goes up a little over half a block at a time. */
	private static final float CLIMB = 5.0F;
	/** How high the reaching arm is lifted, and how far down the pulling one has come (radians). */
	private static final float REACH = -2.75F;
	private static final float PULL = -1.95F;
	/** In their own view the hands stay lower and nearer one another, where the hunter sees them on the rungs. */
	private static final float OWN_REACH = -1.95F;
	private static final float OWN_PULL = -1.4F;
	private static final float OWN_IN = 0.28F;
	/** How far the stepping leg comes up (radians). */
	private static final float STEP = -0.75F;
	/** An arm from its shoulder to its fist, and how far a shoulder draws back for a grip nearer than that, in pixels. */
	private static final float ARM = 9.0F;
	private static final float DRAW_BACK = 3.0F;
	/** An oar's grip, and its pivot, in the boat model's own pixels. */
	private static final Vector3f GRIP = new Vector3f(0.0F, 1.0F, -4.0F);
	private static final Vector3f PIVOT = new Vector3f(3.0F, -5.0F, 9.0F);
	private static final float OAR_ROLL = Mth.PI / 16.0F;

	private static final class Hands {
		private float weight;
		private float rested = REST;
		private float climb;
		private Vector3f @Nullable [] oars;
		private long last = System.nanoTime();
	}

	private static final Map<Integer, Hands> HANDS = new HashMap<>();

	private Grasp() {
	}

	/** Leaving a world: nothing carries over to whoever has the same id in the next. */
	public static void forgetAll() {
		HANDS.clear();
	}

	/** How firmly this body has hold of a ladder or of oars now, 0 to 1. */
	public static float holding(final Avatar entity) {
		Hands hands = HANDS.get(entity.getId());
		return hands == null ? 0.0F : hands.weight;
	}

	/** What this body's hands have hold of, eased by the clock, and turns it to face a ladder; null when they have hold of nothing. */
	public static @Nullable State sample(final Avatar entity, final AvatarRenderState state, final float partial) {
		if (HANDS.size() > 256) {
			HANDS.clear();
		}
		Hands hands = HANDS.computeIfAbsent(entity.getId(), id -> new Hands());
		long now = System.nanoTime();
		float dt = Mth.clamp((now - hands.last) / 1.0E9F, 0.0F, 0.1F);
		hands.last = now;
		boolean busy = Carry.busy(entity, state) || Blow.of(state) != null || state.getData(HeavyClient.KEY) != null || state.getData(ParryClient.KEY) != null;
		AbstractBoat boat = !busy && entity.getVehicle() instanceof AbstractBoat rowed && rowed.getControllingPassenger() == entity ? rowed : null;
		boolean climbing = !busy && boat == null && !entity.isPassenger() && !entity.onGround() && entity.onClimbable();
		hands.rested = boat != null && (boat.getPaddleState(AbstractBoat.PADDLE_LEFT) || boat.getPaddleState(AbstractBoat.PADDLE_RIGHT)) ? 0.0F : hands.rested + dt;
		if (climbing) {
			hands.oars = null;
			hands.climb = (float) Mth.lerp(partial, entity.yOld, entity.getY()) * CLIMB;
		} else if (boat != null) {
			hands.oars = oars(entity, boat, state, partial);
		}
		boolean held = climbing || boat != null && hands.rested < REST;
		hands.weight = Mth.clamp(hands.weight + (held ? dt : -dt) / EASE, 0.0F, 1.0F);
		if (hands.weight <= 0.0F) {
			return null;
		}
		float weight = Blow.smooth(hands.weight);
		if (climbing) {
			state.isCrouching = false;
			if (!Boolean.TRUE.equals(state.getData(OwnBody.KEY))) {
				face(entity.getInBlockState(), state, weight);
			}
		}
		return new State(weight, hands.climb, hands.oars);
	}

	/** Whether a weapon is put away, the hand that would hold it having hold of something else. */
	public static boolean stowed(final HumanoidRenderState state) {
		State grasp = state.getData(KEY);
		return grasp != null && grasp.weight() > 0.5F;
	}

	/** Turns the body to the ladder it is on, the head kept on what it looks at; one who looks away over their shoulder is left as they are. */
	private static void face(final BlockState ladder, final AvatarRenderState state, final float weight) {
		if (!(ladder.getBlock() instanceof LadderBlock)) {
			return;
		}
		float to = ladder.getValue(LadderBlock.FACING).getOpposite().toYRot();
		float look = state.bodyRot + state.yRot;
		float share = weight * Mth.clamp((130.0F - Math.abs(Mth.wrapDegrees(look - to))) / 40.0F, 0.0F, 1.0F);
		state.bodyRot = Mth.rotLerp(share, state.bodyRot, to);
		state.yRot = Mth.wrapDegrees(look - state.bodyRot);
	}

	/** Where the grips of both oars are to the body that rows with them, as the game draws the one and the other. */
	private static Vector3f[] oars(final Avatar entity, final AbstractBoat boat, final AvatarRenderState state, final float partial) {
		Vec3 apart = boat.getPosition(partial).subtract(entity.getPosition(partial));
		Matrix4f body = new Matrix4f().rotateY((180.0F - state.bodyRot) * Mth.DEG_TO_RAD);
		if (Boolean.TRUE.equals(state.getData(OwnBody.KEY))) {
			Float raised = state.getData(OwnBody.RAISED);
			body.translate(0.0F, 0.0F, OwnBody.back(raised == null ? 0.0F : raised, state.xRot));
		}
		body.scale(-1.0F, -1.0F, 1.0F).scale(0.9375F).translate(0.0F, -1.501F, 0.0F).scale(1.0F / 16.0F);
		Matrix4f hull = body.invert().translate((float) apart.x, (float) apart.y + 0.375F, (float) apart.z)
			.rotateY((180.0F - boat.getYRot(partial)) * Mth.DEG_TO_RAD).scale(-1.0F, -1.0F, 1.0F).rotateY(Mth.HALF_PI).scale(1.0F / 16.0F);
		return new Vector3f[] {
			hull.transformPosition(oar(boat.getRowingTime(AbstractBoat.PADDLE_LEFT, partial), true)),
			hull.transformPosition(oar(boat.getRowingTime(AbstractBoat.PADDLE_RIGHT, partial), false))};
	}

	/** An oar's grip this far into its round, in the boat model's own pixels. */
	private static Vector3f oar(final float time, final boolean left) {
		float dip = Mth.lerp((Mth.sin(-time) + 1.0F) / 2.0F, -Mth.PI / 3.0F, -Mth.PI / 12.0F);
		float sweep = Mth.lerp((Mth.sin(-time + 1.0F) + 1.0F) / 2.0F, -Mth.PI / 4.0F, Mth.PI / 4.0F);
		return new Vector3f(GRIP).rotateX(dip).rotateY(left ? sweep : Mth.PI - sweep).rotateZ(OAR_ROLL).add(PIVOT.x, PIVOT.y, left ? PIVOT.z : -PIVOT.z);
	}

	/** Lays the arms, and on a ladder the legs, as they have hold; an arm at some other work keeps it. */
	public static void limbs(final HumanoidRenderState state, final HumanoidModel<?> model) {
		State grasp = state.getData(KEY);
		if (grasp == null) {
			return;
		}
		boolean swinging = state.swingAnimation > 0.0F;
		boolean own = Boolean.TRUE.equals(state.getData(OwnBody.KEY));
		for (HumanoidArm side : HumanoidArm.values()) {
			ModelPart arm = side == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
			boolean free = !(swinging && side == state.mainArm);
			if (grasp.oars() != null) {
				if (free) {
					hold(arm, grasp.oars()[side == HumanoidArm.RIGHT ? 1 : 0], grasp.weight());
				}
				continue;
			}
			// the legs step up across from the hands
			float up = 0.5F + 0.5F * Mth.sin(grasp.climb() + (side == HumanoidArm.RIGHT ? 0.0F : Mth.PI));
			if (free) {
				arm.xRot = Mth.lerp(grasp.weight(), arm.xRot, own ? Mth.lerp(up, OWN_PULL, OWN_REACH) : Mth.lerp(up, PULL, REACH));
				arm.yRot = Mth.lerp(grasp.weight(), arm.yRot, !own ? 0.0F : side == HumanoidArm.RIGHT ? -OWN_IN : OWN_IN);
				arm.zRot = Mth.lerp(grasp.weight(), arm.zRot, 0.0F);
			}
			ModelPart leg = side == HumanoidArm.RIGHT ? model.leftLeg : model.rightLeg;
			leg.xRot = Mth.lerp(grasp.weight(), leg.xRot, STEP * up);
		}
	}

	/** Points an arm at a grip, its shoulder drawn back for one nearer than the arm is long. */
	private static void hold(final ModelPart arm, final Vector3f grip, final float weight) {
		Vector3f way = new Vector3f(grip).sub(arm.x, arm.y, arm.z);
		float far = way.length();
		if (far < 1.0F) {
			return;
		}
		way.div(far);
		float back = Mth.clamp(ARM - far, 0.0F, DRAW_BACK) * weight;
		arm.x -= way.x * back;
		arm.y -= way.y * back;
		arm.z -= way.z * back;
		arm.xRot = Mth.lerp(weight, arm.xRot, (float) -Math.acos(Mth.clamp(way.y, -1.0F, 1.0F)));
		arm.yRot = Mth.lerp(weight, arm.yRot, (float) Math.atan2(-way.x, -way.z));
		arm.zRot = Mth.lerp(weight, arm.zRot, 0.0F);
	}

	/** Whether this is a weapon, which the hands put away to take hold of something. */
	public static boolean puts(final Avatar entity) {
		return WeaponStyle.of(entity.getMainHandItem()) != null;
	}
}
