package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.test.MistinnThornIntrusionTest.Hunt;
import life.shizune.mistinn.thorn.ThornHand;
import life.shizune.mistinn.thorn.ThornMove;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

/** What a thorncrown does with itself while it waits: each of its manners comes of how things stand, and in its turn. */
public final class MistinnThornMannersTest {
	/** A hunt, and everything the thorncrown was seen to do in it, one after another. */
	private static final class Seen {
		private final Hunt hunt;
		private final List<ThornMove> did = new ArrayList<>();
		private final List<String> about = new ArrayList<>();
		private int times = -1;
		private int tick;
		private float turned;
		private float yaw;

		Seen(final GameTestHelper helper, final int nth) {
			this.hunt = new Hunt(helper.getLevel(), nth).lasts();
		}

		void step() {
			this.tick++;
			this.hunt.step();
			this.hunt.hunter.setHealth(this.hunt.hunter.getMaxHealth());
			if (this.hunt.crown.times() != this.times) {
				this.times = this.hunt.crown.times();
				this.did.add(this.hunt.crown.doing());
				this.about.add(ThornHand.about(this.hunt.crown));
			}
			if (this.hunt.crown.doing() == ThornMove.SETTLES) {
				this.turned += Math.abs(Mth.wrapDegrees(this.hunt.crown.getYRot() - this.yaw));
			}
			this.yaw = this.hunt.crown.getYRot();
		}

		boolean has(final ThornMove move) {
			return this.did.contains(move);
		}

		/** Whether it did the one, and the other not before that. */
		boolean first(final ThornMove one, final ThornMove other) {
			return this.has(one) && (!this.has(other) || this.did.indexOf(one) < this.did.indexOf(other));
		}

		void over(final String name) {
			Mistinn.LOGGER.info("[manners] {}: {} {}", name, this.tick, this.did);
			this.hunt.over(name);
		}
	}

	/** It goes the whole way round on the place, and lies down facing as it did. */
	@GameTest(maxTicks = 900)
	public void itGoesRoundBeforeItLiesDown(final GameTestHelper helper) {
		Seen seen = new Seen(helper, 20);
		helper.onEachTick(() -> {
			seen.step();
			if (seen.has(ThornMove.WATCH) || seen.tick == 800) {
				seen.over("round once");
				helper.assertTrue(seen.first(ThornMove.SETTLES, ThornMove.WATCH), "it lies down without looking to the place: " + seen.did);
				helper.assertTrue(Math.abs(seen.turned - 360.0F) < 12.0F, "it does not come all the way round: " + seen.turned);
				helper.succeed();
			}
		});
	}

	/** One small cut is a flea to it: it moves over, lies down again, and scratches. */
	@GameTest(maxTicks = 1500)
	public void itScratchesWhereItWasCut(final GameTestHelper helper) {
		Seen seen = new Seen(helper, 21);
		// a beast that gives nobody any trouble: there is nothing to step in for
		seen.hunt.prey.setNoAi(true);
		int[] cut = {0};
		helper.onEachTick(() -> {
			seen.step();
			if (seen.tick % 100 == 0) {
				seen.hunt.cuts(1.0F);
			}
			if (cut[0] == 0 && seen.has(ThornMove.WATCH)) {
				cut[0] = seen.tick;
				seen.hunt.cutsAtIt(4.0F);
			}
			if (seen.has(ThornMove.SCRATCH_LEFT) || seen.has(ThornMove.SCRATCH_RIGHT) || seen.tick == 1400) {
				boolean minds = seen.about.contains("MINDS_THEM");
				seen.over("a flea");
				helper.assertTrue(cut[0] > 0 && seen.tick < 1400, "it does not scratch: " + seen.did);
				helper.assertFalse(minds, "it makes more of it than that");
				helper.succeed();
			}
		});
	}

	/** Whoever hears its tail knows what is coming, and has a little time yet. */
	@GameTest(maxTicks = 2400)
	public void itsTailGoesBeforeItDoes(final GameTestHelper helper) {
		Seen seen = new Seen(helper, 22);
		seen.hunt.prey.setNoAi(true);
		int[] wagged = {0};
		helper.onEachTick(() -> {
			seen.step();
			if (seen.has(ThornMove.WATCH) && seen.tick % 20 == 0 && seen.hunt.prey.getHealth() > 16.0F) {
				seen.hunt.cuts(6.0F);
			}
			if (wagged[0] == 0 && seen.has(ThornMove.WAG)) {
				wagged[0] = seen.tick;
			}
			if ("REAPS".equals(ThornHand.about(seen.hunt.crown)) || seen.tick == 2300) {
				int warned = wagged[0] == 0 ? 0 : seen.tick - wagged[0];
				seen.over("dinner, " + warned + " ticks after its tail");
				helper.assertTrue(warned > 10, "it says nothing before it comes for the beast: " + warned + " " + seen.did);
				helper.succeed();
			}
		});
	}

	/** What it has taken goes in the ground before the thorn does. */
	@GameTest(maxTicks = 2400)
	public void itDigsBeforeItPlants(final GameTestHelper helper) {
		Seen seen = new Seen(helper, 23);
		// nor may it be brought down by chance before there is anything to take
		seen.hunt.prey.setNoAi(true);
		helper.onEachTick(() -> {
			seen.step();
			if (seen.has(ThornMove.WATCH) && seen.tick % 10 == 0 && seen.hunt.prey.getHealth() > 16.0F) {
				seen.hunt.cuts(14.0F);
			}
			if (seen.has(ThornMove.PLANT) || seen.hunt.crown.isRemoved() || seen.tick == 2300) {
				seen.over("a hole");
				helper.assertTrue(seen.has(ThornMove.PLANT) && seen.first(ThornMove.DIGS, ThornMove.PLANT), "it buries nothing: " + seen.did);
				helper.succeed();
			}
		});
	}

	/** Out of the water it shakes itself, and once is enough. */
	@GameTest(maxTicks = 1500)
	public void itShakesItselfDry(final GameTestHelper helper) {
		Seen seen = new Seen(helper, 24);
		BlockPos pool = seen.hunt.middle.offset(0, 0, -40);
		for (BlockPos each : BlockPos.betweenClosed(pool.offset(-13, -8, -13), pool.offset(13, -1, 13))) {
			boolean wall = Math.abs(each.getX() - pool.getX()) == 13 || Math.abs(each.getZ() - pool.getZ()) == 13 || each.getY() == pool.getY() - 8;
			seen.hunt.level.setBlock(each, (wall ? Blocks.BEDROCK : Blocks.WATER).defaultBlockState(), 2);
		}
		seen.hunt.crown.setPos(pool.getX() + 0.5, pool.getY() - 4.0, pool.getZ() + 0.5);
		boolean[] swam = {false};
		helper.onEachTick(() -> {
			seen.step();
			swam[0] |= seen.hunt.crown.swims();
			if (seen.has(ThornMove.WATCH) || seen.tick == 1400) {
				long shakes = seen.did.stream().filter(move -> move == ThornMove.DRIES).count();
				seen.over("wet");
				helper.assertTrue(swam[0], "it was never in the water");
				helper.assertTrue(shakes == 1, "it shakes itself " + shakes + " times: " + seen.did);
				helper.succeed();
			}
		});
	}
}
