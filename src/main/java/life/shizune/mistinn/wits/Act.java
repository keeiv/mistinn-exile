package life.shizune.mistinn.wits;

import java.util.List;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Clip;
import org.jspecify.annotations.Nullable;

/** One thing a beast can do, as far as a mind has to know it: how its body goes, what of that strikes, and what it is learned under. */
public interface Act {
	@Nullable Clip clip();

	List<Strike.Swing> swings();

	List<Strike.Fall> falls();

	/** The name it is learned under: whichever side it is done to, it is the same to whoever meets it. */
	String family();

	/** Whether its blow goes where it is aimed, and not merely where the beast is facing. */
	default boolean aimed() {
		return false;
	}

	/** Whether it is turned to whatever way it is wanted before it goes, so that how far round it is drawn says nothing. */
	default boolean turned() {
		return false;
	}

	/** How high over the ground it begins, for one that is made on the wing; 0 for one made from its feet, or that falls from wherever it is. */
	default float aloft() {
		return 0.0F;
	}

	/** How the body bears itself over and above what it does, for as long as it is off the ground at it. */
	default void bears(final Body body) {
	}

	/** When the first of its blows and the last of them are, in seconds; null for one that strikes nobody. */
	default float @Nullable [] when() {
		return Strike.when(this.swings(), this.falls());
	}

	/** All the harm there is in it, for one that takes the whole of it. */
	default float whole() {
		float whole = 0.0F;
		for (Strike.Swing swing : this.swings()) {
			whole += swing.harm();
		}
		for (Strike.Fall fall : this.falls()) {
			whole += fall.harm() * 0.7F;
		}
		return whole;
	}
}
