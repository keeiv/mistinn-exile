package life.shizune.mistinn.thorn;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.living.Body;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * What the thorncrown's body strikes, and when: a tooth, a paw or a length of tail followed through the world from one step
 * of the body to the next, and whoever is where it goes. Other beasts are nothing apart: it strikes those as well, and harder.
 */
final class ThornBlows {
	/** How high above the ground a fall is still felt. */
	private static final double FELT_UP = 1.4;
	/** Whoever it has struck is let get up: nothing of its body strikes them again within this many ticks. A beast is let get nothing. */
	private static final int SPARED = 16;
	/** How much harder it strikes a beast than a hunter: it has done this to every kind there is. */
	static final float BUTCHERS = 2.4F;

	private final Thorncrown crown;
	private final Vec3[] was = new Vec3[32];
	private final Set<UUID> struck = new HashSet<>();
	private final Map<UUID, Long> spared = new HashMap<>();
	private int seen = -1;
	private int swinging = -1;
	private int fell;

	ThornBlows(final Thorncrown crown) {
		this.crown = crown;
	}

	/** Whether what it does is anything to this one: the living, but for itself and whoever is only watching. */
	static boolean harms(final LivingEntity victim) {
		return victim.isAlive() && !(victim instanceof Thorncrown) && !(victim instanceof ThornStake) && !(victim instanceof ArmorStand) && !victim.isInvulnerable()
			&& !(victim instanceof Player player && (player.isCreative() || player.isSpectator()));
	}

	/** One step of the body has gone by. */
	void step(final ServerLevel level, final Body now) {
		ThornMove move = this.crown.doing();
		if (this.crown.times() != this.seen) {
			this.seen = this.crown.times();
			this.swinging = -1;
			this.fell = 0;
			this.struck.clear();
			Arrays.fill(this.was, null);
		}
		float moment = now.playing.moment();
		List<ThornStrikes.Fall> falls = ThornStrikes.falls(move);
		if (this.fell < falls.size() && moment >= falls.get(this.fell).at()) {
			ThornStrikes.Fall fall = falls.get(this.fell++);
			this.struck.clear();
			Vec3 at = this.where(now, fall.under());
			Vec3 down = new Vec3(at.x, this.crown.getY() - this.crown.high(), at.z);
			float much = this.crown.will().weighs(move);
			this.lands(level, down, fall.reach() * much, fall.harm() * much);
			this.crown.came(level, move, down);
		}
		List<ThornStrikes.Swing> swings = ThornStrikes.swings(move);
		for (int i = 0; i < swings.size(); i++) {
			ThornStrikes.Swing swing = swings.get(i);
			if (moment < swing.from() || moment > swing.to()) {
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

	private void sweep(final ServerLevel level, final Body now, final ThornStrikes.Swing swing) {
		float scale = this.crown.getScale();
		float much = this.crown.will().weighs(this.crown.doing());
		for (int i = 0; i < swing.with().length; i++) {
			ThornStrikes.Hard hard = swing.with()[i];
			if (this.crown.lacks(hard.bone())) {
				continue;
			}
			Vec3 at = this.where(now, hard);
			Vec3 from = this.was[i] == null ? at : this.was[i];
			this.was[i] = at;
			double thick = hard.thick() * scale;
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, at).inflate(thick), ThornBlows::harms)) {
				if (!this.struck.contains(victim.getUUID()) && reaches(victim.getBoundingBox(), from, at, thick)) {
					this.struck.add(victim.getUUID());
					this.lay(level, victim, swing.harm() * much, at, this.thrown(at.subtract(from), swing.throwing(), swing.lifting()));
				}
			}
		}
	}

	/** Lays a blow of its body on somebody, given from here. */
	private void lay(final ServerLevel level, final LivingEntity victim, final float harm, final Vec3 from, final Vec3 thrown) {
		if (!this.spares(victim) && this.crown.strikes(level, victim, harm, from)) {
			this.struckOnce(victim, thrown);
		}
	}

	/** A weight of its comes down here, and is felt through the ground. */
	private void lands(final ServerLevel level, final Vec3 at, final float reach, final float harm) {
		float wide = reach * this.crown.getScale();
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(wide + 1.0), ThornBlows::harms)) {
			float felt = felt(victim, at, wide);
			if (felt > 0.0F && !this.spares(victim) && this.crown.crushes(level, victim, harm * felt, at)) {
				Vec3 away = victim.position().subtract(at).multiply(1.0, 0.0, 1.0);
				away = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize().scale(0.5 * felt);
				this.struckOnce(victim, away.add(0.0, 0.32 * felt, 0.0));
			}
		}
	}

	private boolean spares(final LivingEntity victim) {
		return this.spared.getOrDefault(victim.getUUID(), Long.MIN_VALUE) > this.crown.level().getGameTime();
	}

	private void struckOnce(final LivingEntity victim, final Vec3 thrown) {
		boolean beast = victim instanceof GreatBeast;
		if (!beast) {
			this.spared.put(victim.getUUID(), this.crown.level().getGameTime() + SPARED);
		}
		// something its own size is moved, and no more than that
		double much = beast ? 0.3 : 1.0;
		victim.push(thrown.x * much, thrown.y * much, thrown.z * much);
		victim.syncVelocity = true;
		this.crown.harmed(victim);
	}

	private Vec3 where(final Body now, final ThornStrikes.Hard hard) {
		return this.crown.where(now.pose.bones.find(hard.bone()), new Vector3f(hard.x(), hard.y(), hard.z()));
	}

	/** Thrown the way the blow was going, or away from its front if it was going nowhere. */
	private Vec3 thrown(final Vec3 way, final float throwing, final float lifting) {
		Vec3 flat = way.multiply(1.0, 0.0, 1.0);
		if (flat.lengthSqr() < 1.0E-5) {
			float yaw = this.crown.getYRot() * Mth.DEG_TO_RAD;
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
