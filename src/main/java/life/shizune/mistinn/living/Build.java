package life.shizune.mistinn.living;

/**
 * How a four-footed creature is made, in metres, tonnes and seconds: what its size lets it do, and how it carries itself.
 * Everything about its going follows from the length of its legs by the likeness of walking bodies (Alexander's): creatures
 * of any size going at the same v²/gl take steps of the same number of leg lengths.
 */
public record Build(
	// From the hip to the ground, standing
	float leg,
	// How far a foot stands from the midline, fore and hind, and how far ahead of and behind the middle
	float foreWide, float foreAhead, float hindWide, float hindBehind,
	// How high the chest and the pelvis are carried over the feet
	float chestHigh, float pelvisHigh,
	// The share of its weight on the forefeet
	float foreShare,
	// How far a foot reaches out about where it comes down, for feeling the ground under it
	float sole,
	// How high a foot is carried clear of the ground in going
	float clear,
	// How fast it gathers way, sheds it, and sheds it in haste; and the most it can do
	float gather, float shed, float haste, float most,
	// How fast it can come round, standing and at its fastest, in degrees a second, and how fast that builds
	float turnStill, float turnFast, float turnGather,
	// How much of the step cycle each foot is down, going slowest and going fastest
	float downSlow, float downFast,
	// When in the cycle each foot comes down: left hind, left fore, right hind, right fore
	float[] beat,
	// From what speed it runs rather than walks, and when each foot comes down then
	float runs, float[] bounds,
	// How often its trunk would swing on its legs, in times a second
	float trunkPace,
	// The lowest corners of its head at rest, which the ground stops: across, up, and ahead, and 1 for one that is on its jaw
	float[][] chin,
	// The lowest places of its breast and of its belly by the hips, in the same way
	float[][] breast, float[][] belly) {
	/** The white dragon: thirty-four metres of it, near fifty tonnes, on legs no longer than they need be. */
	public static final Build DRAGON = new Build(4.95F, 2.15F, 3.65F, 1.9F, 3.0F, 5.8F, 5.2F, 0.52F, 0.62F, 0.95F, 5.5F, 5.0F, 12.0F, 17.0F,
		34.0F, 15.0F, 60.0F, 0.74F, 0.30F, new float[] {0.0F, 0.24F, 0.5F, 0.74F}, 6.4F, new float[] {0.0F, 0.46F, 0.10F, 0.57F}, 1.05F,
		new float[][] {{0.6F, 11.02F, 12.93F, 0.0F}, {-0.6F, 11.02F, 12.93F, 0.0F}, {1.05F, 10.55F, 9.6F, 0.0F}, {-1.05F, 10.55F, 9.6F, 0.0F},
			{0.0F, 11.7F, 14.8F, 0.0F}, {0.0F, 10.93F, 12.68F, 1.0F}, {0.43F, 11.33F, 14.05F, 1.0F}, {-0.43F, 11.33F, 14.05F, 1.0F}},
		new float[][] {{1.1F, 3.18F, 3.33F}, {-1.1F, 3.18F, 3.33F}, {0.95F, 3.9F, 4.6F}, {-0.95F, 3.9F, 4.6F}, {1.7F, 3.54F, 1.33F}, {-1.7F, 3.54F, 1.33F}, {0.0F, 5.2F, 5.2F}},
		new float[][] {{1.4F, 3.9F, -3.2F}, {-1.4F, 3.9F, -3.2F}});

	private static final float GRAVITY = 9.81F;

	/** How many steps of one foot it takes in a second, going at this speed. */
	public float cadence(final float speed) {
		if (speed < 0.02F) {
			return 0.0F;
		}
		float likeness = speed * speed / (GRAVITY * this.leg);
		float stride = 1.52F * (float) Math.pow(likeness, 0.2) * this.leg;
		// going very slowly it takes fewer, shorter steps rather than drawing one out for ever
		return Math.max(speed / stride, Math.min(0.24F, speed / (this.leg * 0.28F)));
	}

	/** How far from the middle of it the feet stand, which is how far they go when it comes round. */
	public float about() {
		return (float) Math.hypot((this.foreAhead + this.hindBehind) * 0.5F, (this.foreWide + this.hindWide) * 0.5F);
	}

	/** The share of the step cycle a foot is down, going at this speed. */
	public float down(final float speed) {
		float quick = Math.clamp((speed - 0.6F) / (this.most - 0.6F), 0.0F, 1.0F);
		return this.downSlow + (this.downFast - this.downSlow) * (float) Math.pow(quick, 0.85);
	}
}
