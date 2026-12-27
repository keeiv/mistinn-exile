package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.block.DryingRackBlock;
import life.shizune.mistinn.food.LocalCatch;
import life.shizune.mistinn.food.RustAnchorFood;
import life.shizune.mistinn.food.StationFood;
import life.shizune.mistinn.registry.HomeBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What a rod brings up depends on the water, and a saltback dries on a rack with the salt it has. */
public final class MistinnCatchTest {
	private static final BlockPos SPOT = new BlockPos(3, 2, 3);

	private static int[] cast(final GameTestHelper helper, final ResourceKey<Biome> biome, final StationFood wanted) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(SPOT);
		Holder<Biome> holder = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome);
		FillBiomeCommand.fill(level, at.offset(-6, -6, -6), at.offset(6, 6, 6), holder);
		LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(at)).withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
			.create(LootContextParamSets.FISHING);
		int local = 0;
		int plain = 0;
		for (int i = 0; i < 300; i++) {
			for (ItemStack stack : level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING).getRandomItems(params)) {
				local += wanted != null && stack.is(MistinnItems.FOODS.get(wanted)) ? 1 : 0;
				plain += stack.is(Items.COD) || stack.is(Items.SALMON) ? 1 : 0;
			}
		}
		return new int[] {local, plain};
	}

	@GameTest(maxTicks = 40)
	public void eachWaterHasItsFish(final GameTestHelper helper) {
		int[] fen = cast(helper, ResourceKey.create(Registries.BIOME, Mistinn.id("lantern_fen")), StationFood.LANTERN_LOACH);
		helper.assertTrue(fen[0] > 80 && fen[1] > 40, "about half of the fen's fish are loaches: " + fen[0] + " and " + fen[1]);
		int[] lake = cast(helper, ResourceKey.create(Registries.BIOME, Mistinn.id("terra_lake")), StationFood.JADE_PERCH);
		helper.assertTrue(lake[0] > 80 && lake[1] > 40, "and of the lake's are perch: " + lake[0] + " and " + lake[1]);
		int[] plains = cast(helper, Biomes.PLAINS, null);
		helper.assertTrue(plains[1] > 150 && LocalCatch.at(helper.getLevel(), helper.absolutePos(SPOT)) == null, "a pond in the plains has none of its own: " + plains[1]);
		for (StationFood food : List.of(StationFood.LANTERN_LOACH, StationFood.SALTBACK, StationFood.JADE_PERCH)) {
			helper.assertFalse(RustAnchorFood.spoils(new ItemStack(MistinnItems.FOODS.get(food))), food.id + " keeps in a Rust Anchor world");
		}
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void aSaltbackDriesWithItsOwnSalt(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(SPOT);
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Item fish = MistinnItems.FOODS.get(StationFood.SALTBACK);
		Item dried = MistinnItems.FOODS.get(StationFood.DRIED_SALTBACK);
		helper.setBlock(SPOT, HomeBlocks.DRYING_RACK);
		SaltService.set(hunter, 0);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(fish, 2));
		level.getBlockState(at).useItemOn(hunter.getMainHandItem(), level, hunter, InteractionHand.MAIN_HAND, hit);
		level.getBlockState(at).useItemOn(hunter.getMainHandItem(), level, hunter, InteractionHand.MAIN_HAND, hit);
		helper.assertTrue(hunter.getMainHandItem().isEmpty(), "both go up without any salt");
		for (int i = 0; i < 400; i++) {
			level.getBlockState(at).randomTick(level, at, level.getRandom());
		}
		helper.assertTrue(DryingRackBlock.PLACES.stream().filter(place -> level.getBlockState(at).getValue(place) == DryingRackBlock.Strip.DRIED_FISH).count() == 2, "and dry as fish");
		level.getBlockState(at).useWithoutItem(level, hunter, hit);
		helper.assertTrue(hunter.getMainHandItem().is(dried) && hunter.getMainHandItem().getCount() == 1, "one for one: " + hunter.getMainHandItem());
		List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(level.getBlockState(at), level, at, null);
		helper.assertTrue(drops.stream().filter(stack -> stack.is(dried)).mapToInt(ItemStack::getCount).sum() == 1, "the other comes down with the rack: " + drops);
		helper.succeed();
	}
}
