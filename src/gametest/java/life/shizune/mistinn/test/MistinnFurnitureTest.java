package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.block.WeaponRackBlockEntity;
import life.shizune.mistinn.forge.FacingBlock;
import life.shizune.mistinn.registry.HomeBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The furniture that holds things: what goes into it, what does not, and that nothing is lost by it. */
public final class MistinnFurnitureTest {
	private static final BlockPos SPOT = new BlockPos(3, 2, 3);

	private static Item item(final String name) {
		return BuiltInRegistries.ITEM.getValue(Mistinn.id(name));
	}

	/** A click on a block from before it, this far (0 to 1) from the left of whoever looks at it. */
	private static ItemStack click(final GameTestHelper helper, final Player hunter, final Direction facing, final double fromLeft, final ItemStack held) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(SPOT);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, held);
		Vec3 where = Vec3.atCenterOf(at).add(facing.getUnitVec3().scale(0.3)).add(facing.getCounterClockWise().getUnitVec3().scale(fromLeft - 0.5));
		level.getBlockState(at).useItemOn(hunter.getMainHandItem(), level, hunter, InteractionHand.MAIN_HAND, new BlockHitResult(where, facing, at, false));
		return hunter.getMainHandItem();
	}

	/** Three weapons, each in the place looked at whichever way the rack stands, changed for others and taken back; a loaf is not for it. */
	@GameTest(maxTicks = 20)
	public void aRackHoldsWeaponsAndNothingElse(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Player hunter = helper.makeMockPlayer(GameType.SURVIVAL);
		List<Item> arms = List.of(item("iron_greatsword"), Items.CROSSBOW, MistinnItems.MIST_SPEAR);
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			helper.setBlock(SPOT, Blocks.AIR);
			helper.setBlock(SPOT, HomeBlocks.WEAPON_RACK.defaultBlockState().setValue(FacingBlock.FACING, facing));
			WeaponRackBlockEntity rack = (WeaponRackBlockEntity) level.getBlockEntity(helper.absolutePos(SPOT));
			for (int i = 0; i < arms.size(); i++) {
				helper.assertTrue(click(helper, hunter, facing, (i + 0.5) / 3.0, new ItemStack(arms.get(i))).isEmpty(), "out of the hand, facing " + facing);
				helper.assertTrue(rack.getItem(i).is(arms.get(i)), "and in place " + i + " facing " + facing + ": " + rack.getItems());
			}
			helper.assertTrue(level.getBlockState(helper.absolutePos(SPOT)).getAnalogOutputSignal(level, helper.absolutePos(SPOT), Direction.UP) == 7, "all three are told");
			helper.assertTrue(click(helper, hunter, facing, 0.5, new ItemStack(Items.BREAD)).is(Items.BREAD) && rack.getItem(1).is(Items.CROSSBOW), "a loaf is not for a rack");
			helper.assertTrue(click(helper, hunter, facing, 0.5, new ItemStack(Items.SHIELD)).is(Items.SHIELD), "nor is a shield");
			helper.assertTrue(click(helper, hunter, facing, 0.1, new ItemStack(MistinnItems.SALT_FANG)).is(arms.get(0)) && rack.getItem(0).is(MistinnItems.SALT_FANG), "one weapon for another");
			helper.assertTrue(click(helper, hunter, facing, 0.9, ItemStack.EMPTY).is(arms.get(2)) && rack.getItem(2).isEmpty(), "and back into an empty hand");
			helper.assertTrue(rack.canPlaceItem(2, new ItemStack(Items.IRON_SWORD)) && !rack.canPlaceItem(2, new ItemStack(Items.BREAD)) && !rack.canPlaceItem(0, new ItemStack(Items.IRON_SWORD)),
				"what a hopper brings follows the same rule");
		}
		helper.assertTrue(helper.getEntities(net.minecraft.world.entity.EntityTypes.ITEM).size() == 6, "each rack taken down with two weapons in it lets go of them");
		helper.succeed();
	}
}
