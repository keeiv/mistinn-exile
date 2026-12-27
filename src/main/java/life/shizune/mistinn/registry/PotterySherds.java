package life.shizune.mistinn.registry;

import java.util.List;
import java.util.Optional;
import life.shizune.mistinn.Mistinn;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.PotDecorations;

/** 陶器碎片: three from the misted shore, brushed out of the ground by what was left there, each a picture for one side of a pot. */
public final class PotterySherds {
	public static final Item BELL = sherd("bell");
	public static final Item ANCHOR = sherd("anchor");
	public static final Item HERON = sherd("heron");

	private PotterySherds() {
	}

	private static Item sherd(final String name) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Mistinn.id(name + "_pottery_sherd"));
		return Registry.register(BuiltInRegistries.ITEM, key,
			new Item(new Item.Properties().rarity(Rarity.UNCOMMON).potPattern(ResourceKey.create(Registries.DECORATED_POT_PATTERN, Mistinn.id(name))).setId(key)));
	}

	public static List<Item> all() {
		return List.of(BELL, ANCHOR, HERON);
	}

	/** A pot with this picture on its front, and plain round the rest. */
	public static ItemStack pot(final Item sherd) {
		return DecoratedPotBlockEntity.createDecoratedPotInstance(
			new PotDecorations(Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(new ItemStackTemplate(sherd))));
	}

	public static void init() {
		// loading the class registers the items
	}
}
