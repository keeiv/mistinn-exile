package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.block.DryingRackBlock;
import life.shizune.mistinn.block.HideRugBlock;
import life.shizune.mistinn.block.WeaponRackBlockEntity;
import life.shizune.mistinn.food.RustAnchorFood;
import life.shizune.mistinn.food.StationFood;
import life.shizune.mistinn.forge.FacingBlock;
import life.shizune.mistinn.registry.HomeBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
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

	/** A rug lies two blocks long, is not laid where its head would hang in the air, and comes up whole and once from either end. */
	@GameTest(maxTicks = 40)
	public void aRugLiesInTwoHalvesAndComesUpOnce(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		for (int z = 1; z <= 6; z++) {
			helper.setBlock(new BlockPos(3, 1, z), z == 6 ? Blocks.AIR : Blocks.STONE);
		}
		BlockPos at = helper.absolutePos(SPOT);
		hunter.setYRot(0.0F);
		for (net.minecraft.world.level.block.Block rug : HomeBlocks.rugs()) {
			for (boolean head : new boolean[] {true, false}) {
				lay(level, hunter, rug, at);
				helper.assertTrue(level.getBlockState(at).is(rug) && level.getBlockState(at.south()).is(rug) && level.getBlockState(at.south()).getValue(HideRugBlock.PART) == BedPart.HEAD,
					"the head lies away from whoever lays it");
				level.destroyBlock(head ? at.south() : at, true, hunter);
				helper.assertTrue(level.getBlockState(at).isAir() && level.getBlockState(at.south()).isAir(), "both halves are gone");
				List<net.minecraft.world.entity.item.ItemEntity> left = helper.getEntities(net.minecraft.world.entity.EntityTypes.ITEM);
				helper.assertTrue(left.size() == 1 && left.getFirst().getItem().is(rug.asItem()), "one rug comes up, from its " + (head ? "head" : "foot") + ": " + left);
				left.getFirst().discard();
			}
		}
		lay(level, hunter, HomeBlocks.rugs().getFirst(), at.south(2));
		helper.assertTrue(level.getBlockState(at.south(2)).isAir(), "not over an edge");
		lay(level, hunter, HomeBlocks.rugs().getFirst(), at);
		level.destroyBlock(at.south().below(), false);
		helper.assertTrue(level.getBlockState(at).isAir() && level.getBlockState(at.south()).isAir(), "and it does not hang in the air when the floor goes");
		helper.succeed();
	}

	private static void lay(final ServerLevel level, final ServerPlayer hunter, final net.minecraft.world.level.block.Block rug, final BlockPos at) {
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(rug));
		hunter.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(hunter, InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atBottomCenterOf(at), Direction.UP, at.below(), false)));
	}

	private static int hanging(final GameTestHelper helper, final DryingRackBlock.Strip strip) {
		return (int) DryingRackBlock.PLACES.stream().filter(place -> helper.getBlockState(SPOT).getValue(place) == strip).count();
	}

	/** Meat goes up for a little salt, dries of itself, comes down as strips, and what else is in the hand is no business of the rack. */
	@GameTest(maxTicks = 20)
	public void meatDriesOnTheRack(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(SPOT);
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Item strips = MistinnItems.FOODS.get(StationFood.SALTED_STRIPS);
		helper.setBlock(SPOT, HomeBlocks.DRYING_RACK);
		SaltService.set(hunter, 0);
		helper.assertTrue(click(helper, hunter, Direction.NORTH, 0.5, new ItemStack(Items.BEEF)).is(Items.BEEF) && hanging(helper, DryingRackBlock.Strip.FRESH) == 0, "not without salt");
		SaltService.set(hunter, 9);
		click(helper, hunter, Direction.NORTH, 0.5, new ItemStack(Items.BEEF, 3));
		helper.assertTrue(hunter.getMainHandItem().getCount() == 2 && SaltService.get(hunter) == 9 - DryingRackBlock.SALT, "one piece and its salt");
		click(helper, hunter, Direction.NORTH, 0.5, new ItemStack(MistinnItems.FOODS.get(StationFood.FISH_OFFAL)));
		helper.assertTrue(click(helper, hunter, Direction.NORTH, 0.5, new ItemStack(Items.BREAD)).is(Items.BREAD), "bread is not dried");
		helper.assertTrue(hanging(helper, DryingRackBlock.Strip.FRESH) == 2, "two hang");
		for (int i = 0; i < 200 && hanging(helper, DryingRackBlock.Strip.FRESH) > 0; i++) {
			level.getBlockState(at).randomTick(level, at, level.getRandom());
		}
		helper.assertTrue(hanging(helper, DryingRackBlock.Strip.DRIED) == 2, "both are dry in the end");
		click(helper, hunter, Direction.NORTH, 0.5, new ItemStack(Items.CHICKEN));
		hunter.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		level.getBlockState(at).useWithoutItem(level, hunter, new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
		helper.assertTrue(hunter.getMainHandItem().is(strips) && hunter.getMainHandItem().getCount() == DryingRackBlock.STRIPS, "two strips a piece: " + hunter.getMainHandItem());
		List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(level.getBlockState(at), level, at, null);
		helper.assertTrue(drops.stream().filter(stack -> stack.is(strips)).mapToInt(ItemStack::getCount).sum() == 3, "a rack taken down gives a dry piece whole and a wet one half: " + drops);
		helper.assertTrue(!RustAnchorFood.spoils(new ItemStack(strips)), "and what is salted keeps in a Rust Anchor world");
		helper.succeed();
	}
}
