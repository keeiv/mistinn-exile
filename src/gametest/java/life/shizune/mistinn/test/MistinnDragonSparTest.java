package life.shizune.mistinn.test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.dragon.DragonMove;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.DragonSpar;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** The white dragon left to think for itself, against hunters who always do the same. */
public final class MistinnDragonSparTest {
	/** What a hunter is left unhurt for as they come into the world, and a little. */
	private static final int SETTLES = 70;

	private static int grounds;

	private static synchronized BlockPos ground(final ServerLevel level) {
		BlockPos middle = new BlockPos(-800 + 160 * grounds++, 200, -10000);
		MockHunter.force(level, middle, 64, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-40, -1, -40), middle.offset(40, -1, 40))) {
			level.setBlock(each, Blocks.STONE.defaultBlockState(), 2);
		}
		return middle;
	}

	private static DragonSpar meet(final GameTestHelper helper, final BlockPos middle, final DragonSpar.Style style, final DragonPhase phase) {
		ServerLevel level = helper.getLevel();
		WhiteDragon dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
		dragon.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(dragon);
		dragon.fate(phase);
		dragon.light(phase.lamps);
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		hunter.teleportTo(level, middle.getX() + 0.5, middle.getY(), middle.getZ() + 18.5, Set.of(), 180.0F, 0.0F, true);
		return new DragonSpar(dragon, hunter, style);
	}

	/** Has a hunter of this kind fight it for so long, and then looks at what came of it. */
	private static void spar(final GameTestHelper helper, final BlockPos middle, final DragonSpar.Style style, final DragonPhase phase, final int ticks, final Consumer<DragonSpar> then) {
		DragonSpar spar = meet(helper, middle, style, phase);
		int[] at = {0};
		boolean[] over = {false};
		helper.onEachTick(() -> {
			at[0]++;
			if (over[0]) {
				return;
			}
			if (at[0] == SETTLES) {
				spar.begins(3);
			} else if (at[0] >= SETTLES + ticks) {
				over[0] = true;
				Mistinn.LOGGER.info("[spar {}] {}", phase, spar.told());
				spar.ends(helper.getLevel());
				helper.assertTrue(spar.wrong.isEmpty(), style + ": " + spar.wrong);
				then.accept(spar);
			} else if (at[0] > SETTLES) {
				spar.goes(helper.getLevel());
			}
		});
	}

	/** However it is fought and at whatever stretch, it goes on fighting: never a long while of nothing, never more at once than can be minded, and never one thing over and over. */
	private static void fights(final GameTestHelper helper, final DragonSpar.Style style, final DragonPhase phase) {
		spar(helper, ground(helper.getLevel()), style, phase, 2400, spar -> {
			helper.assertTrue(spar.longest() < 220, style + ": it does nothing for " + spar.longest() + " ticks");
			helper.assertTrue(spar.highest() <= 130, style + ": it keeps off the ground for " + spar.highest() + " ticks");
			helper.assertTrue(spar.busy() > 0.55, style + ": it is at it for no more than " + spar.busy() + " of the time");
			helper.assertTrue(spar.kinds() >= 8, style + ": it knows no more than " + spar.kinds() + " things to do");
			helper.assertTrue(spar.oftenest() < 0.34, style + ": it does one thing " + spar.oftenest() + " of the time");
			helper.assertTrue(spar.slowest() < 6.0, style + ": it takes " + spar.slowest() + " ms of a tick to think");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 2600)
	public void theOneWhoRollsLeft(final GameTestHelper helper) {
		fights(helper, DragonSpar.Style.LEFT, DragonPhase.WHITE);
	}

	@GameTest(maxTicks = 2600)
	public void theOneBehindAGuard(final GameTestHelper helper) {
		fights(helper, DragonSpar.Style.GUARD, DragonPhase.LIT);
	}

	@GameTest(maxTicks = 2600)
	public void theOneWhoKeepsOff(final GameTestHelper helper) {
		fights(helper, DragonSpar.Style.FAR, DragonPhase.DARK);
	}

	@GameTest(maxTicks = 2600)
	public void theOneWhoIsGreedy(final GameTestHelper helper) {
		fights(helper, DragonSpar.Style.GREEDY, DragonPhase.LAST);
	}

	/** No dice: the same fight fought twice is the same fight, move for move, and nothing it thinks with knows how to throw any. */
	@GameTest(maxTicks = 3800)
	public void noDiceAreThrown(final GameTestHelper helper) {
		for (String each : DragonSpar.THINKS) {
			helper.assertTrue(!DragonSpar.throwsDice(each), each + " throws dice");
		}
		BlockPos middle = ground(helper.getLevel());
		spar(helper, middle, DragonSpar.Style.LEFT, DragonPhase.LIT, 1600, first -> helper.runAfterDelay(20, () -> spar(helper, middle, DragonSpar.Style.LEFT, DragonPhase.LIT, 1600, second -> {
			int most = Math.max(first.choices.size(), second.choices.size());
			for (int i = 0; i < most; i++) {
				String one = i < first.choices.size() ? first.choices.get(i).at + " " + first.choices.get(i).told : "nothing";
				String two = i < second.choices.size() ? second.choices.get(i).at + " " + second.choices.get(i).told : "nothing";
				helper.assertTrue(one.equals(two), "the same fight went another way at the " + i + "th: " + one + " and then " + two);
			}
			helper.succeed();
		})));
	}

	/** It learns: from the very same place it means the very same moment for wherever this one has always gone, and does something else about one who stays. */
	@GameTest(maxTicks = 200)
	public void itMeansItForWhereTheyGo(final GameTestHelper helper) {
		DragonSpar spar = meet(helper, ground(helper.getLevel()), DragonSpar.Style.GUARD, DragonPhase.WHITE);
		helper.runAfterDelay(SETTLES, () -> {
			Map<Response, DragonSpar.Meant> meant = new EnumMap<>(Response.class);
			for (Response each : new Response[] {Response.ROLL_LEFT, Response.ROLL_RIGHT, Response.ROLL_BACK, Response.STAY, Response.BACK_OFF, Response.TRADE}) {
				meant.put(each, spar.would(each, 4));
				Mistinn.LOGGER.info("[spar] had they always gone {}: {}", each, meant.get(each));
			}
			DragonMove left = meant.get(Response.ROLL_LEFT).move();
			DragonMove right = meant.get(Response.ROLL_RIGHT).move();
			DragonMove stays = meant.get(Response.STAY).move();
			helper.assertTrue(left != right && left == right.other(), "one who always rolls to one side is met the same as one who rolls to the other: " + left + " and " + right);
			helper.assertTrue(stays != left && stays != right, "one who stays is met the same as one who rolls: " + stays);
			spar.ends(helper.getLevel());
			helper.succeed();
		});
	}

	/** And what it learns tells in what it fights with: one who rolls is swept for longer than a roll lasts, one who stands behind a guard bitten until it is down. */
	@GameTest(maxTicks = 5000)
	public void itLearnsHowTheyAnswer(final GameTestHelper helper) {
		Map<DragonSpar.Style, DragonSpar> done = new EnumMap<>(DragonSpar.Style.class);
		for (DragonSpar.Style style : new DragonSpar.Style[] {DragonSpar.Style.LEFT, DragonSpar.Style.GUARD}) {
			spar(helper, ground(helper.getLevel()), style, DragonPhase.WHITE, 4800, spar -> {
				done.put(style, spar);
				Mistinn.LOGGER.info("[spar] {}: bites {}, sweeps {}", style, spar.share(DragonMove.BITES), spar.share(DragonMove.TAIL_ROUND_LEFT));
				if (done.size() < 2) {
					return;
				}
				DragonSpar rolls = done.get(DragonSpar.Style.LEFT);
				DragonSpar guard = done.get(DragonSpar.Style.GUARD);
				helper.assertTrue(guard.share(DragonMove.BITES) > rolls.share(DragonMove.BITES), "it does not bite the more at one who stands");
				helper.assertTrue(rolls.share(DragonMove.TAIL_ROUND_LEFT) > guard.share(DragonMove.TAIL_ROUND_LEFT), "it does not sweep the more at one who rolls");
				helper.succeed();
			});
		}
	}
}
