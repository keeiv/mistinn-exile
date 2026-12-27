package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.gear.StandGear;
import life.shizune.mistinn.gear.StandGear.Place;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.gear.Gear;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** What an armour stand wears beside its armour: put on with a click, taken off where it is, and let go of when the stand breaks. */
public final class MistinnStandGearTest {
	private static final Vec3 FACE = new Vec3(0.0, 1.8, 0.0);
	private static final Vec3 CHEST = new Vec3(0.0, 1.2, 0.0);

	private static ArmorStand stand(final GameTestHelper helper) {
		ArmorStand stand = helper.spawn(EntityTypes.ARMOR_STAND, new BlockPos(2, 2, 2));
		// it looks toward +z
		stand.setYRot(0.0F);
		return stand;
	}

	private static ServerPlayer hunter(final GameTestHelper helper, final ArmorStand stand, final double toward) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		// whatever a new hunter is given is in the hand
		hunter.getInventory().clearContent();
		hunter.snapTo(stand.getX(), stand.getY(), stand.getZ() + toward, 0.0F, 0.0F);
		return hunter;
	}

	private static Item face(final Gear.Face face) {
		return MistinnItems.MASKS.stream().filter(mask -> GridInventory.faceOf(new ItemStack(mask)) == face).findFirst().orElseThrow();
	}

	private static InteractionResult click(final ServerPlayer hunter, final ArmorStand stand, final Vec3 at) {
		return StandGear.use(hunter, stand, InteractionHand.MAIN_HAND, at);
	}

	private static ItemStack on(final ArmorStand stand, final Place place) {
		return stand.getAttachedOrElse(StandGear.WORN, StandGear.NONE).at(place);
	}

	@GameTest(maxTicks = 20)
	public void eachPieceGoesOnAndComesOffWhereItIs(final GameTestHelper helper) {
		ArmorStand stand = stand(helper);
		ServerPlayer hunter = hunter(helper, stand, 2.0);
		List<Item> kit = List.of(MistinnItems.RIGS.get(3), MistinnItems.BACKPACKS.get(3), face(Gear.Face.UPPER), MistinnItems.MOUTH_PLATE);
		for (Item piece : kit) {
			hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(piece));
			helper.assertTrue(click(hunter, stand, CHEST) == InteractionResult.SUCCESS_SERVER, "put on: " + piece);
			helper.assertTrue(hunter.getMainHandItem().isEmpty(), "out of the hand: " + piece);
		}
		StandGear.Look look = stand.getAttachedOrElse(StandGear.LOOK, StandGear.Look.NONE);
		helper.assertTrue(look.rig() == 3 && look.backpack() == 3 && look.mask() >= 0 && look.mouth() == life.shizune.mistinn.gear.MouthPlate.WORN, "all four are seen: " + look);
		// from in front an empty hand takes the rig, from behind the pack
		click(hunter, stand, CHEST);
		helper.assertTrue(hunter.getMainHandItem().is(kit.get(0)) && on(stand, Place.RIG).isEmpty(), "the rig comes off in front");
		hunter.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		StandGear.wear(stand, new StandGear(on(stand, Place.MASK), on(stand, Place.MOUTH), new ItemStack(kit.get(0)), on(stand, Place.BACKPACK)));
		ServerPlayer behind = hunter(helper, stand, -2.0);
		click(behind, stand, CHEST);
		helper.assertTrue(behind.getMainHandItem().is(kit.get(1)) && on(stand, Place.BACKPACK).isEmpty(), "the pack comes off behind");
		// the face is under the helmet
		stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		helper.assertTrue(click(hunter, stand, FACE) == InteractionResult.PASS, "the helmet comes off first");
		stand.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
		click(hunter, stand, FACE);
		helper.assertTrue(hunter.getMainHandItem().is(kit.get(2)), "then the mask");
		hunter.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		click(hunter, stand, FACE);
		helper.assertTrue(hunter.getMainHandItem().is(kit.get(3)), "then the mouth plate");
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		helper.assertTrue(click(hunter, stand, CHEST) == InteractionResult.PASS, "a stick is nothing to it");
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void aWholeMaskNeedsTheWholeFace(final GameTestHelper helper) {
		ArmorStand stand = stand(helper);
		ServerPlayer hunter = hunter(helper, stand, 2.0);
		StandGear.wear(stand, new StandGear(ItemStack.EMPTY, new ItemStack(MistinnItems.MOUTH_PLATE), ItemStack.EMPTY, ItemStack.EMPTY));
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(face(Gear.Face.FULL)));
		helper.assertTrue(click(hunter, stand, FACE) == InteractionResult.FAIL && on(stand, Place.MASK).isEmpty(), "not over a mouth plate");
		StandGear.wear(stand, new StandGear(new ItemStack(face(Gear.Face.FULL)), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY));
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.MOUTH_PLATE));
		helper.assertTrue(click(hunter, stand, FACE) == InteractionResult.FAIL && on(stand, Place.MOUTH).isEmpty(), "no mouth plate under one");
		// one whole mask for another is a plain change
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(face(Gear.Face.UPPER)));
		click(hunter, stand, FACE);
		helper.assertTrue(hunter.getMainHandItem().is(face(Gear.Face.FULL)) && on(stand, Place.MASK).is(face(Gear.Face.UPPER)), "changed hand for face");
		helper.succeed();
	}

	/** Broken with a blow, it drops every piece once, and nothing is left on it. */
	@GameTest(maxTicks = 40)
	public void aBrokenStandLetsGo(final GameTestHelper helper) {
		ArmorStand stand = stand(helper);
		ServerLevel level = helper.getLevel();
		List<Item> kit = List.of(face(Gear.Face.UPPER), MistinnItems.MOUTH_PLATE, MistinnItems.RIGS.get(2), MistinnItems.BACKPACKS.get(2));
		StandGear.wear(stand, new StandGear(new ItemStack(kit.get(0)), new ItemStack(kit.get(1)), new ItemStack(kit.get(2)), new ItemStack(kit.get(3))));
		stand.hurtServer(level, level.damageSources().explosion(null, null), 10.0F);
		helper.runAfterDelay(2, () -> {
			List<Item> fell = new ArrayList<>();
			helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).forEach(stack -> fell.add(stack.getItem()));
			helper.assertTrue(kit.stream().allMatch(piece -> fell.stream().filter(piece::equals).count() == 1), "each piece falls once: " + fell);
			helper.assertTrue(stand.getAttached(StandGear.WORN) == null, "nothing is left on it");
			helper.succeed();
		});
	}
}
