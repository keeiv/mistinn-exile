package life.shizune.mistinn.star;

import java.util.List;
import life.shizune.mistinn.living.Channel;

/** How the starwake looks just now: what is still on it, where the light in it is, and what comes out behind it. */
final class StarLooks {
	/** The groups its hide's faces come in, by the order the hide has them. */
	private static final List<String> GROUPS = List.of("body", "crown_l", "crown_l_stub", "crown_r", "crown_r_stub", "wing_l", "wing_l_stub", "wing_r", "wing_r_stub", "tail", "tail_stub",
		"hand_l", "hand_r", "gas_l", "gas_r", "gas_tail");
	/** The numbers its lamps have on the hide. */
	private static final int EYES = 1;
	private static final int MOUTH = 2;
	private static final int CROWN = 3;
	private static final int LEFT_SLITS = 4;
	private static final int RIGHT_SLITS = 5;
	private static final int NIGHT = 6;
	private static final int HEART = 7;
	private static final int GILLS = 8;
	private static final int TAIL = 9;
	/** How hard it has to blow for that to be seen, and how long it takes to go dark once it is dead, in ticks. */
	private static final float SHOWS = 0.22F;
	private static final float FADES = 220.0F;

	private StarLooks() {
	}

	private static long group(final String name) {
		return 1L << GROUPS.indexOf(name);
	}

	private static long either(final boolean whole, final String one) {
		return group(whole ? one : one + "_stub");
	}

	static long groups(final Starwake star) {
		boolean left = !star.broken(StarPart.LEFT_BLADES);
		boolean right = !star.broken(StarPart.RIGHT_BLADES);
		boolean tail = !star.broken(StarPart.TAIL);
		long all = group("body") | group("hand_l") | group("hand_r") | either(!star.broken(StarPart.CROWN_LEFT), "crown_l") | either(!star.broken(StarPart.CROWN_RIGHT), "crown_r")
			| either(left, "wing_l") | either(right, "wing_r") | either(tail, "tail");
		if (blows(star) < SHOWS || !star.isAlive()) {
			return all;
		}
		// it flickers, as anything does that burns that hard
		boolean flares = star.tickCount % 3 != 0 || blows(star) > 1.1F;
		return all | (left ? group("gas_l") : 0L) | (right ? group("gas_r") : 0L) | (tail && flares ? group("gas_tail") : 0L);
	}

	/** How hard it blows behind it: 0 for not at all, 1 for as hard as it takes to go along on that. */
	static float blows(final Starwake star) {
		return star.body().ask(StarDress.BLOWS);
	}

	/** The edges of its blades are how much there is left in it, and go out with that; but what it puts into a blow is seen there first. */
	static void lamps(final Starwake star, final float partial, final float[] into) {
		float alive = star.isAlive() ? 1.0F : Math.max(0.0F, 1.0F - (star.deathTime + partial) / FADES);
		float now = star.tickCount + partial;
		StarDress wears = star.wears();
		float open = wears == null ? 0.0F : wears.open();
		float drawn = wears == null ? 0.0F : wears.drawn();
		float held = star.pictured() || !star.minding() ? 0.55F : 0.06F + 0.24F * star.gas();
		float burns = Math.clamp(blows(star), 0.0F, 1.0F);
		float left = edge(star, StarDress.GLINT_LEFT, held, Math.max(open, burns));
		float right = edge(star, StarDress.GLINT_RIGHT, held, Math.max(open, burns));
		into[EYES] = alive;
		into[MOUTH] = alive * (0.15F + 0.6F * Math.clamp(star.body().ask(Channel.JAW) / 24.0F, 0.0F, 1.0F));
		into[CROWN] = alive * ember(now, 0.0F, 0.15F, open);
		into[NIGHT] = alive * ember(now, 2.1F, 0.62F, Math.max(open, burns));
		into[LEFT_SLITS] = alive * left * beat(now, 1.4F);
		into[RIGHT_SLITS] = alive * right * beat(now, 1.9F);
		into[HEART] = alive * ember(now, 0.0F, 0.5F, drawn);
		into[GILLS] = alive * ember(now, 0.7F, 0.25F, Math.max(drawn, burns));
		into[TAIL] = alive * ember(now, 3.0F, 0.5F, Math.max(open, burns));
	}

	private static float edge(final Starwake star, final Channel glint, final float held, final float open) {
		float puts = star.body().ask(glint);
		return puts < 0.0F ? held * Math.max(0.0F, 1.0F + puts) : Math.clamp(Math.max(held, open) + puts, 0.0F, 1.0F);
	}

	private static float beat(final float now, final float later) {
		return 0.9F + 0.1F * (float) Math.sin(now * 0.07F - later);
	}

	/** What is in it comes and goes slowly, its breast first and the end of its tail last, and comes up as it opens. */
	private static float ember(final float now, final float later, final float low, final float open) {
		float beat = 0.5F + 0.5F * (float) Math.sin(now * 0.06F - later);
		return Math.clamp(low * (0.75F + 0.25F * beat) + (1.0F - low) * open * (0.86F + 0.14F * beat), 0.0F, 1.0F);
	}
}
