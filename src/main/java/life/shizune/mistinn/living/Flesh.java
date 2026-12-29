package life.shizune.mistinn.living;

/**
 * What lies between its bones and its hide: the breath that lifts its ribs, the gut that goes on down after the trunk has
 * stopped, the eyes and their lids, and the ribs of the breast, which stand open like the leaves of a lamp when the fire
 * behind them is let out.
 */
final class Flesh {
	private static final float RAD = (float) Math.PI / 180.0F;
	/** How long the lids take to close and open again. */
	private static final float BLINK = 0.30F;
	/** How many ribs of the breast there are on a side, the topmost first. */
	private static final int RIBS = 6;
	private final int belly;
	private final int heart;
	private final int[][] cage = new int[RIBS][];
	private final int[] eyes;
	private final int[] lids;
	private final Weight sag = new Weight(1.05F, 0.4F);
	private final Weight[] leaves = new Weight[RIBS];
	private double bellyWas;
	private float blinkIn = 3.0F;
	private float blink;
	private int seed = 7919;
	/** How full of breath it is, 0 to 1. */
	float full;

	Flesh(final Skeleton bones) {
		this.belly = bones.find("belly");
		this.heart = bones.find("heart");
		for (int i = 0; i < RIBS; i++) {
			this.leaves[i] = new Weight(2.5F - 0.16F * i, 0.32F);
			this.cage[i] = new int[] {bones.find("cage" + (i + 1) + "_l"), bones.find("cage" + (i + 1) + "_r")};
		}
		this.eyes = new int[] {bones.find("eye_l"), bones.find("eye_r")};
		this.lids = new int[] {bones.find("lid_l"), bones.find("lid_r")};
	}

	int heart() {
		return this.heart;
	}

	/** Struck: it shuts its eyes for a moment. */
	void wince(final float hard) {
		this.blink = Math.max(this.blink, Math.min(BLINK, 0.15F + hard * 0.2F));
	}

	/** Turns the eyes and closes the lids: now and then of themselves, and whenever a move asks it. */
	void face(final Pose pose, final float yaw, final float pitch, final float closed, final float time) {
		this.blinkIn -= time;
		if (this.blinkIn <= 0.0F) {
			this.seed = this.seed * 1103515245 + 12345;
			this.blinkIn = 4.0F + (this.seed >>> 16 & 0x7FFF) / 32768.0F * 7.0F;
			this.blink = BLINK;
		}
		this.blink = Math.max(0.0F, this.blink - time);
		float shut = Math.max(Math.clamp(closed, 0.0F, 1.0F), (float) Math.sin(Math.PI * this.blink / BLINK));
		for (int i = 0; i < 2; i++) {
			pose.turn[this.eyes[i]].rotationY(yaw * RAD).rotateX(pitch * RAD);
			pose.carry(this.eyes[i]);
			pose.shift[this.lids[i]].set(0.0F, -0.36F * shut, 0.0F);
			pose.carry(this.lids[i]);
		}
	}

	/** Breathes: {@code breath} counts breaths, {@code deep} is how deep they are. */
	void step(final Body body, final float breath, final float deep, final float open, final float time) {
		Pose pose = body.pose;
		// in over two fifths of it, out over the rest, with a rest at the bottom
		float at = breath % 1.0F;
		this.full = at < 0.42F ? Leg.ease(at / 0.42F) : at < 0.85F ? 1.0F - Leg.ease((at - 0.42F) / 0.43F) : 0.0F;
		float swell = this.full * deep;
		for (int i = 0; i < RIBS; i++) {
			// the lowest pair is loosest, and goes furthest and last
			float want = open * (0.66F + 0.075F * i) + swell * 0.07F;
			float turned = this.leaves[i].toward(want, time) * 46.0F * RAD;
			for (int side = 0; side < 2; side++) {
				float s = side == 0 ? 1.0F : -1.0F;
				pose.turn[this.cage[i][side]].rotationY(s * turned).rotateZ(s * turned * 0.35F);
				pose.shift[this.cage[i][side]].set(s * swell * 0.07F, swell * 0.03F, 0.0F);
			}
		}
		pose.swell[this.heart].set(1.0F + 0.1F * swell);
		pose.shift[this.belly].zero();
		pose.carry(this.belly);
		double here = body.y + pose.at[this.belly].y;
		if (Math.abs(here - this.bellyWas) > 1.0) {
			this.bellyWas = here;
		}
		this.sag.at -= (float) (here - this.bellyWas);
		this.bellyWas = here;
		float hangs = Math.clamp(this.sag.toward(0.0F, time), -0.3F, 0.24F);
		pose.shift[this.belly].set(0.0F, hangs - swell * 0.07F, 0.0F);
	}
}
