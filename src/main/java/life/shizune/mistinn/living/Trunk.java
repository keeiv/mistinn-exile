package life.shizune.mistinn.living;

/**
 * How the trunk rides on the legs. Pelvis and chest are each a weight borne by the two feet under them: they rise as those
 * feet do, dip toward the side whose foot is in the air, lean over the feet that bear, and pitch when the creature gathers
 * way or sheds it. All of it lags, because all of it is heavy.
 */
final class Trunk {
	final Weight pelvisHigh;
	final Weight chestHigh;
	final Weight pelvisSide;
	final Weight chestSide;
	final Weight pelvisRoll;
	final Weight chestRoll;
	final Weight pelvisYaw;
	final Weight chestYaw;
	final Weight pitch;
	final Weight surge;
	/** The ground each end stands on, as its feet have it. */
	private final Weight hindGround;
	private final Weight foreGround;
	private final Build build;
	/** How far each end's legs reach, and how far under that end they hang, hind and fore. */
	private final float[] reach;
	private final float[] hangs;

	Trunk(final Build build, final float[] reach, final float[] hangs) {
		this.reach = reach;
		this.hangs = hangs;
		float pace = build.trunkPace();
		this.build = build;
		this.pelvisHigh = new Weight(pace * 1.5F, 0.72F);
		this.chestHigh = new Weight(pace * 1.5F, 0.72F);
		this.pelvisSide = new Weight(pace, 0.9F);
		this.chestSide = new Weight(pace, 0.9F);
		this.pelvisRoll = new Weight(pace * 1.1F, 0.7F);
		this.chestRoll = new Weight(pace, 0.7F);
		this.pelvisYaw = new Weight(pace, 0.85F);
		this.chestYaw = new Weight(pace, 0.85F);
		this.pitch = new Weight(pace * 0.9F, 0.55F);
		this.surge = new Weight(pace, 0.8F);
		this.hindGround = new Weight(0.9F, 1.0F);
		this.foreGround = new Weight(0.9F, 1.0F);
	}

	/** Puts it at rest over ground at this height. */
	void put(final double origin, final Gait gait) {
		float hind = (float) (Math.min(gait.legs[0].y, gait.legs[2].y) - origin);
		float fore = (float) (Math.min(gait.legs[1].y, gait.legs[3].y) - origin);
		this.hindGround.put(hind);
		this.foreGround.put(fore);
		this.pelvisHigh.put(hind + this.build.pelvisHigh());
		this.chestHigh.put(fore + this.build.chestHigh());
	}

	/** The creature's own feet have been counted from a new height: everything kept is moved to match. */
	void raise(final float by) {
		this.hindGround.at -= by;
		this.foreGround.at -= by;
		this.pelvisHigh.at -= by;
		this.chestHigh.at -= by;
	}

	/** Moves the trunk on. The gathering of way is in metres a second, each second. */
	void step(final Gait gait, final Gait.Way way, final double origin, final float worked, final float aloft, final float[] asked,
		final float time) {
		float cos = (float) Math.cos(way.yaw());
		float sin = (float) Math.sin(way.yaw());
		float gathering = way.gathering();
		float quick = Math.clamp(worked / this.build.most(), 0.0F, 1.0F);
		float leans = 0.62F - 0.42F * quick;
		float stands = 1.0F - aloft;
		// what was found right for legs three metres and a half long goes with the length of these
		float size = this.build.leg() / 3.4F;
		for (int end = 0; end < 2; end++) {
			Leg left = gait.legs[end];
			Leg right = gait.legs[end + 2];
			float weight = left.load + right.load + 1.0E-3F;
			float l = left.load / weight;
			float r = right.load / weight;
			float leftX = across(left, way, cos, sin);
			float rightX = across(right, way, cos, sin);
			float leftZ = along(left, way, cos, sin);
			float rightZ = along(right, way, cos, sin);
			float middle = end == 0 ? -this.build.hindBehind() : this.build.foreAhead();
			// over a leg that has fallen behind or not yet come under, it rides lower: a weight on a strut
			float sinks = (l * square(leftZ - middle) + r * square(rightZ - middle)) / (2.0F * this.build.leg()) * 0.55F;
			// it stands no higher over its lower foot than that leg can reach
			// and it goes down to meet a step before the foot is there, on the leg that is left bearing
			float low = (float) (Math.min(under(left), under(right)) - origin);
			float ground = (float) (l * (left.y - origin) + r * (right.y - origin));
			ground = Math.min(ground, low + 0.2F * size) * stands;
			Weight under = end == 0 ? this.hindGround : this.foreGround;
			under.toward(ground, time);
			float side = Math.clamp((l * leftX + r * rightX) * leans, -0.4F * size, 0.4F * size) * stands;
			// the hip whose foot is in the air drops
			float roll = (l - r) * (end == 0 ? 2.8F : 2.0F) * (1.0F - 0.35F * quick) * stands;
			// and goes ahead with that foot
			float turn = Math.clamp(-(leftZ - rightZ) * (end == 0 ? 2.6F : 1.9F) / size, -6.0F, 6.0F) * stands;
			float high = end == 0 ? this.build.pelvisHigh() : this.build.chestHigh();
			float want = under.at + high - sinks;
			want -= this.over(gait.near(), left, leftX, leftZ - middle, want, end, origin) + this.over(gait.near(), right, rightX, rightZ - middle, want, end, origin);
			// nor so low that a foot set on something high has nowhere to fold to
			float least = (float) (Math.max(over(left), over(right)) - origin) + this.reach[end] * 0.66F + this.hangs[end];
			if (way.detail()) {
				float share = end == 0 ? 1.0F - this.build.foreShare() : this.build.foreShare();
				want -= Math.clamp(weight - share, 0.0F, 0.3F) * 0.45F * size * stands;
			}
			want = Math.max(want, least);
			// what a move asks for is not fought by any of that
			boolean held = left.held > 0.5F || right.held > 0.5F || left.loose > 0.05F || right.loose > 0.05F;
			want = held ? under.at + high : want;
			// the end that takes the step sinks first, rolling toward the foot that took it
			float impact = left.struck + right.struck;
			float falls = way.detail() ? Math.min(2.2F, impact) * 0.72F * size * stands : impact * 0.16F * size;
			float rock = way.detail() ? (right.struck - left.struck) * 12.0F * stands : 0.0F;
			if (end == 0) {
				this.pelvisHigh.knock(-falls);
				this.pelvisRoll.knock(rock);
				this.pelvisHigh.toward(want + asked[Channel.HEAVE.ordinal()], time);
				this.pelvisSide.toward(side + asked[Channel.SWAY.ordinal()], time);
				this.pelvisRoll.toward(roll, time);
				this.pelvisYaw.toward(turn - way.turning() * 10.0F, time);
			} else {
				this.chestHigh.knock(-falls);
				this.chestRoll.knock(rock);
				this.chestHigh.toward(want + asked[Channel.HEAVE.ordinal()] + asked[Channel.RISE.ordinal()], time);
				this.chestSide.toward(side + asked[Channel.SWAY.ordinal()], time);
				this.chestRoll.toward(roll, time);
				this.chestYaw.toward(turn + way.turning() * 14.0F, time);
			}
		}
		// shedding way it goes down in front; gathering it, down behind
		this.pitch.toward(Math.clamp(-gathering * 1.9F, -4.5F, 6.5F), time);
		this.surge.toward(Math.clamp(-gathering * 0.07F, -0.16F, 0.2F) + asked[Channel.SURGE.ordinal()], time);
	}

	/** Driven by a blow: the end that was struck gives most, and rolls away under it. */
	void struck(final float left, final float ahead, final boolean fore, final float hard) {
		this.chestSide.knock(left * hard * (fore ? 1.1F : 0.3F));
		this.pelvisSide.knock(left * hard * (fore ? 0.3F : 1.1F));
		this.chestRoll.knock(-left * hard * (fore ? 34.0F : 10.0F));
		this.pelvisRoll.knock(-left * hard * (fore ? 10.0F : 34.0F));
		this.surge.knock(ahead * hard * 0.9F);
		this.pitch.knock(ahead * hard * -14.0F);
	}

	/** How much lower this end has to ride for a foot that bears to stay where it is. */
	private float over(final float near, final Leg leg, final float across, final float along, final float high, final int end, final double origin) {
		if (!leg.down) {
			return 0.0F;
		}
		float wide = end == 0 ? this.build.hindWide() : this.build.foreWide();
		wide *= near;
		float out = square(Math.abs(across) - wide) + square(along);
		float most = square(this.reach[end] * (end == 0 ? 0.972F : 0.955F));
		float top = (float) (leg.y - origin) + (float) Math.sqrt(Math.max(most * 0.25F, most - out)) + this.hangs[end];
		return Math.clamp(high - top, 0.0F, 0.22F * this.build.leg()) * Math.clamp(leg.load * 3.6F, 0.0F, 1.0F);
	}

	private static double under(final Leg leg) {
		return leg.down ? leg.y : leg.swing > 0.15F ? leg.toY : leg.fromY;
	}

	private static double over(final Leg leg) {
		return leg.down ? leg.y : leg.swing > 0.15F ? Math.max(leg.toY, leg.y) : leg.fromY;
	}

	private static float square(final float of) {
		return of * of;
	}

	private static float across(final Leg leg, final Gait.Way way, final float cos, final float sin) {
		return (float) ((leg.x - way.x()) * cos + (leg.z - way.z()) * sin);
	}

	private static float along(final Leg leg, final Gait.Way way, final float cos, final float sin) {
		return (float) (-(leg.x - way.x()) * sin + (leg.z - way.z()) * cos);
	}
}
