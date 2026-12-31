package life.shizune.mistinn.living;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What is seen of a beast that has been set alight: small flames, wherever there is any of it. */
final class Smoulder {
	/** How many there are to a part of it, every other tick, the first of them smoke. */
	private static final int MANY = 5;

	private Smoulder() {
	}

	static void on(final LivingBeast beast) {
		if (beast.tickCount % 2 != 0 || !beast.isOnFire() || beast.isInvisible()) {
			return;
		}
		RandomSource random = beast.getRandom();
		List<AABB> all = beast.spread();
		AABB part = all.get(random.nextInt(all.size()));
		for (int i = 0; i < MANY; i++) {
			Vec3 at = part.getCenter().add((random.nextDouble() - 0.5) * part.getXsize(), part.getYsize() * random.nextDouble() * 0.5, (random.nextDouble() - 0.5) * part.getZsize());
			beast.level().addParticle(i == 0 ? ParticleTypes.SMOKE : ParticleTypes.FLAME, at.x, at.y, at.z, 0.0, 0.03, 0.0);
		}
	}
}
