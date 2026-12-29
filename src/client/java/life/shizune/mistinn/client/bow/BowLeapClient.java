package life.shizune.mistinn.client.bow;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.skytow.SkytowClient;
import life.shizune.mistinn.path.Floored;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.bow.BowDraw;
import life.shizune.mistinn.weapon.bow.BowLeap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The client half of a leap on the silk with a bow drawn ({@link BowLeap}): it moves the hunter and asks the server for
 * it, and gives every body seen going up its legs. They are snatched up and trail after the hips, hang one before the
 * other while the arms work, and take the ground on one knee.
 */
public final class BowLeapClient {
	/** How far along it is, in ticks, and how long since the ground, or below 0 while there is none. */
	public record Pose(float ticks, float landed) {
		/** How much of the legs' pose shows. */
		float air() {
			return ease(this.ticks / 2.5F) * (this.landed < 0.0F ? 1.0F : 1.0F - ease(this.landed / 1.5F));
		}

		/** The jerk of the silk taking the weight: gone again as they hang from it. */
		float jerk() {
			return this.landed >= 0.0F ? 0.0F : ease(this.ticks / 1.5F) * (1.0F - ease((this.ticks - 3.0F) / 9.0F));
		}

		/** Down on the knee: quickly down, slowly up again. */
		float knee() {
			return this.landed < 0.0F ? 0.0F : ease((this.landed + 0.4F) / 2.0F) * (1.0F - ease((this.landed - 3.0F) / (BowLeap.LANDING - 2.0F)));
		}

		private static float ease(final float x) {
			float in = Mth.clamp(x, 0.0F, 1.0F);
			return in * in * (3.0F - 2.0F * in);
		}
	}

	/** One seen: when it began, and when the ground came, or 0. */
	private static final class Anim {
		private final long start = System.nanoTime();
		private long down;
	}

	public static final RenderStateDataKey<Pose> KEY = RenderStateDataKey.create(() -> "mistinn:bow_leap");
	/** Off the ground, in blocks a tick, and along it with a movement key held; without one, a little back. */
	private static final double UP = 1.08;
	private static final double ALONG = 0.34;
	private static final double BACK = -0.12;
	/** How slowly they sink while there is an arrow left to loose, in blocks a tick, and for how long the silk bears it. */
	private static final double SINK = -0.07;
	private static final int BORNE = 22;
	/** How far up the bug bites, and for how many ticks the silk is taut. */
	private static final double ANCHOR = 9.0;
	private static final int TAUT = 11;
	/** The legs on the knee, apart as far as they go, in radians; from the hip to the sole, in blocks, as a hunter is drawn. */
	private static final float KNEEL = 0.95F;
	private static final float LEG = 0.75F * 0.9375F;
	private static final float EYE_DROP = 0.16F;
	private static final long LONGEST = 10_000_000_000L;
	/** For stills only: when set, every leap is drawn frozen like this. */
	public static @Nullable Pose preview;

	private static final Map<Integer, Anim> ANIMS = new HashMap<>();
	private static @Nullable LocalPlayer whose;
	private static int borne;
	private static int kneeling;

	private BowLeapClient() {
	}

	public static @Nullable Pose sample(final Entity body) {
		Anim anim = ANIMS.get(body.getId());
		if (anim == null) {
			return null;
		}
		if (preview != null) {
			return preview;
		}
		long now = System.nanoTime();
		float ticks = (now - anim.start) / 50_000_000.0F;
		if (anim.down == 0L && ticks > 5.0F && body.onGround()) {
			anim.down = now;
		}
		float landed = anim.down == 0L ? -1.0F : (now - anim.down) / 50_000_000.0F;
		if (landed > BowLeap.LANDING + 1.0F || now - anim.start > LONGEST || body.isPassenger() || body.isInWater()) {
			ANIMS.remove(body.getId());
			return null;
		}
		return new Pose(ticks, landed);
	}

	/** Somebody else went up. */
	public static void received(final BowLeap.ShownPayload payload) {
		show(payload.entity());
	}

	private static void show(final int id) {
		ANIMS.put(id, new Anim());
		Minecraft mc = Minecraft.getInstance();
		Entity body = mc.level == null ? null : mc.level.getEntity(id);
		if (body != null) {
			SkytowClient.lifted(id, body.position().add(0.0, ANCHOR, 0.0), TAUT);
		}
	}

	/** The bug's key with a hunting bow drawn, on the ground; whether it was meant for this. */
	public static boolean leap(final LocalPlayer hunter, final Skytow bugs) {
		if (!BowDraw.drawing(hunter) || !hunter.onGround()) {
			return false;
		}
		if (bugs.ready() <= 0) {
			hunter.sendOverlayMessage(Component.translatable("message.mistinn.skytow.away"));
			return true;
		}
		if (!BowLeap.able(hunter)) {
			hunter.sendOverlayMessage(Component.translatable("message.mistinn.no_stamina"));
			return true;
		}
		Vec2 move = hunter.input.getMoveVector();
		Vec3 along = move.lengthSquared() < 1.0E-4F ? Vec3.directionFromRotation(0.0F, hunter.getYRot()).scale(BACK)
			: Vec3.directionFromRotation(0.0F, hunter.getYRot() + (float) Math.toDegrees(Math.atan2(-move.x, move.y))).scale(ALONG);
		hunter.setDeltaMovement(along.x, UP, along.z);
		hunter.setSprinting(false);
		borne = BORNE;
		ClientPlayNetworking.send(new BowLeap.AskPayload());
		BowLeap.begin(hunter);
		show(hunter.getId());
		return true;
	}

	/** Every client tick. */
	public static void tick(final Minecraft mc) {
		LocalPlayer hunter = mc.player;
		if (hunter != whose) {
			whose = hunter;
			kneeling = 0;
			ANIMS.clear();
			BowLeap.forget();
		}
		if (hunter == null) {
			return;
		}
		if (BowLeap.tick(hunter)) {
			kneeling = BowLeap.LANDING;
		}
		Vec3 motion = hunter.getDeltaMovement();
		if (hunter.isShiftKeyDown()) {
			// let go of
			borne = 0;
		}
		if (BowLeap.aloft(hunter) && !BowLeap.spent(hunter) && borne > 0 && motion.y < SINK) {
			borne--;
			hunter.setDeltaMovement(motion.x * 0.9, SINK, motion.z * 0.9);
		} else if (kneeling > 0) {
			kneeling--;
			if (hunter.onGround() && !Floored.bound(hunter) && !HeavyService.clientBusy.getAsBoolean()) {
				hunter.setDeltaMovement(motion.x * 0.35, motion.y, motion.z * 0.35);
				hunter.setSprinting(false);
			}
		}
	}

	/** The legs: trailing as they are snatched up, one before the other as they hang, far apart on the knee. */
	public static void limbs(final Pose leap, final HumanoidModel<?> model) {
		float air = leap.air();
		float jerk = leap.jerk();
		float sway = 0.05F * Mth.sin(leap.ticks() * 0.22F);
		model.leftLeg.xRot = Mth.lerp(air, model.leftLeg.xRot, -0.5F + 0.75F * jerk + sway);
		model.rightLeg.xRot = Mth.lerp(air, model.rightLeg.xRot, 0.42F + 0.4F * jerk - sway);
		model.leftLeg.zRot = Mth.lerp(air, model.leftLeg.zRot, -0.07F);
		model.rightLeg.zRot = Mth.lerp(air, model.rightLeg.zRot, 0.07F);
		float knee = leap.knee();
		model.leftLeg.xRot = Mth.lerp(knee, model.leftLeg.xRot, -KNEEL);
		model.rightLeg.xRot = Mth.lerp(knee, model.rightLeg.xRot, KNEEL);
	}

	/** The whole body: how far it drops between the legs, in blocks, and how far it is thrown forward about the feet, in degrees. */
	public static float[] root(final Pose leap) {
		float knee = leap.knee();
		return new float[] {LEG * (1.0F - Mth.cos(KNEEL * knee)), 9.0F * leap.jerk() + 7.0F * knee};
	}

	/** Through their own eyes: how far the view drops as the ground takes them, in blocks. */
	public static float viewDrop() {
		LocalPlayer hunter = Minecraft.getInstance().player;
		Pose leap = hunter == null ? null : sample(hunter);
		return leap == null ? 0.0F : EYE_DROP * leap.knee();
	}
}
