package life.shizune.mistinn.enemy;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * 水裡的血: a hunter who bleeds in the water clouds it. Whatever is in the water with them has the scent from much
 * further; whatever is on land has less of it, and hardly any once their head is under. The cloud hangs behind them as
 * they swim, for anyone to see where they went.
 */
public final class BloodInWater {
	/** How much further the scent goes through water, and how much of it is left to the creatures on land. */
	public static final double THROUGH_WATER = 1.75;
	public static final double ABOVE_WATER = 0.6;
	public static final double FROM_UNDER = 0.25;
	/** How often the water is clouded, in ticks. */
	private static final int CLOUDS_EVERY = 5;
	private static final int CLOUDS = 3;
	/** How far round themselves a hunter sees their own. */
	private static final double CLEAR = 1.15;
	/** Two shades of it, spread thin. */
	private static final DustParticleOptions DARK = new DustParticleOptions(0x5E1014, 1.9F);
	private static final DustParticleOptions THIN = new DustParticleOptions(0x8C3A36, 2.6F);
	/** Where each was when the water was last clouded, so that a swimmer leaves a trail and not beads. */
	private static final Map<UUID, Vec3> TRAIL = new HashMap<>();

	private BloodInWater() {
	}

	/** The scent of one bleeding in the water, given off to those in it and to those out of it; false for one on land. */
	public static boolean smell(final ServerPlayer hunter, final double radius) {
		if (!hunter.isInWater()) {
			return false;
		}
		NoiseService.smell(hunter.level(), hunter.position(), radius * THROUGH_WATER, mob -> mob.isInWater());
		NoiseService.smell(hunter.level(), hunter.position(), radius * (hunter.isUnderWater() ? FROM_UNDER : ABOVE_WATER), mob -> !mob.isInWater());
		return true;
	}

	static void tick(final ServerPlayer hunter, final int now) {
		if (now % CLOUDS_EVERY != 0) {
			return;
		}
		if (!hunter.isInWater() || !NoiseService.bleeding(hunter)) {
			TRAIL.remove(hunter.getUUID());
			return;
		}
		// no higher than the water stands on them
		double deep = Math.min(hunter.getBbHeight() * 0.6, Math.max(0.15, hunter.getFluidHeight(net.minecraft.tags.FluidTags.WATER) - 0.2));
		Vec3 here = hunter.position().add(0.0, deep, 0.0);
		Vec3 before = TRAIL.put(hunter.getUUID(), here);
		if (before == null || before.distanceToSqr(here) > 16.0) {
			before = here;
		}
		ServerLevel level = hunter.level();
		for (int i = 0; i < CLOUDS; i++) {
			Vec3 at = before.lerp(here, Mth.clamp((i + hunter.getRandom().nextFloat()) / CLOUDS, 0.0F, 1.0F));
			// their own cloud lies low about them, where it is seen on looking down and never over their eyes
			float turn = hunter.getRandom().nextFloat() * Mth.TWO_PI;
			Vec3 own = hunter.position().add(Mth.cos(turn) * CLEAR, Math.min(0.4, deep), Mth.sin(turn) * CLEAR);
			for (ServerPlayer near : level.players()) {
				Vec3 seen = near == hunter ? own : at;
				level.sendParticles(near, i == 0 ? DARK : THIN, false, false, seen.x, seen.y, seen.z, 1, 0.16, 0.12, 0.16, 0.0);
			}
		}
	}

	static void forget(final UUID hunter) {
		TRAIL.remove(hunter);
	}

	static void clear() {
		TRAIL.clear();
	}
}
