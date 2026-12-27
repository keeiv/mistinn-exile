package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.block.QuietLampBlock;
import life.shizune.mistinn.registry.HomeBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The things for a house: each can be made and taken up again, and the lamps go dark while a signal reaches them. */
public final class MistinnHomeBlocksTest {
	@GameTest(maxTicks = 20)
	public void eachIsMadeAndTakenUp(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		List<String> wrong = new ArrayList<>();
		for (Block block : Stream.concat(HomeBlocks.shown().stream(), HomeBlocks.pine().stream()).toList()) {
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

	/** A thing set on the shelf stays on it and falls with it, and an axe takes the bark off the wood. */
	@GameTest(maxTicks = 20)
	public void aShelfHoldsAndTheBarkComesOff(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos shelf = new BlockPos(2, 2, 2);
		helper.setBlock(shelf, HomeBlocks.MIST_PINE_SHELF);
		helper.assertTrue(level.getBlockEntity(helper.absolutePos(shelf)) instanceof ShelfBlockEntity, "the shelf has room for things");
		((ShelfBlockEntity) level.getBlockEntity(helper.absolutePos(shelf))).setItem(1, new ItemStack(Items.CLOCK));
		level.destroyBlock(helper.absolutePos(shelf), true);
		helper.assertItemEntityPresent(Items.CLOCK, shelf, 2.0);
		BlockPos wood = new BlockPos(4, 2, 4);
		helper.setBlock(wood, HomeBlocks.MIST_PINE_WOOD);
		Player hunter = helper.makeMockPlayer(GameType.SURVIVAL);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		BlockPos at = helper.absolutePos(wood);
		hunter.getMainHandItem().useOn(new UseOnContext(hunter, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
		helper.assertBlockPresent(HomeBlocks.STRIPPED_MIST_PINE_WOOD, wood);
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
