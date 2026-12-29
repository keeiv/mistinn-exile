package life.shizune.mistinn.comrade;

import life.shizune.mistinn.dragon.DragonOmen;
import net.minecraft.world.phys.Vec3;

/** The ways somebody may go from where they stand, moment by moment, to be held against what is coming. */
final class ComradeWays {
	/** How long it takes them to be off, in seconds, and how long a roll carries them. */
	private static final float OFF = 0.12F;
	private static final float ROLLS = 0.625F;
	/** How far a roll goes in all, and what of it nothing reaches them through. */
	static final double FAR = 3.4;
	private static final float SPARES = 0.55F;

	/** Staying where they are. */
	record Stand(Vec3 from) implements DragonOmen.Way {
		@Override
		public Vec3 at(final float seconds) {
			return this.from;
		}
	}

	/** Off at a run once this long has gone by, this way and this far. */
	record Run(Vec3 from, Vec3 way, double most, float starts, double speed) implements DragonOmen.Way {
		@Override
		public Vec3 at(final float seconds) {
			double gone = Math.clamp((seconds - this.starts - OFF) * this.speed, 0.0, this.most);
			return this.from.add(this.way.scale(gone));
		}

		Vec3 ends() {
			return this.from.add(this.way.scale(this.most));
		}
	}

	/** A roll this way once this long has gone by, and on at a run after it. */
	record Roll(Vec3 from, Vec3 way, float starts, double speed) implements DragonOmen.Way {
		@Override
		public Vec3 at(final float seconds) {
			double over = seconds - this.starts;
			double gone = over <= 0.0 ? 0.0 : over < ROLLS ? FAR * over / ROLLS : FAR + Math.min(4.0, (over - 0.8) * this.speed);
			return this.from.add(this.way.scale(Math.max(0.0, gone)));
		}

		@Override
		public boolean spared(final float seconds) {
			return seconds >= this.starts && seconds < this.starts + SPARES;
		}
	}

	/** Something they do, begun this long from now with their face this way, and standing at the end of it. */
	record Does(Vec3 from, Vec3 forward, ComradeMove move, float starts, double far) implements DragonOmen.Way {
		@Override
		public Vec3 at(final float seconds) {
			double[] by = this.move.carried(Math.clamp((seconds - this.starts) * 20.0F, 0.0F, this.move.length), this.far);
			Vec3 right = new Vec3(-this.forward.z, 0.0, this.forward.x);
			return this.from.add(this.forward.scale(by[0])).add(right.scale(by[1]));
		}

		@Override
		public boolean spared(final float seconds) {
			return seconds >= this.starts && this.move.immune((int) ((seconds - this.starts) * 20.0F));
		}
	}

	private ComradeWays() {
	}
}
