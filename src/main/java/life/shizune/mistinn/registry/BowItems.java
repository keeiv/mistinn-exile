package life.shizune.mistinn.registry;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.bow.HuntingBowItem;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.UseEffects;

/** 獵弓: the hunting bows, one of each material a hunter can come by. */
public final class BowItems {
	/** How much of their pace a hunter keeps with the string back. */
	private static final float DRAWN_PACE = 0.45F;
	public static final Map<WeaponMaterial, Item> HUNTING_BOWS = bows();

	private BowItems() {
	}

	/** Loads the class, so that everything in it is registered. */
	public static void init() {
	}

	/** Every bow, from the plainest up. */
	public static List<Item> shown() {
		return List.copyOf(HUNTING_BOWS.values());
	}

	private static Map<WeaponMaterial, Item> bows() {
		Map<WeaponMaterial, Item> all = new EnumMap<>(WeaponMaterial.class);
		for (WeaponMaterial material : WeaponMaterial.values()) {
			if (!material.obtainable()) {
				continue;
			}
			Item.Properties properties = new Item.Properties().durability(material.durability).repairable(material.repair).enchantable(12)
				.component(DataComponents.USE_EFFECTS, new UseEffects(false, true, DRAWN_PACE));
			if (material.ordinal() >= WeaponMaterial.NETHERITE.ordinal()) {
				properties.fireResistant();
			}
			all.put(material, register(material.prefix + "_hunting_bow", p -> new HuntingBowItem(material, p), properties));
		}
		return all;
	}

	private static Item register(final String name, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Mistinn.id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}
}
