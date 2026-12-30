package life.shizune.mistinn.thorn;

import life.shizune.mistinn.living.Channel;
import org.jspecify.annotations.Nullable;

/**
 * One thing it might do, as it would come to somebody: what its body strikes, aimed at a place a little off from one it has
 * gone through beforehand and carried further or less far than that. In its own frame as it begins.
 */
record ThornComing(ThornMove move, ThornReach.Way way, double shiftX, double shiftZ, float stride) {
	/** This move aimed at this place of its own ground and carried so far; null while nothing is known of it. */
	static @Nullable ThornComing of(final ThornMove move, final double x, final double z, final float stride) {
		ThornReach.Way way = ThornStrikes.when(move) == null ? null : ThornReach.of(move, x, z);
		if (way == null) {
			return null;
		}
		boolean aimed = ThornReach.of(move).size() > 1;
		return new ThornComing(move, way, aimed ? x - way.aimX : 0.0, aimed ? z - way.aimZ : 0.0, stride);
	}

	/** When the first of it falls and the last of it is over, in seconds. */
	float first() {
		return this.way.first();
	}

	float last() {
		return this.way.last();
	}

	/** What it costs somebody who goes this way through it, thought this much wider than it is. */
	float harm(final ThornReach.Path path, final double margin) {
		return this.way.harm(this.off(path), margin);
	}

	/** Somebody's way, seen from a blow that goes to another place than the one it was gone through for. */
	private ThornReach.Path off(final ThornReach.Path path) {
		if (this.shiftX == 0.0 && this.shiftZ == 0.0 && this.stride == 1.0F) {
			return path;
		}
		return new ThornReach.Path() {
			@Override
			public void at(final float time, final double[] into) {
				path.at(time, into);
				into[0] -= ThornComing.this.shiftX;
				into[2] -= ThornComing.this.shiftZ + (ThornComing.this.stride - 1.0F) * ThornComing.this.move.clip.at(Channel.GO_AHEAD, time);
			}

			@Override
			public boolean spared(final float time) {
				return path.spared(time);
			}
		};
	}

	/** Where a move has left it once it has run this long, in the frame it began in: to its left, ahead, and the degrees it has come round to its left. */
	static double[] left(final ThornMove move, final float stride, final float time) {
		return new double[] {move.clip.at(Channel.GO_LEFT, time), move.clip.at(Channel.GO_AHEAD, time) * stride, move.clip.at(Channel.GO_TURN, time)};
	}
}
