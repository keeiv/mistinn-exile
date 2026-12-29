package life.shizune.mistinn.client.bow;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.path.Floored;
import life.shizune.mistinn.weapon.bow.BowDraw;
import life.shizune.mistinn.weapon.bow.BowStep;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The client half of a step aside with a hunting bow drawn ({@link BowStep}): it moves the hunter, asks the server for it,
 * and gives every body seen stepping its legs and its lean. The leading foot shoots out along the ground, the body drops
 * between the two and hangs back, then comes over the foot as it bites. The arms go on holding the bow.
 */
public final class BowStepClient {
	/** A step under way: how far through it is, and which way it goes. */
	public record Pose(float t, float yaw) {
		/** Out along the floor, held, and the feet drawn together again: 0 to 1. */
		float reach() {
			return ease(this.t / 0.28F) * (1.0F - ease((this.t - 0.5F) / 0.5F));
		}

		/** How the body hangs: behind the feet at first (below 0), then over them. */
		float hang() {
			return this.t < TURN ? -Mth.sin(this.t / TURN * Mth.PI) : OVER * Mth.sin((this.t - TURN) / (1.0F - TURN) * Mth.PI);
		}

		private static float ease(final float x) {
			float in = Mth.clamp(x, 0.0F, 1.0F);
			return in * in * (3.0F - 2.0F * in);
		}
	}

	private record Anim(long start, float yaw) {
	}

	public static final RenderStateDataKey<Pose> KEY = RenderStateDataKey.create(() -> "mistinn:bow_step");
	private static final float TURN = 0.45F;
	private static final float OVER = 0.55F;
	/** How far each leg goes out, in radians; the lean, in degrees, to the side and along the arrow, where it would spoil the aim. */
	private static final float SPREAD = 0.6F;
	private static final float LEAN = 11.0F;
	private static final float NOD = 5.0F;
	/** From the hip to the sole, in blocks, as a hunter is drawn. */
	private static final float LEG = 0.75F * 0.9375F;
	private static final float EYE_DROP = 0.035F;
	private static final float EYE_ROLL = 2.6F;

	/** For stills only: when 0 or more, every step is drawn frozen at this point. */
	public static float preview = -1.0F;

	private static final Map<Integer, Anim> ANIMS = new HashMap<>();
	private static @Nullable Vec3 push;
	private static int left;
	private static boolean stepped;

	private BowStepClient() {
	}

	public static @Nullable Pose sample(final int entity) {
		Anim anim = ANIMS.get(entity);
		if (anim == null) {
			return null;
		}
		float t = preview >= 0.0F ? preview : (System.nanoTime() - anim.start()) / 50_000_000.0F / BowStep.ANIM_TICKS;
		if (t >= 1.0F) {
			ANIMS.remove(entity);
			return null;
		}
		return new Pose(t, anim.yaw());
	}

	/** Somebody else stepped. */
	public static void received(final BowStep.ShownPayload payload) {
		ANIMS.put(payload.entity(), new Anim(System.nanoTime(), payload.yaw()));
	}

	/** The roll key with a hunting bow drawn; returns whether it was a step, and not the roll it is otherwise. */
	public static boolean step(final LocalPlayer hunter) {
		if (stepped || !BowStep.able(hunter)) {
			return false;
		}
		stepped = true;
		// the movement keys choose the way; with none held it is a step back
		Vec2 move = hunter.input.getMoveVector();
		float yaw = hunter.getYRot() + (move.lengthSquared() < 1.0E-4F ? 180.0F : (float) Math.toDegrees(Math.atan2(-move.x, move.y)));
		// the fading push carries it that far: the sum of 1 - i/n over n ticks is (n + 1) / 2
		push = Vec3.directionFromRotation(0.0F, yaw).scale(BowStep.reach(hunter) / ((BowStep.TICKS + 1) / 2.0));
		left = BowStep.TICKS;
		ANIMS.put(hunter.getId(), new Anim(System.nanoTime(), yaw));
		ClientPlayNetworking.send(new BowStep.AskPayload(yaw));
		BowStep.gain(hunter);
		return true;
	}

	/** Every client tick. */
	public static void tick(final Minecraft mc) {
		LocalPlayer hunter = mc.player;
		if (hunter == null || !BowDraw.drawing(hunter)) {
			stepped = false;
		}
		if (hunter == null || push == null || left <= 0 || Floored.bound(hunter)) {
			push = null;
			return;
		}
		double fade = left-- / (double) BowStep.TICKS;
		hunter.setDeltaMovement(push.x * fade, hunter.getDeltaMovement().y, push.z * fade);
	}

	/** The way it goes as the body has it: x to its right, z ahead of it. */
	private static Vector3f way(final Pose step, final float bodyRot) {
		float turn = (step.yaw() - bodyRot) * Mth.DEG_TO_RAD;
		return new Vector3f(Mth.sin(turn), 0.0F, Mth.cos(turn));
	}

	/** The legs: the one on the side it goes to leads (the left when it goes ahead, as it stands with a bow), the other is left behind. */
	public static void limbs(final Pose step, final HumanoidModel<?> model, final float bodyRot) {
		Vector3f way = way(step, bodyRot);
		boolean right = Math.abs(way.x) > 0.35F ? way.x > 0.0F : way.z < 0.0F;
		float reach = step.reach();
		float out = SPREAD * reach * (right ? 1.0F : -1.0F);
		model.rightLeg.xRot = Mth.lerp(reach, model.rightLeg.xRot, -out * way.z);
		model.leftLeg.xRot = Mth.lerp(reach, model.leftLeg.xRot, out * way.z);
		model.rightLeg.zRot = Mth.lerp(reach, model.rightLeg.zRot, out * way.x);
		model.leftLeg.zRot = Mth.lerp(reach, model.leftLeg.zRot, -out * way.x);
	}

	/** The whole body: how far it drops between the legs, in blocks, and its lean about the feet, in degrees about X and Z. */
	public static float[] root(final Pose step, final float bodyRot) {
		Vector3f way = way(step, bodyRot);
		return new float[] {LEG * (1.0F - Mth.cos(SPREAD * step.reach())), -NOD * step.hang() * way.z, -LEAN * step.hang() * way.x};
	}

	/** Through their own eyes: how far the view drops, in blocks. */
	public static float viewDrop() {
		LocalPlayer hunter = Minecraft.getInstance().player;
		Pose step = hunter == null ? null : sample(hunter.getId());
		return step == null ? 0.0F : EYE_DROP * step.reach();
	}

	/** And how far it tips the way they go, in degrees. */
	public static float viewRoll() {
		LocalPlayer hunter = Minecraft.getInstance().player;
		Pose step = hunter == null ? null : sample(hunter.getId());
		return step == null ? 0.0F : -EYE_ROLL * step.reach() * way(step, hunter.getYRot()).x;
	}
}
