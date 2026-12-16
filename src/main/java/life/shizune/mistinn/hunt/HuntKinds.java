package life.shizune.mistinn.hunt;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.jspecify.annotations.Nullable;

/**
 * Every kind of great beast built on the shared bodies ({@link HuntBeast}), in the order the guide lists them: each
 * body's kind, then its subspecies, then its rare kin; the elders last. For each, what it leaves is registered with the
 * items ({@link #items}), and the beast itself with the entities ({@link #entities}), each with its rule for where it is
 * met. The cinderback and the grindmaw came before this table and keep their own classes.
 */
public final class HuntKinds {
	/** How each body is made, by its name. */
	private static final Map<String, BiFunction<EntityType<? extends HuntBeast>, Level, HuntBeast>> BODIES = new LinkedHashMap<>();
	/** Every kind, in order. */
	private static final List<BeastKind> KINDS = new ArrayList<>();
	private static final Map<EntityType<?>, BeastKind> BY_TYPE = new IdentityHashMap<>();
	/** Every biome of the mist a kind is met in, for the client game test to find each in the registry. */
	public static final java.util.Set<String> MIST_BIOMES = new java.util.TreeSet<>();

	static {
		BODIES.put("heavyfoot", Heavyfoot::new);
		BODIES.put("wingclaw", Wingclaw::new);
		BODIES.put("furfang", Furfang::new);
		BODIES.put("swiftfang", Swiftfang::new);
		BODIES.put("longscale", Longscale::new);
		BODIES.put("shellback", Shellback::new);
		BODIES.put("jointleg", Jointleg::new);
		BODIES.put("leaper", Leaper::new);
		BODIES.put("elder", Elder::new);
		HuntRoster.fill(KINDS);
	}

	private HuntKinds() {
	}

	/** Every kind, in the guide's order. */
	public static List<BeastKind> all() {
		return List.copyOf(KINDS);
	}

	/** The kind a beast of this type is; null for one not in the table. */
	public static @Nullable BeastKind of(final EntityType<?> type) {
		return BY_TYPE.get(type);
	}

	/** The kind with this id; null for none. */
	public static @Nullable BeastKind byId(final String id) {
		for (BeastKind kind : KINDS) {
			if (kind.id.equals(id)) {
				return kind;
			}
		}
		return null;
	}

	/** Registers what each kind leaves, with the other items. */
	public static void items(final BiFunction<String, Item.Properties, Item> register) {
		for (BeastKind kind : KINDS) {
			boolean fire = kind.fireproof();
			Item.Properties hide = new Item.Properties().rarity(Rarity.UNCOMMON);
			Item.Properties trophy = new Item.Properties().rarity(Rarity.RARE);
			if (fire) {
				hide.fireResistant();
				trophy.fireResistant();
			}
			kind.hideItem = register.apply(kind.hideId(), hide);
			kind.trophyItem = register.apply(kind.trophyId(), trophy);
			if (kind.gem()) {
				Item.Properties gem = new Item.Properties().stacksTo(16).rarity(Rarity.EPIC);
				if (fire) {
					gem.fireResistant();
				}
				kind.gemItem = register.apply(kind.gemId(), gem);
			}
		}
	}

	/** Every item the kinds leave, in order. */
	public static List<Item> drops() {
		List<Item> all = new ArrayList<>();
		for (BeastKind kind : KINDS) {
			all.add(kind.hideItem());
			all.add(kind.trophyItem());
			if (kind.gemItem() != null) {
				all.add(kind.gemItem());
			}
		}
		return all;
	}

	/** Registers each kind's beast, its strength, and its rule for where it is met. */
	public static void entities() {
		for (BeastKind kind : KINDS) {
			BiFunction<EntityType<? extends HuntBeast>, Level, HuntBeast> body = BODIES.get(kind.skeleton);
			if (body == null) {
				throw new IllegalStateException("no body called " + kind.skeleton + " for " + kind.id);
			}
			ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Mistinn.id(kind.id));
			EntityType.Builder<HuntBeast> builder = EntityType.Builder.<HuntBeast>of(body::apply, MobCategory.MONSTER)
				.sized(kind.width(), kind.height())
				.eyeHeight(kind.height() * 0.75F)
				.clientTrackingRange(kind.rank() == BeastKind.Rank.ELDER ? 16 : 12);
			if (kind.fireproof()) {
				builder.fireImmune();
			}
			@SuppressWarnings("unchecked")
			EntityType<? extends HuntBeast> type = (EntityType<? extends HuntBeast>) (EntityType<?>) builder.build(key);
			Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
			kind.type = type;
			BY_TYPE.put(type, kind);
			FabricDefaultAttributeRegistry.register(type, HuntBeast.attributes(kind));
			HuntSpawns.Where where = kind.where();
			int seldom = kind.seldom();
			HuntSpawns.rule(new HuntSpawns.Rule(type, (level, hunter) -> where.test(level, hunter) && level.getRandom().nextInt(seldom) == 0,
				kind.arrival()));
		}
	}

	// ── Where they are met ─────────────────────────────────────────

	/** One of the biome tags the loaders share ({@code c:}), named the same on both. */
	public static TagKey<Biome> common(final String path) {
		return TagKey.create(Registries.BIOME, net.minecraft.resources.Identifier.fromNamespaceAndPath("c", path));
	}

	/** In one of these biomes of the mist, or of the vanilla world under one of these tags, under the open sky. */
	public static HuntSpawns.Where open(final List<String> mist, final List<TagKey<Biome>> tags) {
		MIST_BIOMES.addAll(mist);
		return (level, hunter) -> hunter.getBlockY() >= HuntSpawns.DEEP && level.canSeeSky(hunter.blockPosition().above()) && in(level, hunter, mist, tags);
	}

	/** As {@link #open}, but only at night. */
	public static HuntSpawns.Where night(final List<String> mist, final List<TagKey<Biome>> tags) {
		HuntSpawns.Where open = open(mist, tags);
		return (level, hunter) -> level.isDarkOutside() && open.test(level, hunter);
	}

	/** As {@link #open}, but only in a thunderstorm. */
	public static HuntSpawns.Where storm(final List<String> mist, final List<TagKey<Biome>> tags) {
		HuntSpawns.Where open = open(mist, tags);
		return (level, hunter) -> level.isThundering() && open.test(level, hunter);
	}

	/** Deep under the ground, below this height. */
	public static HuntSpawns.Where deep(final int below) {
		return (level, hunter) -> hunter.getBlockY() < below;
	}

	/** Above this height, under the open sky, in one of these biomes. */
	public static HuntSpawns.Where high(final int above, final List<String> mist, final List<TagKey<Biome>> tags) {
		HuntSpawns.Where open = open(mist, tags);
		return (level, hunter) -> hunter.getBlockY() > above && open.test(level, hunter);
	}

	private static boolean in(final ServerLevel level, final ServerPlayer hunter, final List<String> mist, final List<TagKey<Biome>> tags) {
		Holder<Biome> biome = level.getBiome(hunter.blockPosition());
		for (String id : mist) {
			if (biome.is(ResourceKey.create(Registries.BIOME, Mistinn.id(id)))) {
				return true;
			}
		}
		for (TagKey<Biome> tag : tags) {
			if (biome.is(tag)) {
				return true;
			}
		}
		return false;
	}
}
