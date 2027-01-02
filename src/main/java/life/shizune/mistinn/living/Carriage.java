package life.shizune.mistinn.living;

import java.util.List;
import java.util.stream.IntStream;
import org.joml.Vector3f;

/**
 * How a kind of creature holds itself, as {@link Build} is how it stands and goes. {@code neck} and {@code tail} are the
 * joints of those in turn, from the trunk out, and {@code tip} the one that lies at the end of the tail; {@code hips} is
 * the share the pelvis goes of how far the chest is reared up, and {@code middle} what it lies over about in the air. Its
 * head is held from the root of its neck by {@link Head}, its feet hang by {@link Feet} when they are not on the ground. One that is not
 * {@code winged} goes through the air as it was thrown, and through water by its back and its tail, unless it is {@code blown}:
 * driven by something behind it, which lies over as far and as quickly as it comes round. In metres, to its left, up and ahead.
 */
public record Carriage(List<String> neck, List<String> tail, String tip, Swings swings, float hips, Vector3f middle, Head head, Feet feet, boolean winged, boolean blown) {
	public Carriage(final List<String> neck, final List<String> tail, final String tip, final Swings swings, final float hips, final Vector3f middle, final Head head, final Feet feet,
		final boolean winged) {
		this(neck, tail, tip, swings, hips, middle, head, feet, winged, false);
	}

	/** What a tail swings by: how often of itself, how much of its way it loses, how far one joint bends, and how thick it is at its root, its last joint and its end. */
	public record Swings(float hertz, float drag, float most, float root, float last, float end) {
	}

	/**
	 * Where its head is held on its feet, running, reared up and off the ground; the way the neck leaves the chest; where
	 * its mouth is from the joint of its head; and how far it puts its nose down to look at a thing, in degrees.
	 */
	public record Head(Vector3f standing, Vector3f running, Vector3f reared, Vector3f flying, Vector3f leaves, Vector3f mouth, float stoops) {
	}

	/** Where they hang from the joints of the legs: a forefoot reared, tucked up, and put out; a hind foot trailed, and put out. And how far the claws of each reach past its toes. */
	public record Feet(Vector3f reared, Vector3f tucked, Vector3f out, Vector3f trailed, Vector3f hindOut, float claws, float hindClaws) {
	}

	/** The white dragon: a long neck held high, a ring on the end of its tail, and wings. */
	public static final Carriage DRAGON = new Carriage(joints("neck", 8), joints("tail", 12), "ring", new Swings(1.5F, 0.3F, 0.32F, 0.55F, 0.22F, 1.15F), 0.72F, new Vector3f(0.0F, 5.5F, -0.4F),
		new Head(new Vector3f(0.0F, 3.7F, 5.6F), new Vector3f(0.0F, 1.7F, 7.3F), new Vector3f(0.0F, 4.2F, 5.4F), new Vector3f(0.0F, 0.9F, 7.9F), new Vector3f(0.0F, 0.80F, 0.60F),
			new Vector3f(0.0F, -0.3F, 2.3F), 62.0F),
		new Feet(new Vector3f(0.15F, -3.2F, 1.1F), new Vector3f(0.1F, -2.3F, -0.9F), new Vector3f(0.2F, -3.9F, 1.2F), new Vector3f(0.2F, -1.6F, -3.6F),
			new Vector3f(0.2F, -4.2F, 0.7F), 1.75F, 1.75F), true);

	/** So many joints of one name, numbered from one. */
	public static List<String> joints(final String name, final int many) {
		return IntStream.rangeClosed(1, many).mapToObj(i -> name + i).toList();
	}
}
