package life.shizune.mistinn.wits;

import java.util.List;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/** What a move of a body strikes with, and when: what goes by it as it is struck, and what a mind goes through beforehand. */
public final class Strike {
	private Strike() {
	}

	/** The bone that is on the other side of a body from this one, or this one if there is but one. */
	public static String across(final String bone) {
		String stem = bone.substring(0, bone.length() - 2);
		return bone.endsWith("_l") ? stem + "_r" : bone.endsWith("_r") ? stem + "_l" : bone;
	}

	/** One hard part of it: the bone it is on, where it lies at rest, and how thick it is. */
	public record Hard(String bone, float x, float y, float z, float thick) {
		public Hard other() {
			return new Hard(across(this.bone), -this.x, this.y, this.z, this.thick);
		}
	}

	/** A stretch of a move, in seconds, while these parts strike: this much harm, and how fast it throws whoever is hit. */
	public record Swing(float from, float to, float harm, float throwing, float lifting, Hard... with) {
		public Swing other() {
			return new Swing(this.from, this.to, this.harm, this.throwing, this.lifting, Stream.of(this.with).map(Hard::other).toArray(Hard[]::new));
		}
	}

	/** A weight let fall at this moment of a move, on the ground under this part of it: how far it is felt, and how hard. */
	public record Fall(float at, float reach, float harm, Hard under) {
		public Fall other() {
			return new Fall(this.at, this.reach, this.harm, this.under.other());
		}
	}

	/** When the first and the last of these are, in seconds; null if there are none. */
	public static float @Nullable [] when(final List<Swing> swings, final List<Fall> falls) {
		float from = Float.MAX_VALUE;
		float to = 0.0F;
		for (Swing swing : swings) {
			from = Math.min(from, swing.from);
			to = Math.max(to, swing.to);
		}
		for (Fall fall : falls) {
			from = Math.min(from, fall.at);
			to = Math.max(to, fall.at);
		}
		return to == 0.0F ? null : new float[] {from, to};
	}

	/** These, and the same on its other side. */
	public static Hard[] both(final Hard... left) {
		return Stream.of(left).flatMap(each -> Stream.of(each, each.other())).toArray(Hard[]::new);
	}

	/** All of these together. */
	public static Hard[] all(final Hard[]... of) {
		return Stream.of(of).flatMap(Stream::of).toArray(Hard[]::new);
	}
}
