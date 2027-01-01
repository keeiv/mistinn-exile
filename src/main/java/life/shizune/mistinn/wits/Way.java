package life.shizune.mistinn.wits;

import java.util.List;

/** One move aimed at one place. Everything is in the frame it began in: x to its left, z ahead. */
public final class Way {
	/** As big as a hunter is taken to be: from the middle out, and how tall. */
	private static final double WIDE = 0.3;
	private static final double TALL = 1.8;
	/** How long someone just struck is not struck again, in seconds. */
	private static final float SPARED = 0.8F;

	public final Act act;
	public final float aimX;
	public final float aimZ;
	/** The moment of each step kept, and where its points begin among the rest. */
	final float[] time;
	final int[] from;
	final float[] points;
	/** For each point the blow it belongs to, and what that does; a fall is felt along the ground and gets weaker outward. */
	final byte[] blow;
	private final float[] harm;
	private final boolean[] falls;
	/** The ground it takes up, all told: from here to there across, and along. */
	private final float[] over = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};

	Way(final Act act, final float aimX, final float aimZ, final List<float[]> steps, final float[] harm, final boolean[] falls) {
		this.act = act;
		this.aimX = aimX;
		this.aimZ = aimZ;
		this.harm = harm;
		this.falls = falls;
		this.time = new float[steps.size()];
		this.from = new int[steps.size() + 1];
		for (int i = 0; i < steps.size(); i++) {
			this.time[i] = steps.get(i)[0];
			this.from[i + 1] = this.from[i] + (steps.get(i).length - 1) / 5;
		}
		this.points = new float[this.from[steps.size()] * 4];
		this.blow = new byte[this.from[steps.size()]];
		for (int i = 0; i < steps.size(); i++) {
			float[] step = steps.get(i);
			for (int k = this.from[i], j = 1; k < this.from[i + 1]; k++, j += 5) {
				System.arraycopy(step, j, this.points, k * 4, 4);
				this.blow[k] = (byte) step[j + 4];
				this.over[0] = Math.min(this.over[0], step[j] - step[j + 3]);
				this.over[1] = Math.max(this.over[1], step[j] + step[j + 3]);
				this.over[2] = Math.min(this.over[2], step[j + 2] - step[j + 3]);
				this.over[3] = Math.max(this.over[3], step[j + 2] + step[j + 3]);
			}
		}
	}

	public float first() {
		return this.time[0];
	}

	public float last() {
		return this.time[this.time.length - 1];
	}

	/** Whether a place is within this far of any ground it takes up. */
	public boolean near(final double x, final double z, final double by) {
		return x > this.over[0] - by && x < this.over[1] + by && z > this.over[2] - by && z < this.over[3] + by;
	}

	/** What the move costs somebody who goes this way through it, with its parts thought this much thicker than they are. */
	public float harm(final Path path, final double margin) {
		double[] at = new double[3];
		float sum = 0.0F;
		float struckAt = -9.0F;
		int struck = 0;
		for (int i = 0; i < this.time.length; i++) {
			float now = this.time[i];
			if (now < struckAt + SPARED || path.spared(now)) {
				continue;
			}
			path.at(now, at);
			for (int k = this.from[i]; k < this.from[i + 1]; k++) {
				int blow = this.blow[k];
				if ((struck & 1 << blow) != 0) {
					continue;
				}
				float dealt = this.meets(k, at, margin);
				if (dealt > 0.0F) {
					struck |= 1 << blow;
					struckAt = now;
					sum += dealt;
					break;
				}
			}
		}
		return sum;
	}

	/** When it first comes to somebody who goes this way through it, in seconds; the first of it, if it never does. */
	public float comes(final Path path) {
		double[] at = new double[3];
		for (int i = 0; i < this.time.length; i++) {
			path.at(this.time[i], at);
			for (int k = this.from[i]; k < this.from[i + 1]; k++) {
				if (this.meets(k, at, 0.0) > 0.0F) {
					return this.time[i];
				}
			}
		}
		return this.first();
	}

	private float meets(final int k, final double[] at, final double margin) {
		double dx = Math.max(0.0, Math.abs(this.points[k * 4] - at[0]) - WIDE);
		double dz = Math.max(0.0, Math.abs(this.points[k * 4 + 2] - at[2]) - WIDE);
		double y = this.points[k * 4 + 1];
		float harm = this.harm[this.blow[k]];
		double reach = this.points[k * 4 + 3] + margin;
		if (this.falls[this.blow[k]]) {
			double away = Math.sqrt(dx * dx + dz * dz);
			return away > reach || at[1] > 1.4 ? 0.0F : harm * (float) (1.0 - 0.6 * away / reach);
		}
		double dy = Math.max(0.0, Math.max(at[1] - y, y - at[1] - TALL));
		return dx * dx + dy * dy + dz * dz <= reach * reach ? harm : 0.0F;
	}
}
