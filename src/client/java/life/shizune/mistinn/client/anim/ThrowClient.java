package life.shizune.mistinn.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
 * A grenade held ready, as drawn: while the pin comes out the canister is brought in to the chest and the other hand
 * reaches over to pull it (with a tug as it gives); then the throwing arm goes up and back over the shoulder, the other
 * arm pointing where it will land and the body turning away, further the longer it is held. Crouched, it is held low
 * by the hip for a lob instead. Letting go is the game's own swing. Read from the hunter's item use, which every client
 * sees.
 */
public final class ThrowClient {
	public static final RenderStateDataKey<Pose> KEY = RenderStateDataKey.create(() -> "Mistinn throw");

	/**
	 * One frame: how far the pin is out (0..1), how far the arm is drawn back (0..1), whether it is a lob, the ticks held
	 * and whether it is thrown from the off hand.
	 */
	public record Pose(float pin, float drawn, boolean lob, float held, boolean offHand) {
	}

	/** The tick of the pin's tug, just before it comes free. */
	private static final float TUG = ThrowableToolItem.READY - 2.0F;

	private ThrowClient() {
	}

	/** The throw this entity is holding ready now, or null. */
	public static @Nullable Pose sample(final Entity entity, final float partial) {
		if (!(entity instanceof LivingEntity living) || !living.isUsingItem() || !(living.getUseItem().getItem() instanceof ThrowableToolItem)) {
			return null;
		}
		float held = living.getTicksUsingItem() + partial;
		float pin = ease(Mth.clamp(held / ThrowableToolItem.READY, 0.0F, 1.0F));
		float drawn = ease(ThrowableToolItem.drawn(held));
		return new Pose(pin, drawn, living.isCrouching(), held, living.getUsedItemHand() == InteractionHand.OFF_HAND);
	}

	private static float ease(final float t) {
		return t * t * (3.0F - 2.0F * t);
	}

	/** A short jerk as the pin gives, 0 outside it. */
	private static float tug(final Pose pose) {
		float d = pose.held() - TUG;
		return d < 0.0F || d > 2.0F ? 0.0F : Mth.sin(d / 2.0F * Mth.PI);
	}

	/** One's own view: the canister moved about in front of the eye, before the game draws it. */
	public static void firstPerson(final Pose pose, final PoseStack stack, final int side) {
		float pin = pose.pin() * (1.0F - pose.drawn());
		// in to the middle of the chest for the pin
		stack.translate(-side * 0.22F * pin, 0.06F * pin - 0.03F * tug(pose), 0.04F * pin);
		stack.rotateDegrees(Axis.ZP, side * 12.0F * pin);
		float d = pose.drawn();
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
	}

	/** Seen from outside: both arms, and the body turned for the draw. */
	public static void thirdPerson(final Pose pose, final HumanoidModel<?> model, final ModelPart arm, final ModelPart other, final int side) {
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
		model.body.yRot += turn;
		arm.z = Mth.sin(turn) * 5.0F * side;
		arm.x = -Mth.cos(turn) * 5.0F * side;
		other.z = -Mth.sin(turn) * 5.0F * side;
		other.x = Mth.cos(turn) * 5.0F * side;
		arm.xRot = Mth.lerp(d, arm.xRot, -2.75F);
		arm.yRot = Mth.lerp(d, arm.yRot, turn + side * 0.25F);
		arm.zRot = Mth.lerp(d, arm.zRot, side * 0.2F);
		other.xRot = Mth.lerp(d, other.xRot, -Mth.HALF_PI + lookPitch);
		other.yRot = Mth.lerp(d, other.yRot, turn + lookYaw + side * 0.15F);
	}
}
