package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.comrade.Comrade;
import life.shizune.mistinn.comrade.ComradeArm;
import life.shizune.mistinn.comrade.ComradeMove;
import life.shizune.mistinn.comrade.ComradeSong;
import life.shizune.mistinn.comrade.ComradeSongs;
import life.shizune.mistinn.comrade.ComradeSpar;
import life.shizune.mistinn.comrade.ComradeTrial;
import life.shizune.mistinn.comrade.ComradeWho;
import life.shizune.mistinn.dragon.DragonFalls;
import life.shizune.mistinn.dragon.DragonHall;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.DragonSpar;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** What those who come along do for the hunter, one thing at a time: their songs, a hand up, a shield to step on; and what they leave to the hunter. */
public class MistinnComradeAidTest {
	private static final int SETTLES = 70;
	private static int grounds;

	/** A dragon that has not woken, a hunter, and all three of them. */
	private record Set3(ServerLevel level, WhiteDragon dragon, ServerPlayer hunter, Comrade apostle, Comrade clare, Comrade maren) {
		private void clears() {
			List.of(this.dragon, this.apostle, this.clare, this.maren).forEach(net.minecraft.world.entity.Entity::discard);
			this.hunter.discard();
		}
	}

	private static synchronized Set3 set(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = new BlockPos(-800 + 160 * grounds++, 200, -15000);
		DragonSpar.keepsClear(middle);
		MockHunter.force(level, middle, 64, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-24, -1, -24), middle.offset(24, -1, 24))) {
			level.setBlock(each, Blocks.STONE.defaultBlockState(), 2);
		}
		WhiteDragon dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
		dragon.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		dragon.setNoAi(true);
		level.addFreshEntity(dragon);
		dragon.fate(DragonPhase.WHITE);
		dragon.light(DragonPhase.WHITE.lamps);
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		hunter.teleportTo(level, middle.getX() + 0.5, middle.getY(), middle.getZ() + 18.5, Set.of(), 180.0F, 0.0F, true);
		ComradeSpar with = new ComradeSpar(dragon, hunter);
		return new Set3(level, dragon, hunter, with.joins(level, ComradeWho.APOSTLE, ComradeArm.HORN, ComradeArm.LONGSWORD), with.joins(level, ComradeWho.CLARE, ComradeArm.HORN),
			with.joins(level, ComradeWho.MAREN, ComradeArm.SHIELD));
	}

	private static void near(final GameTestHelper helper, final double is, final double wanted, final String what) {
		helper.assertTrue(Math.abs(is - wanted) < 0.011, what + " comes to " + is + " and not " + wanted);
	}

	/** There is some way for whoever knows a song to come by the notes of it. */
	@GameTest
	public void everySongCanBeStruck(final GameTestHelper helper) {
		List<String> wrong = ComradeTrial.unheard();
		helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
		helper.succeed();
	}

	/** What each of them is good for, to the hunter and to those who came along, and that no more than two of anybody's hold. */
	@GameTest(maxTicks = 100)
	public void whatTheSongsAreGoodFor(final GameTestHelper helper) {
		Set3 all = set(helper);
		helper.runAfterDelay(5, () -> {
			DamageSource blow = all.dragon.damageSources().mobAttack(all.dragon);
			for (var each : List.of(all.hunter, all.maren)) {
				near(helper, ComradeSongs.power(each), 1.0, "a blow with nothing blown");
				near(helper, ComradeSongs.spends(each, 10.0F), 10.0, "breath spent with nothing blown");
			}
			ComradeTrial.blown(all.apostle, ComradeSong.EDGE);
			ComradeTrial.blown(all.maren, ComradeSong.GUARD);
			ComradeTrial.blown(all.maren, ComradeSong.EASE);
			ComradeTrial.blown(all.clare, ComradeSong.BUG);
			ComradeTrial.blown(all.apostle, ComradeSong.BREATH);
			for (var each : List.of(all.hunter, all.maren)) {
				near(helper, ComradeSongs.power(each), 1.1, "a blow under two that add to it");
				near(helper, ComradeSongs.spends(each, 10.0F), 8.8, "breath spent");
				near(helper, ComradeSongs.breathes(each, 1.0F), 1.2, "breath got back");
				near(helper, ComradeSongs.rests(each, 100), 75.0, "a bug's rest");
				near(helper, ComradeTrial.taken(each, blow, BodyPart.TORSO, 10.0F), 9.0, "a blow to the body");
			}
			ComradeTrial.blown(all.apostle, ComradeSong.LIMB);
			helper.assertTrue(!ComradeTrial.hold(all.apostle).contains(ComradeSong.EDGE), "a third song of the same one does not drive out the first: " + ComradeTrial.hold(all.apostle));
			near(helper, ComradeSongs.power(all.hunter), 1.06, "a blow under the lesser of the two");
			near(helper, ComradeTrial.taken(all.hunter, blow, BodyPart.LEFT_LEG, 10.0F), 7.0, "a blow to a leg under all there is against it");
			ComradeTrial.blown(all.clare, ComradeSong.GRACE);
			near(helper, ComradeTrial.taken(all.hunter, blow, BodyPart.TORSO, 10.0F), 7.0, "the first blow in a while");
			near(helper, ComradeTrial.taken(all.hunter, blow, BodyPart.TORSO, 10.0F), 9.0, "the next");
			ComradeTrial.blown(all.maren, ComradeSong.WARD);
			near(helper, ComradeTrial.taken(all.hunter, blow, BodyPart.TORSO, 10.0F), 6.0, "a blow to the shell");
			near(helper, ComradeTrial.taken(all.hunter, blow, BodyPart.TORSO, 10.0F), 10.0, "one after the shell is gone");
			helper.assertTrue(!ComradeSongs.stands(all.hunter), "nothing is blown against the wind of its wings");
			ComradeTrial.blown(all.apostle, ComradeSong.STAND);
			helper.assertTrue(ComradeSongs.stands(all.hunter) && !ComradeSongs.stands(all.hunter), "it is good for one gust and no more");
			near(helper, ComradeTrial.taken(all.hunter, all.hunter.damageSources().fall(), BodyPart.LEFT_LEG, 10.0F), 10.0, "a fall is nobody's blow");
			all.clears();
			helper.succeed();
		});
	}

	/** 養傷 gives back a little at a time, and no more than so much for once. */
	@GameTest(maxTicks = 800)
	public void aLittleAtATime(final GameTestHelper helper) {
		Set3 all = set(helper);
		helper.runAfterDelay(SETTLES, () -> {
			BodyService.set(all.hunter, BodyService.get(all.hunter).with(BodyPart.TORSO, 40.0F));
			// too hungry for anything to come back of itself
			all.hunter.getFoodData().setFoodLevel(4);
			ComradeTrial.blown(all.maren, ComradeSong.MEND);
		});
		helper.runAfterDelay(SETTLES + 620, () -> {
			near(helper, BodyService.get(all.hunter).get(BodyPart.TORSO), 40.0 + 4.0 * BodyService.DAMAGE_SCALE, "what has come back");
			all.clears();
			helper.succeed();
		});
	}

	/** One that is broken into does not hold, and can be blown again; one that is not, does. */
	@GameTest(maxTicks = 400)
	public void aSongIsBlownToTheEndOrNotAtAll(final GameTestHelper helper) {
		Set3 all = set(helper);
		helper.runAfterDelay(20, () -> {
			ComradeTrial.plays(all.clare, ComradeSong.GRACE);
			ComradeTrial.plays(all.apostle, ComradeSong.EDGE);
		});
		helper.runAfterDelay(50, () -> ComradeTrial.begins(all.clare, ComradeMove.ROLL_LEFT));
		helper.runAfterDelay(95, () -> {
			helper.assertTrue(ComradeTrial.hold(all.apostle).equals(List.of(ComradeSong.EDGE)), "what holds is " + ComradeTrial.hold(all.apostle));
			all.clears();
			helper.succeed();
		});
	}

	/** They bring a part near to breaking, a thread near to parting and the dragon near to its end: the rest is the hunter's. */
	@GameTest(maxTicks = 200)
	public void theLastOfItIsTheHunters(final GameTestHelper helper) {
		Set3 all = set(helper);
		helper.runAfterDelay(20, () -> {
			for (DragonQuarter quarter : DragonQuarter.values()) {
				boolean tied = DragonHall.tied(all.dragon, quarter);
				for (int i = 0; i < 60; i++) {
					all.dragon.setHealth(all.dragon.getMaxHealth());
					ComradeTrial.strikes(all.level, all.apostle, all.dragon, quarter, 60.0F);
				}
				helper.assertTrue(!all.dragon.broken(quarter), "they have broken the " + quarter);
				helper.assertTrue(DragonHall.tied(all.dragon, quarter) == tied, "they have cut a thread at the " + quarter);
			}
			for (int i = 0; i < 400; i++) {
				ComradeTrial.strikes(all.level, all.clare, all.dragon, DragonQuarter.HEAD, 200.0F);
			}
			helper.assertTrue(all.dragon.isAlive() && all.dragon.getHealth() >= all.dragon.getMaxHealth() * 0.0099F, "they have ended it: " + all.dragon.getHealth());
			all.clears();
			helper.succeed();
		});
	}

	/** One who goes down is up again by themselves in a while, with half of what they had. */
	@GameTest(maxTicks = 500)
	public void upByThemselves(final GameTestHelper helper) {
		Set3 all = set(helper);
		helper.runAfterDelay(20, () -> {
			all.clare.discard();
			all.maren.discard();
			all.apostle.hurtServer(all.level, all.dragon.damageSources().mobAttack(all.dragon), 900.0F);
			helper.assertTrue(all.apostle.fallen() && all.apostle.isAlive(), "they are not down, or gone altogether");
		});
		helper.runAfterDelay(240, () -> helper.assertTrue(all.apostle.fallen(), "they are up sooner than they should be"));
		helper.runAfterDelay(275, () -> {
			helper.assertTrue(!all.apostle.fallen() && all.apostle.fell() == 1, "they are not up again");
			near(helper, all.apostle.getHealth() / all.apostle.getMaxHealth(), 0.5, "what they are up with");
			all.clears();
			helper.succeed();
		});
	}

	/** And sooner for a hand from somebody. */
	@GameTest(maxTicks = 300)
	public void soonerForAHand(final GameTestHelper helper) {
		Set3 all = set(helper);
		helper.runAfterDelay(20, () -> {
			all.clare.discard();
			all.maren.discard();
			all.apostle.hurtServer(all.level, all.dragon.damageSources().mobAttack(all.dragon), 900.0F);
			helper.assertTrue(ComradeTrial.picks(all.apostle), "nobody could put a hand on them");
		});
		int[] at = {0};
		helper.onEachTick(() -> {
			if (at[0]++ > 24 && at[0] % 4 == 0 && all.apostle.isAlive() && all.apostle.fallen()) {
				ComradeTrial.uses(all.apostle, all.hunter);
			}
		});
		helper.runAfterDelay(120, () -> {
			helper.assertTrue(!all.apostle.fallen(), "a hand makes no odds to them");
			all.clears();
			helper.succeed();
		});
	}

	/** A hunter who is down is gone to, and is up long before they would be by themselves. */
	@GameTest(maxTicks = 400)
	public void theyGoToTheHunter(final GameTestHelper helper) {
		Set3 all = set(helper);
		all.dragon.setNoAi(false);
		int[] down = {0};
		helper.runAfterDelay(SETTLES, () -> {
			DragonHall.begins(all.hunter);
			DragonHall.falls(all.hunter);
		});
		helper.onEachTick(() -> {
			if (DragonFalls.of(all.hunter).down()) {
				down[0]++;
				DragonHall.lies(all.hunter);
			} else if (down[0] > 0) {
				helper.assertTrue(down[0] < DragonFalls.ALONE - 20, "it took them " + down[0]);
				Body body = BodyService.get(all.hunter);
				helper.assertTrue(body.get(BodyPart.TORSO) >= 0.49F * BodyPart.MAX, "they are up with no more than " + body.get(BodyPart.TORSO));
				DragonHall.clear(all.hunter);
				all.clears();
				helper.succeed();
			}
		});
	}

	/** The shield held up is there to be stepped on, and sends whoever steps on it up. */
	@GameTest(maxTicks = 200)
	public void upFromTheShield(final GameTestHelper helper) {
		Set3 all = set(helper);
		helper.runAfterDelay(20, () -> {
			ComradeTrial.begins(all.maren, ComradeMove.PLATFORM);
			helper.assertTrue(!ComradeTrial.picks(all.maren), "it is there before it is up");
		});
		helper.runAfterDelay(36, () -> {
			helper.assertTrue(ComradeTrial.picks(all.maren), "it is not there to be stepped on");
			ComradeTrial.uses(all.maren, all.hunter);
			helper.assertTrue(all.maren.move() == ComradeMove.PLATFORM_UP, "she does nothing for being stepped on");
		});
		helper.runAfterDelay(43, () -> {
			helper.assertTrue(all.hunter.getDeltaMovement().y > 0.8, "they are not sent up: " + all.hunter.getDeltaMovement());
			all.clears();
			helper.succeed();
		});
	}
}
