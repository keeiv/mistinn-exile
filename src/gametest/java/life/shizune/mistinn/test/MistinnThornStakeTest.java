package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.thorn.ThornHand;
import life.shizune.mistinn.thorn.ThornMove;
import life.shizune.mistinn.thorn.ThornQuarter;
import life.shizune.mistinn.thorn.ThornStake;
import life.shizune.mistinn.thorn.Thorncrown;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The thorns the thorncrown leaves in the ground: what they do to whoever is about, and what can be done about them. */
public final class MistinnThornStakeTest {
	private static final int SETTLES = 70;

	private static BlockPos ground(final ServerLevel level, final int nth) {
		BlockPos middle = new BlockPos(-800 + 160 * nth, 200, -18000);
		MockHunter.force(level, middle, 48, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-40, -1, -40), middle.offset(40, -1, 40))) {
			level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
		}
		level.getEntitiesOfClass(Mob.class, new AABB(middle).inflate(70.0)).forEach(Mob::discard);
		return middle;
	}

	/** One that has nobody to mind: it stands where it is and does what it is told. */
	private static Thorncrown beast(final ServerLevel level, final BlockPos middle) {
		Thorncrown crown = HuntEntities.THORNCROWN.create(level, EntitySpawnReason.COMMAND);
		crown.commission(List.of());
		crown.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(crown);
		return crown;
	}

	private static ServerPlayer hunter(final ServerLevel level, final BlockPos middle, final double x, final double z) {
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		hunter.teleportTo(level, middle.getX() + 0.5 + x, middle.getY(), middle.getZ() + 0.5 + z, Set.of(), 180.0F, 0.0F, true);
		return hunter;
	}

	private static void over(final ServerLevel level, final Thorncrown crown, final ServerPlayer hunter) {
		ThornHand.stakes(crown).forEach(ThornStake::discard);
		crown.discard();
		level.getServer().getPlayerList().remove(hunter);
	}

	/** It is in a hunter's way, a hunter can cut it down, and nothing else can. */
	@GameTest(maxTicks = 200)
	public void oneIsInTheWayUntilItIsCutDown(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ground(level, 0);
		Thorncrown crown = beast(level, middle);
		ServerPlayer hunter = hunter(level, middle, 0.0, 30.0);
		helper.runAfterDelay(SETTLES, () -> {
			Vec3 at = Vec3.atBottomCenterOf(middle.offset(0, 0, 26));
			helper.assertTrue(ThornHand.sets(crown, at, false) && ThornHand.sets(crown, at.add(4.0, 0.0, 0.0), true), "it sets none");
			helper.runAfterDelay(4, () -> {
				List<ThornStake> all = ThornHand.stakes(crown);
				helper.assertTrue(all.size() == 2, all.size() + " stand");
				ThornStake pale = all.getFirst().black() ? all.getLast() : all.getFirst();
				ThornStake black = all.getFirst().black() ? all.getFirst() : all.getLast();
				helper.assertTrue(!level.noCollision(hunter, hunter.getBoundingBox().move(at.subtract(hunter.position()))), "a hunter walks through it");
				helper.assertTrue(level.noCollision(crown, hunter.getBoundingBox().move(at.subtract(hunter.position()))), "it is in its own way");
				pale.hurtServer(level, level.damageSources().mobAttack(crown), 200.0F);
				pale.hurtServer(level, level.damageSources().generic(), 200.0F);
				helper.assertTrue(!pale.isRemoved(), "something other than a hunter cuts it down");
				pale.hurtServer(level, level.damageSources().playerAttack(hunter), 9.0F);
				helper.assertTrue(!pale.isRemoved(), "one cut is enough for it");
				pale.hurtServer(level, level.damageSources().playerAttack(hunter), 9.0F);
				black.hurtServer(level, level.damageSources().playerAttack(hunter), 18.0F);
				helper.assertTrue(pale.isRemoved() && !black.isRemoved(), "a black one stands no more than a pale one");
				black.hurtServer(level, level.damageSources().playerAttack(hunter), 18.0F);
				helper.assertTrue(black.isRemoved(), "a black one cannot be cut down");
				over(level, crown, hunter);
				helper.succeed();
			});
		});
	}

	/** Called home, they go through whoever is on the way and not through whoever is beside it, and it is the better for having them back. */
	@GameTest(maxTicks = 260)
	public void theyComeHomeThroughWhoeverIsOnTheWay(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ground(level, 1);
		Thorncrown crown = beast(level, middle);
		ServerPlayer between = hunter(level, middle, 0.0, 19.0);
		ServerPlayer beside = hunter(level, middle, 9.0, 19.0);
		helper.runAfterDelay(SETTLES, () -> {
			for (int i = -1; i <= 1; i++) {
				helper.assertTrue(ThornHand.sets(crown, Vec3.atBottomCenterOf(middle.offset(i * 2, 0, 30)), false), "it sets none");
			}
			ThornHand.thin(crown);
			double bare = ThornHand.bare(crown);
			between.setHealth(between.getMaxHealth());
			beside.setHealth(beside.getMaxHealth());
			crown.perform(ThornMove.RECALL);
			helper.runAfterDelay(30, () -> helper.assertTrue(between.getHealth() >= between.getMaxHealth() && ThornHand.stakes(crown).size() == 3, "they come before anybody has been told"));
			helper.runAfterDelay(75, () -> {
				helper.assertTrue(between.getHealth() < between.getMaxHealth(), "they go round whoever is on the way");
				helper.assertTrue(beside.getHealth() >= beside.getMaxHealth(), "they come for whoever has stood aside");
				helper.assertTrue(ThornHand.stakes(crown).isEmpty(), "they stay where they were");
				// what grows of itself in that time is a quarter of a place at the most
				helper.assertTrue(ThornHand.bare(crown) < bare - 0.32, "it is none the better for them: " + bare + " and then " + ThornHand.bare(crown));
				level.getServer().getPlayerList().remove(beside);
				over(level, crown, between);
				helper.succeed();
			});
		});
	}

	/** What is black breaks off where it comes down; when nearly all of it is, it is kept for the end, and that is a ring with a way out between any two. */
	@GameTest(maxTicks = 400)
	public void whatIsBlackIsLeftInTheGround(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ground(level, 2);
		Thorncrown crown = beast(level, middle);
		ServerPlayer hunter = hunter(level, middle, 30.0, -30.0);
		helper.runAfterDelay(SETTLES, () -> {
			ThornHand.harden(crown, ThornQuarter.LEFT_ARM);
			crown.perform(ThornMove.SLAM_LEFT);
			helper.runAfterDelay(40, () -> {
				helper.assertTrue(ThornHand.stakes(crown).size() == 3 && !crown.hard(ThornQuarter.LEFT_ARM), ThornHand.stakes(crown).size() + " stand after a black arm came down");
				ThornHand.stakes(crown).forEach(ThornStake::discard);
				ThornHand.harden(crown);
				int black = crown.hardened();
				crown.perform(ThornMove.SLAM_RIGHT);
				helper.runAfterDelay(40, () -> {
					helper.assertTrue(crown.hardened() == black && ThornHand.stakes(crown).isEmpty(), "it throws away what it is keeping");
					crown.perform(ThornMove.FUNERAL);
				});
				helper.runAfterDelay(150, () -> {
					List<ThornStake> all = ThornHand.stakes(crown);
					helper.assertTrue(crown.hardened() == 0 && all.size() >= 10, all.size() + " stand round it, and " + crown.hardened() + " places are black still");
					for (ThornStake one : all) {
						for (ThornStake other : all) {
							helper.assertTrue(one == other || one.position().distanceTo(other.position()) > 2.4, "there is no getting out between two of them");
						}
					}
					over(level, crown, hunter);
					helper.succeed();
				});
			});
		});
	}

	/** Thorns sent after somebody come to where they are, at any distance it sends them, and stand there afterwards. */
	@GameTest(maxTicks = 300)
	public void oneSentAfterSomebodyComesToThem(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ground(level, 3);
		Thorncrown crown = beast(level, middle);
		ServerPlayer near = hunter(level, middle, 0.0, -34.0);
		ServerPlayer far = hunter(level, middle, 20.0, 20.0);
		helper.runAfterDelay(SETTLES, () -> {
			ThornHand.flings(crown, near.position());
			ThornHand.flings(crown, far.position());
			helper.runAfterDelay(60, () -> {
				helper.assertTrue(near.getHealth() < near.getMaxHealth() && far.getHealth() < far.getMaxHealth(), "they miss: " + near.getHealth() + " and " + far.getHealth());
				helper.assertTrue(ThornHand.stakes(crown).size() >= 6, ThornHand.stakes(crown).size() + " of ten stand");
				level.getServer().getPlayerList().remove(far);
				over(level, crown, near);
				helper.succeed();
			});
		});
	}
}
