package life.shizune.mistinn.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Map;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/**
 * 揮擊: each weapon branch's light swings, a short chain of them ({@code anim/swing/<branch>.json}, {@code <branch>_2} and
 * on; {@link SwingChain} says which is next). A swing has four beats: a short anticipation, the strike (it accelerates
 * into the target and connects at the clip's {@code contact}), the follow-through, held a moment with the feet set, and
 * a slow recovery. The hit itself lands on the click, so the anticipation is kept short and the weight lives in the
 * follow-through. {@link Blow} poses the body from it. {@code side} is 1 for the right arm and -1 for the left; it
 * mirrors every sideways value.
 */
public final class WeaponSwings {
	/** The middle of the fist, from where a held item is placed: two pixels back toward the palm, one up the arm. */
	private static final float GRIP_Y = -2.0F / 16.0F;
	private static final float GRIP_Z = 1.0F / 16.0F;

	/**
	 * For the animation sheet and motion reel tests only: when 0 or more, every swing is drawn
	 * frozen at this progress instead of its real one.
	 */
	public static float preview = -1.0F;

	/** 握點: where the hand closes, from the shoulder pivot, in model pixels (right arm). */
	private static final float HAND_REACH = 10.0F;

	private static final Map<WeaponStyle, Integer> STEPS = new EnumMap<>(WeaponStyle.class);

	private WeaponSwings() {
	}

	/** The progress to draw: the real one, or the frozen preview. */
	public static float progress(final float real) {
		return preview >= 0.0F ? preview : real;
	}

	public static Clip clip(final WeaponStyle style) {
		return Clip.get("swing/" + style.id);
	}

	/** When the weapon meets the target, as swing progress: the same all through a branch's chain. */
	public static float contact(final WeaponStyle style) {
		Clip clip = clip(style);
		return clip.number("contact", 0.2F) * clip.number("length", style.swingTicks) / style.swingTicks;
	}

	// ── 連段 The chain ───────────────────────────────────────────

	/** One of a branch's chain of light swings, from 0: {@code anim/swing/<branch>.json}, then {@code <branch>_2} and on. */
	public static Clip clip(final WeaponStyle style, final int step) {
		return step <= 0 ? clip(style) : Clip.get("swing/" + style.id + "_" + (step + 1));
	}

	/** How many light swings a branch has before the first comes round again. */
	public static int steps(final WeaponStyle style) {
		return STEPS.computeIfAbsent(style, branch -> {
			int n = 1;
			while (Clip.find("swing/" + branch.id + "_" + (n + 1)) != null) {
				n++;
			}
			return n;
		});
	}

	/**
	 * Poses a body that has only arms and a torso to swing with (a creature's, whose legs and place are its own):
	 * the branch's first swing, at the hunter's own quick pace so that it is over with the swing.
	 */
	public static void thirdPerson(final WeaponStyle style, final float p, final HumanoidRenderState state, final HumanoidModel<?> model, final int side) {
		still(style, p, side).limbs(state, model);
	}

	/** {@link #thirdPerson}'s weapon, turned in the hand. */
	public static void thirdPersonItem(final WeaponStyle style, final float p, final HumanoidRenderState state, final PoseStack pose, final int side) {
		still(style, p, side).item(state, pose);
	}

	/** Moves the held item in the game's own hand pass, in place of the vanilla swing and after the arm transform. */
	public static void firstPerson(final WeaponStyle style, final float p, final PoseStack pose, final int side) {
		new Blow(clip(style), p * style.swingTicks, null, 0.0F, 1.0F, 1.0F, false, 0.0F, side).firstPerson(pose);
	}

	private static Blow still(final WeaponStyle style, final float p, final int side) {
		Clip clip = clip(style);
		float tick = Blow.quick(clip, p * style.swingTicks);
		return new Blow(clip, tick, null, 0.0F, 1.0F, Blow.smooth(tick / clip.number("blend_in", 1.5F)), true, 0.0F, side);
	}

	/**
	 * Turns a held item in the hand (degrees about the hand's x axis) about the middle of the fist, where its grip is,
	 * so the hilt stays in the hand however far it turns. The item is placed from a point two pixels in front of the
	 * palm; turning about that point swings the hilt out of the hand.
	 */
	public static void turnInHand(final PoseStack pose, final float degrees) {
		turnInHand(pose, degrees, 0.0F);
	}

	/**
	 * {@link #turnInHand(PoseStack, float)}, and the weapon turned about its own length by {@code roll} degrees: a held
	 * weapon is flat, its flat to the side, so a cut swept across leads with the flat unless the wrist turns it.
	 */
	public static void turnInHand(final PoseStack pose, final float degrees, final float roll) {
		if (degrees != 0.0F || roll != 0.0F) {
			turnInHand(pose, new Quaternionf().rotationX(degrees * Mth.DEG_TO_RAD).rotateY(roll * Mth.DEG_TO_RAD));
		}
	}

	/** {@link #turnInHand(PoseStack, float, float)} by any turn. */
	public static void turnInHand(final PoseStack pose, final Quaternionf turn) {
		pose.translate(0.0F, GRIP_Y, GRIP_Z);
		pose.rotate(turn);
		pose.translate(0.0F, -GRIP_Y, -GRIP_Z);
	}

	/** A weapon made {@code fit} of its size about the fist as it goes {@code within} its scabbard; not at all at 0, and wholly at 1. */
	public static void within(final PoseStack pose, final float fit, final float within) {
		if (within > 0.0F) {
			float size = Mth.lerp(within, 1.0F, fit);
			pose.translate(0.0F, GRIP_Y, GRIP_Z);
			pose.scale(size, size, size);
			pose.translate(0.0F, -GRIP_Y, -GRIP_Z);
		}
	}

	/**
	 * 雙手握: points the other arm at the weapon hand, so both hands stay on the grip however
	 * the weapon arm moves. Solved in the model's root space.
	 */
	public static void grip(final HumanoidModel<?> model, final ModelPart arm, final ModelPart other, final int side, final float w) {
		// the weapon hand: the end of the arm, turned by the arm's rotation (applied x, y, z)
		float hx = -side * 1.0F;
		float hy = HAND_REACH;
		float hz = 0.0F;
		float cx = Mth.cos(arm.xRot);
		float sx = Mth.sin(arm.xRot);
		float y1 = hy * cx - hz * sx;
		float z1 = hy * sx + hz * cx;
		float cy = Mth.cos(arm.yRot);
		float sy = Mth.sin(arm.yRot);
		float x2 = hx * cy + z1 * sy;
		float z2 = -hx * sy + z1 * cy;
		float cz = Mth.cos(arm.zRot);
		float sz = Mth.sin(arm.zRot);
		float x3 = x2 * cz - y1 * sz;
		float y3 = x2 * sz + y1 * cz;
		// the other hand closes over the weapon hand
		float dx = arm.x + x3 - other.x;
		float dy = arm.y + y3 - other.y;
		float dz = arm.z + z2 - other.z;
		float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
		if (length < 1.0E-3F) {
			return;
		}
		float pitch = -(float) Math.acos(Mth.clamp(dy / length, -1.0F, 1.0F));
		float yaw = Math.abs(Mth.sin(pitch)) < 1.0E-3F ? other.yRot : (float) Mth.atan2(-dx, -dz);
		other.xRot = Mth.lerp(w, other.xRot, pitch);
		other.yRot = Mth.lerp(w, other.yRot, yaw);
		other.zRot = Mth.lerp(w, other.zRot, 0.0F);
	}
}
