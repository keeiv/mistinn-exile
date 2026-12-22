package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.body.Wounds;
import life.shizune.mistinn.medical.SurgeryKitItem;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What a hunter without a surgery kit can do for themselves: a strap comes off by hand once the blood has clotted, and
 * a splinted bone knits. The kit sees to the part about to be lost before anything else.
 */
public final class MistinnTreatmentTest {
	/** The strap holds until the wound has clotted, then comes off with both hands free, and the wound stays closed. */
	@GameTest(maxTicks = 40)
	public void strapByHand(final GameTestHelper helper) {
		ServerPlayer player = hunter(helper);
		long now = player.level().getGameTime();
		tie(player, BodyPart.LEFT_ARM, now - WoundService.CLOT_TICKS + 100);
		player.setShiftKeyDown(true);
		helper.assertTrue(reach(helper, player) == InteractionResult.PASS && tied(player, BodyPart.LEFT_ARM), "before the blood has clotted the strap stays on");

		tie(player, BodyPart.LEFT_ARM, now - WoundService.CLOT_TICKS - 10);
		tie(player, BodyPart.RIGHT_LEG, now - WoundService.CLOT_TICKS - 200);
		player.setShiftKeyDown(false);
		helper.assertTrue(reach(helper, player) == InteractionResult.PASS && tied(player, BodyPart.RIGHT_LEG), "a hunter on their feet is reaching for the block");
		player.setShiftKeyDown(true);
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
		helper.assertTrue(reach(helper, player) == InteractionResult.PASS && tied(player, BodyPart.RIGHT_LEG), "nor with a torch in one hand");
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		helper.assertTrue(reach(helper, player) != InteractionResult.PASS && !tied(player, BodyPart.RIGHT_LEG) && tied(player, BodyPart.LEFT_ARM), "the oldest strap comes off first");
		helper.assertTrue(reach(helper, player) != InteractionResult.PASS && !WoundService.get(player).any(), "then the other, and neither bleeds again");
		helper.assertTrue(reach(helper, player) == InteractionResult.PASS, "with no strap left, the hand is the block's again");
		helper.succeed();
	}

	/** Only a bone the splint still holds has knit. */
	@GameTest(maxTicks = 40)
	public void splintKnits(final GameTestHelper helper) {
		ServerPlayer player = hunter(helper);
		long now = player.level().getGameTime();
		WoundService.set(player, Wounds.NONE
			.with(BodyPart.LEFT_LEG, Wounds.Wound.NONE.fractured(true).splint(now + 600))
			.with(BodyPart.RIGHT_LEG, Wounds.Wound.NONE.fractured(true)));
		helper.assertTrue(WoundService.knit(player).equals(List.of(BodyPart.LEFT_LEG)), "the splinted leg has knit, and only that one");
		Wounds after = WoundService.get(player);
		helper.assertTrue(!after.get(BodyPart.LEFT_LEG).any() && after.get(BodyPart.RIGHT_LEG).fractured(), "splint and crack are gone from it: " + after);
		helper.succeed();
	}

	/** A leg bleeding out is seen to before an arm already lost, and one with time left is not. */
	@GameTest(maxTicks = 40)
	public void surgeryUrgentFirst(final GameTestHelper helper) {
		ServerPlayer player = hunter(helper);
		WoundService.set(player, Wounds.NONE.with(BodyPart.LEFT_LEG, Wounds.Wound.NONE.bleeding(true)));
		Body lost = BodyService.get(player).with(BodyPart.RIGHT_ARM, 0.0F);
		BodyService.set(player, lost.with(BodyPart.LEFT_LEG, SurgeryKitItem.URGENT - 5.0F));
		helper.assertTrue(SurgeryKitItem.next(player) == BodyPart.LEFT_LEG, "the leg about to go comes first: " + SurgeryKitItem.next(player));
		BodyService.set(player, lost.with(BodyPart.LEFT_LEG, SurgeryKitItem.URGENT + 5.0F));
		helper.assertTrue(SurgeryKitItem.next(player) == BodyPart.RIGHT_ARM, "with time left, the lost arm does: " + SurgeryKitItem.next(player));
		helper.succeed();
	}

	private static ServerPlayer hunter(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		BodyService.restoreAll(player);
		WoundService.clearAll(player);
		player.getInventory().clearContent();
		return player;
	}

	private static void tie(final ServerPlayer player, final BodyPart part, final long since) {
		WoundService.set(player, WoundService.get(player).with(part, Wounds.Wound.NONE.tourniquet(since)));
	}

	private static boolean tied(final ServerPlayer player, final BodyPart part) {
		return WoundService.get(player).get(part).tied();
	}

	/** The main hand reaches for a block, as the use key sends it. */
	private static InteractionResult reach(final GameTestHelper helper, final ServerPlayer player) {
		BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
		return UseBlockCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
	}
}
