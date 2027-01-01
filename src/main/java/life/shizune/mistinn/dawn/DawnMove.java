package life.shizune.mistinn.dawn;

import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.living.Clip;
import life.shizune.mistinn.wits.Act;
import life.shizune.mistinn.wits.Strike;
import org.jspecify.annotations.Nullable;

/** Everything the dawnmane may be doing, by the number it is told by. A new one goes at the end. */
public enum DawnMove implements Act {
	NONE(null),
	BITE(DawnGround.BITE), TEAR_LEFT(DawnGround.TEAR_LEFT), TEAR_RIGHT(DawnGround.TEAR_RIGHT), CLAW_LEFT(DawnGround.CLAW_LEFT), CLAW_RIGHT(DawnGround.CLAW_RIGHT),
	CLAWS_LEFT(DawnGround.CLAWS_LEFT), CLAWS_RIGHT(DawnGround.CLAWS_RIGHT), SMASH(DawnGround.SMASH), HOOK(DawnGround.HOOK),
	PASS_LEFT(DawnRun.PASS_LEFT), PASS_RIGHT(DawnRun.PASS_RIGHT), POUNCE(DawnRun.POUNCE), RUSH(DawnRun.RUSH), SICKLE_LEFT(DawnRun.SICKLE_LEFT), SICKLE_RIGHT(DawnRun.SICKLE_RIGHT),
	SICKLE_DOWN(DawnRun.SICKLE_DOWN), FLARE(DawnRun.FLARE), SPRING_BACK(DawnRun.SPRING_BACK), SLIP_LEFT(DawnRun.SLIP_LEFT), SLIP_RIGHT(DawnRun.SLIP_RIGHT),
	RETURN(DawnLight.RETURN), PACK(DawnLight.PACK), IGNITE(DawnLight.IGNITE), DAYBREAK_RISE(DawnLight.DAYBREAK_RISE), DAYBREAK(DawnLight.DAYBREAK), SPENT(DawnLight.SPENT),
	TREAD(DawnLight.TREAD), PLUNGE(DawnLight.PLUNGE),
	HOWL(DawnRites.HOWL), ROAR(DawnRites.ROAR), LEAVE(DawnRites.LEAVE),
	FLINCH_LEFT(DawnFeels.FLINCH_LEFT), FLINCH_RIGHT(DawnFeels.FLINCH_RIGHT), STAGGER(DawnFeels.STAGGER), TRIP(DawnFeels.TRIP), HORN_LEFT(DawnFeels.HORN_LEFT), HORN_RIGHT(DawnFeels.HORN_RIGHT),
	TAIL_LOST(DawnFeels.TAIL_LOST), FALL_LEFT(DawnFeels.FALL_LEFT), FALL_RIGHT(DawnFeels.FALL_RIGHT), DOWN_LEFT(DawnFeels.DOWN_LEFT), DOWN_RIGHT(DawnFeels.DOWN_RIGHT),
	UP_LEFT(DawnFeels.UP_LEFT), UP_RIGHT(DawnFeels.UP_RIGHT), DIES(DawnFeels.DIES),
	LIES_DOWN(DawnManners.LIES_DOWN), REST(DawnManners.REST), SLEEPS(DawnManners.SLEEPS), GETS_UP(DawnManners.GETS_UP), SHAKE(DawnManners.SHAKE), SNIFFS(DawnManners.SNIFFS), TILT(DawnManners.TILT),
	MARKS(DawnRites.MARKS);

	private static final DawnMove[] ALL = values();
	private final @Nullable Clip clip;

	DawnMove(final @Nullable Clip clip) {
		this.clip = clip;
	}

	public static DawnMove of(final int number) {
		return number >= 0 && number < ALL.length ? ALL[number] : NONE;
	}

	@Override
	public @Nullable Clip clip() {
		return this.clip;
	}

	@Override
	public List<Strike.Swing> swings() {
		return DawnStrikes.swings(this);
	}

	@Override
	public List<Strike.Fall> falls() {
		return DawnStrikes.falls(this);
	}

	@Override
	public String family() {
		return "dawnmane." + this.stem().toLowerCase(Locale.ROOT);
	}

	@Override
	public boolean aimed() {
		return this == BITE || this == TEAR_LEFT || this == TEAR_RIGHT;
	}

	@Override
	public boolean turned() {
		return this == RETURN;
	}

	/** Its name without the side it is done to. */
	private String stem() {
		String name = this.name();
		return name.endsWith("_LEFT") ? name.substring(0, name.length() - 5) : name.endsWith("_RIGHT") ? name.substring(0, name.length() - 6) : name;
	}

	/** How long it takes, in ticks. */
	public int ticks() {
		return this.clip == null ? 0 : Math.round(this.clip.length * 20.0F);
	}

	/** The same thing done to the other side; itself if it has no sides. */
	public DawnMove other() {
		String name = this.name();
		return name.endsWith("_LEFT") ? valueOf(this.stem() + "_RIGHT") : name.endsWith("_RIGHT") ? valueOf(this.stem() + "_LEFT") : this;
	}

	/** This, or the same to the other side, whichever is done to its left ({@code left}) or its right. */
	public DawnMove side(final boolean left) {
		return this.name().endsWith("_LEFT") == left ? this : this.other();
	}

	/** What it goes on with once this has run its length. */
	DawnMove next() {
		return switch (this) {
			case FALL_LEFT -> DOWN_LEFT;
			case FALL_RIGHT -> DOWN_RIGHT;
			case DOWN_LEFT -> UP_LEFT;
			case DOWN_RIGHT -> UP_RIGHT;
			case DAYBREAK_RISE -> DAYBREAK;
			case DAYBREAK -> SPENT;
			case TREAD -> PLUNGE;
			case LIES_DOWN -> REST;
			default -> NONE;
		};
	}

	/** Whether it is done to it rather than by it: struck, down, getting up again. */
	public boolean suffered() {
		return this.ordinal() >= FLINCH_LEFT.ordinal() && this.ordinal() <= UP_RIGHT.ordinal();
	}

	/** Whether it is only passing the time: nothing is lost if it leaves off. */
	public boolean idle() {
		return this == NONE || this == HOWL || this.lies() || this == LIES_DOWN || this == SNIFFS || this == TILT || this == SHAKE;
	}

	/** Whether it has lain down. */
	public boolean lies() {
		return this == REST || this == SLEEPS;
	}

	/** Whether it goes round until something ends it. */
	public boolean round() {
		return this.clip != null && this.clip.round;
	}

	/** Whether any part of this move has to meet somebody where it is seen to land. */
	public boolean strikes() {
		return !this.swings().isEmpty() || !this.falls().isEmpty();
	}

	/** Whether it is up in the air of its own accord. */
	public boolean high() {
		return this == TREAD || this == PLUNGE || this == DAYBREAK_RISE || this == DAYBREAK;
	}

	/** Whether it lies on its side. */
	public boolean down() {
		return this == FALL_LEFT || this == FALL_RIGHT || this == DOWN_LEFT || this == DOWN_RIGHT || this == DIES;
	}
}
