package life.shizune.mistinn.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.client.edge.SharpenPose;
import life.shizune.mistinn.client.trap.SetPose;
import life.shizune.mistinn.medical.Treatment;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * The first-person view follows the swing a little: it leans into the strike and is carried
 * a few degrees past it by the follow-through (each clip's {@code camera} tracks), and a blow
 * that lands knocks it once, at the moment the weapon meets the target. Rolls and dives add
 * their own motion.
 * Hunters can turn the swing motion off; the setting is kept in the config folder.
 */
public final class CameraSwing {
	/** Time of the last hit, for the jolt. */
	private static long hitAt = Long.MIN_VALUE;
	/** Whether the coming jolt is a heavy blow's. */
	private static boolean heavyHit;
	/** How strong the local hunter's last blow was when it was swung (the attack charge, 0 to 1). */
	private static float lastStrength = 1.0F;
	/** When the ground last shook nearby, and how hard (0 to 1). */
	private static long tremorAt = Long.MIN_VALUE;
	private static float tremor;
	/** How long a shake lasts, in seconds, and how far it throws the view at its hardest, in degrees. */
	public static final float TREMOR_TIME = 0.45F;
	public static final float TREMOR_DEGREES = 1.1F;
	/** When the hunter last took a heavy blow, how hard (0 to 1), and from which side (-1 left to 1 right). */
	private static long struckAt = Long.MIN_VALUE;
	private static float struck;
	private static float struckSide;
	/** How long the view takes to come back from a heavy blow taken, in seconds. */
	public static final float STRUCK_TIME = 0.4F;

	/** How much of a roll's nod is left with the camera's motion switched off. */
	private static final float NOD = 0.2F;

	private CameraSwing() {
	}

	public static boolean enabled() {
		return life.shizune.mistinn.client.ClientSettings.on(life.shizune.mistinn.client.ClientSettings.SWING_CAMERA);
	}

	public static void toggle() {
		life.shizune.mistinn.client.ClientSettings.set(life.shizune.mistinn.client.ClientSettings.SWING_CAMERA, !enabled());
	}

	/**
	 * Called when the local player's blow lands. The hit is dealt on the click, but the weapon
	 * only meets the target at the swing's contact beat: the jolt waits for it.
	 */
	public static void hit() {
		heavyHit = false;
		long delay = 0L;
		LocalPlayer player = Minecraft.getInstance().player;
		WeaponStyle style = player == null ? null : WeaponStyle.of(player.getMainHandItem());
		if (style != null) {
			float ticks = WeaponSwings.contact(style) * player.getMainHandItem().getAttackAnimation().duration();
			delay = (long) (ticks * 50_000_000L);
		}
		hitAt = System.nanoTime() + delay;
		HitStop.land(delay, player == null ? 1.0F : lastStrength);
	}

	/** Called just before the local hunter's blow is dealt, with its attack charge, for {@link HitStop}. */
	public static void strength(final float charge) {
		lastStrength = charge;
	}

	/** Called when the local player lets a heavy blow go: a harder jolt at its contact. */
	public static void heavy(final WeaponStyle style) {
		int ticks = life.shizune.mistinn.weapon.HeavyNumbers.shape(style, null).landTicks();
		hitAt = System.nanoTime() + ticks * 50_000_000L;
		heavyHit = true;
		HitStop.heavy(ticks * 50_000_000L);
	}

	/** A move of the local hunter's long sword comes down this many ticks from now: one with the whole body in it jolts the view as a heavy blow does. */
	public static void lands(final int ticks, final boolean whole) {
		if (whole) {
			hitAt = System.nanoTime() + ticks * 50_000_000L;
			heavyHit = true;
		}
		HitStop.cut(ticks * 50_000_000L, whole);
	}

	/** The local hunter's guard met a blow: a sharp jolt for a parry, a lighter one for a block. */
	public static void met(final boolean parried) {
		hitAt = System.nanoTime();
		heavyHit = parried;
	}

	/** A great blow landed nearby: the ground shakes under the hunter, harder the nearer it was (0 to 1). */
	public static void tremor(final float strength) {
		long now = System.nanoTime();
		float left = tremorLeft(now);
		// a shake still going is not cut short by a lighter one
		tremor = Math.max(strength, tremor * left);
		tremorAt = now;
	}

	/** The hunter took a heavy blow: the view is thrown back and away from it, harder the heavier (0 to 1). */
	public static void struck(final float strength, final float side) {
		struckAt = System.nanoTime();
		struck = strength;
		struckSide = side;
	}

	/** How much of the last blow taken is still in the view, 1 as it lands to 0 once the view is back (for tests). */
	public static float struckLeft() {
		float since = (System.nanoTime() - struckAt) / 1.0E9F;
		return since < 0.0F || since >= STRUCK_TIME ? 0.0F : (1.0F - since / STRUCK_TIME) * struck;
	}

	/** How much of the last shake is left, 1 at its start to 0 when it is over. */
	private static float tremorLeft(final long now) {
		float since = (now - tremorAt) / 1.0E9F;
		return since < 0.0F || since >= TREMOR_TIME ? 0.0F : 1.0F - since / TREMOR_TIME;
	}

	/** Whether the ground is shaking under the hunter now (for tests). */
	public static boolean shaking() {
		return tremorLeft(System.nanoTime()) > 0.0F && tremor > 0.0F;
	}

	/** A roll's turn of the view as it is shown: all of it, or for a hunter who has the camera's motion off a small nod and no tilt. */
	public static float[] calmed(final float[] turn, final boolean moving) {
		return moving ? turn : new float[] {0.0F, turn[1] * NOD, 0.0F};
	}

	/** Adds the swing and jolt to the view; called while vanilla tilts the view for damage. */
	public static void apply(final PoseStack pose, final float partialTicks) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || !mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		// rolls and dives move the view whatever the setting, as it is where the body goes; switched off, only by a nod
		float[] extra = calmed(life.shizune.mistinn.client.move.RollClient.viewOffsets(), enabled());
		// a slide takes the eye down near the floor
		float drop = life.shizune.mistinn.client.move.RollClient.viewDrop();
		if (drop > 0.0F) {
			pose.translate(0.0F, drop, 0.0F);
		}
		SharpenPose.eye(pose, player.getXRot());
		SetPose.eye(pose, player, player.getXRot());
		if (enabled()) {
			life.shizune.mistinn.client.view.ViewMotion.apply(pose, player, partialTicks);
		}
		float yaw = extra[0];
		float pitch = extra[1];
		float roll = extra[2];
		Blow swing = SwingChain.sample(player, partialTicks);
		if (enabled() && swing != null) {
			float[] sway = {0.0F, 0.0F, 0.0F};
			swing.camera(sway);
			yaw += sway[0];
			pitch += sway[1];
			roll += sway[2];
		}
		HeavyClient.Pose heavyPose = HeavyClient.sample(player, partialTicks);
		if (enabled() && heavyPose != null) {
			int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
			float[] sway = {0.0F, 0.0F, 0.0F};
			HeavyClient.camera(heavyPose, side, sway);
			yaw += sway[0];
			pitch += sway[1];
			roll += sway[2];
		}
		// a hunter at work on themself looks down at their hands (or throws their head back to swallow)
		life.shizune.mistinn.client.medical.TreatmentClient.Pose work = life.shizune.mistinn.client.medical.TreatmentClient.sample(player.getId());
		if (work != null && life.shizune.mistinn.client.view.OwnBody.active()) {
			float[] look = life.shizune.mistinn.client.medical.TreatmentClient.camera(work, player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1);
			// never past straight down or straight up, wherever they were looking
			if (work.treatment() == Treatment.SHARPEN) {
				look[0] = SharpenPose.look(work, player.getXRot());
			}
			pitch += Mth.clamp(look[0], -80.0F - player.getXRot(), 80.0F - player.getXRot());
			yaw += look[1];
		}
		float since = (System.nanoTime() - hitAt) / 1.0E9F;
		if (enabled() && since >= 0.0F && since < 0.25F) {
			// the blade bites: the view is knocked down once and settles, without ringing
			float k = 1.0F - since / 0.25F;
			float kick = Mth.sin(Math.min(since / 0.04F, 1.0F) * Mth.HALF_PI) * k * k;
			float strength = heavyHit ? 2.6F : 1.0F;
			pitch += 1.6F * kick * strength;
			roll += 0.6F * kick * strength;
		} else if (since >= 0.25F) {
			heavyHit = false;
		}
		float back = (System.nanoTime() - struckAt) / 1.0E9F;
		if (enabled() && back >= 0.0F && back < STRUCK_TIME) {
			// a heavy blow taken: the head is thrown back and aside, and comes back slower than it went
			float k = 1.0F - back / STRUCK_TIME;
			float kick = Mth.sin(Math.min(back / 0.05F, 1.0F) * Mth.HALF_PI) * k * k * struck * Minecraft.getInstance().options.damageTiltStrength().get().floatValue();
			pitch -= 3.2F * kick;
			roll += 2.4F * kick * struckSide;
		}
		float shake = tremorLeft(System.nanoTime());
		if (enabled() && shake > 0.0F) {
			// the ground shakes: a quick tremble, dying away (none with the swing motion turned off, less with screen effects turned down)
			float t = (System.nanoTime() - tremorAt) / 1.0E9F;
			float k = shake * shake * tremor * TREMOR_DEGREES * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
			pitch += Mth.sin(t * 61.0F) * k;
			roll += Mth.sin(t * 47.0F + 1.3F) * k * 0.7F;
		}
		if (yaw != 0.0F || pitch != 0.0F || roll != 0.0F) {
			pose.rotateDegrees(Axis.ZP, roll);
			pose.rotateDegrees(Axis.XP, pitch);
			pose.rotateDegrees(Axis.YP, yaw);
		}
	}
}
