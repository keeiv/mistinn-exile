package life.shizune.mistinn.hunt;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** What comes off a great beast that something has got into, seen on the client: the mist's dark smoke, or a frenzy's red. */
final class BeastAura {
	private static final DustParticleOptions EYES = new DustParticleOptions(0xE0202A, 1.2F);
	private static final DustParticleOptions BLOOD = new DustParticleOptions(0xB0121C, 1.6F);

	private BeastAura() {
	}

	static void tick(final GreatBeast beast) {
		int frenzy = Frenzy.of(beast);
		boolean bitten = beast.mark() == BeastMark.MISTBITTEN;
		if (beast.sleeping() || frenzy <= 0 && !bitten) {
			return;
		}
		double spread = beast.getBbWidth() * 0.6;
		if (bitten && beast.getRandom().nextInt(2) == 0) {
			beast.level().addParticle(ParticleTypes.LARGE_SMOKE, beast.getRandomX(spread), beast.getRandomY(), beast.getRandomZ(spread), 0.0, 0.02, 0.0);
		}
		// thicker the higher its level
		if (beast.getRandom().nextInt(Frenzy.MOST + 4) < frenzy + (frenzy > 0 ? 2 : 0)) {
			beast.level().addParticle(BLOOD, beast.getRandomX(spread), beast.getRandomY(), beast.getRandomZ(spread), 0.0, 0.03, 0.0);
		}
		if (beast.getRandom().nextInt(2) == 0) {
			// its eyes burn through it
			Vec3 eyes = beast.ahead(beast.length() * 0.45, beast.getBbHeight() / beast.size() * 0.8);
			beast.level().addParticle(EYES, eyes.x, eyes.y, eyes.z, 0.0, 0.0, 0.0);
		}
	}
}
