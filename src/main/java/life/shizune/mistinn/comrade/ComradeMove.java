package life.shizune.mistinn.comrade;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.boss.PlayerAction;
import org.jspecify.annotations.Nullable;

/**
 * What those who come along can do, each one a whole piece of choreography with its own take, timed to the tick: when its
 * blows land and what they cover, from when the facing is set, from when they could already get out of the way of
 * something, and when nothing reaches them. How far it carries them is in the take itself. None of it is anything a
 * hunter can do.
 */
public enum ComradeMove {
	// ── Getting out of the way ──────────────────────────────────────
	ROLL_LEFT(Kind.ROLL, null, null, "roll_*_left", 20, 0, 13, 22.0F, hits(), 0, 11),
	ROLL_RIGHT(Kind.ROLL, null, null, "roll_*_right", 20, 0, 13, 22.0F, hits(), 0, 11),
	GUARD(Kind.GUARD, ComradeArm.BLADE, null, "guard_blade", 24, 16, 14, 10.0F, hits()),
	GUARD_SHIELD(Kind.GUARD, ComradeArm.SHIELD, null, "guard_shield", 24, 16, 14, 10.0F, hits()),
	GUARD_HORN(Kind.GUARD, ComradeArm.HORN, null, "guard_horn", 24, 16, 14, 10.0F, hits()),
	/** Down under it, and the blade drawn along whatever is above as they go by. */
	SLIP_LONGSWORD(Kind.SLIP, ComradeArm.LONGSWORD, null, "slip_longsword", 30, 3, 20, 18.0F, hits(edge(12, 180.0F, 13.0F)), 0, 11),
	/** The blade stood up as a wall, and over the back of it as the blow breaks there. */
	SLIP_GREATSWORD(Kind.SLIP, ComradeArm.GREATSWORD, null, "slip_greatsword", 44, 4, 31, 24.0F, hits(edge(23, 90.0F, 21.0F)), 4, 17),
	/** The point in the salt, and up it, over whatever it was. */
	SLIP_SPEAR(Kind.SLIP, ComradeArm.SPEAR, null, "slip_spear", 40, 3, 29, 22.0F, hits(edge(22, 50.0F, 19.0F)), 2, 14),
	SLIP_BLADE(Kind.SLIP, ComradeArm.BLADE, null, "slip_blade", 30, 2, 19, 16.0F, hits(edge(12, 130.0F, 13.0F)), 0, 10),
	SLIP_DAGGER(Kind.SLIP, ComradeArm.DAGGER, null, "slip_dagger", 26, 3, 16, 14.0F, hits(edge(10, 150.0F, 12.0F)), 0, 10),
	/** The crook in the salt behind, and round it at arm's length. */
	SLIP_SCYTHE(Kind.SLIP, ComradeArm.SCYTHE, null, "slip_scythe", 40, 3, 28, 20.0F, hits(edge(20, 110.0F, 18.0F)), 2, 14),
	SLIP_HORN(Kind.SLIP, ComradeArm.HORN, ComradeWho.APOSTLE, "horn_slip", 40, 3, 29, 22.0F, hits(blunt(21, 110.0F, 19.0F)), 2, 13),
	SLIP_HORN_CLARE(Kind.SLIP, ComradeArm.HORN, ComradeWho.CLARE, "slip_horn_clare", 40, 3, 28, 22.0F, hits(blunt(20, 110.0F, 19.0F)), 2, 13),
	SLIP_HORN_MAREN(Kind.SLIP, ComradeArm.HORN, ComradeWho.MAREN, "slip_horn_maren", 44, 2, 32, 20.0F, hits(blunt(23, 70.0F, 20.0F)), 2, 14),
	/** In under the shield, and what comes goes up it and by. */
	SLIP_SHIELD(Kind.SLIP, ComradeArm.SHIELD, null, "slip_shield", 38, 3, 24, 18.0F, hits(edge(16, 150.0F, 17.0F)), 2, 13),
	/** Back out of it, with an arrow for it on the way. */
	SLIP_BOW(Kind.SLIP, ComradeArm.BOW, null, "slip_bow", 40, 8, 26, 20.0F, hits(arrow(10, 12.0F)), 1, 13),
	// ── 太刀 ──────────────────────────────────────────────────────────
	LS_SCABBARD(Kind.BLOW, ComradeArm.LONGSWORD, null, "ls_scabbard", 52, 5, 40, 22.0F, hits(edge(6, 110.0F, 8.0F), edge(25, 130.0F, 13.0F), edge(33, 70.0F, 13.0F))),
	LS_BLIND(Kind.BLOW, ComradeArm.LONGSWORD, null, "ls_blind", 46, 5, 31, 18.0F, hits(edge(6, 100.0F, 7.0F), edge(12, 110.0F, 8.0F), edge(24, 90.0F, 13.0F))),
	LS_WHEEL(Kind.BLOW, ComradeArm.LONGSWORD, null, "ls_wheel", 44, 9, 28, 18.0F, hits(edge(13, 60.0F, 11.0F), edge(20, 70.0F, 14.0F))),
	/** 納刀過火: cut through what has reached them, and it goes by on both sides; the line of it opens when the blade is home. */
	THROUGH_FIRE(Kind.SHOW, ComradeArm.LONGSWORD, null, "through_fire", 74, 22, 62, 26.0F, hits(edge(25, 0.6, 150.0F, 14.0F), late(58, 30.0F)), 19, 34),
	// ── 大劍 ──────────────────────────────────────────────────────────
	GS_OVER(Kind.BLOW, ComradeArm.GREATSWORD, null, "gs_over", 62, 12, 42, 24.0F, hits(edge(15, 70.0F, 15.0F), edge(35, 70.0F, 22.0F))),
	GS_WHEEL(Kind.BLOW, ComradeArm.GREATSWORD, null, "gs_wheel", 58, 9, 42, 24.0F, hits(edge(11, 140.0F, 12.0F), edge(22, 140.0F, 13.0F), edge(34, 80.0F, 13.0F))),
	GS_SHOVE(Kind.BLOW, ComradeArm.GREATSWORD, null, "gs_shove", 50, 6, 37, 22.0F, hits(shove(8, 6.0F), edge(19, 60.0F, 13.0F), edge(30, 70.0F, 14.0F))),
	/** 拋山: the great sword thrown straight up, and the silk of it drawn by hand until it comes down again. */
	THROW_MOUNTAIN(Kind.SHOW, ComradeArm.GREATSWORD, null, "throw_mountain", 84, 18, 68, 34.0F, hits(silk(20, 8.0F), silk(27, 8.0F), silk(35, 12.0F), edge(55, 0.8, 100.0F, 32.0F))),
	// ── 長槍 ──────────────────────────────────────────────────────────
	SP_THREE(Kind.BLOW, ComradeArm.SPEAR, null, "sp_three", 48, 6, 30, 18.0F, hits(edge(7, 40.0F, 8.0F), edge(13, 40.0F, 8.0F), edge(22, 0.5, 36.0F, 12.0F))),
	SP_WHEEL(Kind.BLOW, ComradeArm.SPEAR, null, "sp_wheel", 56, 9, 41, 22.0F, hits(edge(11, 70.0F, 10.0F), edge(20, 70.0F, 11.0F), edge(33, 60.0F, 15.0F))),
	SP_HEEL(Kind.BLOW, ComradeArm.SPEAR, null, "sp_heel", 46, 5, 33, 20.0F, hits(shove(7, 6.0F), edge(15, 60.0F, 10.0F), edge(26, 160.0F, 13.0F))),
	/** 釘影: thrown, and gone to along its line, and had out again from above. */
	PIN_SHADOW(Kind.SHOW, ComradeArm.SPEAR, null, "pin_shadow", 92, 10, 72, 34.0F, hits(thrown(16, 14.0F), thrown(44, 10.0F), edge(57, 0.8, 70.0F, 34.0F)), 20, 58),
	// ── 直刃 ──────────────────────────────────────────────────────────
	BL_CLOSE(Kind.BLOW, ComradeArm.BLADE, null, "bl_close", 34, 4, 25, 18.0F, hits(edge(5, 100.0F, 7.0F), edge(10, 100.0F, 7.0F), edge(18, 110.0F, 10.0F))),
	BL_SILK(Kind.BLOW, ComradeArm.BLADE, null, "bl_silk", 44, 6, 30, 20.0F, hits(edge(7, 80.0F, 9.0F), edge(23, 100.0F, 17.0F))),
	BL_LOW(Kind.BLOW, ComradeArm.BLADE, null, "bl_low", 40, 6, 24, 18.0F, hits(edge(9, 110.0F, 10.0F), edge(16, 60.0F, 12.0F))),
	/** 雙步: off along one line and back along another, through it each time. */
	TWO_STEP(Kind.SHOW, ComradeArm.BLADE, null, "two_step", 74, 6, 44, 30.0F,
		hits(edge(8, 0.4, 160.0F, 12.0F), edge(21, 0.4, 160.0F, 13.0F), edge(34, 0.4, 160.0F, 18.0F)), 0, 7, 13, 20, 26, 33),
	// ── 短刃 ──────────────────────────────────────────────────────────
	DG_FLURRY(Kind.BLOW, ComradeArm.DAGGER, null, "dg_flurry", 36, 3, 26, 18.0F, hits(edge(4, 90.0F, 5.0F), edge(8, 90.0F, 5.0F), edge(12, 60.0F, 5.0F), edge(19, 60.0F, 9.0F))),
	DG_TOSS(Kind.BLOW, ComradeArm.DAGGER, null, "dg_toss", 42, 4, 28, 18.0F, hits(edge(5, 90.0F, 7.0F), shove(13, 5.0F), edge(21, 50.0F, 14.0F))),
	DG_HOOK(Kind.BLOW, ComradeArm.DAGGER, null, "dg_hook", 44, 5, 24, 20.0F, hits(edge(6, 0.3, 40.0F, 8.0F), edge(14, 0.3, 50.0F, 12.0F)), 11, 22),
	/** 穿帆: end over end through whatever is there, and the line of it lights when they have stopped. */
	THROUGH_SAIL(Kind.SHOW, ComradeArm.DAGGER, null, "through_sail", 72, 8, 50, 28.0F, hits(edge(15, 0.4, 90.0F, 14.0F), late(56, 30.0F)), 9, 26),
	// ── 鐮刀 ──────────────────────────────────────────────────────────
	SC_REAP(Kind.BLOW, ComradeArm.SCYTHE, null, "sc_reap", 52, 9, 34, 20.0F, hits(edge(12, 160.0F, 13.0F), edge(26, 160.0F, 16.0F))),
	SC_WHEEL(Kind.BLOW, ComradeArm.SCYTHE, null, "sc_wheel", 56, 8, 34, 22.0F, hits(edge(11, 70.0F, 12.0F), edge(25, 80.0F, 18.0F))),
	SC_HOOK(Kind.BLOW, ComradeArm.SCYTHE, null, "sc_hook", 50, 6, 33, 20.0F, hits(edge(10, 0.8, 60.0F, 9.0F), shove(16, 6.0F), edge(25, 60.0F, 14.0F))),
	/** 掛月: hung from it by the crook, all the way round, and down on it again. */
	HANG_MOON(Kind.SHOW, ComradeArm.SCYTHE, null, "hang_moon", 78, 8, 56, 30.0F, hits(edge(13, 0.6, 60.0F, 8.0F), edge(42, 0.6, 90.0F, 38.0F)), 12, 43),
	// ── 弒神笛 ─────────────────────────────────────────────────────────
	HORN_DOWN(Kind.BLOW, ComradeArm.HORN, ComradeWho.APOSTLE, "horn_down", 44, 12, 28, 19.0F, hits(blunt(16, 60.0F, 24.0F))),
	HORN_ROUND(Kind.BLOW, ComradeArm.HORN, ComradeWho.APOSTLE, "horn_round", 50, 10, 36, 22.0F, hits(blunt(13, 140.0F, 12.0F), blunt(27, 160.0F, 19.0F))),
	HORN_UP(Kind.BLOW, ComradeArm.HORN, ComradeWho.APOSTLE, "horn_up", 40, 10, 24, 18.0F, hits(blunt(14, 60.0F, 21.0F))),
	/** 懸鐘: let round them on the end of its line, a note in it every time it goes by. */
	HORN_BELL(Kind.SHOW, ComradeArm.HORN, ComradeWho.APOSTLE, "horn_bell", 96, 10, 82, 38.0F,
		hits(blunt(24, 1.4, 360.0F, 11.0F), blunt(40, 1.6, 360.0F, 12.0F), blunt(55, 1.6, 360.0F, 13.0F), blunt(70, 70.0F, 38.0F))),
	CH_SKIP(Kind.BLOW, ComradeArm.HORN, ComradeWho.CLARE, "ch_skip", 56, 11, 38, 22.0F, hits(blunt(13, 80.0F, 14.0F), blunt(29, 80.0F, 19.0F))),
	CH_TWIRL(Kind.BLOW, ComradeArm.HORN, ComradeWho.CLARE, "ch_twirl", 60, 8, 46, 24.0F, hits(blunt(9, 140.0F, 10.0F), blunt(23, 140.0F, 12.0F), blunt(38, 70.0F, 17.0F))),
	CH_UNDER(Kind.BLOW, ComradeArm.HORN, ComradeWho.CLARE, "ch_under", 54, 14, 42, 22.0F, hits(blunt(17, 70.0F, 15.0F), blunt(33, 70.0F, 20.0F))),
	/** 神樂: a festival's dance with a hammer for a fan. */
	HORN_DANCE(Kind.SHOW, ComradeArm.HORN, ComradeWho.CLARE, "horn_dance", 104, 16, 92, 40.0F,
		hits(blunt(19, 90.0F, 16.0F), blunt(40, 90.0F, 17.0F), blunt(61, 90.0F, 18.0F), blunt(84, 90.0F, 30.0F))),
	/** 迎風: held up to the wind for the wind to blow it. */
	HORN_WIND(Kind.SHOW, ComradeArm.HORN, ComradeWho.CLARE, "horn_wind", 88, 10, 72, 34.0F, hits(ring(18, 8.0F), blunt(60, 0.4, 80.0F, 42.0F))),
	MH_POST(Kind.BLOW, ComradeArm.HORN, ComradeWho.MAREN, "mh_post", 58, 7, 38, 22.0F, hits(shove(9, 6.0F), shove(16, 7.0F), blunt(27, 60.0F, 21.0F))),
	MH_SWEEP(Kind.BLOW, ComradeArm.HORN, ComradeWho.MAREN, "mh_sweep", 62, 10, 44, 24.0F, hits(blunt(13, 150.0F, 15.0F), blunt(33, 150.0F, 21.0F))),
	MH_HAUL(Kind.BLOW, ComradeArm.HORN, ComradeWho.MAREN, "mh_haul", 66, 22, 50, 26.0F, hits(blunt(27, 70.0F, 24.0F), blunt(40, 60.0F, 18.0F))),
	/** 立柱: driven into the salt, and stood behind. */
	HORN_PILLAR(Kind.SHOW, ComradeArm.HORN, ComradeWho.MAREN, "horn_pillar", 98, 12, 84, 38.0F, hits(ring(15, 10.0F), blunt(72, 0.4, 70.0F, 48.0F))),
	/** 擺鐘: let swing by its very end, further every time. */
	HORN_CLOCK(Kind.SHOW, ComradeArm.HORN, ComradeWho.MAREN, "horn_clock", 112, 10, 94, 42.0F,
		hits(blunt(16, 130.0F, 12.0F), blunt(37, 130.0F, 16.0F), blunt(60, 0.4, 150.0F, 22.0F), blunt(82, 0.4, 70.0F, 36.0F))),
	// ── 獵弓 ──────────────────────────────────────────────────────────
	BO_RUN(Kind.BLOW, ComradeArm.BOW, null, "bo_run", 56, 41, 44, 20.0F, hits(arrow(10, 9.0F), arrow(22, 9.0F), arrow(41, 14.0F))),
	BO_SLIDE(Kind.BLOW, ComradeArm.BOW, null, "bo_slide", 58, 39, 42, 20.0F, hits(arrow(16, 9.0F), arrow(29, 9.0F), arrow(39, 13.0F))),
	BO_TURN(Kind.BLOW, ComradeArm.BOW, null, "bo_turn", 54, 33, 38, 20.0F, hits(arrow(6, 8.0F), arrow(19, 8.0F), arrow(33, 12.0F))),
	/** 蹬柱翻: up a pillar and over, head down over the dragon, two arrows on the way. */
	PILLAR_FLIP(Kind.SHOW, ComradeArm.BOW, null, "pillar_flip", 72, 12, 48, 30.0F, hits(burst(28, 20.0F), burst(33, 20.0F)), 16, 42),
	/** 踩箭: two arrows in the salt for a stair, and three at once off the top of it. */
	ARROW_STEP(Kind.SHOW, ComradeArm.BOW, null, "arrow_step", 86, 45, 64, 32.0F, hits(plant(7), plant(14), salvo(45, 44.0F)), 22, 46),
	/** 三響: three left where they strike, and gone off one after another once her back is turned. */
	THREE_BEATS(Kind.SHOW, ComradeArm.BOW, null, "three_beats", 88, 26, 70, 30.0F, hits(beat(10, 16.0F), beat(18, 16.0F), beat(26, 22.0F))),
	// ── 盾與直刃 ────────────────────────────────────────────────────────
	SH_RIM(Kind.BLOW, ComradeArm.SHIELD, null, "sh_rim", 46, 4, 33, 18.0F, hits(shove(6, 5.0F), shove(11, 5.0F), shove(17, 6.0F), edge(25, 0.4, 50.0F, 13.0F))),
	SH_PUSH(Kind.BLOW, ComradeArm.SHIELD, null, "sh_push", 48, 7, 34, 20.0F, hits(shove(9, 7.0F), edge(16, 60.0F, 10.0F), edge(25, 60.0F, 13.0F))),
	SH_LOW(Kind.BLOW, ComradeArm.SHIELD, null, "sh_low", 48, 5, 32, 20.0F, hits(shove(7, 6.0F), edge(15, 60.0F, 10.0F), edge(24, 130.0F, 13.0F))),
	/** 結帳: what has been owed since the third blow they took on the shield, paid when the blade is home. */
	SETTLE(Kind.SHOW, ComradeArm.SHIELD, null, "settle", 92, 7, 60, 28.0F, hits(shove(9, 10.0F), edge(19, 0.4, 50.0F, 16.0F), late(48, 28.0F))),
	/** 滑盾: round the feet of it, stood on the shield. */
	SHIELD_RIDE(Kind.SHOW, ComradeArm.SHIELD, null, "shield_ride", 92, 10, 60, 30.0F, hits(edge(24, 1.0, 180.0F, 14.0F), edge(33, 1.0, 180.0F, 14.0F), edge(42, 1.0, 180.0F, 19.0F))),
	/** 拋盾: let go of, and there again on the arm as the next blow falls on it. */
	SHIELD_TOSS(Kind.SHOW, ComradeArm.SHIELD, null, "shield_toss", 84, 9, 58, 28.0F, hits(thrown(21, 14.0F), edge(35, 70.0F, 18.0F))),
	// ── What is done with more than one of them, or for the hunter ───
	/** One home over the shoulder on its line, and the next out over the other and down. */
	CHANGE(Kind.SWAP, null, ComradeWho.APOSTLE, "change", 40, 8, 26, 16.0F, hits(edge(17, 100.0F, 15.0F))),
	/** 換手: one let go of on its line, and the next already coming down. */
	RELAY(Kind.BLOW, null, ComradeWho.APOSTLE, "relay", 58, 5, 44, 26.0F, hits(edge(6, 100.0F, 9.0F), edge(14, 80.0F, 9.0F), edge(21, 80.0F, 9.0F), edge(35, 140.0F, 17.0F))),
	/** 三刃輪轉: all three about their head, had and let go one after another. */
	RELAY_THREE(Kind.SHOW, null, ComradeWho.APOSTLE, "relay_three", 108, 32, 96, 44.0F,
		hits(edge(38, 110.0F, 14.0F), edge(52, 110.0F, 15.0F), edge(66, 110.0F, 15.0F), edge(84, 90.0F, 40.0F))),
	/** Whoever is about to be struck, fetched out of it on a line. */
	SILK_SAVE(Kind.SAVE, null, ComradeWho.APOSTLE, "silk_save", 30, 14, 18, 20.0F, hits()),
	/** 搭台: down on a knee with the shield over their head, for the hunter to go up from. */
	PLATFORM(Kind.BRIDGE, ComradeArm.SHIELD, null, "platform", 96, 12, 14, 0.0F, hits()),
	PLATFORM_UP(Kind.BRIDGE, ComradeArm.SHIELD, null, "platform_up", 40, 0, 22, 0.0F, hits()),
	PLAY(Kind.PLAY, ComradeArm.HORN, ComradeWho.APOSTLE, "play", 84, 14, 80, 24.0F, hits()),
	PLAY_CLARE(Kind.PLAY, ComradeArm.HORN, ComradeWho.CLARE, "play_clare", 84, 14, 80, 24.0F, hits()),
	PLAY_MAREN(Kind.PLAY, ComradeArm.HORN, ComradeWho.MAREN, "play_maren", 84, 14, 80, 24.0F, hits()),
	NOTE_APOSTLE(Kind.NOTE, null, ComradeWho.APOSTLE, "note_apostle", 30, 8, 16, 0.0F, hits()),
	NOTE_CLARE(Kind.NOTE, ComradeArm.BOW, null, "note_clare", 34, 8, 18, 0.0F, hits()),
	NOTE_MAREN(Kind.NOTE, ComradeArm.SHIELD, null, "note_maren", 34, 8, 18, 0.0F, hits()),
	// ── Tending themselves, and one another ─────────────────────────
	INJECT(Kind.TEND, null, null, "inject", 32, 32, 0, 0.0F, hits()),
	SEW(Kind.TEND, null, null, "surgery", 60, 60, 0, 0.0F, hits()),
	WHET(Kind.TEND, null, null, "whet", 60, 60, 0, 0.0F, hits()),
	HELP(Kind.HELP, null, null, "help", 44, 0, 0, 0.0F, hits()),
	DOWN(Kind.DOWN, null, null, "down", 420, 0, 420, 0.0F, hits()),
	RISE(Kind.DOWN, null, null, "rise", 30, 30, 30, 0.0F, hits(), 0, 30);

	/** What sort of thing it is. */
	public enum Kind {
		ROLL, GUARD,
		/** Out of the way of something and into a blow, all in one. */
		SLIP,
		/** An ordinary string of blows. */
		BLOW,
		/** What they are looked at for: one of them at a time, and never often. */
		SHOW,
		/** From one arm into another. */
		SWAP,
		/** A hunter, or one of their own, taken out of the way. */
		SAVE,
		/** Something for the hunter to go up from. */
		BRIDGE,
		/** The horn blown. */
		PLAY,
		/** One note of what all three play. */
		NOTE, TEND, HELP, DOWN
	}

	/** What does the striking. */
	public enum Of {
		EDGE, BLUNT,
		/** A shoulder, a heel, a pommel, the rim of a shield. */
		SHOVE,
		/** The silk itself, drawn across it from where they stand. */
		SILK,
		/** The weapon, gone out of the hand. */
		THROWN,
		/** What was cut some while before, and opens now. */
		LATE,
		/** A ring of sound along the ground. */
		RING, ARROW,
		/** An arrow that goes off where it strikes. */
		BURST,
		/** Three of them at once. */
		SALVO,
		/** One that stays where it strikes until its turn comes. */
		BEAT,
		/** One into the ground, for a foot. */
		PLANT
	}

	/** The three notes there are in the horn, by how it strikes. */
	enum Note {
		LOW, MID, HIGH
	}

	/** A blow: when it lands, how much further than the arm it reaches and how wide (in degrees, about the facing), and what it does. */
	public record Hit(int tick, Of of, double more, float arc, float harm) {
		/** Whether it is met with where they stand, and not somewhere off. */
		boolean near() {
			return this.of == Of.EDGE || this.of == Of.BLUNT || this.of == Of.SHOVE;
		}

		/** Whether it goes across to the dragon by itself. */
		boolean flies() {
			return this.of == Of.ARROW || this.of == Of.BURST || this.of == Of.SALVO || this.of == Of.BEAT;
		}
	}

	private static final ComradeMove[] ALL = values();
	/** Those that go up over everybody's head, and would be in the way of whoever stands under them. */
	private static final Set<ComradeMove> HIGH = EnumSet.of(THROW_MOUNTAIN, PIN_SHADOW, HANG_MOON, PILLAR_FLIP, ARROW_STEP);
	/** Those of the horn that come up from under. */
	private static final Set<ComradeMove> RISES = EnumSet.of(HORN_UP, CH_UNDER, HORN_WIND, MH_HAUL);
	/** How far off the silk, and what is thrown, still reaches. */
	private static final double SILKS = 7.0;
	private static final double THROWS = 13.0;
	private static final double RINGS = 6.0;
	/** Nothing is left off sooner than this once it is begun, in ticks. */
	private static final int SOON = 30;
	public final Kind kind;
	/** The take of it, with a star where whose it is goes. */
	private final String clip;
	/** What it is done with, and whose it is; null for whatever is in hand, and for anybody. */
	public final @Nullable ComradeArm arm;
	public final @Nullable ComradeWho who;
	public final int length;
	/** Until this tick they turn after what they are at; from the other they could already be off again. */
	public final int lock;
	public final int free;
	/** What it takes of their breath. */
	public final float price;
	public final List<Hit> hits;
	/** From when until when nothing reaches them, as many times as there is such a while. */
	private final int[] spared;

	ComradeMove(final Kind kind, final @Nullable ComradeArm arm, final @Nullable ComradeWho who, final String clip, final int length, final int lock, final int free, final float price,
		final List<Hit> hits, final int... spared) {
		this.kind = kind;
		this.arm = arm;
		this.who = who;
		this.clip = clip;
		this.length = length;
		this.lock = lock;
		this.free = free;
		this.price = price;
		this.hits = hits;
		this.spared = spared;
	}

	private static List<Hit> hits(final Hit... all) {
		return List.of(all);
	}

	private static Hit edge(final int tick, final float arc, final float harm) {
		return new Hit(tick, Of.EDGE, 0.0, arc, harm);
	}

	private static Hit edge(final int tick, final double more, final float arc, final float harm) {
		return new Hit(tick, Of.EDGE, more, arc, harm);
	}

	private static Hit blunt(final int tick, final float arc, final float harm) {
		return new Hit(tick, Of.BLUNT, 0.0, arc, harm);
	}

	private static Hit blunt(final int tick, final double more, final float arc, final float harm) {
		return new Hit(tick, Of.BLUNT, more, arc, harm);
	}

	private static Hit shove(final int tick, final float harm) {
		return new Hit(tick, Of.SHOVE, 0.0, 60.0F, harm);
	}

	private static Hit silk(final int tick, final float harm) {
		return new Hit(tick, Of.SILK, SILKS, 90.0F, harm);
	}

	private static Hit thrown(final int tick, final float harm) {
		return new Hit(tick, Of.THROWN, THROWS, 50.0F, harm);
	}

	private static Hit late(final int tick, final float harm) {
		return new Hit(tick, Of.LATE, 0.0, 360.0F, harm);
	}

	private static Hit ring(final int tick, final float harm) {
		return new Hit(tick, Of.RING, RINGS, 360.0F, harm);
	}

	private static Hit arrow(final int tick, final float harm) {
		return new Hit(tick, Of.ARROW, 0.0, 60.0F, harm);
	}

	private static Hit burst(final int tick, final float harm) {
		return new Hit(tick, Of.BURST, 0.0, 60.0F, harm);
	}

	private static Hit salvo(final int tick, final float harm) {
		return new Hit(tick, Of.SALVO, 0.0, 60.0F, harm);
	}

	private static Hit beat(final int tick, final float harm) {
		return new Hit(tick, Of.BEAT, 0.0, 60.0F, harm);
	}

	private static Hit plant(final int tick) {
		return new Hit(tick, Of.PLANT, 0.0, 0.0F, 0.0F);
	}

	/** The take of it, done by this one. */
	public String clip(final ComradeWho by) {
		return "comrade/" + this.clip.replace("*", by.id);
	}

	/** What the dragon takes it for, who knows only what it has seen of hunters; null for nothing it minds. */
	@Nullable PlayerAction taken() {
		return switch (this.kind) {
			case ROLL, SLIP -> PlayerAction.ROLL;
			case TEND, HELP, PLAY -> PlayerAction.TREAT;
			case BLOW, SHOW, SWAP -> PlayerAction.SWING;
			default -> null;
		};
	}

	/** Whether it is theirs to do, with this in hand. */
	public boolean fits(final ComradeWho by, final ComradeArm with) {
		return (this.who == null || this.who == by) && (this.arm == null || this.arm == with);
	}

	/** The one of this kind that is done with this arm by this one, or null if there is none. */
	static @Nullable ComradeMove of(final Kind kind, final ComradeWho by, final ComradeArm with) {
		for (ComradeMove move : ALL) {
			if (move.kind == kind && move.fits(by, with)) {
				return move;
			}
		}
		return null;
	}

	/** Whether it goes to the side they turn to it. */
	boolean aside() {
		return this == ROLL_LEFT || this == ROLL_RIGHT;
	}

	/** Whether it goes up over the heads of the rest. */
	public boolean high() {
		return HIGH.contains(this);
	}

	/** Whether it goes through where the dragon is, and is not stopped by it. */
	boolean passes() {
		return this.kind == Kind.ROLL || this.kind == Kind.SLIP || this == TWO_STEP || this == THROUGH_SAIL || this == HANG_MOON;
	}

	/** How far off what it goes to is thought to be, for those that go to something: the take is drawn out or in to how far it is; 0 for the rest. */
	public double nominal() {
		return this == PIN_SHADOW || this == SHIELD_TOSS ? 8.0 : this == PILLAR_FLIP ? 2.6 : 0.0;
	}

	/** From which tick on they could leave it at that, if they had to: what they threw is back in the hand by then, and their feet are on the ground. */
	int settled() {
		return Math.min(this.free, Math.max(SOON, this.take().settled()));
	}

	/** Whether nothing reaches them at this tick of it. */
	public boolean immune(final int tick) {
		for (int i = 0; i + 1 < this.spared.length; i += 2) {
			if (tick >= this.spared[i] && tick < this.spared[i + 1]) {
				return true;
			}
		}
		return false;
	}

	/** From which tick of it on nothing reaches them. */
	int spares() {
		return this.spared.length == 0 ? 0 : this.spared[0];
	}

	/** Which note a blow of the horn gives: struck down it is low, swept across it is in the middle, and brought up under it is high. */
	Note note(final Hit hit) {
		return hit.arc >= 100.0F ? Note.MID : RISES.contains(this) ? Note.HIGH : Note.LOW;
	}

	/** Whether whatever is before them at this tick is met: behind the horn stood in the salt, or with the shield as it comes back to the arm. */
	boolean meets(final int tick) {
		return this.kind == Kind.GUARD || this == HORN_PILLAR && tick >= 16 && tick < 57 || this == SHIELD_TOSS && tick >= 46 && tick < 60;
	}

	/** Since when they have been behind it, at this tick. */
	int raised(final int tick) {
		return this == HORN_PILLAR ? tick - 16 : this == SHIELD_TOSS ? tick - 46 : tick;
	}

	/**
	 * How far it has carried them along the ground by this tick, forward and to the right; {@code far} is how far off that is
	 * which it goes to, and 0 for one that goes to nothing.
	 */
	double[] carried(final float tick, final double far) {
		ComradeTake take = this.take();
		double ahead = take.ahead(tick);
		if (far > 0.0 && this == PIN_SHADOW) {
			ahead *= far / this.nominal();
		} else if (far > 0.0 && this == PILLAR_FLIP) {
			// back to the pillar, however far that is, and off it always the same
			double back = take.ahead(Math.min(tick, 18.0F));
			ahead = back * far / this.nominal() + ahead - back;
		}
		return new double[] {ahead, take.aside(tick)};
	}

	/** Which of those they brought is in the hand at this tick: 0 for the one it was begun with, 1 and 2 for the others, -1 for none. */
	int held(final int tick) {
		return this.take().held(tick);
	}

	ComradeTake take() {
		return ComradeTake.of(this.clip(this.who == null ? ComradeWho.APOSTLE : this.who));
	}

	/** How far one of its blows reaches with this in hand. */
	double reach(final Hit hit, final ComradeArm with) {
		return hit.flies() ? ComradeArm.BOW.reach : hit.near() ? with.reach + hit.more : hit.more;
	}

	/** All that its blows would do if every one of them landed. */
	float harm() {
		float sum = 0.0F;
		for (Hit each : this.hits) {
			sum += each.harm;
		}
		return sum;
	}

	public static @Nullable ComradeMove of(final int told) {
		return told <= 0 || told > ALL.length ? null : ALL[told - 1];
	}
}
