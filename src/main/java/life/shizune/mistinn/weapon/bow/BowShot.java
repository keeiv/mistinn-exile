package life.shizune.mistinn.weapon.bow;

import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** How an arrow in the air left a hunting bow: at what stage, with what share of the bow's strength, and from where. */
public record BowShot(int stage, float power, Vec3 from) {
	/** On the arrow itself; one lost with the world it flew in is only an arrow. */
	private static final AttachmentType<BowShot> SHOT = AttachmentRegistry.create(Mistinn.id("bow_shot"));

	public static void register() {
		// arrows that come abreast strike as one: the grace after a blow must not swallow the second and the third
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((struck, source, amount) -> {
			BowShot shot = struck instanceof Mob ? of(source) : null;
			if (shot != null && shot.power() == BowVolley.SHARE) {
				struck.damageCooldownTime = 0;
			}
			return true;
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((struck, source, base, taken, blocked) -> {
			BowShot shot = blocked || taken <= 0.0F ? null : of(source);
			if (shot != null && source.getEntity() instanceof ServerPlayer hunter && struck.level() instanceof ServerLevel level) {
				shot.tell(level, hunter, source.getDirectEntity().position());
			}
		});
	}

	/** A hard arrow from the right distance is heard going in, by the hunter alone, and seen by everybody. */
	private void tell(final ServerLevel level, final ServerPlayer hunter, final Vec3 at) {
		if (this.stage > 1 && this.bites(at)) {
			hunter.connection.send(new ClientboundSoundPacket(Holder.direct(SoundEvents.TRIDENT_HIT), SoundSource.PLAYERS, hunter.getX(), hunter.getEyeY(),
				hunter.getZ(), 0.5F, 1.1F + 0.15F * this.stage, hunter.getRandom().nextLong()));
			level.sendParticles(ParticleTypes.ENCHANTED_HIT, at.x, at.y, at.z, 4 * this.stage, 0.2, 0.2, 0.2, 0.3);
		}
	}

	/** Whether an arrow that comes down here has come as far as it should, and no further. */
	public boolean bites(final Vec3 at) {
		return BowDraw.bite(at.distanceTo(this.from)) >= BowDraw.BITE;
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

	/** What a blow of {@code amount} comes to if it is an arrow off a hunting bow: the stage it was loosed at decides, and how far it came. */
	public static float weigh(final DamageSource source, final float amount) {
		BowShot shot = of(source);
		return shot == null ? amount : amount * shot.power() * BowDraw.bite(source.getDirectEntity().position().distanceTo(shot.from()));
	}
}
