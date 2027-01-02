package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.dawn.DawnSpar;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.star.StarHand;
import life.shizune.mistinn.star.StarMove;
import life.shizune.mistinn.star.StarSpar;
import life.shizune.mistinn.star.Starwake;
import life.shizune.mistinn.wits.WayTrial;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The starwake left to think for itself, against hunters who always do the same: when it gets to each of them, how long it is up there for, and how much of the time a blade would come to it. */
public final class MistinnStarTest {
	private static final int SETTLES = 70;
	private static final int LASTS = 2000;
	private static final int COMES = 20;
	private static final int DONE = Integer.MIN_VALUE;
	/** How long it may be in the air in one go, with its going up and coming down, and how much of the time at the most. */
	private static final int UP = 250;
	private static final double ALOFT = 0.36;
	/** How much of the time a blade has at the least to come to it for whoever keeps at it, and for how long at the most in one go it may not, in ticks. */
	private static final double WITHIN = 0.33;
	private static final int FAR_OFF = 170;

	/** Ground to fight on, the {@code nth} of them. */
	static BlockPos ground(final ServerLevel level, final int nth) {
		BlockPos middle = new BlockPos(-800 + 208 * nth, 200, -47000);
		MockHunter.force(level, middle, 96, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-88, -1, -88), middle.offset(88, -1, 88))) {
			level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
		}
		return middle;
	}

	static void stands(final ServerLevel level, final ServerPlayer hunter, final BlockPos middle, final Vec3 where) {
		hunter.teleportTo(level, middle.getX() + 0.5 + where.x, middle.getY() + where.y, middle.getZ() + 0.5 + where.z, Set.of(), 180.0F, 0.0F, true);
		hunter.setDeltaMovement(Vec3.ZERO);
	}

	static StarSpar meet(final ServerLevel level, final BlockPos middle, final ServerPlayer hunter, final StarSpar.Style style, final float health, final float harm) {
		Starwake star = HuntEntities.STARWAKE.create(level, EntitySpawnReason.COMMAND);
		star.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		star.setHealth(star.getMaxHealth() * health);
		level.addFreshEntity(star);
		return new StarSpar(star, hunter, style, harm);
	}

	static void spar(final GameTestHelper helper, final BlockPos middle, final Vec3 where, final StarSpar.Style style, final float health, final float harm, final int lasts,
		final Consumer<StarSpar> then) {
		spar(helper, middle, where, style, health, harm, lasts, then, spar -> {
		});
	}

	/** The same, with something else to be seen to in every tick of it. */
	static void spar(final GameTestHelper helper, final BlockPos middle, final Vec3 where, final StarSpar.Style style, final float health, final float harm, final int lasts,
		final Consumer<StarSpar> then, final Consumer<StarSpar> also) {
		ServerLevel level = helper.getLevel();
		StarSpar[] met = {null};
		ServerPlayer[] who = {null};
		int[] at = {-COMES};
		helper.onEachTick(() -> {
			if (at[0] == DONE || who[0] == null && !MistinnDawnmaneTest.ready(level, middle)) {
				return;
			}
			if (at[0] < 0) {
				if (who[0] == null) {
					level.getEntitiesOfClass(Entity.class, new AABB(middle).inflate(96.0), each -> !(each instanceof ServerPlayer)).forEach(Entity::discard);
					who[0] = MockHunter.in(level, GameType.SURVIVAL);
				}
				stands(level, who[0], middle, where);
				at[0]++;
				return;
			}
			met[0] = met[0] == null ? meet(level, middle, who[0], style, health, harm) : met[0];
			StarSpar spar = met[0];
			at[0]++;
			if (at[0] == SETTLES) {
				spar.begins();
			}
			spar.goes(level);
			also.accept(spar);
			if (at[0] >= SETTLES + lasts || spar.star.isDeadOrDying()) {
				at[0] = DONE;
				Mistinn.LOGGER.info("[star spar] {}", spar.told());
				spar.ends(level);
				then.accept(spar);
			}
		});
	}

	/** However it is fought, it goes on fighting, there is always a way out, and it does not stay where nobody can get at it. */
	private static void fights(final GameTestHelper helper, final StarSpar.Style style, final float health, final float harm, final Consumer<StarSpar> then) {
		spar(helper, ground(helper.getLevel(), style.ordinal()), new Vec3(0.0, 0.0, 26.0), style, health, harm, LASTS, spar -> {
			helper.assertTrue(spar.wrong.isEmpty(), style + ": " + spar.wrong);
			helper.assertTrue(spar.longest() < 300, style + ": it does nothing for " + spar.longest() + " ticks");
			helper.assertTrue(spar.busy() > 0.5, style + ": it is at it for no more than " + spar.busy() + " of the time");
			helper.assertTrue(spar.kinds() >= 7, style + ": it knows no more than " + spar.kinds() + " things to do");
			helper.assertTrue(spar.oftenest() < 0.36, style + ": it does one thing " + spar.oftenest() + " of the time");
			helper.assertTrue(spar.flights() >= 1, style + ": it never leaves the ground");
			helper.assertTrue(spar.flown() <= UP, style + ": it is up there for " + spar.flown() + " ticks on end");
			helper.assertTrue(spar.aloft() <= ALOFT, style + ": it is up there " + spar.aloft() + " of the time");
			then.accept(spar);
			helper.succeed();
		});
	}

	/** The same, and a blade comes to it often enough: it is not for ever somewhere else. */
	private static void chased(final GameTestHelper helper, final StarSpar.Style style, final float health, final float harm, final Consumer<StarSpar> then) {
		fights(helper, style, health, harm, spar -> {
			helper.assertTrue(spar.within() >= WITHIN, style + ": a blade comes to it no more than " + spar.within() + " of the time");
			helper.assertTrue(spar.farOff() <= FAR_OFF, style + ": it is out of reach for " + spar.farOff() + " ticks on end");
			then.accept(spar);
		});
	}

	/** Whoever goes by the look of a thing has gone when it comes. */
	@GameTest(maxTicks = 2500)
	public void theOneWhoRollsAtOnce(final GameTestHelper helper) {
		chased(helper, StarSpar.Style.EARLY, 1.0F, 4.0F, spar -> helper.assertTrue(spar.late() >= 2 && spar.lateHits() * 2 >= spar.late(), "it comes late " + spar.late()
			+ " times, and lands " + spar.lateHits()));
	}

	/** Whoever has gone too soon and then goes again as soon as anybody can gets away after all: it is no trap with nothing to be done about it. */
	@GameTest(maxTicks = 2500)
	public void theOneWhoTumbles(final GameTestHelper helper) {
		chased(helper, StarSpar.Style.TUMBLES, 1.0F, 4.0F, spar -> helper.assertTrue(spar.late() >= 3 && spar.lateHits() * 3 <= spar.late(),
			"whatever they do about it they are struck " + spar.lateHits() + " of " + spar.late() + " times"));
	}

	/** Whoever runs in on it as it draws breath and stands their ground as it comes by has something for that. */
	@GameTest(maxTicks = 2500)
	public void theOneWhoMeetsIt(final GameTestHelper helper) {
		chased(helper, StarSpar.Style.MEETS, 1.0F, 9.0F, spar -> helper.assertTrue(spar.did(StarMove.CHOKE) + StarHand.downs(spar.star) >= 1, "it neither chokes nor comes down for anybody: "
			+ spar.told()));
	}

	/** The same fight, fought twice over: whoever does the same again is met with the same again, to the tick. */
	@GameTest(maxTicks = 2500)
	public void theSameIsMetWithTheSame(final GameTestHelper helper) {
		BlockPos middle = ground(helper.getLevel(), 22);
		Vec3 where = new Vec3(0.0, 0.0, 26.0);
		spar(helper, middle, where, StarSpar.Style.EARLY, 0.9F, 4.0F, 900, first -> spar(helper, middle, where, StarSpar.Style.EARLY, 0.9F, 4.0F, 900, second -> {
			List<String> one = first.tale();
			List<String> two = second.tale();
			for (int i = 0; i < Math.max(one.size(), two.size()); i++) {
				helper.assertTrue(i < one.size() && i < two.size() && one.get(i).equals(two.get(i)),
					"it thought better of it: " + (i < one.size() ? one.get(i) : "nothing") + " and then " + (i < two.size() ? two.get(i) : "nothing"));
			}
			helper.assertTrue(one.size() > 8, "there is something to compare: " + one.size());
			helper.succeed();
		}));
	}

	@GameTest(maxTicks = 2500)
	public void theOneWhoWaitsForIt(final GameTestHelper helper) {
		chased(helper, StarSpar.Style.PATIENT, 0.64F, 4.0F, spar -> helper.assertTrue(spar.late() <= spar.timed() * 0.5, "it holds out on somebody who waits: " + spar.late() + " of " + spar.timed()));
	}

	/** Whoever has learned to look at the light and not at the blades gets away from what comes late, more often than not. */
	@GameTest(maxTicks = 2500)
	public void theOneWhoWatchesTheLight(final GameTestHelper helper) {
		chased(helper, StarSpar.Style.WATCHES, 1.0F, 4.0F, spar -> helper.assertTrue(spar.late() >= 2 && spar.lateHits() * 2 <= spar.late(),
			"whoever goes by the light is struck all the same: " + spar.lateHits() + " of " + spar.late()));
	}

	@GameTest(maxTicks = 2500)
	public void theOneWhoRuns(final GameTestHelper helper) {
		fights(helper, StarSpar.Style.RUNS, 0.64F, 0.0F, spar -> helper.assertTrue(spar.struck() >= 3, "it cannot come up with somebody who runs: " + spar.struck()));
	}

	@GameTest(maxTicks = 2500)
	public void theOneBehindAGuard(final GameTestHelper helper) {
		chased(helper, StarSpar.Style.GUARD, 0.45F, 0.0F, spar -> {
		});
	}

	@GameTest(maxTicks = 2500)
	public void theOneWhoKeepsOff(final GameTestHelper helper) {
		fights(helper, StarSpar.Style.FAR, 0.45F, 0.0F, spar -> {
		});
	}

	@GameTest(maxTicks = 2500)
	public void theOneWhoIsGreedy(final GameTestHelper helper) {
		chased(helper, StarSpar.Style.GREEDY, 0.30F, 0.0F, spar -> helper.assertTrue(spar.struck() >= 8, "it lands no more than " + spar.struck() + " on somebody who never looks"));
	}

	@GameTest(maxTicks = 2500)
	public void theOneWhoStandsStill(final GameTestHelper helper) {
		fights(helper, StarSpar.Style.STAYS, 1.0F, 0.0F, spar -> helper.assertTrue(spar.struck() >= 12, "it lands no more than " + spar.struck() + " on somebody who stands there"));
	}

	/** No dice: nothing it thinks with knows how to throw any. */
	@GameTest(maxTicks = 40)
	public void noDiceAreThrown(final GameTestHelper helper) {
		for (String each : StarSpar.THINKS) {
			helper.assertTrue(!DawnSpar.throwsDice(each), each + " throws dice");
		}
		helper.succeed();
	}

	/** The bones go where it thought they would: what it plans with is what a hunter meets, and that in the air as well. */
	@GameTest(maxTicks = 300)
	public void theBonesGoWhereItThought(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ground(level, 23);
		Mistinn.LOGGER.info("[star heat]\n{}", StarHand.heat());
		List<WayTrial> trials = new ArrayList<>(StarHand.trials(3, nth -> {
			Starwake star = HuntEntities.STARWAKE.create(level, EntitySpawnReason.COMMAND);
			star.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, nth * 23.0F, 0.0F);
			level.addFreshEntity(star);
			return star;
		}));
		helper.runAfterDelay(2, () -> trials.forEach(trial -> trial.waits(level)));
		helper.runAfterDelay(50, () -> trials.forEach(WayTrial::begins));
		helper.onEachTick(() -> trials.forEach(WayTrial::sees));
		helper.runAfterDelay(170, () -> {
			trials.sort(Comparator.comparingDouble(WayTrial::worst).reversed());
			trials.forEach(trial -> Mistinn.LOGGER.info("[star trial] {}", trial));
			trials.forEach(WayTrial::ends);
			helper.assertTrue(trials.size() > 10 && trials.stream().allMatch(trial -> trial.seen() > 1), "there is something to compare: " + trials);
			// what goes by at thirty metres a second is a metre and a half further on by the next tick
			for (WayTrial trial : trials) {
				// and fifteen metres of blade held out to one side are that for a few degrees of its breast, which goes by how it happens to stand
				boolean wide = trial.act() instanceof StarMove move && move.family().endsWith("swathe");
				helper.assertTrue(trial.worst() < (wide ? 5.5F : 3.2F), "it is wrong about itself: " + trial);
			}
			helper.succeed();
		});
	}
}
