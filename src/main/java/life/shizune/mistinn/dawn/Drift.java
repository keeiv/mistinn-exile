package life.shizune.mistinn.dawn;

import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.living.Clip;

/**
 * A way over the ground that goes on as it was going while the body comes round on it, as a heavy thing does that has thrown
 * itself past somebody and turns before it has stopped. A move keeps where it goes by the way it is facing at the moment; this
 * draws that from where it goes as it was facing when it began.
 */
final class Drift {
	/** How finely it is gone through, in seconds. */
	private static final double STEP = 0.05;

	private Drift() {
	}

	/** Puts a way on a move: degrees come round to its left, and metres ahead and to its left as it faced to begin with, each as moments and values. */
	static Clip along(final Clip clip, final double[] round, final double[] ahead, final double[] left) {
		Clip way = new Clip(clip.name + "_way", clip.length, false).key(Channel.GO_TURN, round).key(Channel.GO_AHEAD, ahead).key(Channel.GO_LEFT, left);
		int count = (int) Math.round(clip.length / STEP) + 1;
		double[] on = new double[count * 2];
		double[] aside = new double[count * 2];
		double[] turns = new double[count * 2];
		double x = 0.0;
		double z = 0.0;
		for (int i = 0; i < count; i++) {
			float t = (float) Math.min(clip.length, i * STEP);
			float before = (float) Math.max(0.0, t - STEP);
			double facing = Math.toRadians(way.at(Channel.GO_TURN, t));
			double dz = way.at(Channel.GO_AHEAD, t) - way.at(Channel.GO_AHEAD, before);
			double dx = way.at(Channel.GO_LEFT, t) - way.at(Channel.GO_LEFT, before);
			// come round to its left, what was ahead of it is to its right
			z += dz * Math.cos(facing) + dx * Math.sin(facing);
			x += dx * Math.cos(facing) - dz * Math.sin(facing);
			on[i * 2] = t;
			on[i * 2 + 1] = z;
			aside[i * 2] = t;
			aside[i * 2 + 1] = x;
			turns[i * 2] = t;
			turns[i * 2 + 1] = way.at(Channel.GO_TURN, t);
		}
		return clip.key(Channel.GO_AHEAD, on).key(Channel.GO_LEFT, aside).key(Channel.GO_TURN, turns);
	}
}
