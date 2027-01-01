package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.dawn.DawnSpar;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.rouge.RougeHand;
import life.shizune.mistinn.rouge.RougeSpar;
import life.shizune.mistinn.rouge.Rougeveil;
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

/** The rougeveil left to think for itself, against hunters who always do the same: who of them goes by what they are shown, and what comes of it. */
public final class MistinnRougeTest {
	private static final int SETTLES = 70;
	private static final int LASTS = 2000;
	private static final int COMES = 20;
	private static final int DONE = Integer.MIN_VALUE;
	/** The least there has to be between its flower lighting and a blow. */
	private static final float NOTICE = 0.45F;

	/** Ground to fight on, the {@code nth} of them. */
	static BlockPos ground(final ServerLevel level, final int nth) {
		BlockPos middle = new BlockPos(-800 + 176 * nth, 200, -38000);
		MockHunter.force(level, middle, 80, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-64, -1, -64), middle.offset(64, -1, 64))) {
			level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
		}
		return middle;
	}

	static void stands(final ServerLevel level, final ServerPlayer hunter, final BlockPos middle, final Vec3 where) {
		hunter.teleportTo(level, middle.getX() + 0.5 + where.x, middle.getY() + where.y, middle.getZ() + 0.5 + where.z, Set.of(), 180.0F, 0.0F, true);
		hunter.setDeltaMovement(Vec3.ZERO);
	}

	static RougeSpar meet(final ServerLevel level, final BlockPos middle, final ServerPlayer hunter, final RougeSpar.Style style, final float health, final float harm, final int tails) {
		Rougeveil rouge = HuntEntities.ROUGEVEIL.create(level, EntitySpawnReason.COMMAND);
		rouge.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		rouge.setHealth(rouge.getMaxHealth() * health);
		RougeHand.opens(rouge, tails);
		level.addFreshEntity(rouge);
		return new RougeSpar(rouge, hunter, style, harm);
	}

	private static void spar(final GameTestHelper helper, final int nth, final RougeSpar.Style style, final float health, final float harm, final int tails, final int lasts,
		final Consumer<RougeSpar> then) {
		spar(helper, ground(helper.getLevel(), nth), new Vec3(0.0, 0.0, 24.0), style, health, harm, tails, lasts, then);
	}

	static void spar(final GameTestHelper helper, final BlockPos middle, final Vec3 where, final RougeSpar.Style style, final float health, final float harm, final int tails,
		final int lasts, final Consumer<RougeSpar> then) {
		ServerLevel level = helper.getLevel();
		RougeSpar[] met = {null};
		ServerPlayer[] who = {null};
		int[] at = {-COMES};
		helper.onEachTick(() -> {
			if (at[0] == DONE || who[0] == null && !MistinnDawnmaneTest.ready(level, middle)) {
				return;
			}
			if (at[0] < 0) {
				if (who[0] == null) {
					level.getEntitiesOfClass(Entity.class, new AABB(middle).inflate(80.0), each -> !(each instanceof ServerPlayer)).forEach(Entity::discard);
					who[0] = MockHunter.in(level, GameType.SURVIVAL);
				}
				stands(level, who[0], middle, where);
				at[0]++;
				return;
			}
			met[0] = met[0] == null ? meet(level, middle, who[0], style, health, harm, tails) : met[0];
			RougeSpar spar = met[0];
			at[0]++;
			if (at[0] == SETTLES) {
				spar.begins();
			}
			spar.goes(level);
			if (at[0] >= SETTLES + lasts || spar.rouge.isDeadOrDying()) {
				at[0] = DONE;
				Mistinn.LOGGER.info("[rouge spar] {}", spar.told());
				spar.ends(level);
				then.accept(spar);
			}
		});
	}

	/** However it is fought, it goes on fighting, it says before every blow that it means it, and there is always a way out. */
	private static void fights(final GameTestHelper helper, final RougeSpar.Style style, final float health, final float harm, final Consumer<RougeSpar> then) {
		spar(helper, style.ordinal(), style, health, harm, 0, LASTS, spar -> {
			helper.assertTrue(spar.wrong.isEmpty(), style + ": " + spar.wrong);
			helper.assertTrue(spar.longest() < 330, style + ": it does nothing for " + spar.longest() + " ticks");
			helper.assertTrue(spar.busy() > 0.5, style + ": it is at it for no more than " + spar.busy() + " of the time");
			helper.assertTrue(spar.kinds() >= 7, style + ": it knows no more than " + spar.kinds() + " things to do");
			helper.assertTrue(spar.oftenest() < 0.36, style + ": it does one thing " + spar.oftenest() + " of the time");
			helper.assertTrue(spar.dark() == 0, style + ": it struck with its flower dark for " + spar.dark() + " ticks");
			helper.assertTrue(spar.notice() >= NOTICE, style + ": it said that it meant it no more than " + spar.notice() + " s before");
			then.accept(spar);
			helper.succeed();
		});
	}

	/** Whoever goes by the first look of a thing is shown one thing and struck by another. */
	@GameTest(maxTicks = 2500)
	public void theOneWhoRollsAtOnce(final GameTestHelper helper) {
		fights(helper, RougeSpar.Style.EARLY, 1.0F, 4.0F, spar -> {
			helper.assertTrue(spar.turned() >= 3, "it thinks better of it no more than " + spar.turned() + " times");
			helper.assertTrue(spar.fooled() >= 1, "it takes them in " + spar.fooled() + " of " + spar.turned() + " times");
		});
	}

	/** Whoever has gone too soon and then does the best there is left to do gets away more often than not: it is no trap with nothing to be done about it. */
	@GameTest(maxTicks = 2500)
	public void theOneWhoIsQuickTwice(final GameTestHelper helper) {
		fights(helper, RougeSpar.Style.QUICK, 1.0F, 4.0F, spar -> helper.assertTrue(spar.turned() >= 2 && spar.fooled() <= spar.turned() * 0.5,
			"they are struck by what it goes over to " + spar.fooled() + " of " + spar.turned() + " times, whatever they do"));
	}

	/** Whoever waits for it to be there is not taken in, and is not let be for that either. */
	@GameTest(maxTicks = 2500)
	public void theOneWhoWaitsForIt(final GameTestHelper helper) {
		fights(helper, RougeSpar.Style.PATIENT, 0.7F, 4.0F, spar -> {
			helper.assertTrue(spar.turned() <= spar.chosen() * 0.25, "it goes on showing things to somebody who does not look: " + spar.turned() + " of " + spar.chosen());
			helper.assertTrue(spar.struck() >= 3, "whoever only ever waits has nothing to fear: " + spar.struck());
		});
	}

	/** Whoever is there as it goes from one thing to another finds it out, and brings it low. */
	@GameTest(maxTicks = 2500)
	public void theOneWhoSeesThroughIt(final GameTestHelper helper) {
		fights(helper, RougeSpar.Style.SEER, 1.0F, 8.0F, spar -> helper.assertTrue(spar.found() >= 1, "nobody ever sees through it"));
	}

	@GameTest(maxTicks = 2500)
	public void theOneWhoRuns(final GameTestHelper helper) {
		fights(helper, RougeSpar.Style.RUNS, 0.7F, 0.0F, spar -> helper.assertTrue(spar.struck() >= 3, "it cannot come up with somebody who runs: " + spar.struck()));
	}

	@GameTest(maxTicks = 2500)
	public void theOneBehindAGuard(final GameTestHelper helper) {
		fights(helper, RougeSpar.Style.GUARD, 0.45F, 0.0F, spar -> {
		});
	}

	@GameTest(maxTicks = 2500)
	public void theOneWhoKeepsOff(final GameTestHelper helper) {
		fights(helper, RougeSpar.Style.FAR, 0.45F, 0.0F, spar -> {
		});
	}

	@GameTest(maxTicks = 2500)
	public void theOneWhoIsGreedy(final GameTestHelper helper) {
		fights(helper, RougeSpar.Style.GREEDY, 0.24F, 0.0F, spar -> helper.assertTrue(spar.struck() >= 8, "it lands no more than " + spar.struck() + " on somebody who never looks"));
	}

	@GameTest(maxTicks = 2500)
	public void theOneWhoStandsStill(final GameTestHelper helper) {
		fights(helper, RougeSpar.Style.STAYS, 1.0F, 0.0F, spar -> helper.assertTrue(spar.struck() >= 12, "it lands no more than " + spar.struck() + " on somebody who stands there"));
	}

	/** With all of its tails open it comes open altogether, has others of it beside it, sets its nine flowers, and has nothing left. */
	@GameTest(maxTicks = 2500)
	public void allOfItOpens(final GameTestHelper helper) {
		spar(helper, 10, RougeSpar.Style.PATIENT, 0.7F, 0.0F, 9, 1400, spar -> {
			helper.assertTrue(spar.wrong.isEmpty(), "" + spar.wrong);
			helper.assertTrue(spar.opened() > 0.2 && spar.opened() < 0.8, "it stands open " + spar.opened() + " of the time");
			helper.assertTrue(spar.told().contains("NINE=") && spar.told().contains("SPENT="), "it does not end it: " + spar.told());
			helper.succeed();
		});
	}

	/** No dice: nothing it thinks with knows how to throw any. */
	@GameTest(maxTicks = 40)
	public void noDiceAreThrown(final GameTestHelper helper) {
		for (String each : RougeSpar.THINKS) {
			helper.assertTrue(!DawnSpar.throwsDice(each), each + " throws dice");
		}
		helper.succeed();
	}

	/** The same fight, fought twice over: whoever does the same again is met with the same again, to the tick. */
	@GameTest(maxTicks = 2500)
	public void theSameIsMetWithTheSame(final GameTestHelper helper) {
		spar(helper, 11, RougeSpar.Style.EARLY, 0.7F, 4.0F, 0, 900, first -> spar(helper, 11, RougeSpar.Style.EARLY, 0.7F, 4.0F, 0, 900, second -> {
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

	/** The bones go where it thought they would: what it plans with is what a hunter meets. */
	@GameTest(maxTicks = 300)
	public void theBonesGoWhereItThought(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ground(level, 12);
		Mistinn.LOGGER.info("[rouge heat]\n{}", RougeHand.heat());
		List<WayTrial> trials = new ArrayList<>(RougeHand.trials(3, nth -> {
			Rougeveil rouge = HuntEntities.ROUGEVEIL.create(level, EntitySpawnReason.COMMAND);
			rouge.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, nth * 23.0F, 0.0F);
			level.addFreshEntity(rouge);
			return rouge;
		}));
		helper.runAfterDelay(2, () -> trials.forEach(trial -> trial.waits(level)));
		helper.runAfterDelay(50, () -> trials.forEach(WayTrial::begins));
		helper.onEachTick(() -> trials.forEach(WayTrial::sees));
		helper.runAfterDelay(170, () -> {
			trials.sort(Comparator.comparingDouble(WayTrial::worst).reversed());
			trials.forEach(trial -> Mistinn.LOGGER.info("[rouge trial] {}", trial));
			trials.forEach(WayTrial::ends);
			helper.assertTrue(trials.size() > 10 && trials.stream().allMatch(trial -> trial.seen() > 1), "there is something to compare: " + trials);
			// the end of its tail goes five metres in a tick as it comes round: half a tick of difference is as near as the two can be told
			helper.assertTrue(trials.getFirst().worst() < 3.2F, "it is wrong about itself: " + trials.getFirst());
			helper.succeed();
		});
	}
}
