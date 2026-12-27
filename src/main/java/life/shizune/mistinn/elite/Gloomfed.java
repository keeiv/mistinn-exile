package life.shizune.mistinn.elite;

import life.shizune.mistinn.gear.CarriedLight;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.TrailParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * 吞光: an elite that lives on the dark. In it, its wounds close by themselves, and any light carried near it burns down
 * to a glimmer. A light that was set down it can do nothing about: standing in one, or in the day, or on fire, nothing
 * closes and every blow goes deeper.
 */
public final class Gloomfed {
	/** Light of this much, where it stands, is too much for it. */
	public static final int LIGHT = 8;
	/** How near a carried light has to be for it to be drunk, and what is left of it. */
	public static final double REACH = 7.0;
	public static final int GLIMMER = 4;
	/** The share of its life that comes back every half second in the dark. */
	public static final float CLOSES = 0.02F;
	/** What a blow is worth on it in the light. */
	public static final float DEEPER = 1.4F;

	private static final DustParticleOptions DARK = new DustParticleOptions(0x15121C, 1.7F);
	private static final int GLOW = 0xFFD37A;

	private Gloomfed() {
	}

	/** Whether it stands in more light than it can bear. */
	public static boolean lit(final LivingEntity elite) {
		return elite.isOnFire() || elite.level().getMaxLocalRawBrightness(BlockPos.containing(elite.position().add(0.0, 0.5, 0.0))) >= LIGHT;
	}

	/** What is left of a light carried by this carrier. */
	public static int left(final Entity carrier, final int bright) {
		if (bright <= GLIMMER || EliteService.has(carrier, Affix.GLOOMFED)) {
			return bright;
		}
		boolean drunk = !carrier.level().getEntitiesOfClass(Mob.class, carrier.getBoundingBox().inflate(REACH),
			mob -> mob.isAlive() && EliteService.has(mob, Affix.GLOOMFED)).isEmpty();
		return drunk ? GLIMMER : bright;
	}

	/** What a blow on this creature is worth where it stands. */
	public static float met(final LivingEntity elite, final DamageSource source, final float amount) {
		return source.getEntity() != null && EliteService.has(elite, Affix.GLOOMFED) && lit(elite) ? amount * DEEPER : amount;
	}

	/** Every half second: it mends in the dark, and smokes in the light. */
	static void tick(final ServerLevel level, final Mob elite) {
		if (!EliteService.has(elite, Affix.GLOOMFED)) {
			return;
		}
		double wide = elite.getBbWidth();
		double tall = elite.getBbHeight();
		if (lit(elite)) {
			level.sendParticles(ParticleTypes.LARGE_SMOKE, elite.getX(), elite.getY() + tall * 0.7, elite.getZ(), 5, wide * 0.3, tall * 0.2, wide * 0.3, 0.02);
			if (elite.getRandom().nextInt(3) == 0) {
				level.playSound(null, elite.getX(), elite.getY(), elite.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.25F, 1.7F);
			}
			return;
		}
		if (elite.getHealth() < elite.getMaxHealth()) {
			elite.heal(elite.getMaxHealth() * CLOSES);
		}
		level.sendParticles(DARK, elite.getX(), elite.getY() + tall * 0.5, elite.getZ(), 8, wide * 0.5, tall * 0.3, wide * 0.5, 0.0);
		Vec3 mouth = elite.position().add(0.0, tall * 0.8, 0.0);
		for (Player player : level.getEntitiesOfClass(Player.class, elite.getBoundingBox().inflate(REACH), Player::isAlive)) {
			if (CarriedLight.burning(player) > GLIMMER) {
				// the light goes from the hunter's hand to it
				level.sendParticles(new TrailParticleOption(mouth, GLOW, 16), player.getX(), player.getY(0.55), player.getZ(), 5, 0.25, 0.15, 0.25, 0.0);
			}
		}
	}
}
