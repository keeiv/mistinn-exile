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
 * 水底: water bears it as the ground does, for as long as it likes. Whoever has gone down into it is no safer for that: it
 * comes down through the top of the water after them, hunts over the bed of it on its feet as it does on land, and goes up
 * again when they do.
 */
final class DawnDeep {
	/** How far under the top of the water somebody is who is out of reach of it from up there. */
	private static final double DOWN = 4.0;
	/** How far over its feet somebody is who has got away from it upward. */
	private static final double OVER = 6.0;
	/** How long it has been kept from them before it goes without going up first, in ticks: it may not have the light for that. */
	private static final int WAITS = 70;
	/** How fast it goes up where nothing else has it do so, in metres a tick. */
	static final double RISES = 0.34;

	private final Dawnmane dawn;
	private final Lie lie;
	private boolean under;
	private boolean wet;
	private int kept;

	DawnDeep(final Dawnmane dawn, final Lie lie) {
		this.dawn = dawn;
		this.lie = lie;
	}

	/** Whether it goes about on the bed of the water and not on the top of it. */
	boolean under() {
		return this.under;
	}

	/** Whether somebody here is too far down in the water to be come at from the top of it. */
	static boolean sunk(final Lie lie, final Vec3 at) {
		return lie.deep(at) && lie.surface(at) - at.y > DOWN;
	}

	/** It is about to come down out of the air: through the water, if that is where they are. */
	void stoops(final @Nullable Quarry foe) {
		this.goes(foe != null && sunk(this.lie, foe.at()));
	}

	/** One tick of it. */
	void tick(final ServerLevel level, final @Nullable Quarry foe) {
		boolean wet = this.dawn.isInWater();
		if (this.under && wet && !this.wet) {
			this.breaks(level);
		}
		this.wet = wet;
		if (this.dawn.doing().high()) {
			this.kept = 0;
			return;
		}
		if (foe == null || this.under && !wet && !sunk(this.lie, foe.at())) {
			this.goes(false);
			return;
		}
		double over = foe.at().y - this.dawn.getY();
		boolean apart = this.under ? over > OVER : over < -DOWN && sunk(this.lie, foe.at());
		if (!apart) {
			this.kept = 0;
		} else if (this.dawn.doing() == DawnMove.NONE && ++this.kept > WAITS) {
			this.goes(!this.under);
		}
	}

	private void goes(final boolean down) {
		this.kept = 0;
		if (this.under != down) {
			this.under = down;
			this.lie.dives(down);
		}
	}

	/** Whether it is still down in the water, and wants to be on top of it. */
	boolean rises() {
		return !this.under && this.dawn.isInWater() && this.lie.surface(this.dawn.position()) - this.dawn.getY() > 0.6;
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
