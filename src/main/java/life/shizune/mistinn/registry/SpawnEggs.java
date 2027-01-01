package life.shizune.mistinn.registry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.HuntKinds;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/**
 * A spawn egg for every creature a hunter can meet, named after it ({@code <creature>_spawn_egg}), in the mod's own creative
 * tab and in the game's tab of eggs. The great beasts bring theirs with their table ({@link HuntKinds}); any other new creature
 * is added to its row here. The board's pieces and what went with the frostsilver edition have none, nor has the white dragon,
 * which is met in its own fight and nowhere else, nor the rougeveil,
 * which is not to be met anywhere yet.
 */
public final class SpawnEggs {
	/** Those a hunter fights alone, then the monsters, then the wildlife, then the people. */
	private static final List<EntityType<? extends Mob>> GREAT = List.of(MistinnEntities.SNUFFER, MistinnEntities.SUNKEN_BELL, MistinnEntities.RUST_WHEEL,
		MistinnEntities.RUST_APOSTLE, MistinnEntities.RIFT_HERALD, MistinnEntities.RIFT_CHILD, MistinnEntities.CRYSTAL_ELDER, HuntEntities.CINDERBACK, HuntEntities.GRINDMAW,
		HuntEntities.THORNCROWN, HuntEntities.DAWNMANE);
	private static final List<EntityType<? extends Mob>> OTHERS = List.of(
		MistinnEntities.SALT_CORPSE, MistinnEntities.LAMP_THRALL, MistinnEntities.MIST_SHADE, MistinnEntities.SALT_MIMIC, MistinnEntities.RUST_JELLY,
		MistinnEntities.RIFT_WALKER, MistinnEntities.RIFT_HOUND, MistinnEntities.CRYSTAL_DRAKE, MistinnEntities.CRYSTAL_LIZARD, MistinnEntities.GATE_SENTRY,
		MistinnEntities.LAND_SHARK, MistinnEntities.LANTERN_LURKER, MistinnEntities.MIRE_LEECH, MistinnEntities.CHALK_SCORPION, MistinnEntities.OCHRE_VULTURE,
		MistinnEntities.GILT_MOTH, MistinnEntities.MIST_HERON, MistinnEntities.MIST_FINCH, MistinnEntities.SALT_CRAB, MistinnEntities.WENDRAKE, MistinnEntities.CRYSTAL_SHEEP,
		MistinnEntities.JADE_ANTELOPE, MistinnEntities.LANTERN_TOAD, MistinnEntities.CHALK_TORTOISE,
		MistinnEntities.PIRATE, MistinnEntities.BANDIT, MistinnEntities.MILITIA, MistinnEntities.STATION_PATROL, MistinnEntities.STATION_HAND, MistinnEntities.TILLER);

	private static final Map<EntityType<?>, Item> EGGS = new LinkedHashMap<>();

	private SpawnEggs() {
	}

	/** Registers every egg; called once the creatures themselves are all registered. */
	public static void init() {
		GREAT.forEach(SpawnEggs::register);
		HuntKinds.all().forEach(kind -> register(kind.type()));
		OTHERS.forEach(SpawnEggs::register);
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> EGGS.values().forEach(output::accept));
	}

	/** Every egg, in the order the tabs show them. */
	public static List<Item> all() {
		return new ArrayList<>(EGGS.values());
	}

	private static void register(final EntityType<?> type) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Mistinn.id(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath() + "_spawn_egg"));
		EGGS.put(type, Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem(new Item.Properties().spawnEgg(type).setId(key))));
	}
}
