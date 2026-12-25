package life.shizune.mistinn.weapon.flow;

import life.shizune.mistinn.weapon.HeavyService.Kind;
import life.shizune.mistinn.weapon.HeavyService.Shape;
import org.jspecify.annotations.Nullable;

/**
 * 太刀的招式: every move the long sword has beside its plain swing, which the game itself deals ({@link #LIGHT} only marks
 * that one was struck, for what may follow it). A move's timing is in ticks from the key: when it lands, when another may
 * take over and when it is done; the client's clip ({@code anim/flow/<id>.json}) carries the same landing.
 */
public enum FlowMove {
	/** 普攻: a plain swing, dealt by the game on the click. */
	LIGHT("light", new Beat(0, 20, 20), Cut.NONE, 0.0F, 0.0F, Evade.NONE),
	/** 氣刃斬一, 二 and 三: cuts paid for with spirit, each following the last. */
	SPIRIT_1("spirit_1", new Beat(5, 12, 15), new Cut(1.05, arc(130.0F, 0.3), 1, false), 10.0F, 20.0F, Evade.NONE),
	SPIRIT_2("spirit_2", new Beat(6, 12, 16), new Cut(1.12, arc(130.0F, 0.3), 1, false), 11.0F, 10.0F, Evade.NONE),
	SPIRIT_3("spirit_3", new Beat(9, 15, 21), new Cut(1.35, arc(90.0F, 0.5), 1, false), 13.0F, 10.0F, Evade.NONE),
	/** 氣刃大回旋: a sweep right round; one that lands sharpens the edge. */
	WHIRL("whirl", new Beat(9, 20, 30), new Cut(1.55, arc(270.0F, 0.6), 2, true), 16.0F, 10.0F, Evade.NONE),
	/** 弱斬: a spirit cut with no spirit in it. */
	FALTER("falter", new Beat(6, 15, 18), new Cut(0.65, arc(100.0F, 0.0), 1, false), 10.0F, 0.0F, Evade.NONE),
	/** 袈裟斬: a cut struck going away, back or to a side. */
	FADE("fade", new Beat(5, 12, 18), new Cut(0.85, arc(110.0F, 0.6), 1, false), 10.0F, 0.0F, Evade.NONE),
	/** 看破斬: out of the way of a blow and back through the one who struck it. It takes what spirit there is. */
	FORESIGHT("foresight", new Beat(12, 16, 24), new Cut(1.05, arc(150.0F, 1.0), 1, false), 16.0F, 10.0F, new Evade(2, 6)),
	/** 退步納刀: a step out of reach with the blade going home. */
	BACKSTEP("backstep", new Beat(-1, 10, 14), Cut.NONE, 15.0F, 0.0F, new Evade(3, 5)),
	/** 特殊納刀: the blade goes home, and the hunter waits over it. */
	SHEATHE("sheathe", new Beat(-1, 8, 10), Cut.NONE, 5.0F, 0.0F, Evade.NONE),
	/** 居合拔刀斬: out of the scabbard and across. Landed, it lets spirit flow for a while. */
	IAI("iai", new Beat(4, 12, 17), new Cut(1.1, arc(140.0F, 0.8), 1, false), 11.0F, 0.0F, Evade.NONE),
	/** 居合氣刃斬: drawn into a blow as it comes. */
	IAI_SPIRIT("iai_spirit", new Beat(6, 17, 26), new Cut(1.85, arc(140.0F, 1.2), 2, true), 18.0F, 0.0F, new Evade(1, 5)),
	/** 氣刃突刺: a thrust that, once it bites, is a foothold for what follows. */
	THRUST("thrust", new Beat(6, 14, 17), new Cut(0.35, line(1.0, 0.9), 1, false), 8.0F, 0.0F, Evade.NONE),
	/** 氣刃兜割: up off the foe and down through it. It spends a step of the edge. */
	FALL("fall", new Beat(18, 29, 34), new Cut(2.25, arc(80.0F, 0.8), 2, true), 18.0F, 0.0F, Evade.NONE),
	/** 蟲絲兜割: the same, off the bugs' silk instead of the foe. */
	SILK_FALL("silk_fall", new Beat(18, 28, 34), new Cut(2.45, arc(80.0F, 0.8), 2, true), 24.0F, 0.0F, Evade.NONE);

	/** When a move lands ({@code land}, below 0 for one that strikes nothing), when another may follow, and when it is over. */
	public record Beat(int land, int next, int length) {
	}

	/** What a move strikes with: its share of the hunter's attack, the ground it covers, its wear, and whether it breaks a foe's own blow off. */
	public record Cut(double share, Shape shape, int wear, boolean breaks) {
		static final Cut NONE = new Cut(0.0, arc(0.0F, 0.0), 0, false);
	}

	/** The ticks in which a blow goes past the hunter, both ends counted. */
	public record Evade(int from, int to) {
		static final Evade NONE = new Evade(1, 0);
	}

	/** How long a hunter may wait over a sheathed blade once it is home. */
	public static final int WAITS = 30;
	/** Ticks from the blade let go to its landing. */
	private static final int LET_GO = 3;

	public final String id;
	public final Beat beat;
	public final Cut cut;
	public final float stamina;
	/** Spirit it costs; what {@link #FORESIGHT} needs to begin at all. */
	public final float spirit;
	public final Evade evade;

	FlowMove(final String id, final Beat beat, final Cut cut, final float stamina, final float spirit, final Evade evade) {
		this.id = id;
		this.beat = beat;
		this.cut = cut;
		this.stamina = stamina;
		this.spirit = spirit;
		this.evade = evade;
	}

	private static Shape arc(final float degrees, final double reach) {
		return new Shape(Kind.ARC, degrees, reach, 0.0, 1, 1.0, 0.0, 0.0, 0.0, 0, 0.0F);
	}

	private static Shape line(final double reach, final double width) {
		return new Shape(Kind.LINE, 0.0F, reach, width, 1, 1.0, 0.0, 0.0, 0.0, 0, 0.0F);
	}

	/** Whether it strikes at all. */
	public boolean cuts() {
		return this.cut.share() > 0.0;
	}

	/** The tick the blade is let go, a moment before it lands: where it is heard. */
	public int looses() {
		return Math.max(0, this.beat.land() - LET_GO);
	}

	/** Whether it leaves the blade in its scabbard with the hunter waiting over it. */
	public boolean sheathes() {
		return this == SHEATHE || this == BACKSTEP;
	}

	/** Whether a blade with no scabbard can do it: no spirit in it, and nothing that comes out of one or goes home into one. */
	public boolean bare() {
		return this == LIGHT || this == FALTER || this == FADE;
	}

	/** Whether the blade comes out of its scabbard into the cut. */
	public boolean draws() {
		return this == IAI || this == IAI_SPIRIT || this == SILK_FALL;
	}

	/** Whether it carries the hunter through the air. */
	public boolean leaps() {
		return this == FALL || this == SILK_FALL;
	}

	/** Ticks after which it is over, waiting over the blade included. */
	public int lasts() {
		return this.beat.length() + (this.sheathes() ? WAITS : 0);
	}

	/** A move by its number, or null for one this copy of the mod does not have. */
	public static @Nullable FlowMove at(final int number) {
		return number >= 0 && number < values().length ? values()[number] : null;
	}
}
