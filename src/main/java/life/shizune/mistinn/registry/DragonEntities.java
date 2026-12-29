package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.comrade.Comrade;
import life.shizune.mistinn.comrade.ComradeArrow;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** The white dragon and what is about it. It is met on the duel ground and nowhere else. */
public final class DragonEntities {
	public static final EntityType<WhiteDragon> WHITE_DRAGON = register("white_dragon",
		EntityType.Builder.<WhiteDragon>of(WhiteDragon::new, MobCategory.MONSTER)
		.sized(3.6F, 7.2F)
		.eyeHeight(6.4F)
		.clientTrackingRange(16)
		.updateInterval(1)
		.noSave()
		.noSummon()
		.fireImmune());
	public static final EntityType<GhostFire> GHOST_FIRE = register("ghost_fire",
		EntityType.Builder.<GhostFire>of(GhostFire::new, MobCategory.MISC)
		.sized(0.9F, 0.9F)
		.eyeHeight(0.45F)
		.clientTrackingRange(12)
		.updateInterval(1)
		.noSave()
		.noSummon()
		.fireImmune());

	/** One of those who may be asked along against it. */
	public static final EntityType<Comrade> COMRADE = register("comrade",
		EntityType.Builder.<Comrade>of(Comrade::new, MobCategory.MISC)
		.sized(0.6F, 1.8F)
		.eyeHeight(1.62F)
		.clientTrackingRange(12)
		.updateInterval(1)
		.noSave()
		.noSummon());

	/** What the one with the bow lets fly. */
	public static final EntityType<ComradeArrow> COMRADE_ARROW = register("comrade_arrow",
		EntityType.Builder.<ComradeArrow>of(ComradeArrow::new, MobCategory.MISC)
		.sized(0.3F, 0.3F)
		.eyeHeight(0.15F)
		.clientTrackingRange(8)
		.updateInterval(1)
		.noSave()
		.noSummon()
		.fireImmune());

	private DragonEntities() {
	}

	private static <T extends Entity> EntityType<T> register(final String name, final EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Mistinn.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(WHITE_DRAGON, WhiteDragon.createAttributes());
		FabricDefaultAttributeRegistry.register(GHOST_FIRE, GhostFire.createAttributes());
		FabricDefaultAttributeRegistry.register(COMRADE, Comrade.createAttributes());
	}
}
