package life.shizune.mistinn.comrade;

import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.Weapons;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What comes of a blow of theirs, and of one that meets their guard. */
final class ComradeActs {
	/** What a blow in the middle of the scale is written as in a move. */
	private static final float WHOLE = 10.0F;
	/** What the horn and the bow come to, which no hunter has the like of. */
	private static final double BLUNT = 11.0;

	private ComradeActs() {
	}

	/** A blow lands on whatever of the dragon is in the way of it: the part they are at, if it is there. */
	static void strikes(final ServerLevel level, final Comrade self, final ComradeMove.Hit hit, final Vec3 way) {
		WhiteDragon dragon = self.dragon();
		ComradeArm arm = self.arm();
		float pitch = 0.95F + 0.02F * (hit.tick() % 6);
		if (arm.style != null) {
			level.playSound(null, self.blockPosition(), arm.style.swingSound(), SoundSource.NEUTRAL, 0.9F, pitch);
		}
		if (dragon == null) {
			return;
		}
		Vec3 from = self.position().add(0.0, 1.2, 0.0);
		AABB part = self.mind.post.at(dragon);
		Vec3 at = part == null ? null : touches(part, from, hit, way);
		if (at == null) {
			double nearest = Double.MAX_VALUE;
			for (DragonOmen.Spot spot : DragonOmen.spots(dragon)) {
				Vec3 there = touches(spot.box(), from, hit, way);
				if (there != null && there.distanceToSqr(from) < nearest) {
					nearest = there.distanceToSqr(from);
					at = there;
				}
			}
		}
		if (at == null) {
			self.mind.cut(false);
			return;
		}
		self.mind.cut(self.lands(level, dragon, at, hit.harm() / WHOLE * harm(self, arm)));
		if (arm.style != null && self.getMainHandItem().getItem() == arm.item() && Weapons.profile(self.getMainHandItem()) != null) {
			level.playSound(null, at.x, at.y, at.z, Weapons.profile(self.getMainHandItem()).hit(), SoundSource.NEUTRAL, 0.8F, pitch);
		}
		level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 5, 0.15, 0.15, 0.15, 0.2);
	}

	/** What a blow in the middle of the scale does with this arm, in these hands. */
	private static float harm(final Comrade self, final ComradeArm arm) {
		double whole = 1.0 + (arm.style == null ? BLUNT : arm.style.damage(WeaponMaterial.LIBERATED));
		return (float) whole * (self.band() == null ? 1.0F : self.band().share()) * self.flesh.hurt().power();
	}

	/** Where a blow this long and this wide meets a box, if it does. */
	private static @Nullable Vec3 touches(final AABB box, final Vec3 from, final ComradeMove.Hit hit, final Vec3 way) {
		Vec3 at = new Vec3(Mth.clamp(from.x, box.minX, box.maxX), Mth.clamp(from.y, box.minY, box.maxY), Mth.clamp(from.z, box.minZ, box.maxZ));
		Vec3 off = at.subtract(from);
		if (off.length() > hit.reach()) {
			return null;
		}
		Vec3 flat = off.multiply(1.0, 0.0, 1.0);
		if (flat.lengthSqr() < 0.04 || hit.arc() >= 360.0F) {
			return at;
		}
		// the middle of what is there may be well round to one side of what is nearest of it
		Vec3 middle = box.getCenter().subtract(from).multiply(1.0, 0.0, 1.0);
		double cos = Math.cos(hit.arc() * 0.5 * Mth.DEG_TO_RAD);
		return flat.normalize().dot(way) >= cos || middle.lengthSqr() > 1.0E-4 && middle.normalize().dot(way) >= cos ? at : null;
	}

	/** A blow has met their guard. */
	static void guarded(final ServerLevel level, final Comrade self, final boolean timed) {
		Vec3 at = self.getEyePosition().add(self.faces().scale(0.7)).add(0.0, -0.3, 0.0);
		level.playSound(null, self.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.NEUTRAL, 0.9F, timed ? 1.4F : 0.9F);
		level.sendParticles(timed ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CRIT, at.x, at.y, at.z, timed ? 14 : 6, 0.15, 0.2, 0.15, 0.3);
	}
}
