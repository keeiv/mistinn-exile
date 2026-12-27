package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.home.Fireside;
import life.shizune.mistinn.home.PracticePost;
import life.shizune.mistinn.home.PracticePostItem;
import life.shizune.mistinn.home.PracticeRounds;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

/** 居所: what stands about the house and is no block. */
public final class HomeEntities {
	private static final ResourceKey<EntityType<?>> POST = ResourceKey.create(Registries.ENTITY_TYPE, Mistinn.id("practice_post"));
	/** 練習樁: straw on a stake, to try a weapon on. */
	public static final EntityType<PracticePost> PRACTICE_POST = Registry.register(BuiltInRegistries.ENTITY_TYPE, POST,
		EntityType.Builder.<PracticePost>of(PracticePost::new, MobCategory.MISC).sized(0.7F, 1.875F).eyeHeight(1.65F).clientTrackingRange(10).build(POST));
	private static final ResourceKey<Item> POST_ITEM = ResourceKey.create(Registries.ITEM, Mistinn.id("practice_post"));
	public static final Item PRACTICE_POST_ITEM = Registry.register(BuiltInRegistries.ITEM, POST_ITEM, new PracticePostItem(new Item.Properties().stacksTo(16).setId(POST_ITEM)));

	private static final ResourceKey<EntityType<?>> SEAT = ResourceKey.create(Registries.ENTITY_TYPE, Mistinn.id("fireside"));
	/** 火邊: where someone sits by a campfire; nothing of it is seen, and it is gone when they get up. */
	public static final EntityType<Fireside> FIRESIDE = Registry.register(BuiltInRegistries.ENTITY_TYPE, SEAT,
		EntityType.Builder.<Fireside>of(Fireside::new, MobCategory.MISC).sized(0.2F, 0.1F).passengerAttachments(0.0F).clientTrackingRange(10).noSummon().build(SEAT));

	private HomeEntities() {
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(PRACTICE_POST, PracticePost.createAttributes());
		PracticeRounds.init();
		Fireside.register();
	}
}
