package life.shizune.mistinn.test;

import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.IronLimbs;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.medical.IronLimbItem;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.tier.Tier;
import life.shizune.mistinn.tier.Tiers;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** An iron limb gives back what a lost one took, a little worse, and never the health. */
public final class MistinnIronLimbTest {
	private static final int LEGS = 1 << BodyPart.LEFT_LEG.ordinal() | 1 << BodyPart.RIGHT_LEG.ordinal();
	private static final int ARMS = 1 << BodyPart.LEFT_ARM.ordinal() | 1 << BodyPart.RIGHT_ARM.ordinal();

	@GameTest
	public void ironLegsCarryTheHunter(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		double jump = player.getAttributeValue(Attributes.JUMP_STRENGTH);
		double pace = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
		maim(player, LEGS);
		helper.assertTrue(LostLimbs.legs(player) == 2 && RollService.kind(player) == RollService.Kind.DIVE, "with both legs lost there is no roll");
		strap(player);
		helper.assertTrue(LostLimbs.legs(player) == 1 && IronLimbs.fitted(player, BodyPart.LEFT_LEG), "the first goes on the left leg: " + LostLimbs.missing(player));
		strap(player);
		helper.assertTrue(LostLimbs.legs(player) == 0 && RollService.kind(player) == RollService.Kind.ROLL, "on two iron legs the hunter rolls");
		double jumps = player.getAttributeValue(Attributes.JUMP_STRENGTH) / jump;
		double runs = player.getAttributeValue(Attributes.MOVEMENT_SPEED) / pace;
		helper.assertTrue(jumps > 0.75 && jumps < 0.85 && runs > 0.75 && runs < 0.85, "a tenth slower for each: " + jumps + ", " + runs);
		helper.assertTrue(BodyService.get(player).get(BodyPart.LEFT_LEG) == 0.0F, "and the leg has no health in it");
		helper.assertTrue(item().refusal(player, ItemStack.EMPTY) != null, "a third has nowhere to go");
		helper.succeed();
	}

	@GameTest
	public void ironArmsHoldAndStrike(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		maim(player, ARMS);
		ItemStack limb = new ItemStack(MistinnItems.IRON_LIMB);
		player.setItemInHand(InteractionHand.MAIN_HAND, limb);
		helper.assertFalse(LostLimbs.refuses(player, InteractionHand.MAIN_HAND), "one with no hands left can still put an iron one on");
		strap(player);
		helper.assertTrue(!LostLimbs.handLost(player, InteractionHand.MAIN_HAND) && LostLimbs.handLost(player, InteractionHand.OFF_HAND), "the working arm comes first");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.BOW));
		helper.assertTrue(LostLimbs.refuses(player, InteractionHand.MAIN_HAND), "a bow still wants the other");
		strap(player);
		helper.assertFalse(LostLimbs.refuses(player, InteractionHand.MAIN_HAND), "and has it");
		helper.succeed();
	}

	@GameTest
	public void itIsWorthMoreThanIron(final GameTestHelper helper) {
		Tier tier = Tiers.of(new ItemStack(MistinnItems.IRON_LIMB));
		helper.assertTrue(tier == Tier.III, "a limb is no piece of iron gear, whatever its id: " + tier);
		helper.succeed();
	}

	@GameTest
	public void nothingToFitOnAWholeBody(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		helper.assertTrue(item().refusal(player, ItemStack.EMPTY) != null, "a whole hunter has no use for one");
		IronLimbs.fit(player, BodyPart.LEFT_ARM);
		helper.assertTrue(IronLimbs.mask(player) == 0, "and cannot be given one");
		helper.succeed();
	}

	private static IronLimbItem item() {
		return (IronLimbItem) MistinnItems.IRON_LIMB;
	}

	private static void maim(final ServerPlayer player, final int limbs) {
		player.setAttached(LostLimbs.LOST, limbs);
		BodyService.set(player, Body.whole(BodyService.max(player)));
		BodyService.applyPenalties(player, BodyService.get(player));
	}

	private static void strap(final ServerPlayer player) {
		item().finish(player, new ItemStack(MistinnItems.IRON_LIMB), InteractionHand.MAIN_HAND);
	}
}
