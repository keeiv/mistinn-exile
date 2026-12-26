package life.shizune.mistinn.test;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowRescue;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.team.RescueService;
import life.shizune.mistinn.team.Respite;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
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
		helper.assertTrue(RescueService.startRescue(hunter, first, true), "the first is dragged");
		DownService.tick(first);
		helper.assertFalse(RescueService.startRescue(hunter, second, false), "dragging one leaves no hand to rescue another");
		helper.assertTrue(slow(hunter) && DownService.get(second).rescuer() < 0, "the first still weighs on the hunter");
		helper.assertTrue(RescueService.startRescue(hunter, first, false), "kneeling by the same hunter still works");
		helper.assertTrue(!slow(hunter) && DownService.get(first).progress() > 0, "the work already done stays");
		RescueService.letGo(hunter);
		helper.assertTrue(RescueService.startRescue(hunter, second, true), "after letting go the second can be helped");
		DownService.revive(second, null);
		helper.assertFalse(slow(hunter), "even if the second got up without the rescuer");
		DownService.revive(first, null);
		helper.succeed();
	}

	/** A rescue broken off fades at the pace it was gained, and whoever takes it up goes on from what is left. */
	@GameTest
	public void keptForTheNextPair(final GameTestHelper helper) {
		ServerPlayer casualty = beside(helper, 0.0);
		ServerPlayer first = beside(helper, 1.0);
		ServerPlayer second = beside(helper, -1.0);
		DownService.knockDown(casualty);
		helper.assertTrue(RescueService.startRescue(first, casualty, false), "the first kneels");
		tick(casualty, 100);
		helper.assertTrue(DownService.get(casualty).progress() == 100, "half done: " + DownService.get(casualty).progress());
		int left = DownService.get(casualty).left();
		RescueService.letGo(first);
		tick(casualty, 20);
		helper.assertTrue(DownService.get(casualty).progress() == 80, "a second without hands loses a second of it: " + DownService.get(casualty).progress());
		helper.assertTrue(DownService.get(casualty).left() == left - 20, "and the time runs again: " + DownService.get(casualty).left());
		helper.assertTrue(RescueService.startRescue(second, casualty, false), "another takes over");
		tick(casualty, RescueService.RESCUE_TICKS - 81);
		helper.assertTrue(DownService.isDown(casualty), "not a tick early");
		tick(casualty, 1);
		helper.assertFalse(DownService.isDown(casualty), "and up after what was left");

		DownService.knockDown(casualty);
		tick(casualty, 5);
		helper.assertTrue(DownService.get(casualty).progress() == 0, "a new fall starts from nothing, and never below it");
		DownService.revive(casualty, null);
		helper.succeed();
	}

	private static void tick(final ServerPlayer casualty, final int ticks) {
		for (int i = 0; i < ticks; i++) {
			DownService.tick(casualty);
		}
	}

	@GameTest
	public void leavingDoesNotWeighTheRescuerDown(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		ServerPlayer mate = beside(helper, 1.5);
		DownService.knockDown(mate);
		helper.assertTrue(RescueService.startRescue(hunter, mate, true) && slow(hunter), "the body slows the hunter");
		helper.getLevel().getServer().getPlayerList().remove(mate);
		helper.assertFalse(slow(hunter), "the body has left the world");
		helper.succeed();
	}

	/** One who dies where they lie, of what nobody can lift them from, leaves their rescuer's hands; one who lives through it is let up. */
	@GameTest
	public void endedInTheirHands(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		ServerPlayer mate = beside(helper, 1.5);
		DownService.knockDown(mate);
		helper.assertTrue(RescueService.startRescue(hunter, mate, true) && slow(hunter), "the body slows the hunter");
		mate.hurtServer(helper.getLevel(), mate.damageSources().fellOutOfWorld(), 0.5F);
		helper.assertTrue(mate.isAlive() && !DownService.isDown(mate), "the first touch of the void takes them off the ground, still alive");
		helper.assertFalse(slow(hunter), "nobody hangs on the hunter any more");
		helper.assertFalse(mate.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(Mistinn.id("downed_hold")), "and nothing holds the other still");

		DownService.knockDown(mate);
		helper.assertTrue(RescueService.startRescue(hunter, mate, true) && slow(hunter), "taken hold of again");
		mate.hurtServer(helper.getLevel(), mate.damageSources().genericKill(), 1.0E5F);
		helper.assertTrue(!mate.isAlive() && !slow(hunter), "the dead do not weigh on them either");
		helper.succeed();
	}

	@GameTest
	public void aWallInTheWay(final GameTestHelper helper) {
		ServerPlayer hunter = beside(helper, 0.0);
		ServerPlayer mate = beside(helper, 2.0);
		DownService.knockDown(mate);
		helper.assertTrue(RescueService.startRescue(hunter, mate, true), "close enough to take hold");
		for (int y = 0; y < 3; y++) {
			helper.getLevel().setBlock(hunter.blockPosition().offset(1, y, 0), Blocks.STONE.defaultBlockState(), 2);
		}
		DownService.tick(mate);
		helper.assertTrue(!slow(hunter) && DownService.get(mate).rescuer() < 0, "the wall separates them");
		helper.assertFalse(RescueService.startRescue(hunter, mate, false), "a hand cannot reach through solid stone");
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
		helper.assertTrue(RescueService.startRescue(hunter, first, true), "dragging the nearer hunter");
		helper.assertFalse(SkytowRescue.haul(hunter, second.getId()), "the same hands cannot pull two bodies");
		helper.assertTrue(Skytow.of(hunter).ready() == 2, "the bug is still at home");
		RescueService.letGo(hunter);
		helper.assertTrue(SkytowRescue.haul(hunter, second.getId()), "free to haul the other now");
		helper.assertFalse(RescueService.startRescue(hunter, first, false), "the hands are on the line now");
		second.setPos(hunter.getX() - 2.0, hunter.getY(), hunter.getZ());
		helper.assertTrue(RescueService.startRescue(hunter, second, false), "within reach, hands take over from the line");
		SkytowRescue.tick(helper.getLevel().getServer());
		helper.assertFalse(SkytowRescue.hauled(second), "the line is slack");
		DownService.revive(first, null);
		DownService.revive(second, hunter);
		helper.succeed();
	}

	/** One just lifted is let be until they strike, or for three seconds. */
	@GameTest(maxTicks = 100)
	public void letBeOnTheWayUp(final GameTestHelper helper) {
		ServerPlayer patient = beside(helper, 0.0);
		ServerPlayer fighter = beside(helper, 1.5);
		Husk husk = helper.spawn(EntityTypes.HUSK, new BlockPos(1, 2, 4));
		husk.setNoAi(true);
		helper.assertTrue(husk.canAttack(patient) && husk.canAttack(fighter), "prey, on their feet");
		for (ServerPlayer hunter : new ServerPlayer[] {patient, fighter}) {
			DownService.knockDown(hunter);
			helper.assertFalse(husk.canAttack(hunter), "none on the ground");
			DownService.revive(hunter, null);
			helper.assertFalse(husk.canAttack(hunter), "nor straight after");
		}
		husk.hurtServer(helper.getLevel(), fighter.damageSources().playerAttack(fighter), 1.0F);
		helper.assertTrue(husk.canAttack(fighter), "one who strikes is prey again");
		helper.assertFalse(husk.canAttack(patient), "and one who does not still has their breath");
		helper.runAfterDelay(Respite.TICKS + 1, () -> {
			helper.assertTrue(husk.canAttack(patient), "until it runs out");
			helper.succeed();
		});
	}

	private static boolean slow(final ServerPlayer hunter) {
		return hunter.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(Mistinn.id("dragging"));
	}

	private static ServerPlayer beside(final GameTestHelper helper, final double dx) {
		ServerPlayer player = MockHunter.in(helper, GameType.SURVIVAL);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		Vec3 feet = helper.absoluteVec(new Vec3(2.5, 2.0, 1.5));
		player.snapTo(feet.x + dx, feet.y, feet.z, 0.0F, 0.0F);
		return player;
	}
}
