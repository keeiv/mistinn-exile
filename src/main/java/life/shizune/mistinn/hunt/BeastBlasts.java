package life.shizune.mistinn.hunt;

import java.util.Iterator;
import java.util.List;
import life.shizune.mistinn.fix.Fleeting;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Blast powder a beast has left clinging to a hunter: it sputters for {@link #FUSE} ticks, then goes off where they stand
 * (harm and a shove, never a hole in the ground). Rolling in water or a second coat before it goes changes nothing; it
 * simply goes off.
 */
public final class BeastBlasts {
	/** How long the powder sputters before it goes off. */
	public static final int FUSE = 30;

	private record Fuse(ServerLevel level, LivingEntity victim, GreatBeast by, float damage, int at) {
	}

	private static final List<Fuse> LIT = Fleeting.inWorld();

	private BeastBlasts() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> tick());
	}

	/** Leaves powder on a victim that goes off for this much harm. One coat at a time. */
	public static void set(final ServerLevel level, final LivingEntity victim, final GreatBeast by, final float damage) {
		for (Fuse fuse : LIT) {
			if (fuse.victim() == victim) {
				return;
			}
		}
		LIT.add(new Fuse(level, victim, by, damage, victim.tickCount + FUSE));
	}

	/** Whether this victim has powder on them now (for the client game test). */
	public static boolean lit(final LivingEntity victim) {
		return LIT.stream().anyMatch(fuse -> fuse.victim() == victim);
	}

	private static void tick() {
		Iterator<Fuse> it = LIT.iterator();
		while (it.hasNext()) {
			Fuse fuse = it.next();
			LivingEntity victim = fuse.victim();
			if (!victim.isAlive() || victim.isRemoved()) {
				it.remove();
				continue;
			}
			if (victim.tickCount % 4 == 0) {
				fuse.level().sendParticles(ParticleTypes.SMALL_FLAME, victim.getX(), victim.getY() + victim.getBbHeight() * 0.6, victim.getZ(), 3, 0.3,
					0.4, 0.3, 0.01);
			}
			if (victim.tickCount >= fuse.at()) {
				it.remove();
				ServerLevel level = fuse.level();
				level.sendParticles(ParticleTypes.EXPLOSION, victim.getX(), victim.getY() + 1.0, victim.getZ(), 2, 0.4, 0.4, 0.4, 0.0);
				level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.6F, 0.9F);
				victim.hurtServer(level, level.damageSources().explosion(fuse.by(), fuse.by()), fuse.damage());
				victim.push(0.0, 0.5, 0.0);
				victim.syncVelocity = true;
			}
		}
	}
}
