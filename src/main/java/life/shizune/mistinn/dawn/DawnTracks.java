package life.shizune.mistinn.dawn;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.wits.Coming;

/** Where its prints fall as it goes: at what moments of each move it treads hard enough to leave one, and where that is from where it began. */
final class DawnTracks {
	private static final float[] NONE = {};
	/** How far ahead of its feet its forepaws come down. */
	static final double PAWS = 3.6;

	private DawnTracks() {
	}

	/** The moments of this move at which it leaves a print, in seconds. */
	static float[] when(final DawnMove move) {
		return switch (move) {
			case PASS_LEFT, PASS_RIGHT -> new float[] {0.60F, 1.30F};
			case POUNCE -> new float[] {0.74F, 1.64F};
			case RUSH -> new float[] {0.95F, 1.75F, 2.75F};
			case SMASH -> new float[] {1.45F};
			case CLAWS_LEFT, CLAWS_RIGHT -> new float[] {2.12F};
			case RETURN, SLIP_LEFT, SLIP_RIGHT, SPRING_BACK -> new float[] {0.12F};
			case SICKLE_LEFT, SICKLE_RIGHT -> new float[] {0.80F};
			case PLUNGE -> new float[] {0.88F};
			default -> NONE;
		};
	}

	/** Whether at this moment it is the forepaws that tread, out ahead of it, and not its feet under it. */
	static boolean fore(final DawnMove move, final float at) {
		return move == DawnMove.SMASH || move == DawnMove.POUNCE && at > 1.0F || move == DawnMove.PLUNGE || move == DawnMove.CLAWS_LEFT || move == DawnMove.CLAWS_RIGHT;
	}

	/** Whether the print that a move would leave at this step of it is left at all, by which of its paws are still whole: bit 0 for the left, bit 1 for the right. */
	static boolean leaves(final int step, final int paws) {
		return (paws >> (step & 1) & 1) != 0;
	}

	/** Where this move leaves them by this moment of it, each to its left and ahead in the frame that it began in. */
	static List<double[]> left(final DawnMove move, final float stride, final double turn, final float until, final int paws) {
		List<double[]> all = new ArrayList<>();
		float[] when = when(move);
		for (int step = 0; step < when.length; step++) {
			float at = when[step];
			if (at > until) {
				break;
			}
			if (!leaves(step, paws)) {
				continue;
			}
			double[] here = Coming.left(move, stride, turn, at);
			double facing = Math.toRadians(here[2]);
			double on = fore(move, at) ? PAWS : 0.0;
			all.add(new double[] {here[0] + Math.sin(facing) * on, here[1] + Math.cos(facing) * on});
		}
		return all;
	}
}
