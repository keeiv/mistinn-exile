package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.wendrake.Errand;
import life.shizune.mistinn.wendrake.Keeping;
import life.shizune.mistinn.wendrake.Wendrake;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What a wendrake does when its hunter dies, from the blow to the moment it stands before them again, and by whatever way it has to come. */
public final class MistinnWendrakeBackTest {
	/** One who has just come into the world takes no harm for so long. */
	private static final int UNHURT = 70;

	/** Dead as a hunter is, they get up again, and are at {@code wakes} as soon as the game has done with them. Returns who they are from then on. */
	private static ServerPlayer rises(final GameTestHelper helper, final ServerPlayer hunter, final ServerLevel level, final Vec3 wakes) {
		helper.assertTrue(hunter.isDeadOrDying(), "they are dead");
		ServerPlayer again = hunter.level().getServer().getPlayerList().respawn(hunter, false, Entity.RemovalReason.KILLED);
		// as the connection does when it is asked to
		again.connection.player = again;
		again.connection.resetPosition();
		for (int i = 1; i <= 8; i++) {
			helper.runAfterDelay(i, () -> again.teleportTo(level, wakes.x, wakes.y, wakes.z, Set.of(), 0.0F, 0.0F, true));
		}
		return again;
	}

	/** The whole of it, over open ground: it stays by the place a while, and then it comes on its own feet. */
	private static void comes(final GameTestHelper helper, final int lane, final boolean ridden) {
		Vec3 at = MistinnWendrakeTest.flat(helper, lane).add(60.0, 0.0, 0.0);
		ServerLevel level = helper.getLevel();
		ServerPlayer hunter = MistinnWendrakeTest.hunter(helper, at);
		Wendrake self = MistinnWendrakeTest.own(helper, hunter, ridden ? at.add(3.0, 0.0, 10.0) : at.add(0.0, 0.0, 6.0));
		ServerPlayer[] now = {hunter};
		Vec3[] fell = {at};
		double[] leap = {0.0};
		Vec3[] last = {self.position()};
		helper.onEachTick(() -> {
			leap[0] = Math.max(leap[0], self.position().subtract(last[0]).horizontalDistance());
			last[0] = self.position();
		});
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(self.tickCount > 25 && hunter.tickCount > UNHURT, "the ground there is awake"))
			.thenExecute(() -> {
				if (ridden) {
					hunter.startRiding(self, true, true);
					helper.assertTrue(hunter.getVehicle() == self, "they are in the saddle");
				}
				hunter.kill(level);
				// from the saddle that is where it had got to with them, not where they first stood
				fell[0] = hunter.position();
			})
			.thenExecuteAfter(30, () -> {
				helper.assertTrue(!self.isVehicle() && !self.isComing() && self.isAlive(), "it is still there, and waits for them to get up");
				now[0] = rises(helper, hunter, level, at.add(-130.0, 0.0, 0.0));
			})
			.thenExecuteAfter(12, () -> {
				helper.assertTrue(now[0] != hunter && Keeping.of(now[0]) != null && Keeping.of(now[0]).coming(), "it is still theirs, and is coming to them");
				helper.assertTrue(self.isComing(), "and knows it");
				helper.assertValueEqual(self.stageName(), "WATCH", "what it does first");
			})
			.thenExecuteAfter(700, () -> helper.assertTrue(self.distanceToSqr(fell[0]) < 16.0, "it stays by the place they fell: " + self.position().subtract(fell[0])))
			.thenWaitUntil(() -> helper.assertTrue(!self.isComing() && self.distanceTo(now[0]) < 12.0F, "it comes the whole way: " + self.stageName() + " " + self.distanceTo(now[0])))
			.thenExecute(() -> {
				helper.assertTrue(leap[0] < 2.0, "a step at a time: " + leap[0]);
				helper.assertTrue(AchievementService.has(now[0], AchievementService.WENDRAKE_RETURNED), "and it is remembered");
				MistinnWendrakeTest.gone(now[0], self);
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 3600)
	public void itComesBackToOneWhoDiedAfoot(final GameTestHelper helper) {
		comes(helper, 10, false);
	}

	@GameTest(maxTicks = 3600)
	public void itComesBackToOneWhoDiedInTheSaddle(final GameTestHelper helper) {
		comes(helper, 11, true);
	}

	/** In real country, where the ground goes to sleep behind the one who died: nothing but its own coming keeps it awake. */
	@GameTest(maxTicks = 9000)
	public void itComesBackOverGroundNobodyIsOn(final GameTestHelper helper) {
		ServerLevel wild = MistinnWendrakeWayTest.wild(helper);
		ServerPlayer hunter = MistinnWendrakeWayTest.hunter(wild, 500, -18000);
		Wendrake self = MistinnWendrakeWayTest.left(wild, hunter, 497, -18000);
		BlockPos wakes = MistinnWendrakeWayTest.ground(wild, 0, -18000);
		BlockPos fell = hunter.blockPosition();
		MockHunter.force(wild, fell, 48, true);
		ServerPlayer[] now = {hunter};
		helper.onEachTick(() -> MistinnWendrakeWayTest.fair(wild));
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(self.tickCount > 25 && hunter.tickCount > UNHURT, "the ground there is awake"))
			.thenExecute(() -> {
				wild.dimensionType().defaultClock().ifPresent(clock -> wild.clockManager().setTotalTicks(clock, 240000L));
				hunter.kill(wild);
			})
			.thenExecuteAfter(30, () -> {
				now[0] = rises(helper, hunter, wild, Vec3.atBottomCenterOf(wakes));
				MockHunter.force(wild, fell, 48, false);
			})
			.thenExecuteAfter(200, () -> {
				Wendrake own = Keeping.find(now[0]);
				helper.assertTrue(own != null && own.isComing() && own.stageName().equals("WATCH") && own.getX() > 440.0, "it is by the place they fell: " + MistinnWendrakeWayTest.about(now[0]));
			})
			.thenWaitUntil(() -> helper.assertTrue(!Keeping.of(now[0]).coming(), "it comes to them: " + MistinnWendrakeWayTest.about(now[0])))
			.thenExecute(() -> {
				Wendrake own = Keeping.find(now[0]);
				helper.assertTrue(own != null && own.distanceTo(now[0]) < 48.0F, "it is with them");
				MistinnWendrakeTest.gone(now[0], own);
			})
			.thenSucceed();
	}

	/** Through a door with them, and they die on the far side of it: it goes back out by the same door. */
	@GameTest(maxTicks = 4200)
	public void itComesBackThroughTheDoor(final GameTestHelper helper) {
		Vec3 at = MistinnWendrakeTest.flat(helper, 12);
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		Vec3 out = new Vec3(at.x, 4.0, at.z);
		MockHunter.hold(nether, BlockPos.containing(out), 96);
		ServerPlayer hunter = MistinnWendrakeTest.hunter(helper, at);
		Wendrake self = MistinnWendrakeTest.own(helper, hunter, at.add(0.0, 0.0, 2.0));
		ServerPlayer[] now = {hunter};
		int[] steps = {0};
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(self.tickCount > 25 && hunter.tickCount > UNHURT, "the ground there is awake"))
			.thenExecute(() -> {
				hunter.startRiding(self, true, true);
				self.teleportTo(nether, out.x, out.y, out.z, Set.of(), 0.0F, 0.0F, false);
			})
			.thenExecuteAfter(30, () -> {
				helper.assertTrue(Keeping.find(hunter) != null && Keeping.find(hunter).level() == nether && hunter.level() == nether, "they went through together");
				hunter.hasChangedDimension();
				hunter.stopRiding();
			})
			.thenExecuteFor(120, () -> {
				// a way of some sixty blocks from the door, walked together
				if (++steps[0] % 20 == 0) {
					Vec3 on = out.add(steps[0] / 2.0, 0.0, 0.0);
					Keeping.find(hunter).snapTo(on.x, on.y, on.z, 0.0F, 0.0F);
					hunter.teleportTo(nether, on.x, on.y, on.z + 2.0, Set.of(), 0.0F, 0.0F, true);
				}
			})
			.thenExecute(() -> hunter.kill(nether))
			.thenExecuteAfter(30, () -> now[0] = rises(helper, hunter, helper.getLevel(), at.add(-70.0, 0.0, 0.0)))
			.thenExecuteAfter(12, () -> {
				Wendrake own = Keeping.find(now[0]);
				helper.assertTrue(own != null && own.level() == nether && own.isComing(), "it sets out from the far side");
				helper.assertValueEqual(own.stageName(), "WATCH", "what it does first");
			})
			.thenWaitUntil(() -> {
				Wendrake own = Keeping.find(now[0]);
				helper.assertTrue(own != null && own.level() == helper.getLevel(), "it comes out by the door: " + MistinnWendrakeWayTest.about(now[0]));
				helper.assertTrue(own.position().subtract(at).horizontalDistance() < 24.0, "by the one they went in by: " + own.position().subtract(at));
			})
			.thenWaitUntil(() -> helper.assertTrue(!Keeping.of(now[0]).coming() && Keeping.find(now[0]).distanceTo(now[0]) < 12.0F, "and to them: " + MistinnWendrakeWayTest.about(now[0])))
			.thenExecute(() -> MistinnWendrakeTest.gone(now[0], Keeping.find(now[0])))
			.thenSucceed();
	}

	/** With the reins down it may go off a height with them on its back: it comes down on its wings, and nobody is hurt. */
	@GameTest(maxTicks = 700)
	public void nobodyIsHurtOffAHeight(final GameTestHelper helper) {
		Vec3 at = MistinnWendrakeTest.flat(helper, 13);
		ServerLevel level = helper.getLevel();
		BlockPos rock = BlockPos.containing(at).above(17);
		plate(level, rock, Blocks.STONE.defaultBlockState());
		ServerPlayer hunter = MistinnWendrakeTest.hunter(helper, at.add(0.0, 18.0, 0.0));
		Wendrake self = MistinnWendrakeTest.own(helper, hunter, at.add(0.0, 18.0, 2.0));
		boolean[] winged = {false};
		helper.onEachTick(() -> winged[0] |= self.isGliding());
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(self.tickCount > 25 && hunter.tickCount > UNHURT, "the ground there is awake"))
			.thenExecute(() -> {
				hunter.startRiding(self, true, true);
				helper.assertTrue(Errand.marked(hunter, BlockPos.containing(at).east(50)), "it goes where they mark");
			})
			.thenExecuteAfter(2, () -> helper.assertTrue(self.isLoose(), "by itself"))
			.thenWaitUntil(() -> helper.assertTrue(!self.isLoose(), "and is there: " + self.position().subtract(at)))
			.thenExecute(() -> {
				helper.assertTrue(self.position().subtract(at).horizontalDistance() > 44.0 && hunter.getVehicle() == self, "with them: " + self.position().subtract(at));
				helper.assertTrue(winged[0], "it came down on its wings");
				helper.assertValueEqual(self.getHealth(), self.getMaxHealth(), "its health");
				helper.assertValueEqual(hunter.getHealth(), hunter.getMaxHealth(), "and theirs");
				plate(level, rock, Blocks.AIR.defaultBlockState());
				hunter.stopRiding();
				MistinnWendrakeTest.gone(hunter, self);
			})
			.thenSucceed();
	}

	private static void plate(final ServerLevel level, final BlockPos middle, final BlockState of) {
		BlockPos.betweenClosed(middle.offset(-5, 0, -5), middle.offset(5, 0, 5)).forEach(p -> level.setBlockAndUpdate(p, of));
	}
}
