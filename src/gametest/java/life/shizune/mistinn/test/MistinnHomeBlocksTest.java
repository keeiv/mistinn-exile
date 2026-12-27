package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.block.HideRugBlock;
import life.shizune.mistinn.block.QuietLampBlock;
import life.shizune.mistinn.registry.HomeBlocks;
import life.shizune.mistinn.registry.MistinnBlocks;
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
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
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
			// a sapling comes out of the leaves, not off a table
			if (block != HomeBlocks.MIST_PINE_SAPLING && level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Mistinn.id(name))).isEmpty()) {
				wrong.add("nothing makes " + name);
			}
			List<ItemStack> drops = Block.getDrops(whole(block), level, BlockPos.ZERO, null, null, new ItemStack(Items.NETHERITE_AXE));
			if (drops.size() != 1 || !drops.getFirst().is(block.asItem()) || drops.getFirst().getCount() != 1) {
				wrong.add(name + " drops " + drops);
			}
		}
		helper.assertTrue(wrong.isEmpty(), "the things for a house are whole: " + String.join("; ", wrong));
		helper.succeed();
	}

	/** The state it is taken up from: a rug comes up by its head. */
	private static BlockState whole(final Block block) {
		BlockState state = block.defaultBlockState();
		return block instanceof HideRugBlock ? state.setValue(HideRugBlock.PART, BedPart.HEAD) : state;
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

	/** Fed bone meal in the open, a sapling is a pine before long; under a roof it stays as it is, and what it stands under is left whole. */
	@GameTest(maxTicks = 20)
	public void aSaplingIsAPineInTheOpen(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos open = helper.absolutePos(new BlockPos(3, 60, 3));
		BlockPos roofed = open.offset(8, 0, 0);
		for (BlockPos at : List.of(open, roofed)) {
			level.setBlockAndUpdate(at.below(), Blocks.DIRT.defaultBlockState());
			level.setBlockAndUpdate(at, HomeBlocks.MIST_PINE_SAPLING.defaultBlockState());
		}
		level.setBlockAndUpdate(roofed.above(3), Blocks.GLASS.defaultBlockState());
		for (int i = 0; i < 80; i++) {
			for (BlockPos at : List.of(open, roofed)) {
				if (level.getBlockState(at).is(HomeBlocks.MIST_PINE_SAPLING)) {
					BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, at);
				}
			}
		}
		boolean grown = level.getBlockState(open).is(MistinnBlocks.MIST_PINE_LOG) && level.getBlockState(open.above(6)).is(MistinnBlocks.MIST_PINE_LOG);
		boolean needles = level.getBlockState(open.offset(1, 5, 0)).is(MistinnBlocks.MIST_PINE_LEAVES);
		boolean waits = level.getBlockState(roofed).is(HomeBlocks.MIST_PINE_SAPLING) && level.getBlockState(roofed.above(3)).is(Blocks.GLASS);
		for (BlockPos at : BlockPos.betweenClosed(open.offset(-3, -1, -3), roofed.offset(3, 14, 3))) {
			level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		helper.assertTrue(grown, "the sapling in the open is a tree with a trunk");
		helper.assertTrue(needles, "and has its needles");
		helper.assertTrue(waits, "the one under a roof waits, and the roof is whole");
		helper.succeed();
	}

	/** Each small plant goes into a pot by hand, and the pot gives both back. */
	@GameTest(maxTicks = 20)
	public void plantsGoIntoPots(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos pot = new BlockPos(2, 2, 2);
		BlockPos at = helper.absolutePos(pot);
		Player hunter = helper.makeMockPlayer(GameType.SURVIVAL);
		for (Block potted : HomeBlocks.potted()) {
			Block plant = ((FlowerPotBlock) potted).getPotted();
			helper.setBlock(pot, Blocks.FLOWER_POT);
			hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(plant));
			level.getBlockState(at).useItemOn(hunter.getMainHandItem(), level, hunter, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
			helper.assertBlockPresent(potted, pot);
			List<ItemStack> drops = Block.getDrops(potted.defaultBlockState(), level, at, null, null, ItemStack.EMPTY);
			helper.assertTrue(drops.size() == 2 && drops.getFirst().is(Items.FLOWER_POT) && drops.getLast().is(plant.asItem()), "a pot and a plant come of " + potted + ": " + drops);
		}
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
