package life.shizune.mistinn.thorn;

import life.shizune.mistinn.living.Clip;
import org.jspecify.annotations.Nullable;

/** Everything the thorncrown may be doing, by the number it is told by. A new one goes at the end. */
public enum ThornMove {
	NONE(null),
	SNAP(ThornGround.SNAP), SLAM_LEFT(ThornGround.SLAM_LEFT), SLAM_RIGHT(ThornGround.SLAM_RIGHT), SLAMS(ThornGround.SLAMS),
	RAKE_LEFT(ThornGround.RAKE_LEFT), RAKE_RIGHT(ThornGround.RAKE_RIGHT), GORE(ThornGround.GORE),
	CHARGE(ThornGreat.CHARGE), POUNCE(ThornGreat.POUNCE), TAIL_ROUND_LEFT(ThornGreat.TAIL_ROUND_LEFT), TAIL_ROUND_RIGHT(ThornGreat.TAIL_ROUND_RIGHT),
	TAIL_DOWN(ThornGreat.TAIL_DOWN), FUNERAL(ThornGreat.FUNERAL),
	SIDESTEP_LEFT(ThornGreat.SIDESTEP_LEFT), SIDESTEP_RIGHT(ThornGreat.SIDESTEP_RIGHT), BACKSTEP(ThornGreat.BACKSTEP),
	SOAR(ThornLeap.SOAR), STOOP(ThornLeap.STOOP), LUNGE(ThornLeap.LUNGE), SWIM(ThornLeap.SWIM),
	SEIZE_LEFT(ThornPrey.SEIZE_LEFT), SEIZE_RIGHT(ThornPrey.SEIZE_RIGHT), PIN(ThornPrey.PIN),
	ROAR(ThornRites.ROAR), BRISTLES(ThornRites.BRISTLES), RECALL(ThornRites.RECALL), PLANT(ThornRites.PLANT),
	MOURN(ThornRites.MOURN), RISE_UP(ThornRites.RISE_UP), WATCH(ThornRites.WATCH), LICK(ThornRites.LICK), YAWN(ThornRites.YAWN),
	FLINCH_LEFT(ThornFeels.FLINCH_LEFT), FLINCH_RIGHT(ThornFeels.FLINCH_RIGHT), STAGGER(ThornFeels.STAGGER), CROWN_LEFT(ThornFeels.CROWN_LEFT),
	CROWN_RIGHT(ThornFeels.CROWN_RIGHT), TAIL_LOST(ThornFeels.TAIL_LOST), FALL_LEFT(ThornFeels.FALL_LEFT), FALL_RIGHT(ThornFeels.FALL_RIGHT),
	DOWN_LEFT(ThornFeels.DOWN_LEFT), DOWN_RIGHT(ThornFeels.DOWN_RIGHT), UP_LEFT(ThornFeels.UP_LEFT), UP_RIGHT(ThornFeels.UP_RIGHT),
	DIES(ThornFeels.DIES), WITHDRAW(ThornLeap.WITHDRAW),
	SETTLES(ThornManners.SETTLES), CHIN(ThornManners.CHIN), SCRATCH_LEFT(ThornManners.SCRATCH_LEFT), SCRATCH_RIGHT(ThornManners.SCRATCH_RIGHT), WAG(ThornManners.WAG),
	TILT(ThornManners.TILT), STRETCH(ThornManners.STRETCH), DRIES(ThornManners.DRIES), DIGS(ThornManners.DIGS);

	private static final ThornMove[] ALL = values();
	public final @Nullable Clip clip;

	ThornMove(final @Nullable Clip clip) {
		this.clip = clip;
	}

	public static ThornMove of(final int number) {
		return number >= 0 && number < ALL.length ? ALL[number] : NONE;
	}

	/** How long it takes, in ticks. */
	public int ticks() {
		return this.clip == null ? 0 : Math.round(this.clip.length * 20.0F);
	}

	/** The same thing done to the other side; itself if it has no sides. */
	public ThornMove other() {
		String name = this.name();
		return name.endsWith("_LEFT") ? valueOf(name.substring(0, name.length() - 4) + "RIGHT") : name.endsWith("_RIGHT") ? valueOf(name.substring(0, name.length() - 5) + "LEFT") : this;
	}

	/** This, or the same to the other side, whichever is done to its left ({@code left}) or its right. */
	public ThornMove side(final boolean left) {
		return this.name().endsWith("_LEFT") == left ? this : this.other();
	}

	/** What it goes on with once this has run its length. */
	ThornMove next() {
		return switch (this) {
			case FALL_LEFT -> DOWN_LEFT;
			case FALL_RIGHT -> DOWN_RIGHT;
			case DOWN_LEFT -> UP_LEFT;
			case DOWN_RIGHT -> UP_RIGHT;
			case SOAR -> STOOP;
			case MOURN -> RISE_UP;
			case RISE_UP -> ROAR;
			case LICK, YAWN, SETTLES, CHIN, SCRATCH_LEFT, SCRATCH_RIGHT, WAG, TILT -> WATCH;
			default -> NONE;
		};
	}

	/** Whether it is done to it rather than by it: struck, down, getting up again. */
	public boolean suffered() {
		return this.ordinal() >= FLINCH_LEFT.ordinal() && this.ordinal() <= UP_RIGHT.ordinal();
	}

	/** Whether it is only passing the time: nothing is lost if it leaves off. */
	public boolean idle() {
		return this == NONE || this == SWIM || this.lies() || this == MOURN || this == SETTLES;
	}

	/** Whether it has lain down to look on. */
	public boolean lies() {
		return switch (this) {
			case WATCH, LICK, YAWN, CHIN, SCRATCH_LEFT, SCRATCH_RIGHT, WAG, TILT -> true;
			default -> false;
		};
	}

	/** Whether it goes round until something ends it. */
	public boolean round() {
		return this.clip != null && this.clip.round;
	}

	/** Whether any part of this move has to meet somebody where it is seen to land. */
	public boolean strikes() {
		return !ThornStrikes.swings(this).isEmpty() || !ThornStrikes.falls(this).isEmpty();
	}

	/** Whether it is only ever done to another great beast. */
	public boolean butchers() {
		return this == SEIZE_LEFT || this == SEIZE_RIGHT || this == PIN;
	}

	/** Whether it is done in the water and nowhere else. */
	public boolean swum() {
		return this == SWIM || this == LUNGE;
	}

	/** Whether it lies on its side. */
	public boolean down() {
		return this == FALL_LEFT || this == FALL_RIGHT || this == DOWN_LEFT || this == DOWN_RIGHT || this == DIES;
	}
}
