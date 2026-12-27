package life.shizune.mistinn.food;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.shore.ShoreSpawner;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 在地的魚: waters of the mod's own have a fish of their own. Where one lives, about half of the fish a rod brings up are it: the
 * lantern loach in the fen, the saltback off the misted shore, the jade perch in the lakes of the Terra highlands.
 */
public final class LocalCatch {
	private static final TagKey<Biome> LOACH = TagKey.create(Registries.BIOME, Mistinn.id("has_lantern_loach"));
	private static final TagKey<Biome> SALTBACK = TagKey.create(Registries.BIOME, Mistinn.id("has_saltback"));
	private static final TagKey<Biome> PERCH = TagKey.create(Registries.BIOME, Mistinn.id("has_jade_perch"));
	/** How many of the fish caught there are the local one. */
	public static final float SHARE = 0.55F;
	/** What the base game's fish come up as; offal is what they are in a Rust Anchor world. */
	private static final Set<Item> FISH = Set.of(Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH);

	private LocalCatch() {
	}

	/** The fish that lives in this water, or null. */
	public static @Nullable StationFood at(final ServerLevel level, final BlockPos water) {
		Holder<Biome> biome = level.getBiome(water);
		if (biome.is(LOACH)) {
			return StationFood.LANTERN_LOACH;
		}
		if (biome.is(PERCH)) {
			return StationFood.JADE_PERCH;
		}
		if (biome.is(SALTBACK) || level.dimension().equals(Level.OVERWORLD) && ShoreSpawner.inMist(level, water.getX(), water.getZ())) {
			return StationFood.SALTBACK;
		}
		return null;
	}

	private static void swap(final Holder<LootTable> table, final LootContext context, final List<ItemStack> drops) {
		Optional<ResourceKey<LootTable>> key = table.unwrapKey();
		Vec3 hook = context.getOptional(LootContextParams.ORIGIN);
		if (key.isEmpty() || !key.get().equals(BuiltInLootTables.FISHING) || hook == null) {
			return;
		}
		StationFood local = at(context.getLevel(), BlockPos.containing(hook));
		if (local == null) {
			return;
		}
		for (int i = 0; i < drops.size(); i++) {
			ItemStack stack = drops.get(i);
			if ((FISH.contains(stack.getItem()) || stack.is(MistinnItems.FOODS.get(StationFood.FISH_OFFAL))) && context.getRandom().nextFloat() < SHARE) {
				drops.set(i, new ItemStack(MistinnItems.FOODS.get(local), stack.getCount()));
			}
		}
	}

	public static void init() {
		LootTableEvents.MODIFY_DROPS.register(LocalCatch::swap);
	}
}
