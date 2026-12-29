package life.shizune.mistinn.comrade;

import java.util.Locale;

/** What they have something to say to: how soon it has to be said to be worth saying, and how long it is before they say it again. */
public enum ComradeWord {
	/** A lamp comes at the hunter from behind. */
	BEHIND(Haste.NOW, 300, 14),
	/** They are on their way to the hunter, who is down. */
	GOES(Haste.NOW, 0, 40),
	/** A line has the hunter out from under something. */
	HAULS(Haste.NOW, 0, 10),
	/** They stand before the hunter, who is down. */
	WARDS(Haste.NOW, 200, 14),
	/** The shield is there to be stepped on. */
	PLATFORM(Haste.NOW, 0, 40),
	/** The three notes begin, and the first time they ever do. */
	CHORD(Haste.NOW, 0, 8),
	CHORD_FIRST(Haste.NOW, 0, 8),
	/** The dragon is down and can do nothing. */
	REELS(Haste.NOW, 400, 36),

	/** They have gone down, and are up again: by themselves, by the hunter's hand, by another's. */
	FELL(Haste.NEXT, 0, 40),
	RISES(Haste.NEXT, 0, 70),
	THANKS(Haste.NEXT, 0, 110),
	HELPED(Haste.NEXT, 0, 90),
	/** The dragon has turned to them from the hunter, who is down. */
	DRAWS(Haste.NEXT, 200, 30),
	/** The hunter is up again: by their hand, by nobody's, and for the last time. */
	LIFTS(Haste.NEXT, 0, 90),
	ALONE_UP(Haste.NEXT, 0, 90),
	LAST_FALL(Haste.NEXT, 0, 140),
	/** The fourth beat was struck, or was not. */
	ANSWERED(Haste.NEXT, 0, 40),
	MISSED(Haste.NEXT, 0, 30),
	/** Something of the dragon is broken. */
	HORN(Haste.NEXT, 0, 110),
	WING(Haste.NEXT, 0, 110),
	TAIL(Haste.NEXT, 0, 110),
	SHELL(Haste.NEXT, 0, 110),
	/** It is in the air for the first time, and has little left. */
	FLIES(Haste.NEXT, 0, 70),
	LAST(Haste.NEXT, 0, 120),
	/** A lamp of the ground holds some of its fires. */
	LIT(Haste.NEXT, 900, 50),
	/** They are about to blow something. */
	PLAYS(Haste.NEXT, 500, 6),

	/** The hunter tends a wound, has sent a lamp back or put one out, has met a blow, has had a hard one. */
	HEALS(Haste.SOON, 700, 20),
	TURNED(Haste.SOON, 600, 24),
	SNUFFED(Haste.SOON, 700, 24),
	PARRIED(Haste.SOON, 700, 20),
	HURT(Haste.SOON, 500, 24),
	/** They tend a wound of theirs, have used the last they had for it, or see to an edge. */
	TENDS(Haste.SOON, 900, 10),
	OUT(Haste.SOON, 0, 100),
	WHETS(Haste.SOON, 1200, 10),

	/** One of its lamps lies on the ground, the hunter is out of breath, the hunter's edge is gone, there are lamps to be lit. */
	LOST(Haste.IDLE, 900, 10),
	BREATH(Haste.IDLE, 900, 10),
	DULL(Haste.IDLE, 2400, 40),
	POST(Haste.IDLE, 100000, 40);

	/** How something said stands to what is being said already. */
	enum Haste {
		/** Said at once, over anything. */
		NOW,
		/** Said as soon as whoever is speaking has done, and nothing they were talking about is gone on with. */
		NEXT,
		/** Said if nobody has said anything for a little while. */
		SOON,
		/** Said if it has been quiet for longer. */
		IDLE
	}

	public final String id;
	final Haste haste;
	/** How long until it is said again, and for how long it is still worth saying, in ticks. */
	final int rest;
	final int keeps;

	ComradeWord(final Haste haste, final int rest, final int keeps) {
		this.id = this.name().toLowerCase(Locale.ROOT);
		this.haste = haste;
		this.rest = rest;
		this.keeps = keeps;
	}
}
