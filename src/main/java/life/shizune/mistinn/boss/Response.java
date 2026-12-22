package life.shizune.mistinn.boss;

import net.minecraft.world.phys.Vec3;

/**
 * What a hunter did once a tell began. A roll is told apart by where it went (to a side, away, or in past the
 * boss), a walk by whether it only stepped aside, gave ground, or turned and ran, a skytow line by whether it carried
 * them off or in past the boss; a jump, a swing begun before the blow fell (a trade), and taking it standing are the rest. Each starts a fight a little likely ({@link #prior}),
 * the plain answers more than the rare ones.
 */
public enum Response {
	ROLL_LEFT(0.5),
	ROLL_RIGHT(0.5),
	ROLL_BACK(0.5),
	ROLL_IN(0.15),
	STEP_LEFT(0.15),
	STEP_RIGHT(0.15),
	BACK_OFF(0.4),
	RUN(0.1),
	JUMP(0.1),
	TRADE(0.4),
	STAY(0.5),
	TOW_OUT(0.02),
	TOW_IN(0.02);

	/** How high a jump has a hunter's feet as a blow falls: a low sweep passes under. */
	public static final double JUMP_HEIGHT = 1.1;
	/** How far a roll carries a hunter, in blocks. */
	public static final double ROLL_DISTANCE = 3.2;
	/** How far a skytow line carries a hunter before it lets go, in blocks. */
	public static final double TOW_DISTANCE = 6.5;
	/** How far a hunter steps aside, at most, and how fast, blocks per tick. */
	private static final double STEP = 1.8;
	private static final double STEP_SPEED = 0.13;
	/** How far a hunter walks back during a tell, at most. */
	private static final double BACK = 2.5;
	private static final double BACK_SPEED = 0.12;
	/** How far a hunter who turns and runs gets, at most. */
	private static final double FLED = 6.0;
	private static final double RUN_SPEED = 0.26;

	/** The pseudo-count this answer starts a fight with. */
	public final double prior;

	Response(final double prior) {
		this.prior = prior;
	}

	public boolean roll() {
		return this == ROLL_LEFT || this == ROLL_RIGHT || this == ROLL_BACK || this == ROLL_IN;
	}

	/** Whether the hunter's feet are on the ground when the blow falls: a jump's are not. */
	public boolean grounded() {
		return this != JUMP;
	}

	/**
	 * Where this answer takes a hunter over {@code ticks} of a tell, from where they stood: {@code left} is their
	 * left as they face the boss, {@code back} the way straight away from it (both flat, unit length).
	 */
	public Vec3 offset(final Vec3 left, final Vec3 back, final int ticks) {
		return switch (this) {
			case ROLL_LEFT -> left.scale(ROLL_DISTANCE);
			case ROLL_RIGHT -> left.scale(-ROLL_DISTANCE);
			case ROLL_BACK -> back.scale(ROLL_DISTANCE);
			case ROLL_IN -> back.scale(-ROLL_DISTANCE);
			case STEP_LEFT -> left.scale(Math.min(STEP, STEP_SPEED * ticks));
			case STEP_RIGHT -> left.scale(-Math.min(STEP, STEP_SPEED * ticks));
			case BACK_OFF -> back.scale(Math.min(BACK, BACK_SPEED * ticks));
			case RUN -> back.scale(Math.min(FLED, RUN_SPEED * ticks));
			case TOW_OUT -> back.scale(TOW_DISTANCE);
			case TOW_IN -> back.scale(-TOW_DISTANCE);
			case JUMP, TRADE, STAY -> Vec3.ZERO;
		};
	}
}
