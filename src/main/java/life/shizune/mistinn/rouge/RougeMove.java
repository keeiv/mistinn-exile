package life.shizune.mistinn.rouge;

import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.living.Clip;
import life.shizune.mistinn.wits.Act;
import life.shizune.mistinn.wits.Strike;
import org.jspecify.annotations.Nullable;

/** Everything the rougeveil may be doing, by the number it is told by. A new one goes at the end. */
public enum RougeMove implements Act {
	NONE(null),
	BITE(RougeGround.BITE), CLAW_LEFT(RougeGround.CLAW_LEFT), CLAW_RIGHT(RougeGround.CLAW_RIGHT), TWICE_LEFT(RougeGround.TWICE_LEFT), TWICE_RIGHT(RougeGround.TWICE_RIGHT),
	LUNGE(RougeGround.LUNGE, 0.65F),
	COIL_LEFT(RougeFlow.COIL_LEFT), COIL_RIGHT(RougeFlow.COIL_RIGHT), SWEEP_LEFT(RougeFlow.SWEEP_LEFT), SWEEP_RIGHT(RougeFlow.SWEEP_RIGHT), LASH(RougeFlow.LASH), POUNCE(RougeFlow.POUNCE, 0.80F),
	SPRING_BACK(RougeFlow.SPRING_BACK), SLIP_LEFT(RougeFlow.SLIP_LEFT), SLIP_RIGHT(RougeFlow.SLIP_RIGHT),
	SCATTER(RougeBloom.SCATTER), VEIL(RougeBloom.VEIL), SONG(RougeBloom.SONG), OPEN(RougeBloom.OPEN), NINE(RougeBloom.NINE), SPENT(RougeBloom.SPENT),
	ROAR(RougeRites.ROAR), BALK(RougeRites.BALK), LEAVE(RougeRites.LEAVE),
	FLINCH_LEFT(RougeFeels.FLINCH_LEFT), FLINCH_RIGHT(RougeFeels.FLINCH_RIGHT), STAGGER(RougeFeels.STAGGER), SEEN(RougeFeels.SEEN), CREST_LOST(RougeFeels.CREST_LOST),
	TAIL_LOST(RougeFeels.TAIL_LOST), FALL_LEFT(RougeFeels.FALL_LEFT), FALL_RIGHT(RougeFeels.FALL_RIGHT), DOWN_LEFT(RougeFeels.DOWN_LEFT), DOWN_RIGHT(RougeFeels.DOWN_RIGHT),
	UP_LEFT(RougeFeels.UP_LEFT), UP_RIGHT(RougeFeels.UP_RIGHT), DIES(RougeFeels.DIES),
	LISTENS(RougeRites.LISTENS), PREENS(RougeRites.PREENS), LIES_DOWN(RougeRites.LIES_DOWN), SLEEPS(RougeRites.SLEEPS), GETS_UP(RougeRites.GETS_UP),
	SHAM(RougeRites.SHAM, 0.75F);

	private static final RougeMove[] ALL = values();
	private final @Nullable Clip clip;
	private final float fork;

	RougeMove(final @Nullable Clip clip) {
		this(clip, 0.0F);
	}

	RougeMove(final @Nullable Clip clip, final float fork) {
		this.clip = clip;
		this.fork = fork;
	}

	public static RougeMove of(final int number) {
		return number >= 0 && number < ALL.length ? ALL[number] : NONE;
	}

	@Override
	public @Nullable Clip clip() {
		return this.clip;
	}

	@Override
	public List<Strike.Swing> swings() {
		return RougeStrikes.swings(this);
	}

	@Override
	public List<Strike.Fall> falls() {
		return RougeStrikes.falls(this);
	}

	@Override
	public String family() {
		return "rougeveil." + this.stem().toLowerCase(Locale.ROOT);
	}

	@Override
	public boolean aimed() {
		return this == BITE;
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

	/**
	 * Up to when it may still become something else, in seconds: 0 for one that is meant from the first. At that moment it is
	 * settled one way or the other, and its flower lights up if it is to be this; from then on nothing about it changes.
	 */
	public float fork() {
		return this.fork;
	}

	/** The same thing done to the other side; itself if it has no sides. */
	public RougeMove other() {
		String name = this.name();
		return name.endsWith("_LEFT") ? valueOf(this.stem() + "_RIGHT") : name.endsWith("_RIGHT") ? valueOf(this.stem() + "_LEFT") : this;
	}

	/** This, or the same to the other side, whichever is done to its left ({@code left}) or its right. */
	public RougeMove side(final boolean left) {
		return this.name().endsWith("_LEFT") == left ? this : this.other();
	}

	/** What it goes on with once this has run its length. */
	RougeMove next() {
		return switch (this) {
			case FALL_LEFT -> DOWN_LEFT;
			case FALL_RIGHT -> DOWN_RIGHT;
			case DOWN_LEFT -> UP_LEFT;
			case DOWN_RIGHT -> UP_RIGHT;
			case NINE -> SPENT;
			case LIES_DOWN -> SLEEPS;
			default -> NONE;
		};
	}

	/** Whether it is done to it rather than by it: struck, caught, down, getting up again. */
	public boolean suffered() {
		return this.ordinal() >= FLINCH_LEFT.ordinal() && this.ordinal() <= UP_RIGHT.ordinal();
	}

	/** Whether it is only passing the time: nothing is lost if it leaves off. */
	public boolean idle() {
		return this == NONE || this == LISTENS || this == PREENS || this == LIES_DOWN || this == SLEEPS;
	}

	/** Whether it has lain down. */
	public boolean lies() {
		return this == SLEEPS || this == LIES_DOWN;
	}

	/** Whether it goes round until something ends it. */
	public boolean round() {
		return this.clip != null && this.clip.round;
	}

	/** Whether any part of its body strikes in this. */
	public boolean strikes() {
		return !this.swings().isEmpty() || !this.falls().isEmpty();
	}

	/** Whether what it does to somebody it does with flowers. */
	public boolean flowers() {
		return this == SCATTER || this == NINE;
	}

	/** Whether it lies on its side. */
	public boolean down() {
		return this == FALL_LEFT || this == FALL_RIGHT || this == DOWN_LEFT || this == DOWN_RIGHT || this == DIES;
	}
}
