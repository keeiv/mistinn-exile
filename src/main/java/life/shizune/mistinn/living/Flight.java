package life.shizune.mistinn.living;

import org.joml.Quaternionf;

/**
 * How it carries itself in the air: how hard it has to beat its wings to stay there, how the beat goes, how far it lies
 * over into a turn, and how it stands on its tail to hang in one place or puts its nose down to come at someone.
 */
final class Flight {
	private static final float RAD = (float) Math.PI / 180.0F;
	/** The share of a beat its wings are on the way down, which is the slow, hard part of it. */
	private static final float DOWNWARD = 0.56F;
	/** How fast it has to go for its wings to bear it held still, in metres a second. */
	private static final float GLIDES = 13.0F;

	/** Whether it has wings to beat; one without lies along the way it is going and no more. */
	private final boolean winged;
	/** How far off the ground it is, as its body has it: 0 standing, 1 borne by its wings alone. */
	float aloft;
	/** Where in a beat its wings are, and how hard they are beating: 0 for held out still. */
	float beat;
	float effort;
	/** How far its nose is down, and its left side up, in degrees. */
	final Weight tilt;
	final Weight bank;
	/** The furthest it lies over, in degrees. */
	private final float over;
	private final Weight works = new Weight(0.7F, 1.0F);
	/** How far the beat of its wings has lifted its trunk. */
	private final Weight lift = new Weight(1.6F, 0.7F);
	/** How far its feet are put out for the ground. */
	float reaching;
	private boolean beats;

	Flight(final boolean winged, final boolean blown) {
		this.winged = winged;
		this.tilt = new Weight(blown ? 1.0F : 0.5F, 0.9F);
		this.bank = new Weight(blown ? 1.5F : 0.45F, 0.9F);
		this.over = blown ? 72.0F : 52.0F;
	}

	/** Moves it on. {@code speed} and {@code climb} are in metres a second, {@code turning} in radians a second, {@code above} how high over the ground its feet are. */
	void step(final float speed, final float climb, final float turning, final float above, final float asked, final float time) {
		float hangs = this.winged ? 1.0F - Math.clamp(speed / GLIDES, 0.0F, 1.0F) : 0.0F;
		float wants = this.winged ? Math.clamp(hangs * 0.9F + climb * 0.14F + 0.12F, 0.0F, 1.25F) : 0.0F;
		// falling with way on it does not beat at all, and brakes with everything it has
		wants = climb < -5.0F ? Math.max(0.0F, wants - 0.7F) : wants;
		this.effort = this.works.toward(Math.max(wants, asked) * this.aloft, time);
		float pace = 0.52F + 0.34F * Math.clamp(this.effort, 0.0F, 1.2F);
		float was = this.beat;
		// wings held out still come to rest a little above level, not wherever they happened to be
		if (this.effort > 0.06F || this.beat > 0.02F) {
			this.beat += pace * time;
		}
		this.beats = this.beat >= 1.0F || was == 0.0F && this.beat > 0.0F && this.effort > 0.2F;
		this.beat %= 1.0F;
		float falls = (float) Math.toDegrees(Math.atan2(-climb, Math.max(speed, 4.0F)));
		float nose = -34.0F * hangs * (climb > -4.0F ? 1.0F : 0.4F) + falls * 0.82F * (1.0F - hangs * 0.6F);
		this.tilt.toward(Math.clamp(nose, -48.0F, 66.0F) * this.aloft, time);
		float over = (float) Math.toDegrees(Math.atan2(speed * turning, 9.81F));
		this.bank.toward(Math.clamp(over, -this.over, this.over) * this.aloft, time);
		float borne = this.beat < DOWNWARD ? (float) Math.sin(Math.PI * this.beat / DOWNWARD) : -0.6F * (float) Math.sin(Math.PI * (this.beat - DOWNWARD) / (1.0F - DOWNWARD));
		this.lift.toward(borne * 0.62F * this.effort * this.aloft, time);
		float near = 1.0F - Math.clamp((above - 1.5F) / 8.0F, 0.0F, 1.0F);
		this.reaching += (near * Math.clamp(1.4F - speed / 14.0F, 0.0F, 1.0F) - this.reaching) * Math.min(1.0F, time * 4.0F);
	}

	/** Whether its wings have just begun a new stroke down: for the ears and for the dust. */
	boolean beats() {
		return this.beats;
	}

	float lift() {
		return this.lift.at;
	}

	/** How it lies in the air, against facing level. */
	Quaternionf attitude(final Quaternionf into) {
		return into.rotationX(this.tilt.at * RAD).rotateZ(this.bank.at * RAD);
	}

	/** Its stroke now: 1 with the wings at the top of it, -1 at the bottom. */
	private float stroke() {
		if (this.beat < DOWNWARD) {
			return (float) Math.cos(Math.PI * even(this.beat / DOWNWARD));
		}
		return -(float) Math.cos(Math.PI * even((this.beat - DOWNWARD) / (1.0F - DOWNWARD)));
	}

	private static float even(final float t) {
		return t * 0.45F + t * t * (3.0F - 2.0F * t) * 0.55F;
	}

	/** How each wing is laid out in the air: spread and beating, or held out still. */
	Wing.Laid laid(final int side) {
		float works = Math.clamp(this.effort, 0.0F, 1.2F);
		float stroke = this.stroke();
		float up = this.beat < DOWNWARD ? 0.0F : (float) Math.sin(Math.PI * (this.beat - DOWNWARD) / (1.0F - DOWNWARD));
		float down = this.beat < DOWNWARD ? (float) Math.sin(Math.PI * this.beat / DOWNWARD) : 0.0F;
		float raise = 9.0F + stroke * 40.0F * works;
		// coming down fast it draws them half in
		float stoops = Math.clamp((this.tilt.at - 22.0F) / 34.0F, 0.0F, 1.0F);
		float fold = up * 0.40F * works + stoops * 0.46F;
		// the wing on the inside of a turn is held a little in, and lower
		float inner = Math.clamp(-side * this.bank.at / 52.0F, 0.0F, 1.0F);
		return new Wing.Laid(raise - 6.0F * inner, -7.0F * down * works + 26.0F * stoops + 6.0F * inner, 13.0F * down * works - 9.0F * up * works, fold + 0.08F * inner, down * works * 0.5F);
	}
}
