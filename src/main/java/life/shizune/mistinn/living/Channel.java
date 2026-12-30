package life.shizune.mistinn.living;

/**
 * What a move of the body may ask for, on top of its standing, going and flying: metres for the shifts, degrees for the
 * turns, and shares from 0 to 1 for the rest. Hardly any of these is a joint; the joints follow from them, so that whatever
 * a move asks for is still borne by the feet and passed along the spine.
 */
public enum Channel {
	/** The whole trunk out to its left, up, and ahead; and the chest alone up. */
	SWAY, HEAVE, SURGE, RISE,
	/** How far the trunk is reared up about the hips. */
	REAR,
	/** The pelvis and the chest, each turned to the left, nose down, and left side up. */
	PELVIS_YAW, PELVIS_PITCH, PELVIS_ROLL,
	CHEST_YAW, CHEST_PITCH, CHEST_ROLL,
	/** Where the head is held, out of the place it has at rest over the feet: to the left, up, and ahead. */
	HEAD_X, HEAD_Y, HEAD_Z,
	/** Which way it points, and how far the neck is bowed out to the left and up between the two ends. */
	HEAD_YAW, HEAD_PITCH, HEAD_ROLL, BOW_X, BOW_Y,
	/** How far the head goes for what the body is aimed at rather than for the place above. The feet and claws have one each. */
	HEAD_AIM,
	JAW, LIDS,
	/** The root of the tail, and how much more each joint after it is turned the same way, toward the tip. */
	TAIL_YAW, TAIL_PITCH, CURL_YAW, CURL_PITCH,
	/** How hard the tail is held to that: 0 for hanging as it will. */
	TAIL_HELD,
	/** How much of the pitch of the hips the tail counters to stay level. */
	TAIL_BALANCE,
	/** How far it is from looking about for itself: 0 for free, 1 for held by the move. */
	INTENT,
	/** How much deeper than at rest it breathes. */
	BREATH,
	/** How far the ribs of the breast stand open, and how brightly the fire behind them, in the throat and in the wings burns. */
	CAGE, FIRE, THROAT, SAILS,
	/** Each foot held off its place: to the left, up, ahead, how firmly, how far it hangs from the trunk instead of standing, and how far it goes for the aim. */
	LEFT_HIND_X, LEFT_HIND_Y, LEFT_HIND_Z, LEFT_HIND_HELD, LEFT_HIND_LOOSE, LEFT_HIND_AIM,
	LEFT_FORE_X, LEFT_FORE_Y, LEFT_FORE_Z, LEFT_FORE_HELD, LEFT_FORE_LOOSE, LEFT_FORE_AIM,
	RIGHT_HIND_X, RIGHT_HIND_Y, RIGHT_HIND_Z, RIGHT_HIND_HELD, RIGHT_HIND_LOOSE, RIGHT_HIND_AIM,
	RIGHT_FORE_X, RIGHT_FORE_Y, RIGHT_FORE_Z, RIGHT_FORE_HELD, RIGHT_FORE_LOOSE, RIGHT_FORE_AIM,
	/** Each wing: raised, swept back, its leading edge turned down, folded, and its fingers fanned. */
	LEFT_WING_RAISE, LEFT_WING_SWEEP, LEFT_WING_TWIST, LEFT_WING_FOLD, LEFT_WING_FAN,
	/** The claw of each wing held at a place over the ground: to the left, up, ahead, how firmly, and how far for the aim. */
	LEFT_CLAW_X, LEFT_CLAW_Y, LEFT_CLAW_Z, LEFT_CLAW_HELD, LEFT_CLAW_AIM,
	RIGHT_WING_RAISE, RIGHT_WING_SWEEP, RIGHT_WING_TWIST, RIGHT_WING_FOLD, RIGHT_WING_FAN,
	RIGHT_CLAW_X, RIGHT_CLAW_Y, RIGHT_CLAW_Z, RIGHT_CLAW_HELD, RIGHT_CLAW_AIM,
	/** How far the forelegs and the hind legs are folded under it, and how far it has gone over on its side, in degrees. */
	KNEEL, SIT, TOPPLE,
	/**
	 * How far the move itself has taken it since it began: metres ahead, to its left and up, and degrees come round to its
	 * left. The body does not read these; whoever moves the creature does, and the feet answer for them.
	 */
	GO_AHEAD, GO_LEFT, GO_UP, GO_TURN;

	private static final Channel[] ALL = values();
	public static final int COUNT = ALL.length;
	/** How many channels hold a foot, and how many a wing. */
	static final int FOOT = 6;
	static final int WING = RIGHT_WING_RAISE.ordinal() - LEFT_WING_RAISE.ordinal();

	/** The channel that does on the other side what this one does on this. */
	Channel other() {
		String name = this.name();
		if (name.startsWith("LEFT_")) {
			return valueOf("RIGHT_" + name.substring(5));
		}
		return name.startsWith("RIGHT_") ? valueOf("LEFT_" + name.substring(6)) : this;
	}

	/** Whether it counts to the left, and so counts the other way in a mirror. The wings are counted each from its own side. */
	boolean sided() {
		String name = this.name();
		return this == SWAY || this == TOPPLE || this == GO_LEFT || this == GO_TURN || name.endsWith("_YAW") || name.endsWith("_ROLL") || name.endsWith("_X");
	}

	/** The first of those that hold this foot, by the foot's place in the walk's order. */
	static int foot(final int leg) {
		return LEFT_HIND_X.ordinal() + leg * FOOT;
	}

	/** The first of those that hold this wing: 0 for the left. */
	static int wing(final int side) {
		return LEFT_WING_RAISE.ordinal() + side * WING;
	}
}
