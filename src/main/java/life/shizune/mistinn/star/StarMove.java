package life.shizune.mistinn.star;

import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.living.Clip;
import life.shizune.mistinn.wits.Act;
import life.shizune.mistinn.wits.Strike;
import org.jspecify.annotations.Nullable;

/** Everything the starwake may be doing, by the number it is told by. A new one goes at the end. */
public enum StarMove implements Act {
	NONE(null),
	SHOWS(StarRites.SHOWS),
	STAB_LEFT(StarGround.STAB_LEFT), STAB_RIGHT(StarGround.STAB_RIGHT), HELD_LEFT(StarGround.HELD_LEFT), HELD_RIGHT(StarGround.HELD_RIGHT),
	TWICE_LEFT(StarGround.TWICE_LEFT), TWICE_RIGHT(StarGround.TWICE_RIGHT), SWATHE_LEFT(StarGround.SWATHE_LEFT), SWATHE_RIGHT(StarGround.SWATHE_RIGHT),
	BITE(StarGround.BITE), TAIL_LEFT(StarGround.TAIL_LEFT), TAIL_RIGHT(StarGround.TAIL_RIGHT), CRUSH(StarGround.CRUSH), HOP_LEFT(StarGround.HOP_LEFT), HOP_RIGHT(StarGround.HOP_RIGHT),
	BURST(StarJets.BURST), TAKE_OFF(StarJets.TAKE_OFF), RECOIL(StarJets.RECOIL),
	PASS(StarJets.PASS), CUT(StarJets.CUT), SHEAR_LEFT(StarJets.SHEAR_LEFT), SHEAR_RIGHT(StarJets.SHEAR_RIGHT), DROP(StarJets.DROP), LAND(StarJets.LAND), VENT(StarJets.VENT),
	INTAKE(StarRites.INTAKE), CHOKE(StarRites.CHOKE), ROAR(StarRites.ROAR), ASCEND(StarRites.ASCEND), GONE(StarRites.GONE), COMET(StarRites.COMET),
	FLINCH_LEFT(StarFeels.FLINCH_LEFT), FLINCH_RIGHT(StarFeels.FLINCH_RIGHT), STAGGER(StarFeels.STAGGER), CROWN_LOST(StarFeels.CROWN_LOST),
	BLADES_LOST_LEFT(StarFeels.BLADES_LOST_LEFT), BLADES_LOST_RIGHT(StarFeels.BLADES_LOST_RIGHT), TAIL_LOST(StarFeels.TAIL_LOST),
	FALL_LEFT(StarFeels.FALL_LEFT), FALL_RIGHT(StarFeels.FALL_RIGHT), SHOT_LEFT(StarFeels.SHOT_LEFT), SHOT_RIGHT(StarFeels.SHOT_RIGHT),
	DOWN_LEFT(StarFeels.DOWN_LEFT), DOWN_RIGHT(StarFeels.DOWN_RIGHT), UP_LEFT(StarFeels.UP_LEFT), UP_RIGHT(StarFeels.UP_RIGHT), DIES(StarFeels.DIES),
	RAKE_LEFT(StarGround.RAKE_LEFT), RAKE_RIGHT(StarGround.RAKE_RIGHT), LOOM(StarGround.LOOM), DRAWN_LEFT(StarGround.DRAWN_LEFT), DRAWN_RIGHT(StarGround.DRAWN_RIGHT);

	/** How high over the ground it goes along on its jets, in metres. */
	public static final float LOW = 1.6F;
	private static final StarMove[] ALL = values();
	private final @Nullable Clip clip;

	StarMove(final @Nullable Clip clip) {
		this.clip = clip;
	}

	public static StarMove of(final int number) {
		return number >= 0 && number < ALL.length ? ALL[number] : NONE;
	}

	@Override
	public @Nullable Clip clip() {
		return this.clip;
	}

	@Override
	public List<Strike.Swing> swings() {
		return StarStrikes.swings(this);
	}

	@Override
	public List<Strike.Fall> falls() {
		return StarStrikes.falls(this);
	}

	/** One that only comes later than another is learned under the same name as that: nobody can tell them apart as they begin. */
	@Override
	public String family() {
		return "starwake." + switch (this.side(true)) {
			case HELD_LEFT -> "stab";
			case CUT -> "pass";
			case LOOM -> "crush";
			case DRAWN_LEFT -> "swathe";
			default -> this.stem().toLowerCase(Locale.ROOT);
		};
	}

	@Override
	public boolean aimed() {
		return this == BITE;
	}

	/** Whether it is put down wherever it is meant for to either side, as far off as it goes of itself. */
	boolean leads() {
		return switch (this.side(true)) {
			case STAB_LEFT, HELD_LEFT, TWICE_LEFT, CRUSH, LOOM -> true;
			default -> false;
		};
	}

	@Override
	public float aloft() {
		return this.winged() ? LOW : 0.0F;
	}

	@Override
	public void bears(final Body body) {
		StarFrame.flies(body, 1.0F);
	}

	/** Whether it begins in the air, going as fast as it goes there. */
	public boolean winged() {
		return this == PASS || this == CUT || this == SHEAR_LEFT || this == SHEAR_RIGHT || this == DROP || this == LAND || this == SHOT_LEFT || this == SHOT_RIGHT;
	}

	/** Whether it is still in the air once it has done this. */
	boolean stays() {
		return this == TAKE_OFF || this == RECOIL || this == PASS || this == CUT || this == SHEAR_LEFT || this == SHEAR_RIGHT || this == ASCEND;
	}

	/** How much there has to be in it for this, and how much goes with it. */
	int costs() {
		return switch (this) {
			case BURST, PASS, CUT, SHEAR_LEFT, SHEAR_RIGHT, DROP -> 1;
			default -> 0;
		};
	}

	/** What this does, only later: itself if there is no such thing. */
	StarMove later() {
		return switch (this) {
			case STAB_LEFT -> HELD_LEFT;
			case STAB_RIGHT -> HELD_RIGHT;
			case PASS -> CUT;
			case CRUSH -> LOOM;
			case SWATHE_LEFT -> DRAWN_LEFT;
			case SWATHE_RIGHT -> DRAWN_RIGHT;
			default -> this;
		};
	}

	/** When what burns on it comes back after it has gone out, in seconds: from then on there is no more to wait for. 0 for one that burns all along. */
	public float lights() {
		return switch (this) {
			case HELD_LEFT, HELD_RIGHT -> 0.78F;
			case CUT -> 1.03F;
			case LOOM -> 1.46F;
			case DRAWN_LEFT, DRAWN_RIGHT -> 0.98F;
			default -> 0.0F;
		};
	}

	/** When it looks once more where they are and settles that it goes there, in seconds, for one that does so after it has begun; 0 for one that is settled from the first. */
	float settles() {
		return this.side(true) == TWICE_LEFT ? 0.98F : this.lights();
	}

	/** How fast this leaves it going, in metres a second. */
	float leaves() {
		float end = this.clip.length;
		return (this.clip.at(Channel.GO_AHEAD, end) - this.clip.at(Channel.GO_AHEAD, end - 0.05F)) * 20.0F;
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
	public StarMove other() {
		String name = this.name();
		return name.endsWith("_LEFT") ? valueOf(this.stem() + "_RIGHT") : name.endsWith("_RIGHT") ? valueOf(this.stem() + "_LEFT") : this;
	}

	/** This, or the same to the other side, whichever is done to its left ({@code left}) or its right. */
	public StarMove side(final boolean left) {
		return this.name().endsWith("_LEFT") == left ? this : this.other();
	}

	/** What it goes on with once this has run its length. */
	StarMove next() {
		return switch (this) {
			case FALL_LEFT, SHOT_LEFT -> DOWN_LEFT;
			case FALL_RIGHT, SHOT_RIGHT -> DOWN_RIGHT;
			case DOWN_LEFT -> UP_LEFT;
			case DOWN_RIGHT -> UP_RIGHT;
			case LAND, DROP, COMET -> VENT;
			case ASCEND -> GONE;
			default -> NONE;
		};
	}

	/** Whether it is done to it rather than by it: struck, choked, down, getting up again. */
	public boolean suffered() {
		return this.ordinal() >= FLINCH_LEFT.ordinal() && this.ordinal() <= UP_RIGHT.ordinal() || this == CHOKE;
	}

	/** Whether it is only passing the time: nothing is lost if it leaves off. */
	public boolean idle() {
		return this == NONE || this == SHOWS;
	}

	/** Whether it goes round until something ends it. */
	public boolean round() {
		return this.clip != null && this.clip.round;
	}

	/** Whether any part of its body strikes in this. */
	public boolean strikes() {
		return !this.swings().isEmpty() || !this.falls().isEmpty();
	}

	/** Whether it has nothing left and everybody can see it: its breast stands open, and it does nothing about that. */
	public boolean spent() {
		return this == VENT || this == CHOKE;
	}

	/** Whether it lies on its side. */
	public boolean down() {
		return this == FALL_LEFT || this == FALL_RIGHT || this == SHOT_LEFT || this == SHOT_RIGHT || this == DOWN_LEFT || this == DOWN_RIGHT || this == DIES;
	}
}
