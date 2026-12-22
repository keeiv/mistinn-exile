package life.shizune.mistinn.weapon;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** How a hunter's blow moves what it strikes: as far as the creature's own weight lets it, and the heaviest not at all. */
public final class Footing {
	private Footing() {
	}

	/** Sends a creature off with {@code motion}, less whatever it withstands of any push. */
	public static void hurl(final LivingEntity target, final Vec3 motion) {
		double given = 1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		if (given <= 0.0) {
			return;
		}
		target.setDeltaMovement(target.getDeltaMovement().lerp(motion, given));
		target.syncVelocity = true;
	}
}
