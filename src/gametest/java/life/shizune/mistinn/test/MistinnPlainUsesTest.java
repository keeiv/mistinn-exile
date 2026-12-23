package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The mod's own wood and plants are wood and plants to the game: stripped, burned in a furnace, composted. */
public final class MistinnPlainUsesTest {
	private static final BlockPos AT = new BlockPos(1, 2, 1);

	@GameTest
	public void anAxeStripsBothKindsOfLog(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		strips(helper, hunter, MistinnBlocks.MIST_PINE_LOG, MistinnBlocks.STRIPPED_MIST_PINE_LOG);
		strips(helper, hunter, Blocks.OAK_LOG, Blocks.STRIPPED_OAK_LOG);
		helper.succeed();
	}

	private static void strips(final GameTestHelper helper, final ServerPlayer hunter, final Block log, final Block stripped) {
		helper.setBlock(AT, log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
		BlockPos at = helper.absolutePos(AT);
		hunter.getMainHandItem().useOn(new UseOnContext(hunter, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
		helper.assertTrue(helper.getBlockState(AT).is(stripped), log + " is stripped: " + helper.getBlockState(AT));
		helper.assertTrue(helper.getBlockState(AT).getValue(RotatedPillarBlock.AXIS) == Direction.Axis.X, "and lies as it lay");
	}

	@GameTest(maxTicks = 40)
	public void pinePlanksLightAFurnace(final GameTestHelper helper) {
		helper.setBlock(AT, Blocks.FURNACE);
		AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(AT, AbstractFurnaceBlockEntity.class);
		furnace.setItem(0, new ItemStack(Items.RAW_IRON));
		furnace.setItem(1, new ItemStack(MistinnItems.MIST_PINE_PLANKS));
		helper.succeedWhen(() -> helper.assertTrue(helper.getBlockState(AT).getValue(AbstractFurnaceBlock.LIT), "the furnace burns"));
	}

	@GameTest
	public void highCarbonGoldIsGoldToPiglins(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		helper.assertTrue(!PiglinAi.isWearingSafeArmor(hunter), "a bare hunter wears no gold");
		for (Item piece : List.of(HuntItems.CARBON_GOLD_ARMOR.getFirst(), HuntItems.LIBERATED_ARMOR.getFirst())) {
			hunter.setItemSlot(EquipmentSlot.HEAD, new ItemStack(piece));
			helper.assertTrue(PiglinAi.isWearingSafeArmor(hunter), piece + " is gold");
		}
		hunter.setItemSlot(EquipmentSlot.HEAD, new ItemStack(HuntItems.CARBON_SILVER_ARMOR.getFirst()));
		helper.assertTrue(!PiglinAi.isWearingSafeArmor(hunter), "silver is not");
		helper.succeed();
	}

	@GameTest
	public void nothingOfWoodIsForgotten(final GameTestHelper helper) {
		Set<Item> green = Set.of(MistinnItems.MIST_PINE_LEAVES);
		for (Item item : BuiltInRegistries.ITEM) {
			String id = BuiltInRegistries.ITEM.getKey(item).toString();
			if (id.startsWith("mistinn:wooden_") || id.startsWith("mistinn:") && id.contains("mist_pine") && !green.contains(item)) {
				helper.assertTrue(new ItemStack(item).has(DataComponents.COOKING_FUEL), id + " burns");
			}
		}
		for (Item item : new Item[] {MistinnItems.MIST_PINE_LEAVES, MistinnItems.JADE_GRASS, MistinnItems.JADE_FERN, MistinnItems.MIST_REED}) {
			helper.assertTrue(new ItemStack(item).has(DataComponents.COMPOSTABLE), item + " goes into a composter");
		}
		helper.succeed();
	}
}
