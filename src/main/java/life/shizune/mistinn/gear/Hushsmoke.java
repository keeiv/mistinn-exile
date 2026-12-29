package life.shizune.mistinn.gear;

import life.shizune.mistinn.hunt.GreatBeast;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 昏睡煙丸: a ball of dried herbs with a fuse in it, thrown under a great beast's nose. It breaks into a low cloud that is
 * nothing to a hunter; a beast worn down far enough breathes it in, and with enough of it, and a trap about it, is taken.
 */
public final class Hushsmoke {
	/** How far its cloud reaches from where it broke, in blocks. */
	public static final double REACH = 2.5;
	private static final DustParticleOptions HAZE = new DustParticleOptions(0xA9B4E6, 1.8F);

	private Hushsmoke() {
	}

	/** One thrown by {@code thrower} breaks here. */
	public static void burst(final ServerLevel level, final Vec3 at, final @Nullable Entity thrower) {
		level.sendParticles(HAZE, at.x, at.y + 0.5, at.z, 70, 1.3, 0.6, 1.3, 0.0);
		level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.3, at.z, 16, 0.9, 0.3, 0.9, 0.01);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.9F, 0.8F);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
		for (GreatBeast beast : level.getEntitiesOfClass(GreatBeast.class, new AABB(at, at).inflate(REACH))) {
			beast.ailments().capture().breathe(level, thrower);
		}
	}
}
