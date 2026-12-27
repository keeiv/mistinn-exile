package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.BuildingBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** The shapes cut from the mod's stones: each can be made at a table and at a stonecutter, drops itself, and joins its own kind. */
public final class MistinnBuildingBlocksTest {
	@GameTest(maxTicks = 20)
	public void everyShapeIsWhole(final GameTestHelper helper) {
		List<String> wrong = new ArrayList<>();
		List<Block> stones = BuiltInRegistries.BLOCK.stream().filter(block -> !BuildingBlocks.cutFrom(block).isEmpty()).toList();
		for (Block stone : stones) {
			for (Block shape : BuildingBlocks.cutFrom(stone)) {
				look(helper.getLevel(), stone, shape, wrong);
			}
		}
		for (Block worked : BuildingBlocks.worked()) {
			check(wrong, worked.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), name(worked) + " has no tool");
			check(wrong, helper.getLevel().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Mistinn.id(name(worked)))).isPresent(),
				"no table makes " + name(worked));
			drops(helper.getLevel(), worked, worked.defaultBlockState(), 1, wrong);
		}
		helper.assertFalse(stones.isEmpty(), "there are stones to cut");
		helper.assertTrue(wrong.isEmpty(), "every shape is whole; wrong " + wrong.size() + ": " + String.join("; ", wrong));
		helper.succeed();
	}

	private static String name(final Block block) {
		return BuiltInRegistries.BLOCK.getKey(block).getPath();
	}

	private static void look(final ServerLevel level, final Block stone, final Block shape, final List<String> wrong) {
		MinecraftServer server = level.getServer();
		int pieces = shape instanceof StairBlock ? 4 : 6;
		String grid = shape instanceof StairBlock ? "#..##.###" : shape instanceof SlabBlock ? "###" : "######";
		List<ItemStack> laid = new ArrayList<>();
		for (char cell : grid.toCharArray()) {
			laid.add(cell == '#' ? new ItemStack(stone) : ItemStack.EMPTY);
		}
		CraftingInput input = CraftingInput.of(3, laid.size() / 3, laid);
		ItemStack made = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level, (ResourceKey<Recipe<?>>) null)
			.map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
		check(wrong, made.is(shape.asItem()) && made.getCount() == pieces, "a table does not make " + pieces + " " + name(shape) + " but " + made);
		check(wrong, server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Mistinn.id(name(shape) + "_from_" + name(stone) + "_stonecutting"))).isPresent(),
			"no stonecutter cuts " + name(shape));
		BlockState state = shape.defaultBlockState();
		check(wrong, state.is(BlockTags.MINEABLE_WITH_PICKAXE), name(shape) + " has no tool");
		check(wrong, state.is(shape instanceof StairBlock ? BlockTags.STAIRS : shape instanceof SlabBlock ? BlockTags.SLABS : BlockTags.WALLS),
			name(shape) + " is not tagged as what it is");
		drops(level, shape, state, 1, wrong);
		if (shape instanceof SlabBlock) {
			drops(level, shape, state.setValue(SlabBlock.TYPE, SlabType.DOUBLE), 2, wrong);
		}
	}

	private static void drops(final ServerLevel level, final Block shape, final BlockState state, final int count, final List<String> wrong) {
		List<ItemStack> drops = Block.getDrops(state, level, BlockPos.ZERO, null, null, new ItemStack(Items.NETHERITE_PICKAXE));
		check(wrong, drops.size() == 1 && drops.getFirst().is(shape.asItem()) && drops.getFirst().getCount() == count, state + " drops " + drops);
	}

	private static void check(final List<String> wrong, final boolean right, final String what) {
		if (!right) {
			wrong.add(what);
		}
	}
}
