package life.shizune.mistinn.hunt;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * 反撲: a frenzied great beast getting up after it was brought down. It rears where it is for {@link #TELL} ticks while a
 * red ring on the ground closes in from the reach of what is coming, and then it throws everything round it off. The ring
 * shows just how far: past it nothing happens, and a guard raised in time, or a roll, meets it like any other blow.
 */
public final class FrenzyRise {
	public static final int TELL = 40;
	/** How far past its own side it reaches: no farther than a guard can meet it. */
	public static final double REACH = 3.0;
	public static final float POWER = 1.3F;
	public static final int REST = 24;
	private static final DustParticleOptions RING = new DustParticleOptions(0xFF2A1A, 1.8F);

	private final GreatBeast beast;
	private int left;

	FrenzyRise(final GreatBeast beast) {
		this.beast = beast;
	}

	/** It begins to rear. */
	void begin() {
		this.left = TELL;
	}

	/** How far from its middle the blow reaches. */
	public double reach() {
		return this.beast.getBbWidth() * 0.5 + REACH;
	}

	/** One tick of it; whether it is still at it, and does nothing else. */
	boolean tick(final ServerLevel level, final int move) {
		if (this.left <= 0) {
			return false;
		}
		if (this.left == TELL) {
			this.beast.setMove(BeastTrips.roar(this.beast));
			this.beast.playSound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.5F);
		} else if (move != BeastTrips.roar(this.beast)) {
			// brought down again before it was up
			this.left = 0;
			return false;
		}
		this.beast.getNavigation().stop();
		// the rim stays, so the reach of it can be seen all the while; a second ring closes in on the beast and tells when
		this.ring(level, this.reach(), 20);
		this.ring(level, this.reach() * this.left / TELL, 12);
		if (--this.left == 0) {
			this.burst(level);
		}
		return true;
	}

	private void ring(final ServerLevel level, final double wide, final int points) {
		double turn = this.beast.tickCount * 0.1;
		for (int i = 0; i < points; i++) {
			double round = turn + i * Mth.TWO_PI / points;
			level.sendParticles(RING, this.beast.getX() + Math.cos(round) * wide, this.beast.getY() + 0.15, this.beast.getZ() + Math.sin(round) * wide, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	private void burst(final ServerLevel level) {
		Vec3 middle = this.beast.position();
		double reach = this.reach();
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.beast.getBoundingBox().inflate(REACH, 0.5, REACH),
			one -> one.isAlive() && !(one instanceof GreatBeast) && one.position().subtract(middle).horizontalDistance() <= reach)) {
			if (this.beast.hit(level, victim, (float) this.beast.getAttributeValue(Attributes.ATTACK_DAMAGE) * POWER)) {
				Vec3 away = victim.position().subtract(middle).multiply(1.0, 0.0, 1.0).normalize();
				victim.push(away.x * 1.2, 0.5, away.z * 1.2);
				victim.syncVelocity = true;
			}
		}
		for (int i = 0; i < 16; i++) {
			double round = i * Mth.TWO_PI / 16.0;
			level.sendParticles(ParticleTypes.EXPLOSION, middle.x + Math.cos(round) * reach * 0.7, middle.y + 0.4, middle.z + Math.sin(round) * reach * 0.7, 1, 0.1, 0.1, 0.1, 0.0);
		}
		this.beast.playSound(SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.6F);
		this.beast.setMove(0);
		this.beast.gap = REST;
	}
}
