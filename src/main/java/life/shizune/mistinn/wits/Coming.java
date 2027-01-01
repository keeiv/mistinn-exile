package life.shizune.mistinn.wits;

import java.util.List;
import life.shizune.mistinn.living.Channel;
import org.jspecify.annotations.Nullable;

/**
 * One thing a beast might do, as it would come to somebody: what its body strikes, aimed at a place a little off from one it
 * has gone through beforehand, carried further or less far than that, and turned so many radians to its left first where it is
 * one that is turned. In its own frame as it begins: x to its left, z ahead.
 */
public record Coming(Act act, Way way, double shiftX, double shiftZ, float stride, double turn) {
	/** This move aimed at this place of its own ground and carried so far; null while nothing is known of it. */
	public static @Nullable Coming of(final Rehearsal known, final Act act, final double x, final double z, final float stride, final double turn) {
		return of(act, known.of(act), x, z, stride, turn);
	}

	static @Nullable Coming of(final Act act, final List<Way> ways, final double x, final double z, final float stride, final double turn) {
		Way way = Rehearsal.nearest(ways, x, z);
		if (way == null) {
			return null;
		}
		boolean aimed = ways.size() > 1;
		return new Coming(act, way, aimed ? x - way.aimX : 0.0, aimed ? z - way.aimZ : 0.0, stride, turn);
	}

	/** When the first of it falls and the last of it is over, in seconds. */
	public float first() {
		return this.way.first();
	}

	public float last() {
		return this.way.last();
	}

	/** What it costs somebody who goes this way through it, thought this much wider than it is. */
	public float harm(final Path path, final double margin) {
		return this.way.harm(this.off(path), margin);
	}

	/** When it gets to somebody who goes this way: what goes round comes to one place later than to another. */
	public float comes(final Path path) {
		return this.way.comes(this.off(path));
	}

	/** Somebody's way, seen from a blow that goes to another place than the one it was gone through for. */
	private Path off(final Path path) {
		if (this.shiftX == 0.0 && this.shiftZ == 0.0 && this.stride == 1.0F && this.turn == 0.0) {
			return path;
		}
		double cos = Math.cos(this.turn);
		double sin = Math.sin(this.turn);
		return new Path() {
			@Override
			public void at(final float time, final double[] into) {
				path.at(time, into);
				double x = into[0] * cos - into[2] * sin;
				double z = into[0] * sin + into[2] * cos;
				into[0] = x - Coming.this.shiftX;
				into[2] = z - Coming.this.shiftZ - (Coming.this.stride - 1.0F) * Coming.this.act.clip().at(Channel.GO_AHEAD, time);
			}

			@Override
			public boolean spared(final float time) {
				return path.spared(time);
			}
		};
	}

	/** Where a move has left it once it has run this long, in the frame it began in: to its left, ahead, and the degrees it has come round to its left. */
	public static double[] left(final Act act, final float stride, final double turn, final float time) {
		double ahead = act.clip().at(Channel.GO_AHEAD, time) * stride;
		double left = act.clip().at(Channel.GO_LEFT, time);
		if (act.turned()) {
			return new double[] {Math.sin(turn) * ahead, Math.cos(turn) * ahead, Math.toDegrees(turn)};
		}
		// where it goes is kept by the way it faces at each moment, and it may come round on its way
		double x = 0.0;
		double z = 0.0;
		if (act.clip().moves(Channel.GO_TURN) && act.clip().moves(Channel.GO_AHEAD)) {
			for (float t = 0.05F; t <= time + 1.0E-3F; t += 0.05F) {
				double facing = Math.toRadians(act.clip().at(Channel.GO_TURN, t));
				double dz = (act.clip().at(Channel.GO_AHEAD, t) - act.clip().at(Channel.GO_AHEAD, t - 0.05F)) * stride;
				double dx = act.clip().at(Channel.GO_LEFT, t) - act.clip().at(Channel.GO_LEFT, t - 0.05F);
				x += dx * Math.cos(facing) + dz * Math.sin(facing);
				z += dz * Math.cos(facing) - dx * Math.sin(facing);
			}
			return new double[] {x, z, act.clip().at(Channel.GO_TURN, time)};
		}
		return new double[] {left, ahead, act.clip().at(Channel.GO_TURN, time)};
	}
}
