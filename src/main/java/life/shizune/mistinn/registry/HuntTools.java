package life.shizune.mistinn.registry;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.weapon.WeaponMaterial;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import org.jspecify.annotations.Nullable;

/**
 * The vanilla sword and tools forged over in the high-carbon lines: a netherite sword, pickaxe, axe, shovel or hoe goes
 * into the smithing table with the line's template and metal the way the mod's own weapons and armour do, and comes out
 * a step past netherite, harder, quicker to dig and longer to wear. They stay vanilla tools in every other way (an axe
 * still strips logs, a hoe still tills), and the liberated ones carry the liberated potential as the liberated weapons do
 * ({@link life.shizune.mistinn.forge.Liberation}).
 */
public final class HuntTools {
	/** The vanilla shapes, with the damage and swing speed netherite gives each before its material's bonus. */
	public enum Kind {
		SWORD("sword", 3.0F, -2.4F),
		PICKAXE("pickaxe", 1.0F, -2.8F),
		AXE("axe", 5.0F, -3.0F),
		SHOVEL("shovel", 1.5F, -3.0F),
		HOE("hoe", 0.0F, 0.0F);

		public final String id;
		public final float damage;
		public final float speed;

		Kind(final String id, final float damage, final float speed) {
			this.id = id;
			this.damage = damage;
			this.speed = speed;
		}
	}

	/** The four materials past netherite, carbon and liberated in each metal. */
	public static final List<WeaponMaterial> MATERIALS = List.of(WeaponMaterial.CARBON_GOLD, WeaponMaterial.LIBERATED,
		WeaponMaterial.CARBON_SILVER, WeaponMaterial.LIBERATED_SILVER);
	private static final Map<Item, WeaponMaterial> MATERIAL_OF = new IdentityHashMap<>();
	/** Each material's tools, by kind. */
	public static final Map<WeaponMaterial, Map<Kind, Item>> TOOLS = tools();

	private HuntTools() {
	}

	private static Map<WeaponMaterial, Map<Kind, Item>> tools() {
		Map<WeaponMaterial, Map<Kind, Item>> all = new EnumMap<>(WeaponMaterial.class);
		for (WeaponMaterial material : MATERIALS) {
			boolean liberated = material == WeaponMaterial.LIBERATED || material == WeaponMaterial.LIBERATED_SILVER;
			// carbon digs a step quicker than netherite, liberated two
			ToolMaterial tool = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, material.durability, liberated ? 11.0F : 10.0F,
				(float) material.bonus, 15, material.repair);
			Map<Kind, Item> byKind = new EnumMap<>(Kind.class);
			for (Kind kind : Kind.values()) {
				Item.Properties properties = new Item.Properties().fireResistant().rarity(liberated ? Rarity.EPIC : Rarity.RARE);
				properties = switch (kind) {
					case SWORD -> properties.sword(tool, kind.damage, kind.speed);
					case PICKAXE -> properties.pickaxe(tool, kind.damage, kind.speed);
					case AXE -> properties.axe(tool, kind.damage, kind.speed);
					case SHOVEL -> properties.shovel(tool, kind.damage, kind.speed);
					// a hoe hits as weakly at every grade: its baseline takes the material's bonus back off
					case HOE -> properties.hoe(tool, -(float) material.bonus, kind.speed);
				};
				ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Mistinn.id(material.prefix + "_" + kind.id));
				Item item = Registry.register(BuiltInRegistries.ITEM, key, new Item(properties.setId(key)));
				byKind.put(kind, item);
				MATERIAL_OF.put(item, material);
			}
			all.put(material, byKind);
		}
		return all;
	}

	/** Which high-carbon material a tool is made of, or null for anything else. */
	public static @Nullable WeaponMaterial material(final Item item) {
		return MATERIAL_OF.get(item);
	}

	/** Every tool, a material's five together. */
	public static List<Item> all() {
		List<Item> out = new ArrayList<>();
		for (WeaponMaterial material : MATERIALS) {
			out.addAll(TOOLS.get(material).values());
		}
		return out;
	}

	public static void init() {
		// loading the class registers the tools
	}
}
