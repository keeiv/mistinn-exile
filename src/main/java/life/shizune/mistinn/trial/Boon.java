package life.shizune.mistinn.trial;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * What a challenge teaches ({@link Trial}): a skill that is on no road of the chart and that no salt buys. Each does one
 * thing, asked for by the service it changes, and each can be laid aside and taken up again ({@link Boons}).
 */
public enum Boon {
	/** 餘光: a great foe down gives back all breath and a quarter of the body. */
	AFTER_GLOW,
	/** 以戰養戰: a blow that lands mends the worst part a little. */
	FEED,
	/** 老對手: great foes take more. */
	OLD_HAND,
	/** 還影: a blow slipped or turned aside whole is answered by the hunter's own shadow. */
	ECHO,
	/** 第一下不算: now and then a blow comes to nothing. */
	FIRST_NOTHING,
	/** 鈍也是刀: a blunt weapon does more than it should, and is slower to go blunt. */
	DULL_TEETH,
	/** 開場: the first minute of a fight. */
	OPENING_MINUTE,
	/** 輕裝: where nothing is worn, less comes through. */
	BARE,
	/** 不換氣: breath comes back almost at once. */
	NO_PAUSE,
	/** 聽見: crouched, what is about can be made out; the dark takes no sight. */
	HEAR,
	/** 慢水: a blow slipped slows whoever stands near. */
	SLOW_WATER,
	/** 四面: the guard holds longer, and behind as well. */
	ALL_ROUND,
	/** 半空: a roll with nothing underfoot. */
	AIR_ROLL,
	/** 滴水不漏: a great foe's blow is turned aside whole too. */
	NOTHING_THROUGH,
	/** 閒步: walking is quicker, and breath with it. */
	STROLL,
	/** 退件: an arrow knocked aside goes back where it came from. */
	RETURNED,
	/** 再一步: a second jump. */
	ONE_MORE_STEP,
	/** 不怕燙: fire hardly bites, and does not stay. */
	COOL_HEAD,
	/** 霧裡行: at night, seen from half as far, and the first cut goes deep. */
	FOG_SENSE,
	/** 貼身: close to a great foe, less comes through and nothing throws the hunter off. */
	INSIDE,
	/** 掃尾: what is nearly down goes down. */
	SWEEP,
	/** 多帶一份: one thing more from every hunt. */
	GOOD_HAUL,
	/** 心裡有數: a great beast's blows do less. */
	MEASURED,
	/** 血熱: fire, poison, withering and cold do half. */
	THICK_BLOOD,
	/** 圖外: two points more of everything, past the edge of the chart. */
	PAST_THE_EDGE,
	/** 換手: the first blow with another weapon. */
	CHANGING_HANDS,
	/** 鹹風: more salt from whatever falls. */
	SALT_WIND,
	/** 認路: a step a block high is only a step, and running costs half. */
	KNOW_THE_ROAD,
	/** 硬脾氣: the body mends twice as fast, and wounds close by themselves. */
	STUBBORN,
	/** 輕裝上路: a pack weighs less, and is filled sooner. */
	LIGHT_PACK,
	/** 有求必應: once a day, a death is not one. */
	ANSWERED;

	public final String id = this.name().toLowerCase(Locale.ROOT);

	public String key() {
		return "boon.mistinn." + this.id;
	}

	public String descriptionKey() {
		return this.key() + ".desc";
	}

	/** Its place among those a hunter has, which fit one number. */
	int bit() {
		return 1 << this.ordinal();
	}

	public static @Nullable Boon byId(final String id) {
		for (Boon boon : values()) {
			if (boon.id.equals(id)) {
				return boon;
			}
		}
		return null;
	}
}
