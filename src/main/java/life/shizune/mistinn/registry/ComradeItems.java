package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.comrade.GodfellHornItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/** What those who come along against the white dragon bring, and no hunter has. */
public final class ComradeItems {
	/** 弒神笛γ: as long as a hunter is tall and half as much again, struck with as a hammer is and blown. */
	public static final Item GODFELL_HORN = horn();

	private ComradeItems() {
	}

	/** Loads the class, so that everything in it is registered. */
	public static void init() {
	}

	private static Item horn() {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Mistinn.id("godfell_horn"));
		return Registry.register(BuiltInRegistries.ITEM, key, new GodfellHornItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC).setId(key)));
	}
}
