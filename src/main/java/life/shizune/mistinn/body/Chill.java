package life.shizune.mistinn.body;

import net.minecraft.world.entity.LivingEntity;

/**
 * 凍僵: the cold every frost here lays on a body, by the world's own rules: what is made of cold, and whoever goes in
 * leather, does not freeze, whether the cold comes from powder snow or from an arrow.
 */
public final class Chill {
	private Chill() {
	}

	/** Freezes a body to at least this many ticks; whether it can be frozen at all. */
	public static boolean to(final LivingEntity living, final int ticks) {
		if (!living.canFreeze()) {
			return false;
		}
		living.setTicksFrozen(Math.max(living.getTicksFrozen(), ticks));
		return true;
	}

	/** Freezes a body this many ticks further, up to {@code most}. */
	public static boolean further(final LivingEntity living, final int ticks, final int most) {
		return to(living, Math.min(most, living.getTicksFrozen() + ticks));
	}
}
