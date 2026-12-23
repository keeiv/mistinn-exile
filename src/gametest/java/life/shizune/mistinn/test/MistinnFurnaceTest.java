package life.shizune.mistinn.test;

import life.shizune.mistinn.forge.CarbonFurnaceBlockEntity;
import life.shizune.mistinn.forge.CarbonFurnaceMenu;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/** The carbon furnace works with hoppers and comparators as a furnace does. */
public final class MistinnFurnaceTest {
	private static final BlockPos FORGE = new BlockPos(1, 2, 1);

	/** A hopper under it takes what is made, and leaves the batch and the fuel. */
	@GameTest(maxTicks = 80)
	public void aHopperTakesOnlyWhatIsMade(final GameTestHelper helper) {
		helper.setBlock(FORGE.below(), Blocks.HOPPER);
		CarbonFurnaceBlockEntity forge = forge(helper);
		// too little coal to begin, so that everything lies there to be taken
		forge.setItem(CarbonFurnaceBlockEntity.BASE, new ItemStack(Items.GOLD_BLOCK));
		forge.setItem(CarbonFurnaceBlockEntity.CATALYST, new ItemStack(HuntItems.CINDER_HEART));
		forge.setItem(CarbonFurnaceBlockEntity.ADDITIVE, new ItemStack(Items.COAL_BLOCK));
		forge.setItem(CarbonFurnaceBlockEntity.FUEL, new ItemStack(Items.COAL));
		forge.setItem(CarbonFurnaceBlockEntity.OUTPUT, new ItemStack(HuntItems.REFINED_DIAMOND));
		helper.runAfterDelay(50, () -> {
			HopperBlockEntity hopper = helper.getBlockEntity(FORGE.below(), HopperBlockEntity.class);
			helper.assertTrue(hopper.getItem(0).is(HuntItems.REFINED_DIAMOND) && hopper.getItem(1).isEmpty(), "only what is made comes out");
			for (int slot = CarbonFurnaceBlockEntity.BASE; slot <= CarbonFurnaceBlockEntity.FUEL; slot++) {
				helper.assertFalse(forge.getItem(slot).isEmpty(), "place " + slot + " keeps what it had");
			}
			helper.succeed();
		});
	}

	/** Hoppers above and beside it fill each place with what belongs there. */
	@GameTest(maxTicks = 100)
	public void hoppersFillTheRightPlaces(final GameTestHelper helper) {
		CarbonFurnaceBlockEntity forge = forge(helper);
		helper.setBlock(FORGE.above(), Blocks.HOPPER);
		helper.setBlock(FORGE.east(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.WEST));
		HopperBlockEntity above = helper.getBlockEntity(FORGE.above(), HopperBlockEntity.class);
		above.setItem(0, new ItemStack(Items.COAL_BLOCK, 2));
		above.setItem(1, new ItemStack(Items.GOLD_BLOCK));
		above.setItem(2, new ItemStack(Items.DIRT));
		helper.getBlockEntity(FORGE.east(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.COAL));
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(forge.getItem(CarbonFurnaceBlockEntity.BASE).is(Items.GOLD_BLOCK), "the metal is the base");
			helper.assertTrue(forge.getItem(CarbonFurnaceBlockEntity.CATALYST).isEmpty(), "nothing stands in for a catalyst");
			helper.assertTrue(forge.getItem(CarbonFurnaceBlockEntity.ADDITIVE).getCount() == 2, "the coal blocks are the additive");
			helper.assertTrue(forge.getItem(CarbonFurnaceBlockEntity.FUEL).is(Items.COAL), "what comes from the side is fuel");
			helper.assertTrue(above.getItem(2).is(Items.DIRT), "and dirt stays where it is");
			helper.assertTrue(helper.getBlockState(FORGE).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(FORGE), Direction.NORTH) > 0,
				"a comparator reads it");
			helper.succeed();
		});
	}

	/** Put in by hand with one click, coal blocks go where the recipe wants them, whatever goes in first. */
	@GameTest
	public void aQuickMoveFindsThePlace(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		CarbonFurnaceBlockEntity forge = forge(helper);
		CarbonFurnaceMenu menu = new CarbonFurnaceMenu(1, hunter.getInventory(), forge, new SimpleContainerData(CarbonFurnaceBlockEntity.DATA));
		hunter.getInventory().setItem(0, new ItemStack(Items.COAL_BLOCK, 4));
		hunter.getInventory().setItem(1, new ItemStack(Items.GOLD_BLOCK));
		menu.quickMoveStack(hunter, CarbonFurnaceBlockEntity.SLOTS);
		menu.quickMoveStack(hunter, CarbonFurnaceBlockEntity.SLOTS + 1);
		helper.assertTrue(forge.getItem(CarbonFurnaceBlockEntity.ADDITIVE).is(Items.COAL_BLOCK), "the coal is the additive");
		helper.assertTrue(forge.getItem(CarbonFurnaceBlockEntity.BASE).is(Items.GOLD_BLOCK), "the gold is the base");
		helper.succeed();
	}

	/** Another metal put in halfway starts from the beginning, though it would burn as long. */
	@GameTest
	public void anotherMetalStartsOver(final GameTestHelper helper) {
		CarbonFurnaceBlockEntity forge = forge(helper);
		forge.setItem(CarbonFurnaceBlockEntity.BASE, new ItemStack(Items.GOLD_BLOCK));
		forge.setItem(CarbonFurnaceBlockEntity.CATALYST, new ItemStack(HuntItems.CINDER_HEART));
		forge.setItem(CarbonFurnaceBlockEntity.ADDITIVE, new ItemStack(Items.COAL_BLOCK, 4));
		forge.setItem(CarbonFurnaceBlockEntity.FUEL, new ItemStack(Items.COAL_BLOCK));
		burn(helper, forge, 100);
		helper.assertTrue(progress(helper, forge) == 100, "a hundred ticks into the gold: " + progress(helper, forge));
		forge.setItem(CarbonFurnaceBlockEntity.BASE, new ItemStack(HuntItems.SILVER_BLOCK));
		burn(helper, forge, 1);
		helper.assertTrue(progress(helper, forge) == 1, "the silver starts over: " + progress(helper, forge));
		helper.succeed();
	}

	private static void burn(final GameTestHelper helper, final CarbonFurnaceBlockEntity forge, final int ticks) {
		for (int i = 0; i < ticks; i++) {
			CarbonFurnaceBlockEntity.tick(helper.getLevel(), forge.getBlockPos(), helper.getBlockState(FORGE), forge);
		}
	}

	private static int progress(final GameTestHelper helper, final CarbonFurnaceBlockEntity forge) {
		return forge.saveWithoutMetadata(helper.getLevel().registryAccess()).getIntOr("progress", -1);
	}

	private static CarbonFurnaceBlockEntity forge(final GameTestHelper helper) {
		helper.setBlock(FORGE, HuntBlocks.CARBON_FURNACE);
		return helper.getBlockEntity(FORGE, CarbonFurnaceBlockEntity.class);
	}
}
