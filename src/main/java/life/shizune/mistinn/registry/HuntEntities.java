package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.dawn.DawnPrint;
import life.shizune.mistinn.dawn.DawnShade;
import life.shizune.mistinn.dawn.Dawnmane;
import life.shizune.mistinn.hunt.Boulder;
import life.shizune.mistinn.hunt.Cinderback;
import life.shizune.mistinn.hunt.Grindmaw;
import life.shizune.mistinn.rouge.RougeHollow;
import life.shizune.mistinn.rouge.Rougeveil;
import life.shizune.mistinn.star.Starwake;
import life.shizune.mistinn.thorn.ThornStake;
import life.shizune.mistinn.thorn.Thorncrown;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;

/** The great beasts hunted for their parts. */
public final class HuntEntities {
	/** A visitor or the subject of a letter. Neither outlives the hunt. */
	public static final EntityType<Thorncrown> THORNCROWN = register("thorncrown",
		EntityType.Builder.<Thorncrown>of(Thorncrown::new, MobCategory.MONSTER)
		.sized(3.8F, 4.6F)
		.eyeHeight(4.2F)
		.clientTrackingRange(16)
		.updateInterval(1)
		.noSave());
	/** 插下的棘: one of its thorns, wherever it has left it. */
	public static final EntityType<ThornStake> THORN_STAKE = register("thorn_stake",
		EntityType.Builder.<ThornStake>of(ThornStake::new, MobCategory.MISC)
		.sized(0.9F, 2.6F)
		.clientTrackingRange(10)
		.updateInterval(1)
		.noSave()
		.noSummon()
		.fireImmune());
	/** 煌龍狼: a visitor, or the subject of the other letter. */
	public static final EntityType<Dawnmane> DAWNMANE = register("dawnmane",
		EntityType.Builder.<Dawnmane>of(Dawnmane::new, MobCategory.MONSTER)
		.sized(3.8F, 4.6F)
		.eyeHeight(4.4F)
		.clientTrackingRange(16)
		.updateInterval(1)
		.noSave());
	/** 掌印: one of its prints, with the light still in it. */
	public static final EntityType<DawnPrint> DAWN_PRINT = register("dawn_print",
		EntityType.Builder.<DawnPrint>of(DawnPrint::new, MobCategory.MISC)
		.sized(2.2F, 0.7F)
		.clientTrackingRange(12)
		.updateInterval(1)
		.noSave()
		.noSummon()
		.fireImmune());
	/** 光狼: what gets up out of one when it calls. */
	public static final EntityType<DawnShade> DAWN_SHADE = register("dawn_shade",
		EntityType.Builder.<DawnShade>of(DawnShade::new, MobCategory.MISC)
		.sized(3.8F, 4.6F)
		.clientTrackingRange(12)
		.updateInterval(1)
		.noSave()
		.noSummon()
		.fireImmune());
	/** 豔妖龍: the third of those that are older than the other beasts. There is nowhere yet that it is to be met. */
	public static final EntityType<Rougeveil> ROUGEVEIL = register("rougeveil",
		EntityType.Builder.<Rougeveil>of(Rougeveil::new, MobCategory.MONSTER)
		.sized(3.2F, 4.4F)
		.eyeHeight(4.2F)
		.clientTrackingRange(16)
		.updateInterval(1)
		.noSave());
	/** 空身: the look of it, and nothing in it. */
	public static final EntityType<RougeHollow> ROUGE_HOLLOW = register("rouge_hollow",
		EntityType.Builder.<RougeHollow>of(RougeHollow::new, MobCategory.MISC)
		.sized(3.2F, 4.4F)
		.clientTrackingRange(12)
		.updateInterval(1)
		.noSave()
		.noSummon()
		.fireImmune());
	/** 星氣龍: the fourth of those that are older than the other beasts. There is nowhere yet that it is to be met. */
	public static final EntityType<Starwake> STARWAKE = register("starwake",
		EntityType.Builder.<Starwake>of(Starwake::new, MobCategory.MONSTER)
		.sized(3.4F, 4.8F)
		.eyeHeight(4.6F)
		.clientTrackingRange(16)
		.updateInterval(1)
		.noSave());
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
		FabricDefaultAttributeRegistry.register(THORNCROWN, Thorncrown.createAttributes());
		FabricDefaultAttributeRegistry.register(THORN_STAKE, LivingEntity.createLivingAttributes());
		FabricDefaultAttributeRegistry.register(DAWNMANE, Dawnmane.createAttributes());
		FabricDefaultAttributeRegistry.register(DAWN_PRINT, LivingEntity.createLivingAttributes());
		FabricDefaultAttributeRegistry.register(DAWN_SHADE, Dawnmane.createAttributes());
		FabricDefaultAttributeRegistry.register(ROUGEVEIL, Rougeveil.createAttributes());
		FabricDefaultAttributeRegistry.register(ROUGE_HOLLOW, Rougeveil.createAttributes());
		FabricDefaultAttributeRegistry.register(STARWAKE, Starwake.createAttributes());
		FabricDefaultAttributeRegistry.register(CINDERBACK, Cinderback.createAttributes());
		FabricDefaultAttributeRegistry.register(GRINDMAW, Grindmaw.createAttributes());
		life.shizune.mistinn.hunt.HuntKinds.entities();
	}
}
