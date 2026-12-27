package life.shizune.mistinn.achievement;

import org.jspecify.annotations.Nullable;

/**
 * 成就: what is worth remembering, in the order the tab lists them. Each is an advancement of the same id under
 * {@code data/mistinn/advancement/hunt}; {@code reward} is the salt the first earning pays.
 */
public enum Achievement {
	FIRST_KILL("first_kill", 50),
	SIX_BRANCHES("six_branches", 600),
	HEAVY_THREE("heavy_three", 200),
	BREAK_WINDUP("break_windup", 200),
	PERFECT_ROLL("perfect_roll", 150),
	SLIDE_KICK("slide_kick", 150),
	FIRST_SKILL("first_skill", 100),
	STAT_FIVE("stat_five", 300),
	ALL_STATS("all_stats", 200),
	SPECIAL_WEAPON("special_weapon", 400),
	SNUFFER(AchievementService.SNUFFER, 1000),
	SUNKEN_BELL(AchievementService.SUNKEN_BELL, 1200),
	RUST_WHEEL(AchievementService.RUST_WHEEL, 1500),
	/** Hidden until earned; see {@link ApostleService}. */
	APOSTLE(AchievementService.APOSTLE, 5000),
	PIRATE_SHIP(AchievementService.PIRATE_SHIP, 1200),
	FLEET_BREAKER(AchievementService.FLEET_BREAKER, 2000),
	SHORE_HELD(AchievementService.SHORE_HELD, 400),
	SHARPSHOOTER(AchievementService.SHARPSHOOTER, 300),
	ELITE_SLAIN(AchievementService.ELITE_SLAIN, 300),
	ELITE_TRIPLE(AchievementService.ELITE_TRIPLE, 900),
	TIDE(AchievementService.TIDE, 500),
	BOUNTY(AchievementService.BOUNTY, 500),
	/** 舊帳: the creature that once felled the hunter brought down, by them or with them there. */
	NEMESIS("nemesis", 500),
	RIFT_SEALED(AchievementService.RIFT_SEALED, 600),
	DRAKE_SHATTERED(AchievementService.DRAKE_SHATTERED, 400),
	HOMESTEAD(AchievementService.HOMESTEAD, 500),
	ELDER_SLAIN(AchievementService.ELDER_SLAIN, 1000),
	ELDER_STUNNED(AchievementService.ELDER_STUNNED, 300),
	SIEGE_HELD(AchievementService.SIEGE_HELD, 600),
	ALPHA_SLAIN(AchievementService.ALPHA_SLAIN, 400),
	LIZARD_TAMED(AchievementService.LIZARD_TAMED, 200),
	/** 一人一騎: a wendrake's first run borne to its end. */
	WENDRAKE_RIDDEN(AchievementService.WENDRAKE_RIDDEN, 300),
	/** 牠記得路: one's own wendrake come back over a way of its own. */
	WENDRAKE_RETURNED(AchievementService.WENDRAKE_RETURNED, 300),
	/** 走了好幾天: five thousand blocks of it. */
	WENDRAKE_LONG_WAY(AchievementService.WENDRAKE_LONG_WAY, 1000),
	RUIN_OPENED(AchievementService.RUIN_OPENED, 300),
	RIFT_CALLED(AchievementService.RIFT_CALLED, 300),
	ENDING_ANCHOR(AchievementService.ENDING_ANCHOR, 2000),
	ENDING_INN(AchievementService.ENDING_INN, 2000),
	/** 鹽脈: salt taken from the vein's heart under the Nether. */
	VEIN("vein", 1500),
	/** 錨鍊: the salt given back to the anchor in the End. */
	ANCHOR_CHAIN("anchor_chain", 3000),
	SEA_SEEN(AchievementService.SEA_SEEN, 2000),
	TWELVE_SLAIN(AchievementService.TWELVE_SLAIN, 12),
	/** Hidden until earned. */
	THIRTEEN_SLAIN(AchievementService.THIRTEEN_SLAIN, 13),
	XIRANG(AchievementService.XIRANG, 3000),
	THE_LAND(AchievementService.THE_LAND, 1500),
	REVIVE_LIMB("revive_limb", 150),
	BELL("bell", 50),
	RESIDUE("residue", 100),
	RICH("rich", 0),
	/** 看穿: a blow parried the moment it lands. */
	PARRY_PERFECT("parry_perfect", 200),
	/** 博物: every creature of the guide's bestiary met. */
	BESTIARY_FULL("bestiary_full", 800),
	/** 鹽霰: three or more rocked back by one salt bomb. */
	SALT_BOMB_THREE("salt_bomb_three", 200),
	/** 拉一把: a downed teammate got back on their feet. */
	RESCUE("rescue", 300),
	/** 站上的回禮: a supply drop collected. */
	SUPPLY_DROP("supply_drop", 150),
	/** 整裝: a whole light or heavy set of one tier worn. */
	FULL_SET("full_set", 300),
	/** 留下的木桶: a lost camp's barrel opened. */
	CAMP_BARREL("camp_barrel", 200),
	/** 晶田豐收: a homestead grown to its third step. */
	HOMESTEAD_GROWN("homestead_grown", 800),
	/** 歸途: from one homestead to another by the map. */
	TRAVEL("travel", 200),
	/** 接過: a fallen tiller's strength taken up. */
	INHERITED("inherited", 300),
	/**
	 * 又一次: dropped into a story again, having reached its end in another world. The two-sided ones are hidden until
	 * earned (the game remembering across worlds is not told before it shows), and pay no salt: they rest on what the
	 * hunter's own client says of its ledger, so they are a keepsake, not a reward.
	 */
	DROPPED_AGAIN("dropped_again", 0),
	/** 又回到晶田: out on the tillers' way again, having walked it to an end in another world. */
	PATH_AGAIN("path_again", 0),
	/** 似曾相識: known by a tiller, in a world that is not the way, as one who walked it. */
	TILLERS_KNOWN("tillers_known", 0),
	/** 受託: a commission of the tillers done. */
	COMMISSION_DONE("commission_done", 200),
	/** 撤出: out of an expedition alive, the first time. */
	EXTRACTED("extracted", 200),
	/** 量天鏡: out of an expedition with Shi-da's sky lens. */
	SKY_LENS("sky_lens", 500),
	/** 遺物: a ground's relic shown to an elder. */
	RELIC_SHOWN("relic_shown", 300),
	/** 祖先的遺願: every ground's relic shown to an elder in this world. */
	ALL_RELICS("all_relics", 800),
	/** 天裂之下: the child of the rift brought down, under the tear over Shi-da's observatory. */
	RIFT_CHILD_SLAIN("rift_child_slain", 1000),
	/** 沾金: dusted gold by a gilt moth, on the gilded shore. */
	GILT_DUSTED("gilt_dusted", 100),
	/** 鐘的背面: a rime hermit struck from behind, where its bell does not cover it. */
	BELL_BEHIND("bell_behind", 200),
	/** 互通有無: the other edition's shore keepsake put to use. */
	TRADED("traded", 150),
	/** 照亮獵物: a creature brought down while it shines with a gilt arrow's dust. */
	GILT_MARKED("gilt_marked", 200),
	/** 聲東擊西: one chime arrow's ring draws three or more creatures to look. */
	CHIME_LURE("chime_lure", 300),
	/** 一聲不響: a mist heron brought down before it could cry. */
	SILENT_HERON("silent_heron", 200),
	/** 看穿: a salt mimic struck before it stirred, seen for what it is among the salt. */
	SEEN_THROUGH("seen_through", 200),
	/** 斷鍊: a rust jelly brought down while its tendrils held the hunter. */
	CHAIN_CUT("chain_cut", 300),
	/** 壓住狂氣: a great beast brought down in its frenzy. */
	FRENZY_SLAIN("frenzy_slain", 300),
	/** 狂到盡頭: one at the last level of it. */
	FRENZY_TEN("frenzy_ten", 1500),
	/** 量了又量: a gold crown earned, of either end. */
	GOLD_CROWN("gold_crown", 300),
	/** 知根知底: every mark there is against one kind. */
	FOUR_MARKS("four_marks", 1000),
	/** 醒來的武器: a weapon's first step unbound. */
	UNBOUND("unbound", 300),
	/** 毫無保留: all five steps of one. */
	UNBOUND_WHOLE("unbound_whole", 1500),
	/** 一口氣: three great beasts brought down in one run. */
	RUN_THREE("run_three", 400),
	/** 打到天亮: five of them, as long as a run goes. */
	RUN_FIVE("run_five", 1500),
	/** 有名有姓: the quarry of a writ brought down. */
	WRIT_DONE("writ_done", 300),
	/** 令到必行: ten writs done. */
	WRIT_TEN("writ_ten", 1500),
	/** 上樑: the first stage of a work at home. */
	WORK_BEGUN("work_begun", 300),
	/** 落成: a work built whole. */
	WORK_WHOLE("work_whole", 800),
	/** 獵人之村: all of them whole, near one another. */
	WORKS_ALL("works_all", 3000),
	/** 天下潔: thrown into the sky by the paralysis that used to do it every time. Hidden until earned. */
	HIRARI("hirari", 514),
	/** It has no name: a part of the night stood through without a move ({@link life.shizune.mistinn.still.StillService}). */
	STILL("still", 0),
	/** 隨風而去的信使: a book somebody wrote in, taken by the wind ({@link life.shizune.mistinn.letter.LetterService}). Hidden until earned. */
	MESSENGER("messenger", 1119),
	// 鹽棋: none of them pays salt, since nothing on the board may be worth playing it for
	/** 再來一盤: a game at the salt board played until it was decided, won or lost. */
	BOARD_GAME("board_game", 0),
	/** 完好如初: a game won without the hunter's own piece crumbling once. */
	BOARD_WHOLE("board_whole", 0),
	/** 同一盞燈: a game won sat on one side with another hunter, everyone at the lamp. */
	BOARD_LAMP("board_lamp", 0),
	/** 隔著棋盤: a game won against a hunter sat across the board. */
	BOARD_ACROSS("board_across", 0),
	// 史詩成篇: the epic's own tab; they travel in the epic's pack to another world, as its gear does
	/** 篇首: woken in Udasru, the epic begun. */
	EPIC_WAKE("epic_wake", 300),
	/** 大地應聲: the first tower's bell rung. */
	EPIC_FIRST_TOWER("epic_first_tower", 300),
	/** 八方鐘鳴: all eight towers' bells rung. */
	EPIC_ALL_TOWERS("epic_all_towers", 1500),
	/** 遍歷山河: every named region of Udasru walked into. */
	EPIC_REGIONS("epic_regions", 1000),
	/** 大地的饋贈: a quarry the land sent brought down. */
	EPIC_HUNT("epic_hunt", 400),
	/** 四獸伏地: the four beasts that keep the great bells, all fallen. */
	EPIC_BEASTS("epic_beasts", 2000),
	/** 四鐘齊鳴: the four great bells rung. */
	EPIC_BELLS("epic_bells", 1500),
	/** 鐘都不陷: the rift over the capital held. */
	EPIC_RIFT("epic_rift", 1000),
	/** 潮退之日: the capital's great bell rung, the tide gone out. */
	EPIC_TIDE("epic_tide", 1000),
	/** 未寄之信: all twelve unsent letters read. */
	EPIC_LETTERS("epic_letters", 1200),
	/** 史詩成篇: the last page given its title. */
	EPIC_WRITTEN("epic_written", 5000);

	/** The epic's own, in the order its tab lists them. */
	public static final java.util.List<Achievement> EPIC = java.util.List.of(EPIC_WAKE, EPIC_FIRST_TOWER, EPIC_ALL_TOWERS, EPIC_REGIONS, EPIC_HUNT,
		EPIC_BEASTS, EPIC_BELLS, EPIC_RIFT, EPIC_TIDE, EPIC_LETTERS, EPIC_WRITTEN);

	public final String id;
	public final int reward;

	Achievement(final String id, final int reward) {
		this.id = id;
		this.reward = reward;
	}

	public String key() {
		return "achievement.mistinn." + this.id;
	}

	public String descriptionKey() {
		return "achievement.mistinn." + this.id + ".desc";
	}

	public static @Nullable Achievement byId(final String id) {
		for (Achievement achievement : values()) {
			if (achievement.id.equals(id)) {
				return achievement;
			}
		}
		return null;
	}
}
