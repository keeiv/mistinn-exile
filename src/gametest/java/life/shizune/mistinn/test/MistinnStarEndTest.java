package life.shizune.mistinn.test;

import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.star.StarHand;
import life.shizune.mistinn.star.StarMove;
import life.shizune.mistinn.star.StarPart;
import life.shizune.mistinn.star.StarSpar;
import life.shizune.mistinn.star.Starwake;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What can be done to the starwake: as it draws breath, as it goes along in the air, and when there is no more to be done to it. */
public final class MistinnStarEndTest {
	private static final int HIGH = 12;

	/** One that does no more than it is told, and what there is to be seen of it in every tick from then on. */
	private static void alone(final GameTestHelper helper, final int nth, final Consumer<Starwake> each) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = MistinnStarTest.ground(level, nth);
		Starwake[] one = {null};
		helper.onEachTick(() -> {
			if (one[0] == null) {
				if (MistinnDawnmaneTest.ready(level, middle)) {
					one[0] = HuntEntities.STARWAKE.create(level, EntitySpawnReason.COMMAND);
					one[0].snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 40.0F, 0.0F);
					StarHand.bides(one[0], true);
					level.addFreshEntity(one[0]);
				}
				return;
			}
			each.accept(one[0]);
		});
	}

	private static void hurts(final Starwake star, final float share) {
		star.damageCooldownTime = 0;
		star.hurtServer((ServerLevel) star.level(), star.damageSources().mobAttack(star), star.getMaxHealth() * share);
	}

	/** Struck hard enough as it draws in what it burns, that goes the wrong way, and there is none of it left. */
	@GameTest(maxTicks = 300)
	public void itChokes(final GameTestHelper helper) {
		alone(helper, 10, star -> {
			if (star.tickCount == 20) {
				StarHand.shows(star, StarMove.INTAKE);
			}
			if (star.tickCount == 45) {
				helper.assertTrue(star.doing() == StarMove.INTAKE, "it is at " + star.doing());
				hurts(star, 0.06F);
				helper.assertTrue(star.doing() == StarMove.CHOKE && StarHand.gas(star) == 0, "it does not choke: " + star.doing() + ", and has " + StarHand.gas(star));
				star.discard();
				helper.succeed();
			}
		});
	}

	/** Let be, it has as much as it holds after it. */
	@GameTest(maxTicks = 300)
	public void itDrawsItsFill(final GameTestHelper helper) {
		alone(helper, 11, star -> {
			if (star.tickCount == 20) {
				hurts(star, 0.0F);
				StarHand.shows(star, StarMove.INTAKE);
			}
			if (star.tickCount == 20 + StarMove.INTAKE.ticks() + 5) {
				helper.assertTrue(StarHand.gas(star) == StarHand.most(star) && star.doing() == StarMove.NONE, "it has " + StarHand.gas(star) + " and is at " + star.doing());
				star.discard();
				helper.succeed();
			}
		});
	}

	/** Struck hard enough in the air it does not stay there; it lies where it has come to lie, and gets up again. */
	@GameTest(maxTicks = 500)
	public void itIsBroughtDown(final GameTestHelper helper) {
		int[] down = {0};
		alone(helper, 12, star -> {
			if (star.tickCount == 20) {
				star.snapTo(star.position().add(0.0, StarMove.LOW, 0.0), star.getYRot(), 0.0F);
				StarHand.soars(star);
				StarHand.shows(star, StarMove.PASS);
			}
			if (star.tickCount == 34) {
				helper.assertTrue(star.high() > 1.0F, "it is not in the air: " + star.high());
				hurts(star, 0.09F);
				helper.assertTrue(star.doing().down() && StarHand.downs(star) == 1, "it stays up: " + star.doing());
			}
			if (star.tickCount == 34 + StarMove.SHOT_LEFT.ticks() + 4) {
				helper.assertTrue(star.high() < 0.3F && star.doing().round(), "it does not lie there: " + star.high() + " up and at " + star.doing());
			}
			down[0] += star.doing().down() ? 1 : 0;
			if (star.tickCount > 120 && star.doing() == StarMove.NONE) {
				helper.assertTrue(down[0] > 120 && star.high() < 0.3F, "it lay there for " + down[0] + " ticks");
				star.discard();
				helper.succeed();
			}
		});
	}

	/** With nothing left on either arm to burn it in there is not enough in it to go up on. */
	@GameTest(maxTicks = 300)
	public void withoutItsBladesItStaysDown(final GameTestHelper helper) {
		alone(helper, 13, star -> {
			if (star.tickCount == 20) {
				star.breaks(StarPart.LEFT_BLADES);
				star.breaks(StarPart.RIGHT_BLADES);
				helper.assertTrue(star.broken(StarPart.LEFT_BLADES) && star.broken(StarPart.RIGHT_BLADES) && StarHand.most(star) == 1 && StarHand.gas(star) <= 1, "it holds "
					+ StarHand.most(star) + " without them");
				star.discard();
				helper.succeed();
			}
		});
	}

	/** Killed on its feet or in the air, it comes to lie on the ground, and is gone a good while after. */
	@GameTest(maxTicks = 1200)
	public void itDies(final GameTestHelper helper) {
		alone(helper, 14, star -> dies(helper, star, false));
	}

	@GameTest(maxTicks = 1200)
	public void itDiesInTheAir(final GameTestHelper helper) {
		alone(helper, 15, star -> dies(helper, star, true));
	}

	private static void dies(final GameTestHelper helper, final Starwake star, final boolean aloft) {
		if (aloft && star.tickCount == 16) {
			star.snapTo(star.position().add(0.0, StarMove.LOW, 0.0), star.getYRot(), 0.0F);
			StarHand.soars(star);
			StarHand.shows(star, StarMove.PASS);
		}
		if (star.tickCount == 30) {
			hurts(star, 9.0F);
			helper.assertTrue(star.isDeadOrDying() && star.doing() == (aloft ? StarMove.SHOT_LEFT : StarMove.DIES), "it is at " + star.doing());
		}
		if (star.tickCount == 330) {
			helper.assertTrue(!star.isRemoved() && star.high() < 0.3F && star.doing().down(), "it does not lie there: " + star.high() + " up and at " + star.doing());
		}
		if (star.isRemoved()) {
			helper.assertTrue(star.tickCount > 700, "it is gone after " + star.tickCount);
			helper.succeed();
		}
	}

	/** With a third of it gone it goes up out of sight, and what comes down comes down where they stood; and there is time between the one and the other. */
	@GameTest(maxTicks = 900)
	public void itComesOutOfTheSky(final GameTestHelper helper) {
		MistinnStarTest.spar(helper, MistinnStarTest.ground(helper.getLevel(), 16), new Vec3(0.0, 0.0, 26.0), StarSpar.Style.STAYS, 0.60F, 0.0F, 260, spar -> {
			helper.assertTrue(spar.did(StarMove.ASCEND) == 1 && spar.did(StarMove.GONE) == 1 && spar.did(StarMove.COMET) == 1 && spar.did(StarMove.VENT) >= 1,
				"it does not go up and come back: " + spar.told());
			helper.assertTrue(spar.struck() >= 1, "it came down on nobody");
			helper.assertTrue(spar.noticed() >= 20, "there were no more than " + spar.noticed() + " ticks to get away in");
			helper.succeed();
		});
	}

	/** Kept from it as it is about to go, it goes a little later. */
	@GameTest(maxTicks = 1500)
	public void itIsNotKeptFromTheSky(final GameTestHelper helper) {
		boolean[] kept = {false};
		MistinnStarTest.spar(helper, MistinnStarTest.ground(helper.getLevel(), 26), new Vec3(0.0, 0.0, 26.0), StarSpar.Style.STAYS, 0.60F, 0.0F, 900, spar -> {
			helper.assertTrue(kept[0] && spar.did(StarMove.ASCEND) >= 2 && spar.did(StarMove.COMET) >= 1, "it has given it up: " + spar.told());
			helper.succeed();
		}, spar -> {
			if (!kept[0] && spar.star.doing() == StarMove.ASCEND && spar.star.moment() > 0.6F) {
				kept[0] = true;
				spar.star.breaks(StarPart.TAIL);
				helper.assertTrue(spar.star.doing() == StarMove.TAIL_LOST, "it is at " + spar.star.doing());
			}
		});
	}

	/** Somebody who has gone up a pillar is no safer there than on the ground: it goes up to them. */
	@GameTest(maxTicks = 2200)
	public void noPillarIsHighEnough(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = MistinnStarTest.ground(level, 17);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-1, 0, 25), middle.offset(1, HIGH - 1, 27))) {
			level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
		}
		MistinnStarTest.spar(helper, middle, new Vec3(0.0, HIGH, 26.0), StarSpar.Style.STAYS, 1.0F, 0.0F, 1600, spar -> {
			Mistinn.LOGGER.info("[star pillar] struck {}", spar.struck());
			for (BlockPos each : BlockPos.betweenClosed(middle.offset(-1, 0, 25), middle.offset(1, HIGH - 1, 27))) {
				level.setBlock(each, Blocks.AIR.defaultBlockState(), 2);
			}
			helper.assertTrue(spar.struck() >= 2, "it struck them no more than " + spar.struck() + " times up there");
			helper.succeed();
		});
	}
}
