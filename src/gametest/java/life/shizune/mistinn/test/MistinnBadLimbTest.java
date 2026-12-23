package life.shizune.mistinn.test;

import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.IronLimbs;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.body.UsableBody;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.enemy.BreakFree;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.ParryService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** One rule for a bad limb: broken or dead it does the same, iron counts wherever a limb is asked for, and a hand that is gone is gone everywhere. */
public final class MistinnBadLimbTest {
	/** A leg is never better left to die than broken: either way one short roll, and with both only the dive. */
	@GameTest
	public void brokenIsNoWorseThanDead(final GameTestHelper helper) {
		ServerPlayer hunter = armed(helper);
		float far = RollService.rollSpeed(hunter, UsableBody.of(hunter));
		WoundService.inflict(hunter, BodyPart.LEFT_LEG, true, false);
		float broken = RollService.rollSpeed(hunter, UsableBody.of(hunter));
		RollService.Kind one = RollService.kind(hunter);
		WoundService.clearAll(hunter);
		BodyService.set(hunter, whole(hunter).with(BodyPart.LEFT_LEG, 0.0F));
		helper.assertTrue(one == RollService.Kind.ROLL && RollService.kind(hunter) == one, "one bad leg rolls, however it went bad");
		helper.assertTrue(broken < far && broken == RollService.rollSpeed(hunter, UsableBody.of(hunter)), "and as short: " + broken + " of " + far);
		WoundService.inflict(hunter, BodyPart.RIGHT_LEG, true, false);
		helper.assertTrue(RollService.kind(hunter) == RollService.Kind.DIVE, "one dead and one broken only dive");
		helper.succeed();
	}

	/** One arm gone, a hunter still opens a door, whatever is in hand; what that hand would have done, it does not. */
	@GameTest
	public void oneArmOpensDoors(final GameTestHelper helper) {
		BlockPos lever = new BlockPos(1, 1, 1);
		helper.setBlock(lever.below(), Blocks.STONE);
		helper.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
		ServerPlayer hunter = armed(helper);
		hunter.setAttached(LostLimbs.LOST, 1 << LostLimbs.arm(hunter.getMainArm().getOpposite()).ordinal());
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
		use(helper, hunter, InteractionHand.MAIN_HAND, lever);
		helper.assertTrue(helper.getBlockState(lever).getValue(LeverBlock.POWERED), "a bow in the one hand left is no hindrance");
		hunter.setAttached(LostLimbs.LOST, 1 << LostLimbs.arm(hunter.getMainArm()).ordinal());
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
		use(helper, hunter, InteractionHand.MAIN_HAND, lever);
		helper.assertFalse(helper.getBlockState(lever).getValue(LeverBlock.POWERED), "nor is the working arm being the one that is gone");
		use(helper, hunter, InteractionHand.MAIN_HAND, lever.below());
		helper.assertTrue(hunter.getMainHandItem().getCount() == 1, "but the hand that is gone sets nothing down");
		helper.succeed();
	}

	/** A downed hunter does not dig. */
	@GameTest
	public void theDownedDoNotDig(final GameTestHelper helper) {
		BlockPos dirt = new BlockPos(1, 1, 1);
		helper.setBlock(dirt, Blocks.DIRT);
		ServerPlayer hunter = armed(helper);
		DownService.knockDown(hunter);
		helper.assertTrue(DownService.isDown(hunter), "they are down");
		helper.assertFalse(hunter.gameMode.destroyBlock(helper.absolutePos(dirt)), "nothing is broken from there");
		helper.assertTrue(helper.getBlockState(dirt).is(Blocks.DIRT), "and the ground stays as it was");
		helper.succeed();
	}

	private static void use(final GameTestHelper helper, final ServerPlayer hunter, final InteractionHand hand, final BlockPos pos) {
		BlockPos at = helper.absolutePos(pos);
		hunter.gameMode.useItemOn(hunter, helper.getLevel(), hunter.getItemInHand(hand), hand, new BlockHitResult(Vec3.atCenterOf(at), Direction.EAST, at, false));
	}

	/** Two bad arms swing nothing hard, guard nothing and throw nothing off. */
	@GameTest
	public void badArmsGuardNothing(final GameTestHelper helper) {
		ServerPlayer hunter = armed(helper);
		WoundService.inflict(hunter, BodyPart.LEFT_ARM, true, false);
		helper.assertTrue(HeavyService.canLetGo(hunter, hunter.getMainHandItem()) && BreakFree.able(hunter) && ParryService.raise(hunter), "one good arm is enough");
		ServerPlayer worse = armed(helper);
		WoundService.inflict(worse, BodyPart.LEFT_ARM, true, false);
		WoundService.inflict(worse, BodyPart.RIGHT_ARM, true, false);
		helper.assertFalse(HeavyService.canLetGo(worse, worse.getMainHandItem()) || BreakFree.able(worse) || ParryService.raise(worse), "none is not");
		helper.succeed();
	}

	/** Two iron arms are arms: they throw a creature off as they strike. */
	@GameTest
	public void ironArmsThrowOff(final GameTestHelper helper) {
		ServerPlayer hunter = armed(helper);
		hunter.setAttached(LostLimbs.LOST, 1 << BodyPart.LEFT_ARM.ordinal() | 1 << BodyPart.RIGHT_ARM.ordinal());
		BodyService.set(hunter, whole(hunter));
		helper.assertFalse(BreakFree.able(hunter) || ParryService.raise(hunter), "with no hands there is nothing to do it with");
		IronLimbs.fit(hunter, BodyPart.LEFT_ARM);
		IronLimbs.fit(hunter, BodyPart.RIGHT_ARM);
		helper.assertTrue(BreakFree.able(hunter) && ParryService.raise(hunter), "with iron ones there is");
		helper.succeed();
	}

	/** Surgery takes two hands from the pouch and on a teammate, as it does held; pills take one. */
	@GameTest
	public void oneHandIsOneHandEverywhere(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		ServerPlayer friend = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.setAttached(LostLimbs.LOST, 1 << LostLimbs.arm(hunter.getMainArm().getOpposite()).ordinal());
		BodyService.set(hunter, whole(hunter).with(BodyPart.HEAD, 0.0F));
		BodyService.set(friend, whole(friend).with(BodyPart.HEAD, 0.0F));
		friend.snapTo(hunter.position());
		ItemStack kit = new ItemStack(MistinnItems.SURGERY_KIT);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, kit);
		helper.assertTrue(kit.getItem().interactLivingEntity(kit, hunter, friend, InteractionHand.MAIN_HAND) == InteractionResult.PASS && !TreatmentService.active(hunter),
			"a teammate is not operated on with one hand");
		hunter.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.assertFalse(fromPouch(hunter, new ItemStack(MistinnItems.SURGERY_KIT)), "nor the hunter, out of the pouch");
		helper.assertTrue(fromPouch(hunter, new ItemStack(MistinnItems.PAINKILLERS)), "but one hand opens a bottle");
		friend.setAttached(LostLimbs.LOST, 1 << BodyPart.LEFT_ARM.ordinal() | 1 << BodyPart.RIGHT_ARM.ordinal());
		friend.getFoodData().setFoodLevel(4);
		fromPouch(friend, new ItemStack(net.minecraft.world.item.Items.BREAD));
		helper.assertFalse(QuickUse.eating(friend), "and with none there is no eating");
		helper.succeed();
	}

	private static boolean fromPouch(final ServerPlayer hunter, final ItemStack stack) {
		GridInventory grid = GridInventory.EMPTY.with(Area.POCKETS, java.util.List.of(new Placed(0, 0, 0, false, stack)));
		GridService.set(hunter, grid);
		QuickUse.request(hunter, new QuickUse.Spot(Area.POCKETS, 0, 0, 0));
		return TreatmentService.active(hunter);
	}

	private static Body whole(final ServerPlayer hunter) {
		return Body.whole(BodyService.max(hunter));
	}

	private static ServerPlayer armed(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.ANCHOR_BLADE));
		return hunter;
	}
}
