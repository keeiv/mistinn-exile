package life.shizune.mistinn.test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.edition.Vanished;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What is easily left out when a block is added, asked of every block there is: that it gives something when it is broken, that a
 * tool works on it, and that it can be found among the others.
 */
public final class MistinnEveryBlockTest {
	/** Harder than this by hand, a block wants a tool that is quick with it. */
	private static final float BY_HAND = 0.6F;

	private static Stream<Block> blocks() {
		return BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Mistinn.MOD_ID));
	}

	private static String name(final Block block) {
		return BuiltInRegistries.BLOCK.getKey(block).getPath();
	}

	/** Broken with the best of tools, in one of its states at least, a block that can be broken at all leaves something. */
	@GameTest(maxTicks = 40)
	public void everyBlockGivesSomething(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(BlockPos.ZERO);
		List<ItemStack> tools = Stream.of(Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE, Items.SHEARS).map(ItemStack::new).toList();
		// buds come away whole only for silk touch
		tools.forEach(tool -> tool.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1));
		List<String> nothing = blocks()
			.filter(block -> block.defaultBlockState().getDestroySpeed(level, at) >= 0.0F && block.getLootTable().isPresent())
			.filter(block -> block.getStateDefinition().getPossibleStates().stream()
				.allMatch(state -> tools.stream().allMatch(tool -> Block.getDrops(state, level, at, null, null, tool).isEmpty())))
			.map(MistinnEveryBlockTest::name).toList();
		helper.assertTrue(nothing.isEmpty(), "broken, these leave nothing; write their loot tables, or say noLootTable(): " + nothing);
		helper.succeed();
	}

	/** One that only gives itself up to the right tool has a right tool, and one that is slow by hand is quick with something. */
	@GameTest(maxTicks = 20)
	public void everyHardBlockHasItsTool(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(BlockPos.ZERO);
		Map<String, Float> bare = new TreeMap<>();
		blocks().forEach(block -> {
			BlockState state = block.defaultBlockState();
			float hard = state.getDestroySpeed(level, at);
			boolean tool = Stream.of(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.MINEABLE_WITH_AXE, BlockTags.MINEABLE_WITH_SHOVEL, BlockTags.MINEABLE_WITH_HOE).anyMatch(state::is);
			if (hard >= 0.0F && !tool && (hard > BY_HAND || state.requiresCorrectToolForDrops())) {
				bare.put(name(block), hard);
			}
		});
		helper.assertTrue(bare.isEmpty(), "no tool is right for these; put them under tags/block/mineable: " + bare);
		helper.succeed();
	}

	/** Every block that can be broken and carried off is in the mod's own creative tab, but for what has gone out of the world. */
	@GameTest(maxTicks = 20)
	public void everyBlockIsInTheTab(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.stream()
			.filter(each -> BuiltInRegistries.CREATIVE_MODE_TAB.getKey(each).getNamespace().equals(Mistinn.MOD_ID)).findFirst().orElseThrow();
		tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess()));
		List<Item> shown = tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
		List<String> hidden = blocks()
			.filter(block -> block.defaultBlockState().getDestroySpeed(level, BlockPos.ZERO) >= 0.0F && block.asItem() instanceof BlockItem item
				&& !shown.contains(item) && !Vanished.is(new ItemStack(item)))
			.map(MistinnEveryBlockTest::name).toList();
		helper.assertTrue(hidden.isEmpty(), "these are in no creative tab: " + hidden);
		helper.succeed();
	}
}
