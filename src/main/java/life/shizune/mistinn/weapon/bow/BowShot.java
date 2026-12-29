package life.shizune.mistinn.weapon.bow;

import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** How an arrow in the air left a hunting bow: at what stage, with what share of the bow's strength, and from where. */
public record BowShot(int stage, float power, Vec3 from) {
	/** On the arrow itself; one lost with the world it flew in is only an arrow. */
	private static final AttachmentType<BowShot> SHOT = AttachmentRegistry.create(Mistinn.id("bow_shot"));

	/** Loads the class, so the attachment is known before an arrow flies. */
	public static void register() {
	}

	public void mark(final AbstractArrow arrow) {
		arrow.setAttached(SHOT, this);
	}

	public static @Nullable BowShot of(final AbstractArrow arrow) {
		return arrow.getAttached(SHOT);
	}

	/** The shot behind a blow, or null for a blow that is none. */
	public static @Nullable BowShot of(final DamageSource source) {
		return source.getDirectEntity() instanceof AbstractArrow arrow ? of(arrow) : null;
	}

	/** Whether this was drawn as far as a bow goes. */
	public boolean full() {
		return this.stage >= BowDraw.FULL;
	}

	/** What a blow of {@code amount} comes to if it is an arrow off a hunting bow: the stage it was loosed at decides. */
	public static float weigh(final DamageSource source, final float amount) {
		BowShot shot = of(source);
		return shot == null ? amount : amount * shot.power();
	}
}
