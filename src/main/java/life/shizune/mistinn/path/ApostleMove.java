package life.shizune.mistinn.path;

import java.util.List;
import life.shizune.mistinn.weapon.WeaponStyle;
import org.jspecify.annotations.Nullable;

/**
 * 3412．鏽錨使徒's moves: each one a whole piece of choreography with its own clip ({@code anim/apostle/<id>}), timed
 * to the tick. A move names the branch it is done with, when its blows land and what they cover, when the body is
 * thrown (forward, to the side, up), from when the facing is set (before that they track the thing; after it, a
 * dodge is a dodge), and when nothing reaches them. What only one move does (the leap's arc, the draw-cut's step
 * through, the swap of arms, the guard) the hunter does in code, at the ticks named here.
 */
public enum ApostleMove {
	// ── Footwork and flourish ───────────────────────────────────────────────
	/** 構え: on arriving, no flourish. One foot forward, the blade let fall off the arm to a low point between them, the free hand to the back. */
	DRAW("draw", 32, WeaponStyle.SLASH, 32, List.of(), List.of(), -1, -1),
	/** 納め換え: the weapon put away at the left hip as a blade is sheathed, the next drawn out from the same place (the arms change there). */
	SWAP("swap", 12, null, 12, List.of(), List.of(), -1, -1),
	/** 拭い: the blade drawn through the crook of the other elbow, wiped, the eyes never leaving the thing. */
	FLICK("flick", 16, null, 16, List.of(), List.of(), -1, -1),
	/** 送り足: a level slide to one side, the head where it was; no hop. */
	STEP_LEFT("step_left", 12, null, 0, List.of(), List.of(new Impulse(2, 0.0, -0.82, 0.04)), -1, -1),
	STEP_RIGHT("step_right", 12, null, 0, List.of(), List.of(new Impulse(2, 0.0, 0.82, 0.04)), -1, -1),
	/** 引き足: the front foot drawn back past the rear in one long glide, the weapon left pointing where they were. */
	BACKSTEP("backstep", 14, null, 0, List.of(), List.of(new Impulse(2, -0.95, 0.0, 0.08)), -1, -1),
	/** 受け身: over the leading shoulder close to the ground, up already in the stance; nothing reaches them through the turn. */
	ROLL_LEFT("roll_left", 16, null, 0, List.of(), List.of(new Impulse(1, -0.45, -0.85, 0.12)), 0, 11),
	ROLL_RIGHT("roll_right", 16, null, 0, List.of(), List.of(new Impulse(1, -0.45, 0.85, 0.12)), 0, 11),
	/** 受け: the forearm lifted, the weapon laid across the line of the blow and no further; a blow from in front is turned aside. */
	GUARD("guard", 16, null, 16, List.of(), List.of(), -1, -1),
	/** 柄當て: crowded, they give no ground: the butt of whatever is in hand driven straight out, and the thing sent back to arm's length. */
	HILT_CHECK("hilt_check", 14, null, 3, List.of(new Hit(5, 2.6, 80.0F, 4.0F, 1.6, 0.0)), List.of(new Impulse(3, 0.3, 0.0, 0.0)), -1, -1),

	// ── Putting the other down ─────────────────────────────────────────
	/** 体当たり: the weapon drawn in out of the way and the shoulder put through them, the whole weight behind it; they go over. */
	BARGE("barge", 26, null, 8, List.of(new Hit(10, 1.7, 70.0F, 6.0F, 1.5, 0.0)), List.of(new Impulse(7, 0.85, 0.0, 0.0)), -1, -1),
	/** 組み伏せ: low across the gap, an arm round them and the weight carried through; they come down under it, and a foot stays on them. */
	POUNCE("pounce", 30, null, 8, List.of(new Hit(15, 1.7, 80.0F, 4.0F, 0.0, 0.0)), List.of(new Impulse(9, 1.25, 0.0, 0.32)), -1, -1),
	// ── 鎖刃 ───────────────────────────────────────────────────────────
	/** 鎖刃・入り: the blade shown, high and slow, then one step in behind it laid across theirs: not a cut, a catching. */
	BIND("bind", 22, WeaponStyle.SLASH, 10, List.of(), List.of(new Impulse(9, 0.85, 0.0, 0.0)), -1, -1),
	/** 鎖刃・鍔迫り: edge on edge, the weight of both of them on the one point; it lasts as long as it is not answered. */
	BIND_HOLD("bind_hold", 96, WeaponStyle.SLASH, 96, List.of(), List.of(), -1, -1),
	/** 鎖刃・捲き: answered wrongly, their blade is wound off to the outside and the cut comes back along the same line. */
	BIND_CUT("bind_cut", 22, WeaponStyle.SLASH, 0, List.of(), List.of(), -1, -1),
	/** 鎖刃・押し倒し: not answered, the hilt goes through and the whole weight after it; they are borne over. */
	BIND_HEAVE("bind_heave", 24, WeaponStyle.SLASH, 0, List.of(), List.of(), -1, -1),
	/** 鎖刃・外され: answered every time, their own blade is turned off into nothing and they stand open for the length of a cut. */
	BIND_BROKEN("bind_broken", 36, WeaponStyle.SLASH, 0, List.of(), List.of(), -1, -1),
	// ── Tending their own wounds ───────────────────────────────────────
	/** 服薬: the weapon to the hip, two pills from the breast pocket thrown back dry, the weapon in hand again. */
	PILLS("pills", 24, null, 24, List.of(), List.of(), -1, -1),
	/** 注射: the cap off with the teeth, the needle into the forearm of the weapon arm, held, thrown away. */
	INJECT("inject", 32, null, 32, List.of(), List.of(), -1, -1),
	/** 止血帯: a strap round the limb above the wound, one end in the teeth, wrenched tight. */
	STRAP("strap", 26, null, 26, List.of(), List.of(), -1, -1),
	/** 縫合: down on one knee, the kit open on the ground, the part bound and stitched with no wasted motion. */
	SURGERY("surgery", 62, null, 62, List.of(), List.of(), -1, -1),
	/** 中断: struck while their hands were full: what they held is dropped, a step is lost, the weapon comes back up. */
	TREAT_BROKEN("treat_broken", 12, null, 12, List.of(), List.of(), -1, -1),
	// ── Light ────────────────────────────────────────────────────────────
	/** 閃光: the canister off the belt, the pin out against the guard of the weapon (heard), thrown low from the hip; the face already turned away behind the weapon arm as it goes off. */
	FLASH("flash", 30, null, 14, List.of(), List.of(), -1, -1),
	/** 目眩: a flash in the eyes. The forearm thrown up too late, the head wrenched round, driven back a step and bent over it; the blade held out at nothing. */
	DAZZLED("dazzled", 26, null, 0, List.of(), List.of(new Impulse(1, -0.4, 0.0, 0.0)), -1, -1),
	// ── Blows ────────────────────────────────────────────────────────────
	/** 小手落とし: off the turned blow, a step off its line and the blade let fall, short, on the arm that swung. */
	RIPOSTE("riposte", 14, WeaponStyle.SLASH, 4,
		List.of(new Hit(6, 3.6, 50.0F, 14.0F, 0.6, 0.0)), List.of(new Impulse(4, 0.55, 0.0, 0.0)), -1, -1),
	/** 十字: down across from the left shoulder, carried round low, and back across flat; two cuts in one motion. */
	CROSS_CUT("cross_cut", 24, WeaponStyle.SLASH, 5,
		List.of(new Hit(7, 3.3, 120.0F, 8.0F, 0.2, 0.0), new Hit(14, 3.3, 140.0F, 9.0F, 0.5, 0.0)), List.of(new Impulse(4, 0.35, 0.0, 0.0)), -1, -1),
	/** 直刃三連: one breath. A rising cut that is not stopped but carries the whole body round into a flat one, then straight in. */
	BLADE_STRING("blade_string", 38, WeaponStyle.SLASH, 6,
		List.of(new Hit(8, 3.4, 120.0F, 9.0F, 0.2, 0.0), new Hit(16, 3.4, 140.0F, 9.0F, 0.3, 0.0), new Hit(27, 3.6, 100.0F, 15.0F, 0.9, 0.0)),
		List.of(new Impulse(5, 0.42, 0.0, 0.0), new Impulse(13, 0.28, 0.0, 0.0), new Impulse(23, 0.55, 0.0, 0.0)), -1, -1),
	/** 大劍・背負い薙ぎ: let fall down the back, brought out and round by one rising turn, and set down point first; it covers all round. */
	SPIN_CLEAVE("spin_cleave", 36, WeaponStyle.CLEAVE, 10,
		List.of(new Hit(16, 4.4, 360.0F, 20.0F, 1.3, 0.0)), List.of(new Impulse(12, 0.3, 0.0, 0.0)), -1, -1),
	/** 大劍・飛び込み: one long low bound, the blade over the head at the top of it, down through on landing. No turning over. */
	LEAP_CLEAVE("leap_cleave", 42, WeaponStyle.CLEAVE, 9,
		List.of(new Hit(24, 3.2, 110.0F, 24.0F, 1.0, 0.0)), List.of(), -1, -1),
	/** 長槍・表裏: the point up at the face, the butt swept low across the legs, and out of the turn the point through the middle. */
	SPEAR_TRIPLE("spear_triple", 36, WeaponStyle.THRUST, 5,
		List.of(new Hit(7, 4.6, 34.0F, 8.0F, 0.2, 0.0), new Hit(14, 3.6, 130.0F, 7.0F, 0.4, 0.0), new Hit(22, 5.0, 30.0F, 16.0F, 1.0, 0.0)),
		List.of(new Impulse(20, 0.6, 0.0, 0.0)), -1, -1),
	/** 長槍・地摺り: low, the point dragged along the ground ahead of the hand, then the whole body driven across the gap behind it. */
	SPEAR_LUNGE("spear_lunge", 26, WeaponStyle.THRUST, 8,
		List.of(new Hit(11, 2.8, 70.0F, 18.0F, 0.9, 0.0), new Hit(13, 2.8, 70.0F, 18.0F, 0.9, 0.0)), List.of(new Impulse(9, 1.65, 0.0, 0.1)), -1, -1),
	/** 短刃・潜り: under everything. A slip and a cut, a slip and the backhand, one turn close to the ground, and up under the chin. */
	DAGGER_DANCE("dagger_dance", 34, WeaponStyle.FLURRY, 4,
		List.of(new Hit(6, 3.0, 120.0F, 6.0F, 0.1, 0.0), new Hit(11, 3.0, 120.0F, 6.0F, 0.1, 0.0), new Hit(18, 3.0, 360.0F, 7.0F, 0.2, 0.0),
			new Hit(24, 3.2, 60.0F, 10.0F, 0.5, 0.0)),
		List.of(new Impulse(4, 0.3, 0.0, 0.0), new Impulse(22, 0.45, 0.0, 0.0)), -1, -1),
	/** 鐮刀・刈り返し: one turn reaping at the ankles, back the other way at the neck (both draw the thing in), then hooked home from beyond it. */
	REAPER_SPIN("reaper_spin", 42, WeaponStyle.REAP, 8,
		List.of(new Hit(13, 4.2, 360.0F, 10.0F, 0.0, 0.6), new Hit(21, 4.2, 360.0F, 12.0F, 0.0, 0.6), new Hit(29, 4.0, 90.0F, 12.0F, 0.0, 1.1)),
		List.of(new Impulse(10, 0.25, 0.0, 0.0), new Impulse(27, -0.3, 0.0, 0.0)), -1, -1),
	/** 居合: the last one. Low and still, the blade laid back at the hip; then through, and past; it is put away without a look back, and the thing falls. */
	IAI("iai", 72, WeaponStyle.SLASH, 38, List.of(), List.of(), 38, 56),
	/**
	 * 踏み止め: a bound or a lunge given up at the moment it was to go, the other no longer there. The weight already sent
	 * forward has to go somewhere: the front foot stamps it into the floor, it is held, and pushed back into the stance.
	 * Eyes on the other all through; nothing reaches out.
	 */
	LET_GO("let_go", 12, null, 12, List.of(), List.of(), -1, -1),
	// ── 曳空 ────────────────────────────────────────────────────────────
	/** 曳空・入: the bug let go off the hip at where they will be; low along the line behind it, and down already in the next blow. */
	TOW_IN("tow_in", 24, null, 24, List.of(), List.of(), -1, -1),
	/** 曳空・回: the bug past their shoulder, the whole body swung round on it, and set down behind them. */
	TOW_ROUND("tow_round", 25, null, 25, List.of(), List.of(), -1, -1),
	/** 曳空・折: on one line, the second bug let go across it; the way turns in the air. */
	TOW_FOLD("tow_fold", 15, null, 15, List.of(), List.of(), -1, -1),
	/** 曳空・退: up and back out from under a blow, the eyes and the point never leaving them. */
	TOW_OUT("tow_out", 15, null, 15, List.of(), List.of(), -1, -1),
	/** 曳空・落: straight up over them, a breath held at the top of it, the great sword over the head; and down. */
	TOW_FALL("tow_fall", 46, null, 25, List.of(new Hit(30, 3.4, 130.0F, 22.0F, 1.0, 0.0)), List.of(), -1, -1),
	/** 曳空・手繰: the bug bites the other and the line is hauled in, hand and hip, until they are at arm's length. */
	TOW_REEL("tow_reel", 20, null, 5, List.of(), List.of(), -1, -1),
	/** 断線: struck on the line. The silk goes, the hand with it, and what carried them drops them; they are a long time getting up out of it. */
	TOW_SNAPPED("tow_snapped", 28, null, 0, List.of(), List.of(), -1, -1),
	// ── 太刀 ─────────────────────────────────────────────────────────────
	/** 太刀・燕返し: down through from the shoulder, the wrists alone turn over at the bottom, and back up the very same line. */
	SWALLOW_CUT("swallow_cut", 26, WeaponStyle.DRAW, 5,
		List.of(new Hit(8, 3.7, 110.0F, 8.0F, 0.1, 0.0), new Hit(14, 3.7, 110.0F, 10.0F, 0.5, 0.0)), List.of(new Impulse(6, 0.45, 0.0, 0.0)), -1, -1),
	/** 太刀・氣刃連斬: down to one side, down to the other, flat across, and that last one let take the whole body round after it. */
	SPIRIT_STRING("spirit_string", 60, WeaponStyle.DRAW, 6,
		List.of(new Hit(8, 3.7, 110.0F, 7.0F, 0.1, 0.0), new Hit(16, 3.7, 110.0F, 8.0F, 0.1, 0.0), new Hit(25, 3.8, 140.0F, 9.0F, 0.2, 0.0),
			new Hit(37, 4.4, 360.0F, 16.0F, 1.1, 0.0)),
		List.of(new Impulse(6, 0.42, 0.0, 0.0), new Impulse(14, 0.35, 0.0, 0.0), new Impulse(23, 0.45, 0.0, 0.0), new Impulse(34, 0.4, 0.0, 0.0)), -1, -1),
	/** 太刀・退り袈裟: cut down through the place they are leaving as they leave it, and the point left hanging between the two of them. */
	FADE_CUT("fade_cut", 24, WeaponStyle.DRAW, 4, List.of(new Hit(7, 3.8, 100.0F, 12.0F, 0.3, 0.0)), List.of(new Impulse(6, -0.85, 0.0, 0.06)), -1, -1),
	/** 太刀・見切り: the weight thrown back so that a blow goes by a hand's breadth off, and forward again through the place it left. */
	FORESIGHT("foresight", 32, WeaponStyle.DRAW, 12, List.of(new Hit(15, 4.0, 100.0F, 14.0F, 0.6, 0.0)),
		List.of(new Impulse(1, -0.75, 0.0, 0.06), new Impulse(12, 0.95, 0.0, 0.0)), 0, 10),
	/** 太刀・兜割: the point driven in, off the ground over it, and one cut from down the back to the floor. */
	HELM_FALL("helm_fall", 62, WeaponStyle.DRAW, 6, List.of(new Hit(9, 4.2, 36.0F, 7.0F, 0.0, 0.0), new Hit(32, 3.7, 90.0F, 22.0F, 0.9, 0.0)),
		List.of(new Impulse(7, 0.5, 0.0, 0.0), new Impulse(15, 0.2, 0.0, 0.66)), -1, -1),
	/** 太刀・納刀: the blade put away in front of the other, and down over it: what is done about that is up to them ({@link ApostleTachi}). */
	STILL("still", 46, WeaponStyle.DRAW, 46, List.of(), List.of(), -1, -1),
	/** 太刀・居合拔き打ち: out of the scabbard and through whoever is there, in one flat cut, the body driven behind it as far as they stand off. */
	IAI_CUT("iai_cut", 32, WeaponStyle.DRAW, 3, List.of(new Hit(6, 4.2, 140.0F, 20.0F, 0.8, 0.0)), List.of(new Impulse(3, 1.35, 0.0, 0.08)), 0, 3),
	// ── 曳空と太刀: what no hunter has been taught ───────────────────────────
	/** 曳空・大迴旋: high over them on the silk, over once like a wheel on the way down, and out of the cut that stops it twice round, the second as wide as the arm goes. */
	TOW_WHEEL("tow_wheel", 84, null, 28,
		List.of(new Hit(35, 3.2, 130.0F, 14.0F, 0.0, 0.0), new Hit(45, 4.4, 360.0F, 9.0F, 0.1, 0.0), new Hit(51, 5.4, 360.0F, 17.0F, 1.2, 0.0)),
		List.of(new Impulse(42, 0.3, 0.0, 0.0)), -1, -1),
	/** 曳空・往: low along the line and past them, the cut made in passing. */
	TOW_PASS("tow_pass", 38, null, 10, List.of(new Hit(13, 3.2, 300.0F, 11.0F, 0.1, 0.0)), List.of(), -1, -1),
	/** 曳空・返: turned on the spot where that set them down, and past them again on the other bug, once round behind the blade. */
	TOW_RETURN("tow_return", 46, null, 8, List.of(new Hit(11, 3.4, 300.0F, 15.0F, 0.5, 0.0)), List.of(), -1, -1);

	/** A blow: when it lands, how far and how wide it reaches (degrees, about the facing), what it takes, and how it throws. */
	public record Hit(int tick, double reach, float arc, float damage, double knockback, double pull) {
	}

	/** The body thrown at a tick: forward, to the right, and up, in blocks per tick, by the facing. */
	public record Impulse(int tick, double forward, double side, double up) {
	}

	/** The tick of the draw-cut's step through, and of its falling. */
	public static final int IAI_THROUGH = 38;
	public static final int IAI_FALLS = 50;
	/** The tick the leap leaves the ground, and the tick it comes down. */
	public static final int LEAP_OFF = 9;
	public static final int LEAP_DOWN = 22;
	/** The tick the swap's arms change hands. */
	public static final int SWAP_AT = 5;

	public final String id;
	public final int length;
	/** The branch it is done with, or null for whichever is in hand. */
	public final @Nullable WeaponStyle style;
	/** From this tick on the facing is set; before it they turn to follow the thing. */
	public final int lock;
	public final List<Hit> hits;
	public final List<Impulse> impulses;
	/** Nothing reaches them from {@code immuneFrom} to {@code immuneTo} (both -1: never). */
	public final int immuneFrom;
	public final int immuneTo;

	ApostleMove(final String id, final int length, final @Nullable WeaponStyle style, final int lock, final List<Hit> hits, final List<Impulse> impulses,
		final int immuneFrom, final int immuneTo) {
		this.id = id;
		this.length = length;
		this.style = style;
		this.lock = lock;
		this.hits = hits;
		this.impulses = impulses;
		this.immuneFrom = immuneFrom;
		this.immuneTo = immuneTo;
	}

	/** Whether nothing reaches them at this tick of the move. */
	public boolean immune(final int tick) {
		return this.immuneFrom >= 0 && tick >= this.immuneFrom && tick <= this.immuneTo;
	}

	/** Ticks from a treatment's end at which what it does is done: the hands are already coming away. */
	public static final int TREATED_BEFORE_END = 6;

	/** Whether this move tends their own wounds. */
	public boolean treats() {
		return this == PILLS || this == INJECT || this == STRAP || this == SURGERY;
	}

	/** The tick a treatment takes hold. */
	public int treated() {
		return this.length - TREATED_BEFORE_END;
	}

	/** Whether this move is meant to put the other on their back. */
	public boolean floors() {
		return this == BARGE || this == POUNCE;
	}

	/** Whether this move goes along a line of silk. */
	public boolean tows() {
		return this == TOW_IN || this == TOW_ROUND || this == TOW_FOLD || this == TOW_OUT || this == TOW_FALL || this == TOW_REEL || this.sworn();
	}

	/** Whether this line is one of those only the long sword is taken along. */
	public boolean sworn() {
		return this == TOW_WHEEL || this == TOW_PASS || this == TOW_RETURN;
	}

	/** Whether this line hangs them over the other and lets them fall. */
	public boolean falls() {
		return this == TOW_FALL || this == TOW_WHEEL;
	}

	/** Whether this move is part of 鎖刃. */
	public boolean binds() {
		return this == BIND || this == BIND_HOLD || this == BIND_CUT || this == BIND_HEAVE || this == BIND_BROKEN;
	}

	/** Whether this move is a blow (rather than footwork, a flourish or the guard). */
	public boolean blow() {
		return !this.hits.isEmpty() || this == LEAP_CLEAVE || this == IAI || this == STILL;
	}
}
