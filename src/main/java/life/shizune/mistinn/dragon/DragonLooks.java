package life.shizune.mistinn.dragon;

import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Channel;
import net.minecraft.util.Mth;

/** How the white dragon looks just now: what is still on it, and how brightly each part of it burns. */
final class DragonLooks {
	/** The groups its hide's faces come in, by the order the hide has them. */
	private static final int HORN_LEFT = 1;
	private static final int HORN_RIGHT = 2;
	private static final int SIDE_LEFT = 3;
	private static final int SIDE_RIGHT = 4;
	private static final int SAIL_LEFT = 5;
	private static final int SAIL_RIGHT = 6;
	private static final int TORN_LEFT = 7;
	private static final int TORN_RIGHT = 8;
	private static final int SHELL_WING = 9;
	private static final int SHELL_CHEST = 10;
	private static final int SHELL_FORE_LEFT = 11;
	private static final int SHELL_FORE_RIGHT = 12;
	private static final int TAIL_END = 13;
	private static final int STUMP_LEFT = 14;
	private static final int STUMP_RIGHT = 15;
	private static final int STUMP_TAIL = 16;
	private static final int SHELL_BACK = 17;
	private static final long WHOLE = (1L << 20) - 1 & ~(1L << TORN_LEFT | 1L << TORN_RIGHT | 1L << STUMP_LEFT | 1L << STUMP_RIGHT | 1L << STUMP_TAIL);
	/** The numbers its lamps have on the hide: none, the eyes, the heart, eight rings of the throat, the sails, the mouth and the seams. */
	private static final int EYES = 1;
	private static final int HEART = 2;
	private static final int THROAT = 3;
	private static final int RINGS = 8;
	private static final int SAILS = 11;
	private static final int MOUTH = 12;
	private static final int SEAMS = 13;
	/** The ticks on which its light goes, a step at a time, from when the end of it is seen from outside. */
	private static final int[] GOES = {85, 97, 109, 124, 139, 156, 174, 190};
	/** How many rings a second what it swallows goes down. */
	private static final float SWALLOWS = 6.5F;

	private DragonLooks() {
	}

	static long groups(final WhiteDragon dragon) {
		long on = WHOLE;
		if (dragon.broken(DragonQuarter.HEAD)) {
			on = dragon.lostLeftHorn() ? swap(on & ~(1L << SIDE_LEFT), HORN_LEFT, STUMP_LEFT) : swap(on & ~(1L << SIDE_RIGHT), HORN_RIGHT, STUMP_RIGHT);
		}
		if (dragon.broken(DragonQuarter.WING_LEFT)) {
			on = swap(on, SAIL_LEFT, TORN_LEFT);
		}
		if (dragon.broken(DragonQuarter.WING_RIGHT)) {
			on = swap(on, SAIL_RIGHT, TORN_RIGHT);
		}
		if (dragon.broken(DragonQuarter.TAIL)) {
			on = swap(on, TAIL_END, STUMP_TAIL);
		}
		if (dragon.phase() != DragonPhase.WHITE) {
			on &= ~(1L << SHELL_WING);
		}
		if (dragon.broken(DragonQuarter.CHEST)) {
			on &= ~(1L << SHELL_CHEST | 1L << SHELL_BACK);
		}
		if (dragon.broken(DragonQuarter.FORE_LEFT)) {
			on &= ~(1L << SHELL_FORE_LEFT);
		}
		if (dragon.broken(DragonQuarter.FORE_RIGHT)) {
			on &= ~(1L << SHELL_FORE_RIGHT);
		}
		return on;
	}

	private static long swap(final long on, final int off, final int with) {
		return on & ~(1L << off) | 1L << with;
	}

	static void lamps(final WhiteDragon dragon, final float partial, final float[] into) {
		Body body = dragon.body();
		DragonPhase phase = dragon.phase();
		float time = dragon.tickCount + partial;
		// the fewer lamps are left about it, the lower it burns itself
		float left = dragon.isAlive() ? Math.min(1.0F, 0.35F + dragon.lampsLeft() * 0.1F) : 0.9F;
		float fire = body.ask(Channel.FIRE);
		float beats = 0.5F + 0.5F * Mth.sin(time * 0.105F) * Mth.sin(time * 0.105F);
		float heart = Math.clamp((phase == DragonPhase.WHITE ? 0.42F : 0.58F) * left * (0.7F + 0.3F * beats) + fire * 0.55F, 0.0F, 1.0F);
		into[0] = 0.0F;
		into[EYES] = dragon.isAlive() && !(dragon.doing() == DragonMove.EMPTY && fire < -0.6F) ? 0.95F * (1.0F - 0.8F * Math.clamp(body.ask(Channel.LIDS), 0.0F, 1.0F)) : 0.0F;
		into[HEART] = heart;
		float throat = body.ask(Channel.THROAT) * RINGS;
		// what it has bitten out of somebody goes down as a light, and stays in its breast until it is spent
		float fed = dragon.fedFor(partial);
		float down = fed < 0.0F ? -9.0F : RINGS - fed * SWALLOWS;
		if (fed >= 0.0F) {
			into[HEART] = Math.min(1.0F, heart + 0.42F * Math.clamp((fed * SWALLOWS - RINGS) / 3.0F, 0.0F, 1.0F));
		}
		for (int i = 0; i < RINGS; i++) {
			// a light climbing ring by ring, brightest where it has just come to
			float lit = Math.clamp(throat - i, 0.0F, 1.0F);
			float past = Math.clamp(throat - i - 2.5F, 0.0F, 1.0F);
			float swallowed = Math.max(0.0F, 1.0F - Math.abs(i - down) * 0.6F);
			into[THROAT + i] = Math.clamp(0.1F * left + Math.max(swallowed, lit * (1.0F - 0.35F * past)), 0.0F, 1.0F);
		}
		float sails = phase == DragonPhase.WHITE ? 0.0F : 0.14F * left + 0.16F * body.aloft();
		into[SAILS] = Math.clamp(sails + body.ask(Channel.SAILS), 0.0F, 1.0F);
		into[MOUTH] = Math.clamp(Math.max(0.0F, throat - RINGS + 1.0F) + Math.max(0.0F, fire) * 0.3F + 0.08F * left, 0.0F, 1.0F);
		into[SEAMS] = Math.clamp((phase.ordinal() * 0.16F + 0.06F) * left * (0.75F + 0.25F * beats) + fire * 0.3F + body.ask(Channel.CAGE) * 0.25F, 0.0F, 1.0F);
		if (!dragon.isAlive()) {
			goes(dragon.deathTime + partial - DragonHunt.SEEN, into);
		}
	}

	/** What light there is in it goes from the ends of it inward, a note of the music to each, and its heart is the last. */
	private static void goes(final float since, final float[] into) {
		into[SAILS] *= left(since, 0);
		into[MOUTH] *= left(since, 1);
		for (int i = 0; i < RINGS; i++) {
			// down its throat, two rings at a time
			into[THROAT + i] = Math.max(into[THROAT + i], 0.42F) * left(since, 2 + (RINGS - 1 - i) / 2);
		}
		into[SEAMS] = Math.max(into[SEAMS], 0.3F) * left(since, 6);
		into[EYES] = 0.6F * left(since, 5);
		into[HEART] = Math.max(into[HEART], 0.5F) * left(since, 7);
	}

	private static float left(final float since, final int note) {
		return Math.clamp(1.0F - (since - GOES[note]) / 9.0F, 0.0F, 1.0F);
	}
}
