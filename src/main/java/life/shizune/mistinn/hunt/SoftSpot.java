package life.shizune.mistinn.hunt;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The place on a great beast that minds a blow most, how much more than any other it does, and whether that is a blow of an edge or of a weight. */
public record SoftSpot(Vec3 at, float soft, boolean heavy) {
	/** How much softer a place has to be to be worth a block more of the way to it. */
	private static final double A_BLOCK = 0.004;

	/** The softest there is on this one for somebody who has both, an edge and a weight, and stands here. */
	public static SoftSpot of(final GreatBeast beast, final DamageSource edge, final DamageSource weight, final Vec3 from) {
		SoftSpot best = new SoftSpot(beast.position().add(0.0, beast.getBbHeight() * 0.5, 0.0), 0.0F, false);
		double most = -Double.MAX_VALUE;
		for (BeastPart part : beast.boxes()) {
			Vec3 at = part.centre(beast, beast.size());
			float cut = softness(beast, edge, part);
			float crushed = softness(beast, weight, part);
			double worth = Math.max(cut, crushed) - at.distanceTo(from) * A_BLOCK;
			if (worth > most) {
				most = worth;
				best = new SoftSpot(at, Math.max(cut, crushed), crushed > cut);
			}
		}
		return best;
	}

	private static float softness(final GreatBeast beast, final DamageSource source, final @Nullable BeastPart part) {
		return beast.resist(source, part) * WritTwist.resist(beast, part);
	}
}
