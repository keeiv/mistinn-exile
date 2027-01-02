package life.shizune.mistinn.dawn;

import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 水底: water bears it as the ground does, and as high up in that as it likes. Whoever has gone down into it is no safer for
 * that: it comes down through the top of the water after them, and hunts over the bed of it on its feet, or on its own light
 * at the height where they are if there is no bed near; and it goes up again when they do.
 */
final class DawnDeep {
	/** It stands on the top of the water, or on the bed of it; anything between is the height at which its light bears it. */
	private static final float TOP = Float.POSITIVE_INFINITY;
	private static final float BED = Float.NEGATIVE_INFINITY;
	/** How far under the top of the water somebody is who is out of reach of it from up there. */
	private static final double DOWN = 4.0;
	/** How far over the bed somebody is whom it cannot get at from that. */
	private static final double OVER = 5.0;
	/** How long it has been kept from them before it goes without going up first, in ticks: it may not have the light for that. */
	private static final int WAITS = 70;
	/** How long they have been near the top of it before it makes for that, in ticks. */
	private static final int COMES_UP = 20;
	/** How far they have to go up or down before it goes up or down with them. */
	private static final float NEAR = 0.8F;
	/** How fast it goes up and down in the water where nothing else has it do so, in metres a tick. */
	private static final double RISES = 0.34;

	private final Dawnmane dawn;
	private final Lie lie;
	private boolean wet;
	private int kept;

	DawnDeep(final Dawnmane dawn, final Lie lie) {
		this.dawn = dawn;
		this.lie = lie;
	}

	private boolean top() {
		return this.dawn.borne() == TOP;
	}

	/** Whether somebody here is too far down in the water to be come at from the top of it. */
	static boolean sunk(final Lie lie, final Vec3 at) {
		return lie.deep(at) && lie.surface(at) - at.y > DOWN;
	}

	/** Where it has to be to come at somebody here. */
	private float wants(final @Nullable Quarry foe) {
		if (foe == null || !sunk(this.lie, foe.at())) {
			return TOP;
		}
		return this.lie.depth(foe.at()) > OVER ? (float) foe.at().y : BED;
	}

	/** It is about to come down out of the air: through the water, if that is where they are. */
	void stoops(final @Nullable Quarry foe) {
		this.goes(this.wants(foe));
	}

	/** One tick of it. */
	void tick(final ServerLevel level, final @Nullable Quarry foe) {
		boolean wet = this.dawn.isInWater();
		if (!this.top() && wet && !this.wet) {
			this.breaks(level);
		}
		this.wet = wet;
		DawnMove doing = this.dawn.doing();
		if (doing.high()) {
			this.kept = 0;
			return;
		}
		float wants = this.wants(foe);
		boolean parted = this.top() != (wants == TOP);
		if (!parted) {
			this.kept = 0;
		} else if (doing == DawnMove.NONE) {
			this.kept++;
		}
		if (doing == DawnMove.NONE && (foe == null || !parted || this.kept > (this.top() ? WAITS : COMES_UP))) {
			this.goes(wants);
		}
	}

	private void goes(final float to) {
		float was = this.dawn.borne();
		// it does not follow every stroke of somebody who swims
		if (was != to && !(Math.abs(was - to) < NEAR)) {
			this.dawn.bears(to);
			this.lie.stands(to);
		}
	}

	/** How far it goes up on this tick, in metres, to be where it would be in the water; not a number where it falls as anything does. */
	double rises() {
		if (!this.dawn.isInWater() || this.dawn.borne() == BED) {
			return Double.NaN;
		}
		if (this.top()) {
			return this.lie.surface(this.dawn.position()) - this.dawn.getY() > 0.6 ? RISES : Double.NaN;
		}
		return Math.clamp((this.dawn.borne() - this.dawn.getY()) * 0.2, -RISES, RISES);
	}

	/** The top of the water goes up where it has gone through that. */
	private void breaks(final ServerLevel level) {
		Vec3 at = this.dawn.position();
		double top = this.lie.surface(at);
		level.sendParticles(ParticleTypes.SPLASH, at.x, top + 0.3, at.z, 260, 3.0, 0.4, 4.2, 0.6);
		level.sendParticles(ParticleTypes.CLOUD, at.x, top + 0.6, at.z, 60, 2.4, 0.6, 3.4, 0.12);
		level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, at.x, top - 2.5, at.z, 160, 2.6, 1.6, 3.6, 0.1);
		level.playSound(null, at.x, top, at.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.HOSTILE, 3.0F, 0.55F);
	}
}
