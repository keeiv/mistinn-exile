package life.shizune.mistinn.edition;

import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Mnp;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jspecify.annotations.Nullable;

/**
 * What only one edition can make. As one of a pair of games keeps some creatures to itself, each edition keeps a few
 * pieces of gear: a hunter of the gilded edition can forge the bell's and the anchor's (the sunken bell greatsword, the
 * anchor blade, the bell lure, the shock arrow), one of the frostsilver edition the tide's, the mist's and the frost's
 * (the tide-bell maul, the mistwalker spear, the salt fang, the frost arrow). What is made works in anyone's hands, so hunters of the two
 * trade what the other cannot make. Which edition a hunter is, is their own copy's, whatever world they are in. Past
 * netherite the two part ways for good: a gilded hunter forges high-carbon gold and liberated gold at the smithing
 * table, a frostsilver hunter high-carbon silver and liberated silver; the carbon furnace makes the world's edition's
 * metal and template (see {@link life.shizune.mistinn.forge.CarbonFurnaceRecipes}).
 *
 * <p>The land is the world's edition's: what is raised on it, and where, follows the edition the world was made in. Only
 * a frostsilver world's stone holds silver.
 */
public final class Exclusives {
	private static final Map<ResourceKey<Recipe<?>>, Edition> RECIPES = recipes();

	private static Map<ResourceKey<Recipe<?>>, Edition> recipes() {
		Map<ResourceKey<Recipe<?>>, Edition> all = new java.util.HashMap<>(Map.of(
			recipe("bell_greatsword"), Edition.GOLD,
			recipe("anchor_blade"), Edition.GOLD,
			recipe("bell_lure"), Edition.GOLD,
			recipe("shock_arrow"), Edition.GOLD,
			recipe("tide_maul"), Edition.SILVER,
			recipe("mist_spear"), Edition.SILVER,
			recipe("salt_fang"), Edition.SILVER,
			recipe("frost_arrow"), Edition.SILVER
		));
		// past netherite: each edition's own high-carbon line at the smithing table
		for (String piece : java.util.List.of("helmet", "chestplate", "leggings", "boots", "blade", "greatsword", "spear", "dagger", "hammer", "scythe",
			"sword", "pickaxe", "axe", "shovel", "hoe")) {
			all.put(recipe("carbon_gold_" + piece + "_smithing"), Edition.GOLD);
			all.put(recipe("liberated_" + piece + "_smithing"), Edition.GOLD);
			all.put(recipe("carbon_silver_" + piece + "_smithing"), Edition.SILVER);
			all.put(recipe("liberated_silver_" + piece + "_smithing"), Edition.SILVER);
		}
		return Map.copyOf(all);
	}

	private Exclusives() {
	}

	private static ResourceKey<Recipe<?>> recipe(final String name) {
		return ResourceKey.create(Registries.RECIPE, Mistinn.id(name));
	}

	/**
	 * Whether one of the mod's buildings may stand where the land is being laid out, by the world's edition. A
	 * frostsilver world raises half as many lighthouses as a gilded one and twice the fog-bell stations out on the
	 * reefs (a second round of them, {@code bell_tower_frost}, which a gilded world never raises). In a gilded world
	 * nothing is asked of the chance, so its land comes out as it always has.
	 */
	public static boolean stands(final String building, final ServerLevel level, final RandomSource random) {
		boolean frost = Edition.of(level) == Edition.SILVER;
		return switch (building) {
			case "bell_tower_frost", "silver_ore" -> frost;
			case "lighthouse" -> !frost || random.nextBoolean();
			default -> true;
		};
	}

	/** The edition a recipe belongs to, or null for one every hunter can make. */
	public static @Nullable Edition of(final ResourceKey<Recipe<?>> recipe) {
		return RECIPES.get(recipe);
	}

	/** Whether a hunter can make a recipe: it is everyone's, or their edition's. */
	public static boolean canMake(final Player player, final RecipeHolder<?> recipe) {
		return !(player instanceof ServerPlayer server) || allows(Mnp.edition(server), recipe.id());
	}

	/** Whether a hunter of an edition can make a recipe. */
	public static boolean allows(final Edition edition, final ResourceKey<Recipe<?>> recipe) {
		Edition only = of(recipe);
		return only == null || only == edition;
	}
}
