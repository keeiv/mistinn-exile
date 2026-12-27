package life.shizune.mistinn.elite;

import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.enemy.StaggerService;
import net.minecraft.core.particles.TrailParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 同命: an elite tied by a red thread to an ordinary fighter near it. Most of what a blow does to the elite is done to the
 * one it is tied to instead. When that one dies the thread snaps: the elite is hurt by it, and rocked back long enough to
 * be struck, and is a while finding another.
 */
public final class SharedFate {
	/** How much of a blow the elite takes itself while it is tied. */
	public static final float KEPT = 0.35F;
	/** How far off it may tie itself to another, and how far the thread reaches before it lets go. */
	public static final double REACH = 10.0;
	public static final double LONGEST = 18.0;
	/** What the snapping takes of its whole life, and how long it is rocked for. */
	public static final float SNAP = 0.2F;
	public static final int ROCKED = 50;
	/** How long it is before it can tie itself to another, in ticks. */
	public static final int REST = 200;
	private static final int THREAD = 0xB3161B;

	private static final Map<Mob, Mob> TIED = new WeakHashMap<>();
	private static final Map<Mob, Long> FREE = new WeakHashMap<>();
	/** A blow is being passed on: what it does there is not passed on again. */
	private static boolean passing;

	private SharedFate() {
	}

	/** Whom this elite is tied to now, or null. */
	public static @Nullable Mob tied(final LivingEntity elite) {
		Mob other = elite instanceof Mob ? TIED.get(elite) : null;
		return other != null && other.isAlive() && other.level() == elite.level() ? other : null;
	}

	/** One that came into the world of itself with nobody by it brings one of its own kind along. */
	static void accompany(final ServerLevel level, final Mob elite) {
		if (EliteService.has(elite, Affix.FATEBOUND) && nearest(level, elite) == null) {
			elite.getType().spawn(level, elite.blockPosition(), EntitySpawnReason.REINFORCEMENT);
		}
	}

	/** What is left of a blow on this elite, the rest of it done to the one it is tied to. */
	public static float met(final LivingEntity elite, final DamageSource source, final float amount) {
		if (passing || amount <= 0.0F || source.getEntity() == null || !(elite.level() instanceof ServerLevel level)) {
			return amount;
		}
		Mob other = tied(elite);
		if (other == null || elite.isInvulnerableTo(level, source)) {
			return amount;
		}
		// one that comes on the heels of another is weighed against that one, so it is cut down alike but not passed on
		if (elite.damageCooldownTime > 10) {
			return amount * KEPT;
		}
		passing = true;
		try {
			other.damageCooldownTime = 0;
			other.hurtServer(level, source, amount * (1.0F - KEPT));
		} finally {
			passing = false;
		}
		thread(level, elite, other, 3);
		return amount * KEPT;
	}

	/** Every half second: the thread is drawn, a dead end of it snaps, and one with nobody looks for another. */
	static void tick(final ServerLevel level, final Mob elite) {
		if (!EliteService.has(elite, Affix.FATEBOUND)) {
			return;
		}
		Mob other = TIED.get(elite);
		if (other != null) {
			if (other.isDeadOrDying()) {
				snap(level, elite, other);
			} else if (other.isRemoved() || other.level() != level || other.distanceToSqr(elite) > LONGEST * LONGEST) {
				TIED.remove(elite);
			} else {
				thread(level, elite, other, 1);
			}
			return;
		}
		if (level.getGameTime() >= FREE.getOrDefault(elite, 0L)) {
			Mob found = nearest(level, elite);
			if (found != null) {
				TIED.put(elite, found);
				thread(level, elite, found, 3);
			}
		}
	}

	/** Its other end fell: whatever is tied to it feels that at once. */
	static void fell(final ServerLevel level, final LivingEntity dead) {
		for (Map.Entry<Mob, Mob> thread : Map.copyOf(TIED).entrySet()) {
			if (thread.getValue() == dead && thread.getKey().isAlive() && thread.getKey().level() == level) {
				snap(level, thread.getKey(), thread.getValue());
			}
		}
		if (dead instanceof Mob elite) {
			TIED.remove(elite);
		}
	}

	private static void snap(final ServerLevel level, final Mob elite, final Mob other) {
		TIED.remove(elite);
		FREE.put(elite, level.getGameTime() + REST);
		// it takes a share of its life, but never the last of it: that is for whoever cut the thread
		elite.setHealth(Math.max(1.0F, elite.getHealth() - elite.getMaxHealth() * SNAP));
		Vec3 away = elite.position().subtract(other.position()).multiply(1.0, 0.0, 1.0);
		StaggerService.stagger(elite, ROCKED, away.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : away.normalize());
		level.playSound(null, elite.getX(), elite.getY(0.6), elite.getZ(), SoundEvents.LEAD_BREAK, SoundSource.HOSTILE, 1.6F, 0.6F);
		level.playSound(null, elite.getX(), elite.getY(0.6), elite.getZ(), SoundEvents.CREAKING_ATTACK, SoundSource.HOSTILE, 0.8F, 0.6F);
		Vec3 heart = heart(elite);
		level.sendParticles(new TrailParticleOption(heart.add(0.0, -1.2, 0.0), THREAD, 14), heart.x, heart.y, heart.z, 24, 0.6, 0.4, 0.6, 0.0);
	}

	private static @Nullable Mob nearest(final ServerLevel level, final Mob elite) {
		return level.getEntitiesOfClass(Mob.class, elite.getBoundingBox().inflate(REACH), mob -> mob != elite && mob.isAlive() && EliteService.fights(mob)
				&& !EliteService.isElite(mob) && !mob.isBaby() && !TIED.containsValue(mob))
			.stream().min(Comparator.comparingDouble(elite::distanceToSqr)).orElse(null);
	}

	/** Red motes that run along the line from the elite's chest to the other's. */
	private static void thread(final ServerLevel level, final LivingEntity elite, final Mob other, final int thick) {
		Vec3 from = heart(elite);
		Vec3 to = heart(other);
		int steps = Math.max(3, (int) (from.distanceTo(to) * 3.0));
		for (int i = 0; i < steps; i++) {
			Vec3 at = from.lerp(to, i / (double) steps);
			level.sendParticles(new TrailParticleOption(from.lerp(to, (i + 2.2) / steps), THREAD, 12 + i % 3), at.x, at.y, at.z, thick, 0.03, 0.03, 0.03, 0.0);
		}
	}

	private static Vec3 heart(final LivingEntity body) {
		return body.position().add(0.0, body.getBbHeight() * 0.62, 0.0);
	}

	static void clear() {
		TIED.clear();
		FREE.clear();
	}
}
