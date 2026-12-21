package life.shizune.mistinn.test;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowRescue;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Rescues in a crowd: one pair of hands, no reaching through walls and no weight left once the body is gone. */
public final class MistinnRescueTest {
	@GameTest
	public void onePairOfHands(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		ServerPlayer first = beside(helper, 1.5);
		ServerPlayer second = beside(helper, -1.5);
		DownService.knockDown(first);
		DownService.knockDown(second);
		helper.assertTrue(DownService.startRescue(hunter, first, true), "the first is dragged");
		DownService.tick(first);
		helper.assertFalse(DownService.startRescue(hunter, second, false), "dragging one leaves no hand to rescue another");
		helper.assertTrue(slow(hunter) && DownService.get(second).rescuer() < 0, "the first still weighs on the hunter");
		helper.assertTrue(DownService.startRescue(hunter, first, false), "kneeling by the same hunter still works");
		helper.assertTrue(!slow(hunter) && DownService.get(first).progress() > 0, "the work already done stays");
		DownService.letGo(hunter);
		helper.assertTrue(DownService.startRescue(hunter, second, true), "after letting go the second can be helped");
		DownService.revive(second, null);
		helper.assertFalse(slow(hunter), "even if the second got up without the rescuer");
		DownService.revive(first, null);
		helper.succeed();
	}

	@GameTest
	public void leavingDoesNotWeighTheRescuerDown(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		ServerPlayer mate = beside(helper, 1.5);
		DownService.knockDown(mate);
		helper.assertTrue(DownService.startRescue(hunter, mate, true) && slow(hunter), "the body slows the hunter");
		helper.getLevel().getServer().getPlayerList().remove(mate);
		helper.assertFalse(slow(hunter), "the body has left the world");
		helper.succeed();
	}

	@GameTest
	public void aWallInTheWay(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		ServerPlayer mate = beside(helper, 2.0);
		DownService.knockDown(mate);
		helper.assertTrue(DownService.startRescue(hunter, mate, true), "close enough to take hold");
		for (int y = 0; y < 3; y++) {
			helper.getLevel().setBlock(hunter.blockPosition().offset(1, y, 0), Blocks.STONE.defaultBlockState(), 2);
		}
		DownService.tick(mate);
		helper.assertTrue(!slow(hunter) && DownService.get(mate).rescuer() < 0, "the wall separates them");
		helper.assertFalse(DownService.startRescue(hunter, mate, false), "a hand cannot reach through solid stone");
		DownService.revive(mate, null);
		helper.succeed();
	}

	@GameTest
	public void fromTheLineToTheHands(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		ServerPlayer first = beside(helper, 1.0);
		ServerPlayer second = beside(helper, 5.0);
		hunter.getInventory().add(new ItemStack(MistinnItems.SKYTOW_CASE));
		SkytowService.keepNow(hunter);
		DownService.knockDown(first);
		DownService.knockDown(second);
		helper.assertTrue(DownService.startRescue(hunter, first, true), "dragging the nearer hunter");
		helper.assertFalse(SkytowRescue.haul(hunter, second.getId()), "the same hands cannot pull two bodies");
		helper.assertTrue(Skytow.of(hunter).ready() == 2, "the bug is still at home");
		DownService.letGo(hunter);
		helper.assertTrue(SkytowRescue.haul(hunter, second.getId()), "free to haul the other now");
		helper.assertFalse(DownService.startRescue(hunter, first, false), "the hands are on the line now");
		second.setPos(hunter.getX() - 2.0, hunter.getY(), hunter.getZ());
		helper.assertTrue(DownService.startRescue(hunter, second, false), "within reach, hands take over from the line");
		SkytowRescue.tick(helper.getLevel().getServer());
		helper.assertFalse(SkytowRescue.hauled(second), "the line is slack");
		DownService.revive(first, null);
		DownService.revive(second, hunter);
		helper.succeed();
	}

	private static boolean slow(final ServerPlayer hunter) {
		return hunter.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(Mistinn.id("dragging"));
	}

	private static ServerPlayer beside(final GameTestHelper helper, final double dx) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 feet = helper.absoluteVec(new Vec3(2.5, 2.0, 1.5));
		player.snapTo(feet.x + dx, feet.y, feet.z, 0.0F, 0.0F);
		return player;
	}
}
