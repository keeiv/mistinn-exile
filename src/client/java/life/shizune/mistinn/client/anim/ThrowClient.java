package life.shizune.mistinn.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.tool.ThrowService;
import life.shizune.mistinn.tool.ThrowableToolItem;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * A grenade held ready, as drawn. A salt bomb, a flare and a bell lure are thrown as they always were: while the pin
 * comes out the canister is brought in to the chest and the other hand reaches over to pull it (with a tug as it
 * gives); then the throwing arm goes up and back over the shoulder, the other arm pointing where it will land and the
 * body turning away, further the longer it is held.
 *
 * <p>A flashbang is thrown by someone who does not mean to see it go off. The canister stays low at the hip and the
 * other hand comes across to tear the ring out of it; the arm is then cocked out flat to the side and back, the body
 * wound round after it, the other forearm already rising; let go, the arm is whipped flat across the body and the
 * forearm is over the eyes, the head turned down and away behind it, and stays there for the moment it takes.
 *
 * <p>A ring of smoke is the heavy one, and is thrown by someone whose other hand is busy. The canister is brought up
 * to the mouth and the pin taken out with the teeth, the head jerked aside as it gives; then the arm is let down
 * straight and swung far back, the body bent forward over the front foot and the other arm out low for balance; let
 * go, the arm comes through underneath and up, and the canister is bowled in along the ground.
 *
 * <p>Crouched, any of them is held low by the hip for a lob instead. Read from the hunter's item use, which every
 * client sees; what follows the letting go is timed from the last frame the thing was seen held.
 */
public final class ThrowClient {
	public static final RenderStateDataKey<Pose> KEY = RenderStateDataKey.create(() -> "Mistinn throw");

	/** Ticks the body carries on after a flashbang or a ring of smoke has left the hand. */
	public static final float FOLLOW = 10.0F;

	/**
	 * One frame: how far the pin is out (0..1), how far the arm is drawn back (0..1), whether it is a lob, the ticks held,
	 * whether it is thrown from the off hand, what is being thrown, and the ticks since it left the hand (-1 while it is
	 * still held).
	 */
	public record Pose(float pin, float drawn, boolean lob, float held, boolean offHand, ThrowService.Kind kind, float gone) {
		/** Whether it has left the hand. */
		public boolean thrown() {
			return this.gone >= 0.0F;
		}
	}

	/**
	 * The last frame someone was seen holding one ready: the pose, when (the tick, and how far into it: kept apart, since a
	 * world's clock runs far past what a float can count ticks in), and whether the arm has been seen to swing since.
	 */
	private static final class Held {
		private final Pose pose;
		private final long tick;
		private final float partial;
		private boolean swung;

		private Held(final Pose pose, final long tick, final float partial) {
			this.pose = pose;
			this.tick = tick;
			this.partial = partial;
		}
	}

	private static final Map<Entity, Held> HELD = new WeakHashMap<>();

	/** The tick of the pin's tug, just before it comes free. */
	private static final float TUG = ThrowableToolItem.READY - 2.0F;

	private ThrowClient() {
	}

	/** The throw this entity is holding ready now or has just let go of, or null. */
	public static @Nullable Pose sample(final Entity entity, final float partial) {
		if (!(entity instanceof LivingEntity living)) {
			return null;
		}
		long now = living.level().getGameTime();
		if (living.isUsingItem() && living.getUseItem().getItem() instanceof ThrowableToolItem) {
			float held = living.getTicksUsingItem() + partial;
			float pin = ease(Mth.clamp(held / ThrowableToolItem.READY, 0.0F, 1.0F));
			float drawn = ease(ThrowableToolItem.drawn(held));
			Pose pose = new Pose(pin, drawn, living.isCrouching(), held, living.getUsedItemHand() == InteractionHand.OFF_HAND,
				ThrowService.Kind.of(living.getUseItem()), -1.0F);
			HELD.put(entity, new Held(pose, now, partial));
			return pose;
		}
		Held last = HELD.get(entity);
		if (last == null) {
			return null;
		}
		float gone = (now - last.tick) + (partial - last.partial);
		last.swung |= living.isSwinging();
		// only what was thrown is followed through: the pin out, the arm seen to swing, and one of the two that have an after
		boolean follows = last.pose.held() >= ThrowableToolItem.READY && !last.pose.lob() && own(last.pose.kind()) && (last.swung || gone <= 2.0F);
		if (gone < 0.0F || gone > FOLLOW || !follows) {
			HELD.remove(entity);
			return null;
		}
		Pose was = last.pose;
		return last.swung ? new Pose(was.pin(), was.drawn(), false, was.held(), was.offHand(), was.kind(), gone) : null;
	}

	/** Whether this is thrown in a way of its own. */
	public static boolean own(final ThrowService.Kind kind) {
		return kind == ThrowService.Kind.FLASHBANG || kind == ThrowService.Kind.RING_SMOKE;
	}

	private static float ease(final float t) {
		return t * t * (3.0F - 2.0F * t);
	}

	/** A short jerk as the pin gives, 0 outside it. */
	private static float tug(final Pose pose) {
		float d = pose.held() - TUG;
		return d < 0.0F || d > 2.0F ? 0.0F : Mth.sin(d / 2.0F * Mth.PI);
	}

	/** How far through what follows the letting go: up at once, held, and let down over the last of it. */
	private static float after(final Pose pose) {
		float g = pose.gone();
		return g < 3.0F ? ease(g / 3.0F) : g > FOLLOW - 3.0F ? ease((FOLLOW - g) / 3.0F) : 1.0F;
	}

	/** One's own view: the canister moved about in front of the eye, before the game draws it. */
	public static void firstPerson(final Pose pose, final PoseStack stack, final int side) {
		if (pose.thrown()) {
			// the hand is empty or already has the next one: the game's own swing is all there is to see
			return;
		}
		float pin = pose.pin() * (1.0F - pose.drawn());
		float d = pose.drawn();
		if (pose.lob() || !own(pose.kind())) {
			// in to the middle of the chest for the pin
			stack.translate(-side * 0.22F * pin, 0.06F * pin - 0.03F * tug(pose), 0.04F * pin);
			stack.rotateDegrees(Axis.ZP, side * 12.0F * pin);
			if (pose.lob()) {
				// down by the hip, swung a little back
				stack.translate(side * 0.05F * d, -0.28F * d, 0.12F * d);
				stack.rotateDegrees(Axis.XP, 25.0F * d);
			} else {
				// up past the shoulder and back, half out of sight at full draw
				stack.translate(side * 0.14F * d, 0.30F * d, 0.26F * d);
				stack.rotateDegrees(Axis.XP, -35.0F * d);
				stack.rotateDegrees(Axis.ZP, -side * 18.0F * d);
			}
		} else if (pose.kind() == ThrowService.Kind.FLASHBANG) {
			// kept low at the hip, tipped over for the ring, and jerked as it tears out
			stack.translate(side * 0.04F * pin + side * 0.05F * tug(pose), -0.12F * pin, 0.02F * pin);
			stack.rotateDegrees(Axis.ZP, -side * 24.0F * pin);
			// out flat to the side and back, to the edge of sight
			stack.translate(side * 0.42F * d, -0.04F * d, 0.20F * d);
			stack.rotateDegrees(Axis.YP, -side * 42.0F * d);
		} else {
			// up to the mouth for the teeth, and pulled down off them as it gives
			stack.translate(-side * 0.30F * pin, 0.24F * pin - 0.09F * tug(pose), 0.10F * pin);
			stack.rotateDegrees(Axis.XP, 28.0F * pin);
			stack.rotateDegrees(Axis.ZP, side * 16.0F * pin);
			// let down straight and back, under the edge of sight
			stack.translate(side * 0.04F * d, -0.44F * d, 0.16F * d);
			stack.rotateDegrees(Axis.XP, 38.0F * d);
		}
	}

	/** Seen from outside: both arms, the head, and the body turned or bent for the draw. */
	public static void thirdPerson(final Pose pose, final HumanoidModel<?> model, final ModelPart arm, final ModelPart other, final int side) {
		if (!pose.lob() && pose.kind() == ThrowService.Kind.FLASHBANG) {
			flashbang(pose, model, arm, other, side);
			return;
		}
		if (!pose.lob() && pose.kind() == ThrowService.Kind.RING_SMOKE) {
			smoke(pose, model, arm, other, side);
			return;
		}
		float pin = pose.pin() * (1.0F - pose.drawn());
		float d = pose.drawn();
		float tug = tug(pose);
		float lookPitch = model.head.xRot;
		float lookYaw = model.head.yRot;
		// the pin: both hands before the chest, the other pulling away
		arm.xRot = Mth.lerp(pin, arm.xRot, -1.05F);
		arm.yRot = Mth.lerp(pin, arm.yRot, -side * 0.45F);
		other.xRot = Mth.lerp(pin, other.xRot, -1.15F);
		other.yRot = Mth.lerp(pin, other.yRot, side * (0.55F - 0.35F * tug));
		if (d <= 0.0F) {
			return;
		}
		if (pose.lob()) {
			// the arm swung down and back, the other low before the body
			arm.xRot = Mth.lerp(d, arm.xRot, 0.7F);
			arm.yRot = Mth.lerp(d, arm.yRot, 0.0F);
			arm.zRot = Mth.lerp(d, arm.zRot, side * 0.15F);
			other.xRot = Mth.lerp(d, other.xRot, -0.6F);
			other.yRot = Mth.lerp(d, other.yRot, side * 0.2F);
			return;
		}
		// the body turned away from the throw, the arm up over the shoulder, the other pointing at the mark
		float turn = side * 0.4F * d;
		turned(model, arm, other, turn, side);
		arm.xRot = Mth.lerp(d, arm.xRot, -2.75F);
		arm.yRot = Mth.lerp(d, arm.yRot, turn + side * 0.25F);
		arm.zRot = Mth.lerp(d, arm.zRot, side * 0.2F);
		other.xRot = Mth.lerp(d, other.xRot, -Mth.HALF_PI + lookPitch);
		other.yRot = Mth.lerp(d, other.yRot, turn + lookYaw + side * 0.15F);
	}

	/** The body turned about its middle, the shoulders carried round with it. */
	private static void turned(final HumanoidModel<?> model, final ModelPart arm, final ModelPart other, final float turn, final int side) {
		model.body.yRot += turn;
		arm.z = Mth.sin(turn) * 5.0F * side;
		arm.x = -Mth.cos(turn) * 5.0F * side;
		other.z = -Mth.sin(turn) * 5.0F * side;
		other.x = Mth.cos(turn) * 5.0F * side;
	}

	/** 閃光彈: the ring torn out at the hip, the arm cocked flat to the side, whipped across, the eyes covered. */
	private static void flashbang(final Pose pose, final HumanoidModel<?> model, final ModelPart arm, final ModelPart other, final int side) {
		float tug = tug(pose);
		if (pose.thrown()) {
			float a = after(pose);
			// the whip itself is over in two ticks; the arm is left across the body
			float through = ease(Mth.clamp(pose.gone() / 2.0F, 0.0F, 1.0F));
			float turn = side * Mth.lerp(through, 0.6F * pose.drawn(), -0.45F) * a;
			turned(model, arm, other, turn, side);
			arm.xRot = Mth.lerp(a, arm.xRot, -1.35F);
			arm.yRot = Mth.lerp(a, arm.yRot, side * Mth.lerp(through, 1.7F, -1.0F) + turn);
			arm.zRot = Mth.lerp(a, arm.zRot, 0.0F);
			// the forearm over the eyes, the head down and away behind it
			other.xRot = Mth.lerp(a, other.xRot, -2.25F);
			other.yRot = Mth.lerp(a, other.yRot, side * 0.95F + turn);
			other.zRot = Mth.lerp(a, other.zRot, 0.0F);
			model.head.yRot += -side * 0.85F * a;
			model.head.xRot = Mth.lerp(a, model.head.xRot, 0.55F);
			return;
		}
		float pin = pose.pin() * (1.0F - pose.drawn());
		float d = pose.drawn();
		// the ring: the canister low at the hip, the other hand across the body to it, torn away outward
		arm.xRot = Mth.lerp(pin, arm.xRot, -0.38F);
		arm.yRot = Mth.lerp(pin, arm.yRot, -side * 0.25F);
		other.xRot = Mth.lerp(pin, other.xRot, -0.72F + 0.2F * tug);
		other.yRot = Mth.lerp(pin, other.yRot, side * (1.0F - 0.7F * tug));
		model.head.xRot = Mth.lerp(pin, model.head.xRot, 0.5F);
		if (d <= 0.0F) {
			return;
		}
		// wound round after the arm, which is out flat to the side and back; the other forearm already on its way up
		float turn = side * 0.6F * d;
		turned(model, arm, other, turn, side);
		arm.xRot = Mth.lerp(d, arm.xRot, -1.4F);
		arm.yRot = Mth.lerp(d, arm.yRot, side * 1.7F + turn);
		arm.zRot = Mth.lerp(d, arm.zRot, 0.0F);
		other.xRot = Mth.lerp(d, other.xRot, -1.5F);
		other.yRot = Mth.lerp(d, other.yRot, side * 0.6F + turn);
	}

	/** 環型煙霧彈: the pin taken with the teeth, the arm let down and swung far back, bowled in underneath. */
	private static void smoke(final Pose pose, final HumanoidModel<?> model, final ModelPart arm, final ModelPart other, final int side) {
		float tug = tug(pose);
		if (pose.thrown()) {
			float a = after(pose);
			// through underneath and up in three ticks, and left out along the throw
			float through = ease(Mth.clamp(pose.gone() / 3.0F, 0.0F, 1.0F));
			bent(model, 0.32F * a * (1.0F - 0.5F * through));
			arm.xRot = Mth.lerp(a, arm.xRot, Mth.lerp(through, 1.25F * pose.drawn(), -1.75F));
			arm.yRot = Mth.lerp(a, arm.yRot, 0.0F);
			arm.zRot = Mth.lerp(a, arm.zRot, 0.0F);
			other.xRot = Mth.lerp(a, other.xRot, Mth.lerp(through, -0.85F, 0.5F));
			other.yRot = Mth.lerp(a, other.yRot, side * 0.1F);
			return;
		}
		float pin = pose.pin() * (1.0F - pose.drawn());
		float d = pose.drawn();
		// the teeth: the canister up before the mouth, the head down to it and jerked aside as the pin gives; the other hand is left alone
		arm.xRot = Mth.lerp(pin, arm.xRot, -2.1F + 0.4F * tug);
		arm.yRot = Mth.lerp(pin, arm.yRot, -side * 0.6F);
		arm.zRot = Mth.lerp(pin, arm.zRot, 0.0F);
		model.head.xRot = Mth.lerp(pin, model.head.xRot, 0.3F - 0.25F * tug);
		model.head.yRot += -side * 0.5F * tug * pin;
		if (d <= 0.0F) {
			return;
		}
		// let down straight and swung far back, bent forward over the front foot, the other arm out low for balance
		bent(model, 0.32F * d);
		arm.xRot = Mth.lerp(d, arm.xRot, 1.25F);
		arm.yRot = Mth.lerp(d, arm.yRot, 0.0F);
		arm.zRot = Mth.lerp(d, arm.zRot, side * 0.08F);
		other.xRot = Mth.lerp(d, other.xRot, -0.85F);
		other.yRot = Mth.lerp(d, other.yRot, side * 0.1F);
	}

	/** The body bent forward from the neck, the hips and so the legs carried back under it. */
	private static void bent(final HumanoidModel<?> model, final float lean) {
		model.body.xRot += lean;
		float back = Mth.sin(lean) * 12.0F;
		float up = (Mth.cos(lean) - 1.0F) * 12.0F;
		model.rightLeg.z += back;
		model.leftLeg.z += back;
		model.rightLeg.y += up;
		model.leftLeg.y += up;
	}
}
