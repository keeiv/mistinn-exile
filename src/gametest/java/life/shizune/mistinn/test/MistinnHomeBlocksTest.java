package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.block.QuietLampBlock;
import life.shizune.mistinn.registry.HomeBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The things for a house: each can be made and taken up again, and the lamps go dark while a signal reaches them. */
public final class MistinnHomeBlocksTest {
	@GameTest(maxTicks = 20)
	public void eachIsMadeAndTakenUp(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> wrong = new ArrayList<>();
		for (Block block : HomeBlocks.shown()) {
			String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
			if (level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Mistinn.id(name))).isEmpty()) {
				wrong.add("nothing makes " + name);
			}
			List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), level, BlockPos.ZERO, null, null, new ItemStack(Items.NETHERITE_AXE));
			if (drops.size() != 1 || !drops.getFirst().is(block.asItem()) || drops.getFirst().getCount() != 1) {
				wrong.add(name + " drops " + drops);
			}
		}
		helper.assertTrue(wrong.isEmpty(), "the things for a house are whole: " + String.join("; ", wrong));
		helper.succeed();
	}

	/** Bright of itself, dark as soon as it is powered, and bright again a moment after. */
	@GameTest(maxTicks = 60)
	public void aSignalHushesTheLamp(final GameTestHelper helper) {
		BlockPos lamp = new BlockPos(2, 2, 2);
		helper.setBlock(lamp, HomeBlocks.CRYSTAL_LAMP);
		helper.assertBlockProperty(lamp, QuietLampBlock.LIT, true);
		helper.assertTrue(helper.getBlockState(lamp).getLightEmission() == 15, "it burns of itself");
		helper.setBlock(lamp.east(), Blocks.REDSTONE_BLOCK);
		helper.assertBlockProperty(lamp, QuietLampBlock.LIT, false);
		helper.assertTrue(helper.getBlockState(lamp).getLightEmission() == 0, "and gives no light while powered");
		helper.setBlock(lamp.east(), Blocks.AIR);
		helper.runAfterDelay(10, () -> {
			helper.assertBlockProperty(lamp, QuietLampBlock.LIT, true);
			helper.succeed();
		});
	}
}
