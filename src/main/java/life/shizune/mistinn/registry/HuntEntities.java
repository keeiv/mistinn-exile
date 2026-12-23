package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.Boulder;
import life.shizune.mistinn.hunt.Cinderback;
import life.shizune.mistinn.hunt.Grindmaw;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** The great beasts hunted for their parts. */
public final class HuntEntities {
	/** 燼脊獸: the badlands brute with coal under its plates. */
	public static final EntityType<Cinderback> CINDERBACK = register("cinderback",
		EntityType.Builder.<Cinderback>of(Cinderback::new, MobCategory.MONSTER)
		.sized(3.0F, 2.6F)
		.eyeHeight(1.9F)
		.clientTrackingRange(12)
		.fireImmune());
	/** 磨晶獸: the deep burrower with crystal grown through its shell. */
	public static final EntityType<Grindmaw> GRINDMAW = register("grindmaw",
		EntityType.Builder.<Grindmaw>of(Grindmaw::new, MobCategory.MONSTER)
		.sized(2.8F, 2.2F)
		.eyeHeight(1.1F)
		.clientTrackingRange(12));
	/** A boulder (or lump of ice, or clot of magma) a great beast has torn up and thrown. */
	public static final EntityType<Boulder> BOULDER = register("boulder",
		EntityType.Builder.<Boulder>of(Boulder::new, MobCategory.MISC)
		.sized(1.0F, 1.0F)
		.noSave()
		.clientTrackingRange(10)
		.updateInterval(1));

	private HuntEntities() {
	}

	private static <T extends Entity> EntityType<T> register(final String name, final EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Mistinn.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(CINDERBACK, Cinderback.createAttributes());
		FabricDefaultAttributeRegistry.register(GRINDMAW, Grindmaw.createAttributes());
		life.shizune.mistinn.hunt.HuntKinds.entities();
	}
}
