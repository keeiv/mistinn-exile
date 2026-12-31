package life.shizune.mistinn.wits;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.LivingBeast;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * What a beast's body strikes, and when: a tooth, a paw or a length of tail followed through the world from one step of the
 * body to the next, and whoever is where it goes.
 */
public abstract class Sweep {
	/** How high above the ground a fall is still felt. */
	private static final double FELT_UP = 1.4;
	/** Whoever it has struck is let get up: nothing of its body strikes them again within this many ticks. A beast is let get nothing. */
	private static final int SPARED = 16;
	/** How much of a throw something its own size is moved by. */
	private static final double BUDGES = 0.3;

	private final LivingBeast beast;
	private Vec3[] was = new Vec3[8];
	private final Set<UUID> struck = new HashSet<>();
	private final Map<UUID, Long> spared = new HashMap<>();
	private int seen = -1;
	private int swinging = -1;
	private int fell;

	protected Sweep(final LivingBeast beast) {
		this.beast = beast;
	}

	/** What it is doing. */
	protected abstract Act doing();

	/** Whether what it does is anything to this one. */
	protected abstract boolean harms(LivingEntity victim);

	/** Whether what this bone is part of has been broken off it. */
	protected abstract boolean lacks(String bone);

	/** How much more there is in what it does now than there commonly is. */
	protected abstract float weighs();

	/** Strikes somebody as hard as this, from here; whether they were hurt. A weight {@code felt} through the ground is no blow, and is not to be turned aside as one. */
	protected abstract boolean strikes(ServerLevel level, LivingEntity victim, float harm, Vec3 from, boolean felt);

	/** A weight of its has just come down here. */
	protected abstract void came(ServerLevel level, Vec3 at);

	/** Something of its has hurt somebody. */
	protected abstract void harmed(LivingEntity victim);

	/** One step of the body has gone by. */
	public final void step(final ServerLevel level, final Body now) {
		Act act = this.doing();
		if (this.beast.times() != this.seen) {
			this.seen = this.beast.times();
			this.swinging = -1;
			this.fell = 0;
			this.anew();
		}
		float moment = now.playing.moment();
		List<Strike.Fall> falls = act.falls();
		if (this.fell < falls.size() && moment >= falls.get(this.fell).at()) {
			Strike.Fall fall = falls.get(this.fell++);
			this.struck.clear();
			Vec3 at = this.where(now, fall.under());
			Vec3 down = new Vec3(at.x, this.beast.getY() - this.beast.high(), at.z);
			this.lands(level, down, fall.reach() * this.weighs(), fall.harm() * this.weighs());
			this.came(level, down);
		}
		List<Strike.Swing> swings = act.swings();
		for (int i = 0; i < swings.size(); i++) {
			Strike.Swing swing = swings.get(i);
			if (moment < swing.from() || moment > swing.to()) {
				continue;
			}
			if (this.swinging != i) {
				this.swinging = i;
				this.anew();
			}
			this.sweep(level, now, swing);
		}
	}

	private void anew() {
		this.struck.clear();
		Arrays.fill(this.was, null);
	}

	private void sweep(final ServerLevel level, final Body now, final Strike.Swing swing) {
		float scale = this.beast.getScale();
		if (this.was.length < swing.with().length) {
			this.was = Arrays.copyOf(this.was, swing.with().length);
		}
		for (int i = 0; i < swing.with().length; i++) {
			Strike.Hard hard = swing.with()[i];
			if (this.lacks(hard.bone())) {
				continue;
			}
			Vec3 at = this.where(now, hard);
			Vec3 from = this.was[i] == null ? at : this.was[i];
			this.was[i] = at;
			double thick = hard.thick() * scale;
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, at).inflate(thick), this::harms)) {
				if (!this.struck.contains(victim.getUUID()) && reaches(victim.getBoundingBox(), from, at, thick)) {
					this.struck.add(victim.getUUID());
					if (!this.spares(victim) && this.strikes(level, victim, swing.harm() * this.weighs(), at, false)) {
						this.throwsAside(victim, this.thrown(at.subtract(from), swing.throwing(), swing.lifting()));
					}
				}
			}
		}
	}

	/** A weight of its comes down here, and is felt through the ground. */
	private void lands(final ServerLevel level, final Vec3 at, final float reach, final float harm) {
		float wide = reach * this.beast.getScale();
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(wide + 1.0), this::harms)) {
			float felt = felt(victim, at, wide);
			if (felt > 0.0F && !this.spares(victim) && this.strikes(level, victim, harm * felt, at, true)) {
				Vec3 away = victim.position().subtract(at).multiply(1.0, 0.0, 1.0);
				away = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize().scale(0.5 * felt);
				this.throwsAside(victim, away.add(0.0, 0.32 * felt, 0.0));
			}
		}
	}

	private boolean spares(final LivingEntity victim) {
		return this.spared.getOrDefault(victim.getUUID(), Long.MIN_VALUE) > this.beast.level().getGameTime();
	}

	private void throwsAside(final LivingEntity victim, final Vec3 thrown) {
		boolean large = victim instanceof GreatBeast;
		if (!large) {
			this.spared.put(victim.getUUID(), this.beast.level().getGameTime() + SPARED);
		}
		double much = large ? BUDGES : 1.0;
		victim.push(thrown.x * much, thrown.y * much, thrown.z * much);
		victim.syncVelocity = true;
		this.harmed(victim);
	}

	private Vec3 where(final Body now, final Strike.Hard hard) {
		return this.beast.where(now.pose.bones.find(hard.bone()), new Vector3f(hard.x(), hard.y(), hard.z()));
	}

	/** Thrown the way the blow was going, or away from its front if it was going nowhere. */
	private Vec3 thrown(final Vec3 way, final float throwing, final float lifting) {
		Vec3 flat = way.multiply(1.0, 0.0, 1.0);
		if (flat.lengthSqr() < 1.0E-5) {
			float yaw = this.beast.getYRot() * Mth.DEG_TO_RAD;
			flat = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
		}
		return flat.normalize().scale(throwing).add(0.0, lifting, 0.0);
	}

	/** Whether something this thick, going from here to there, meets a body. */
	public static boolean reaches(final AABB box, final Vec3 from, final Vec3 to, final double thick) {
		int steps = Math.max(4, (int) Math.ceil(from.distanceTo(to) / Math.max(0.3, thick * 0.7)));
		for (int i = 0; i <= steps; i++) {
			if (box.distanceToSqr(from.lerp(to, i / (double) steps)) <= thick * thick) {
				return true;
			}
		}
		return false;
	}

	/** How hard a weight that fell here is felt by someone, 0 for not at all: they may be off the ground, or too far. */
	private static float felt(final LivingEntity victim, final Vec3 at, final double reach) {
		double away = Math.max(0.0, victim.position().subtract(at).horizontalDistance() - victim.getBbWidth() * 0.5);
		if (away > reach || victim.getY() - at.y > FELT_UP || !victim.onGround() && away > 1.6) {
			return 0.0F;
		}
		return (float) (1.0 - 0.6 * away / reach);
	}
}
