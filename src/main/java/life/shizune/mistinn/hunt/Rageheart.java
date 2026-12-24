package life.shizune.mistinn.hunt;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.registry.HuntItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 狂核: what a frenzied great beast's heart has hardened into, one of five by the element it fought with, and the shards
 * that come off it. What a liberated weapon is awakened with. The higher the beast's level the more there is, never by
 * chance; and {@link #SHARDS} shards make up for a kind that will not come.
 */
public enum Rageheart {
	EMBER, RIME, STORM, BLIGHT, MIST;

	/** How many shards make one of any kind (the recipes say the same). */
	public static final int SHARDS = 5;

	/** The one a beast of this element leaves. */
	public static Rageheart of(final BeastElement element) {
		return switch (element) {
			case FIRE, BLAST -> EMBER;
			case ICE, WATER -> RIME;
			case THUNDER, PARALYSIS -> STORM;
			case POISON, SLEEP -> BLIGHT;
			case MIST, EARTH -> MIST;
		};
	}

	/** The one a great beast of this kind leaves. */
	public static Rageheart of(final EntityType<?> beast) {
		return of(FrenzyScars.element(beast));
	}

	/** Its id, without the namespace. */
	public String id() {
		return this.name().toLowerCase(Locale.ROOT) + "_core";
	}

	public Item item() {
		return HuntItems.RAGEHEARTS.get(this.ordinal());
	}

	/** How many hearts, and how many shards, one of this level leaves each hunter. */
	public static int hearts(final int level) {
		return level <= 0 ? 0 : level <= 3 ? 1 : level < Frenzy.MOST ? 2 : 3;
	}

	/** Hearts and shards together come to one shard more with every level, and to two at the fourth, where the hearts do. */
	public static int shards(final int level) {
		return level <= 0 ? 0 : 6 + level + (level > 3 ? 1 : 0) - hearts(level) * SHARDS;
	}

	/** Whether bringing one of this level down for the first time leaves more: every second level, those that bring no new blow of the beast's. */
	public static boolean first(final HuntLog.Line line, final int level) {
		return level > 0 && level % 2 == 0 && level < Frenzy.MOST && line.frenzy() < level;
	}

	/** How many such levels there are past the first of these two, as far as the second: one brought further by others in one go misses none. */
	static int firsts(final int was, final int now) {
		return (Math.min(now, Frenzy.MOST - 1) / 2) - (Math.min(was, Frenzy.MOST - 1) / 2);
	}

	/** What this beast leaves each hunter for its frenzy: nothing, if it is not. */
	static List<ItemStack> left(final GreatBeast beast) {
		int level = Frenzy.of(beast);
		List<ItemStack> left = new ArrayList<>();
		if (level > 0) {
			left.add(new ItemStack(of(beast.getType()).item(), hearts(level)));
			left.add(new ItemStack(HuntItems.CORE_SHARD, shards(level)));
		}
		return left;
	}
}
