package life.shizune.mistinn.dragon;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import life.shizune.mistinn.living.Body;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * What the white dragon's body strikes, and when. Nothing here is a circle drawn on the ground: a blow is a tooth, a foot
 * or a length of tail followed through the world from one step of the body to the next, and it strikes whoever is where it
 * goes. Only a weight let fall on the ground is felt around the place it falls.
 */
final class DragonBlows {
	/** One hard part of it: the bone it is on, where it lies at rest, and how thick it is. */
	private record Hard(String bone, float x, float y, float z, float thick) {
		Hard other() {
			String to = this.bone.endsWith("_l") ? this.bone.substring(0, this.bone.length() - 2) + "_r" : this.bone;
			return new Hard(to, -this.x, this.y, this.z, this.thick);
		}
	}

	/** A stretch of a move, in seconds, while these parts strike: this much harm, and how fast it throws whoever is hit. */
	private record Swing(float from, float to, float harm, float throwing, float lifting, Hard... with) {
		Swing other() {
			return new Swing(this.from, this.to, this.harm, this.throwing, this.lifting, Stream.of(this.with).map(Hard::other).toArray(Hard[]::new));
		}
	}

	/** A weight let fall at this moment of a move, on the ground under this part of it: how far it is felt, and how hard. */
	private record Fall(float at, float reach, float harm, Hard under) {
		Fall other() {
			return new Fall(this.at, this.reach, this.harm, this.under.other());
		}
	}

	private static final Hard MUZZLE = new Hard("head", 0.0F, 11.6F, 14.3F, 1.05F);
	private static final Hard CHEEK = new Hard("head", 0.0F, 11.7F, 12.7F, 1.1F);
	private static final Hard CHIN = new Hard("jaw", 0.0F, 11.2F, 13.4F, 0.9F);
	private static final Hard BROW = new Hard("head", 0.0F, 13.0F, 11.6F, 1.1F);
	private static final Hard CROWN = new Hard("head", 0.0F, 14.9F, 9.8F, 1.0F);
	private static final Hard CROWN_LEFT = new Hard("head", 2.0F, 14.4F, 9.8F, 0.9F);
	private static final Hard[] BITE = {MUZZLE, CHEEK, CHIN};
	private static final Hard[] HORNS = {MUZZLE, BROW, CROWN, CROWN_LEFT, CROWN_LEFT.other()};
	private static final Hard TOES = new Hard("toes1_l", 2.15F, 0.35F, 5.3F, 1.1F);
	private static final Hard HOOF = new Hard("hoof1_l", 2.15F, 0.5F, 3.7F, 1.0F);
	private static final Hard HAND = new Hard("hand_l", 2.1F, 1.3F, 3.6F, 0.8F);
	private static final Hard HIND_TOES = new Hard("toes2_l", 1.9F, 0.35F, -1.2F, 1.0F);
	private static final Hard HIND_HOOF = new Hard("hoof2_l", 1.9F, 0.5F, -2.9F, 1.0F);
	private static final Hard BREAST = new Hard("chest", 0.0F, 3.7F, 3.6F, 1.9F);
	private static final Hard UNDER = new Hard("back1", 0.0F, 3.8F, 0.0F, 1.9F);
	private static final Hard SHOULDER = new Hard("arm_l", 2.2F, 4.4F, 3.1F, 1.0F);
	private static final Hard THUMB = new Hard("thumb_l", 9.8F, 7.1F, 4.5F, 1.0F);
	private static final Hard WRIST = new Hard("wing3_l", 9.6F, 7.1F, 3.2F, 1.0F);
	private static final Hard ELBOW = new Hard("wing2_l", 6.6F, 7.1F, 2.0F, 1.0F);
	private static final Hard FINGER = new Hard("f1a_l", 12.0F, 7.1F, 3.0F, 0.9F);
	private static final Hard FINGERTIP = new Hard("f1b_l", 16.5F, 7.1F, 2.2F, 0.9F);
	private static final Hard[] WING = {THUMB, WRIST, ELBOW, FINGER, FINGERTIP};
	private static final Hard[] TAIL = {new Hard("tail6", 0.0F, 3.0F, -11.9F, 0.9F), new Hard("tail7", 0.0F, 2.8F, -13.3F, 0.85F), new Hard("tail8", 0.0F, 2.4F, -14.8F, 0.8F),
		new Hard("tail9", 0.0F, 2.1F, -16.2F, 0.75F), new Hard("tail10", 0.0F, 1.9F, -17.4F, 0.75F), new Hard("tail12", 0.0F, 1.4F, -19.4F, 0.8F),
		new Hard("ring", 0.0F, 1.2F, -21.0F, 0.95F), new Hard("ring", 0.0F, 1.2F, -22.4F, 0.95F)};

	private static final Map<DragonMove, List<Swing>> SWINGS = new EnumMap<>(DragonMove.class);
	private static final Map<DragonMove, List<Fall>> FALLS = new EnumMap<>(DragonMove.class);

	static {
		swings(DragonMove.BITES, new Swing(0.62F, 0.90F, 11.0F, 0.7F, 0.15F, BITE), new Swing(1.40F, 1.72F, 14.0F, 1.0F, 0.2F, BITE));
		swings(DragonMove.SIDE_BITE_LEFT, new Swing(0.86F, 1.16F, 14.0F, 1.1F, 0.2F, BITE));
		swings(DragonMove.LOOK_BACK_LEFT, new Swing(1.00F, 1.30F, 13.0F, 0.9F, 0.2F, BITE));
		swings(DragonMove.TOSS, new Swing(0.84F, 1.26F, 15.0F, 0.6F, 0.95F, HORNS));
		swings(DragonMove.CLAW_LEFT, new Swing(0.76F, 1.14F, 12.0F, 1.2F, 0.2F, TOES, HOOF, HAND));
		swings(DragonMove.KICK_LEFT, new Swing(0.74F, 1.06F, 14.0F, 1.6F, 0.35F, HIND_TOES, HIND_HOOF));
		swings(DragonMove.CHARGE, new Swing(1.28F, 3.15F, 18.0F, 1.7F, 0.45F, BROW, MUZZLE, CROWN_LEFT, CROWN_LEFT.other(), BREAST, SHOULDER, SHOULDER.other(), TOES, TOES.other()));
		swings(DragonMove.TAIL_ROUND_LEFT, new Swing(1.08F, 2.50F, 15.0F, 1.5F, 0.35F, TAIL));
		swings(DragonMove.TAIL_DOWN, new Swing(1.34F, 1.60F, 18.0F, 0.8F, 0.4F, TAIL));
		swings(DragonMove.WING_DRAG_LEFT, new Swing(1.18F, 2.02F, 15.0F, 1.5F, 0.35F, WING));
		swings(DragonMove.REAR_FALL, new Swing(1.92F, 2.24F, 21.0F, 1.0F, 0.3F, BREAST, UNDER, TOES, TOES.other(), HOOF, HOOF.other()));
		swings(DragonMove.BELLY, new Swing(1.04F, 1.32F, 17.0F, 0.6F, 0.1F, BREAST, UNDER, new Hard("pelvis", 0.0F, 4.0F, -3.0F, 1.8F)));
		swings(DragonMove.BOW, new Swing(4.62F, 5.50F, 14.0F, 1.4F, 0.35F, TAIL));
		swings(DragonMove.BOW_CLAWS, new Swing(4.62F, 5.50F, 14.0F, 1.4F, 0.35F, TAIL));
		swings(DragonMove.GATE, new Swing(1.48F, 2.30F, 19.0F, 0.8F, 0.3F, THUMB, WRIST, ELBOW, FINGER, FINGERTIP, THUMB.other(), WRIST.other(), ELBOW.other(), FINGER.other(),
			FINGERTIP.other()));
		swings(DragonMove.SWOOP, new Swing(1.40F, 2.95F, 17.0F, 1.6F, 0.5F, MUZZLE, BREAST, TOES, TOES.other(), HOOF, HOOF.other()));
		swings(DragonMove.DROP, new Swing(1.55F, 1.96F, 20.0F, 1.0F, 0.3F, BREAST, UNDER, TOES, TOES.other()));
		falls(DragonMove.STAMP_LEFT, new Fall(0.90F, 4.4F, 8.0F, TOES), new Fall(1.50F, 4.4F, 8.0F, TOES.other()), new Fall(2.00F, 5.2F, 11.0F, TOES));
		falls(DragonMove.BELLY, new Fall(1.26F, 6.5F, 11.0F, UNDER));
		falls(DragonMove.REAR_FALL, new Fall(2.16F, 8.0F, 13.0F, BREAST));
		falls(DragonMove.TAIL_DOWN, new Fall(1.54F, 4.2F, 10.0F, TAIL[6]));
		falls(DragonMove.DROP, new Fall(1.88F, 7.5F, 13.0F, BREAST));
	}

	/** What no blow of its has thrown further than, and how high above the ground a fall is still felt. */
	private static final double FELT_UP = 1.4;

	private final WhiteDragon dragon;
	private final Vec3[] was = new Vec3[24];
	private final Set<UUID> struck = new HashSet<>();
	private int seen = -1;
	private int swinging = -1;
	private int fell;

	DragonBlows(final WhiteDragon dragon) {
		this.dragon = dragon;
	}

	private static void swings(final DragonMove move, final Swing... swings) {
		SWINGS.put(move, List.of(swings));
		if (move.other() != move) {
			SWINGS.put(move.other(), Stream.of(swings).map(Swing::other).toList());
		}
	}

	private static void falls(final DragonMove move, final Fall... falls) {
		FALLS.put(move, List.of(falls));
		if (move.other() != move) {
			FALLS.put(move.other(), Stream.of(falls).map(Fall::other).toList());
		}
	}

	/** Whether what the dragon does is anything to this one: the living, but for it, its lamps and whoever is only watching. */
	static boolean harms(final LivingEntity victim) {
		return victim.isAlive() && !(victim instanceof WhiteDragon) && !(victim instanceof GhostFire) && !(victim instanceof ArmorStand) && !victim.isInvulnerable()
			&& !(victim instanceof Player player && (player.isCreative() || player.isSpectator()));
	}

	/** When in a move the first and the last of its blows are, in seconds; null for a move that strikes nobody by itself. */
	static float @Nullable [] when(final DragonMove move) {
		float from = Float.MAX_VALUE;
		float to = 0.0F;
		for (Swing swing : SWINGS.getOrDefault(move, List.of())) {
			from = Math.min(from, swing.from);
			to = Math.max(to, swing.to);
		}
		for (Fall fall : FALLS.getOrDefault(move, List.of())) {
			from = Math.min(from, fall.at);
			to = Math.max(to, fall.at);
		}
		return to == 0.0F ? null : new float[] {from, to};
	}

	/** The harm of the worst blow in a move. */
	static float worst(final DragonMove move) {
		float worst = 0.0F;
		for (Swing swing : SWINGS.getOrDefault(move, List.of())) {
			worst = Math.max(worst, swing.harm);
		}
		for (Fall fall : FALLS.getOrDefault(move, List.of())) {
			worst = Math.max(worst, fall.harm);
		}
		return worst;
	}

	/** One step of the body has gone by. */
	void step(final ServerLevel level, final Body now) {
		DragonMove move = this.dragon.doing();
		if (this.dragon.times() != this.seen) {
			this.seen = this.dragon.times();
			this.swinging = -1;
			this.fell = 0;
			this.struck.clear();
			Arrays.fill(this.was, null);
		}
		float moment = now.playing.moment();
		List<Fall> falls = FALLS.getOrDefault(move, List.of());
		if (this.fell < falls.size() && moment >= falls.get(this.fell).at) {
			Fall fall = falls.get(this.fell++);
			this.struck.clear();
			Vec3 at = this.where(now, fall.under);
			this.dragon.lands(level, new Vec3(at.x, this.dragon.getY(), at.z), fall.reach, fall.harm);
		}
		List<Swing> swings = SWINGS.getOrDefault(move, List.of());
		for (int i = 0; i < swings.size(); i++) {
			Swing swing = swings.get(i);
			if (moment < swing.from || moment > swing.to) {
				continue;
			}
			if (this.swinging != i) {
				this.swinging = i;
				this.struck.clear();
				Arrays.fill(this.was, null);
			}
			this.sweep(level, now, swing);
		}
	}

	private void sweep(final ServerLevel level, final Body now, final Swing swing) {
		float scale = this.dragon.getScale();
		for (int i = 0; i < swing.with.length; i++) {
			Hard hard = swing.with[i];
			Vec3 at = this.where(now, hard);
			Vec3 from = this.was[i] == null ? at : this.was[i];
			this.was[i] = at;
			double thick = hard.thick * scale;
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, at).inflate(thick), DragonBlows::harms)) {
				if (!this.struck.contains(victim.getUUID()) && reaches(victim.getBoundingBox(), from, at, thick)) {
					this.struck.add(victim.getUUID());
					this.dragon.lay(level, victim, swing.harm, at, this.thrown(at.subtract(from), swing.throwing, swing.lifting));
				}
			}
		}
	}

	private Vec3 where(final Body now, final Hard hard) {
		return this.dragon.where(now.pose.bones.find(hard.bone), new Vector3f(hard.x, hard.y, hard.z));
	}

	/** Thrown the way the blow was going, or away from its front if it was going nowhere. */
	private Vec3 thrown(final Vec3 way, final float throwing, final float lifting) {
		Vec3 flat = way.multiply(1.0, 0.0, 1.0);
		if (flat.lengthSqr() < 1.0E-5) {
			float yaw = this.dragon.getYRot() * Mth.DEG_TO_RAD;
			flat = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
		}
		return flat.normalize().scale(throwing).add(0.0, lifting, 0.0);
	}

	/** Whether something this thick, going from here to there, meets a body. */
	static boolean reaches(final AABB box, final Vec3 from, final Vec3 to, final double thick) {
		for (int i = 0; i <= 4; i++) {
			if (box.distanceToSqr(from.lerp(to, i / 4.0)) <= thick * thick) {
				return true;
			}
		}
		return false;
	}

	/** How hard a weight that fell here is felt by someone, 0 for not at all: they may be off the ground, or too far. */
	static float felt(final LivingEntity victim, final Vec3 at, final double reach) {
		double away = Math.max(0.0, victim.position().subtract(at).horizontalDistance() - victim.getBbWidth() * 0.5);
		if (away > reach || victim.getY() - at.y > FELT_UP || !victim.onGround() && away > 1.6) {
			return 0.0F;
		}
		return (float) (1.0 - 0.6 * away / reach);
	}
}
