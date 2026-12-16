package life.shizune.mistinn.forge;

import java.util.List;
import life.shizune.mistinn.edition.Edition;
import life.shizune.mistinn.registry.HuntItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * What the carbon furnace makes, and how long each takes. A batch lies in three places: the base (the metal or the stone), the
 * catalyst (a hunted part, or what the last stage made), and the additive; nothing starts until all three are there in
 * full and the output has room. Every one of them is slow on purpose: the forge burns for minutes, and its fuel four
 * times as fast as a furnace's. A gilded world's forge makes high-carbon gold and a frostsilver world's high-carbon silver
 * in its place; refined diamond is made in both.
 */
public final class CarbonFurnaceRecipes {
	/** One recipe: how many of each it takes, what comes out, how many ticks it burns, and the one edition it burns in, if any. */
	public record Recipe(Item base, int baseCount, Item catalyst, Item additive, int additiveCount, Item result, int resultCount,
		int time, @Nullable Edition only) {
		/** Whether these three stacks hold enough for one batch. */
		public boolean matches(final ItemStack base, final ItemStack catalyst, final ItemStack additive) {
			return base.is(this.base) && base.getCount() >= this.baseCount && catalyst.is(this.catalyst)
				&& additive.is(this.additive) && additive.getCount() >= this.additiveCount;
		}

		/** A fresh stack of what one batch makes. */
		public ItemStack output() {
			return new ItemStack(this.result, this.resultCount);
		}
	}

	/** High-carbon gold, three minutes; refined diamond, four; the gold-carbon template, five. */
	public static final int CARBON_GOLD_TIME = 3600;
	public static final int REFINED_DIAMOND_TIME = 4800;
	public static final int TEMPLATE_TIME = 6000;
	/** How much faster than a furnace the carbon furnace eats its fuel. */
	public static final int FUEL_HUNGER = 4;

	private static @Nullable List<Recipe> all;

	private CarbonFurnaceRecipes() {
	}

	/** Every recipe, the gem shortcuts after the ordinary ones. */
	public static List<Recipe> all() {
		if (all == null) {
			List<Recipe> made = new java.util.ArrayList<>(List.of(
				new Recipe(Items.GOLD_BLOCK, 1, HuntItems.CINDER_HEART, Items.COAL_BLOCK, 4, HuntItems.CARBON_GOLD, 1, CARBON_GOLD_TIME, Edition.GOLD),
				new Recipe(HuntItems.SILVER_BLOCK, 1, HuntItems.CINDER_HEART, Items.COAL_BLOCK, 4, HuntItems.CARBON_SILVER, 1, CARBON_GOLD_TIME, Edition.SILVER),
				new Recipe(Items.DIAMOND, 2, HuntItems.GRINDMAW_GIZZARD, Items.AMETHYST_SHARD, 8, HuntItems.REFINED_DIAMOND, 1, REFINED_DIAMOND_TIME, null),
				new Recipe(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 1, HuntItems.CARBON_GOLD, HuntItems.REFINED_DIAMOND, 1,
					HuntItems.CARBON_STONE_TEMPLATE, 1, TEMPLATE_TIME, Edition.GOLD),
				new Recipe(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 1, HuntItems.CARBON_SILVER, HuntItems.REFINED_DIAMOND, 1,
					HuntItems.CARBON_SILVER_TEMPLATE, 1, TEMPLATE_TIME, Edition.SILVER),
				// a gem stands in for three hearts or three gizzards: three batches' worth in one burn
				new Recipe(Items.GOLD_BLOCK, 3, HuntItems.CINDER_GEM, Items.COAL_BLOCK, 12, HuntItems.CARBON_GOLD, 3, CARBON_GOLD_TIME, Edition.GOLD),
				new Recipe(HuntItems.SILVER_BLOCK, 3, HuntItems.CINDER_GEM, Items.COAL_BLOCK, 12, HuntItems.CARBON_SILVER, 3, CARBON_GOLD_TIME, Edition.SILVER),
				new Recipe(Items.DIAMOND, 6, HuntItems.GRINDMAW_GEM, Items.AMETHYST_SHARD, 24, HuntItems.REFINED_DIAMOND, 3, REFINED_DIAMOND_TIME, null),
				// a crystal of the mist that ate a beast draws four diamonds clean in one burn
				new Recipe(Items.DIAMOND, 4, HuntItems.MIST_CRYSTAL, Items.AMETHYST_SHARD, 16, HuntItems.REFINED_DIAMOND, 4, REFINED_DIAMOND_TIME, null)));
			// every great beast's trophy does a heart's work or a gizzard's, and its gem three of either
			for (life.shizune.mistinn.hunt.BeastKind kind : life.shizune.mistinn.hunt.HuntKinds.all()) {
				made.addAll(beast(kind.trophyItem(), 1, kind.use()));
				if (kind.gemItem() != null) {
					made.addAll(beast(kind.gemItem(), 3, kind.use()));
				}
			}
			all = List.copyOf(made);
		}
		return all;
	}

	/** Whether any recipe takes this, in any of its three places. */
	public static boolean uses(final ItemStack stack) {
		for (Recipe recipe : all()) {
			if (stack.is(recipe.base()) || stack.is(recipe.catalyst()) || stack.is(recipe.additive())) {
				return true;
			}
		}
		return false;
	}

	/** The recipe these three stacks make in a world of this edition, or null. */
	public static @Nullable Recipe find(final Edition edition, final ItemStack base, final ItemStack catalyst, final ItemStack additive) {
		for (Recipe recipe : all()) {
			if ((recipe.only() == null || recipe.only() == edition) && recipe.matches(base, catalyst, additive)) {
				return recipe;
			}
		}
		return null;
	}

	/** What a beast's trophy (or gem, three batches at once) makes in place of a cinderback's heart or a grindmaw's gizzard. */
	private static List<Recipe> beast(final net.minecraft.world.item.Item catalyst, final int batches, final life.shizune.mistinn.hunt.BeastKind.Use use) {
		if (use == life.shizune.mistinn.hunt.BeastKind.Use.GIZZARD) {
			return List.of(new Recipe(Items.DIAMOND, 2 * batches, catalyst, Items.AMETHYST_SHARD, 8 * batches, HuntItems.REFINED_DIAMOND, batches,
				REFINED_DIAMOND_TIME, null));
		}
		return List.of(
			new Recipe(Items.GOLD_BLOCK, batches, catalyst, Items.COAL_BLOCK, 4 * batches, HuntItems.CARBON_GOLD, batches, CARBON_GOLD_TIME, Edition.GOLD),
			new Recipe(HuntItems.SILVER_BLOCK, batches, catalyst, Items.COAL_BLOCK, 4 * batches, HuntItems.CARBON_SILVER, batches, CARBON_GOLD_TIME, Edition.SILVER));
	}
}
