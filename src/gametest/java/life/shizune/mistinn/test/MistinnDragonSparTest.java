package life.shizune.mistinn.test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.dragon.DragonHall;
import life.shizune.mistinn.dragon.DragonMove;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.DragonPlace;
import life.shizune.mistinn.dragon.DragonSpar;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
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

/** The white dragon left to think for itself, against hunters who always do the same. */
public final class MistinnDragonSparTest {
	/** What a hunter is left unhurt for as they come into the world, and a little. */
	private static final int SETTLES = 70;

	/** Ground to fight on, the {@code nth} of them: every fight has its own and always the same, for a long one goes another way for no more than the last place of a number elsewhere. */
	private static BlockPos ground(final ServerLevel level, final int nth) {
		BlockPos middle = new BlockPos(-800 + 160 * nth, 200, -10000);
		DragonSpar.keepsClear(middle);
		MockHunter.force(level, middle, 64, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-40, -1, -40), middle.offset(40, -1, 40))) {
			// nothing comes up out of bedrock: whatever else wandered in would have a part in it
			level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
		}
		return middle;
	}

	/** Whether all of it is at work: a lamp over ground that is late to it would be a tick behind the rest from then on. */
	private static boolean ready(final ServerLevel level, final BlockPos middle) {
		for (int x = -48; x <= 48; x += 16) {
			for (int z = -48; z <= 48; z += 16) {
				if (!level.isPositionEntityTicking(middle.offset(x, 0, z))) {
					return false;
				}
			}
		}
		return true;
	}

	private static DragonSpar meet(final GameTestHelper helper, final BlockPos middle, final DragonSpar.Style style, final DragonPhase phase) {
		return meet(helper, middle, style, phase, 0.0);
	}

	/** The same, with the hunter so far to one side of where they usually come in: another fight altogether. */
	private static DragonSpar meet(final GameTestHelper helper, final BlockPos middle, final DragonSpar.Style style, final DragonPhase phase, final double aside) {
		ServerLevel level = helper.getLevel();
		// the world is kept from one run to the next, with whatever was left standing here
		level.getEntitiesOfClass(Mob.class, new AABB(middle).inflate(70.0)).forEach(Mob::discard);
		WhiteDragon dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
		dragon.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(dragon);
		dragon.fate(phase);
		dragon.light(phase.lamps);
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		hunter.teleportTo(level, middle.getX() + 0.5 + aside, middle.getY(), middle.getZ() + 18.5, Set.of(), 180.0F, 0.0F, true);
		return new DragonSpar(dragon, hunter, style);
	}

	/** Has a hunter of this kind fight it for so long, and then looks at what came of it. */
	private static void spar(final GameTestHelper helper, final BlockPos middle, final DragonSpar.Style style, final DragonPhase phase, final int ticks, final Consumer<DragonSpar> then) {
		DragonSpar[] met = {null};
		int[] at = {0};
		boolean[] over = {false};
		long[] was = {-1};
		helper.onEachTick(() -> {
			// one set going from within another may be called on twice in its first tick
			long now = helper.getLevel().getGameTime();
			if (over[0] || now == was[0] || met[0] == null && !ready(helper.getLevel(), middle)) {
				return;
			}
			was[0] = now;
			met[0] = met[0] == null ? meet(helper, middle, style, phase) : met[0];
			DragonSpar spar = met[0];
			at[0]++;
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
		spar(helper, ground(helper.getLevel(), style.ordinal()), style, phase, 2400, spar -> {
			helper.assertTrue(spar.longest() < 220, style + ": it does nothing for " + spar.longest() + " ticks");
			helper.assertTrue(spar.highest() <= 130, style + ": it keeps off the ground for " + spar.highest() + " ticks");
			helper.assertTrue(spar.busy() > 0.55, style + ": it is at it for no more than " + spar.busy() + " of the time");
			helper.assertTrue(spar.kinds() >= 8, style + ": it knows no more than " + spar.kinds() + " things to do");
			helper.assertTrue(spar.oftenest() < 0.34, style + ": it does one thing " + spar.oftenest() + " of the time");
			helper.assertTrue(spar.slowest() < 6.0, style + ": it takes " + spar.slowest() + " ms of a tick to think");
			helper.succeed();
		});
	}

	/**
	 * The whole of it against a longsword, from the first blow to the last. Asked for with {@code DRAGON_WHOLE}, which is how hard a
	 * blow of theirs is and how many ticks go by between two of them, as in {@code 10,15}: it takes as long as a fight does.
	 */
	@GameTest(maxTicks = 40000)
	public void fromFirstToLast(final GameTestHelper helper) {
		String asked = System.getenv("DRAGON_WHOLE");
		if (asked == null) {
			helper.succeed();
			return;
		}
		String[] says = asked.split(",");
		DragonSpar spar = meet(helper, ground(helper.getLevel(), 9), DragonSpar.Style.LEFT, DragonPhase.WHITE);
		DragonPhase[] in = {DragonPhase.WHITE};
		int[] at = {0};
		helper.onEachTick(() -> {
			if (++at[0] < SETTLES || at[0] < 0) {
				return;
			}
			if (at[0] == SETTLES) {
				spar.begins(3);
				spar.inEarnest(Float.parseFloat(says[0]), Integer.parseInt(says[1]));
				return;
			}
			if (spar.dragon.phase() != in[0]) {
				in[0] = spar.dragon.phase();
				Mistinn.LOGGER.info("[whole] {} after {} s", in[0], spar.lasted() / 20);
			}
			if (spar.dragon.isDeadOrDying()) {
				Mistinn.LOGGER.info("[whole] over after {} s: {}", spar.lasted() / 20, spar.told());
				at[0] = Integer.MIN_VALUE;
				spar.ends(helper.getLevel());
				helper.assertTrue(in[0] == DragonPhase.LAST, "it dies in " + in[0]);
				helper.succeed();
				return;
			}
			spar.goes(helper.getLevel());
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

	/** What came of a fight on the ground made for it: how many lamps were lit against it, how many of those it blew out, and for how long at the most it stood against something. */
	private record Lamps(DragonSpar spar, int lit, int blown, int stuck) {
	}

	/** On the ground made for it, with its pillars, the {@code nth} of them: a hunter who lights the lamps whenever it stands by one. */
	private static void onItsGround(final GameTestHelper helper, final int nth, final DragonSpar.Style style, final Consumer<Lamps> then) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = new BlockPos(-800 + 176 * nth, 200, -12000);
		DragonSpar.keepsClear(middle);
		MockHunter.force(level, middle, 64, true);
		DragonPlace.build(level, middle);
		DragonSpar spar = meet(helper, middle.above(), style, DragonPhase.WHITE, 4.0 * nth);
		DragonHall hall = DragonHall.of(level, middle, spar.dragon);
		int[] at = {0};
		int[] stuck = {0};
		int[] longest = {0};
		int[] blown = {0};
		int[] lit = {0};
		int[] next = {SETTLES + 200};
		int[] seen = {-1};
		Vec3[] was = {spar.dragon.position()};
		helper.onEachTick(() -> {
			int tick = at[0]++;
			if (tick < SETTLES || tick > SETTLES + 3000) {
				return;
			}
			if (tick == SETTLES) {
				spar.begins(3);
				return;
			}
			hall.tick(spar.hunter);
			if (tick == SETTLES + 3000) {
				Mistinn.LOGGER.info("[spar on its ground] {}; {} lit, {} blown out, stuck {} at most", spar.told(), lit[0], blown[0], longest[0]);
				spar.ends(level);
				helper.assertTrue(spar.wrong.isEmpty(), "on its ground: " + spar.wrong);
				then.accept(new Lamps(spar, lit[0], blown[0], longest[0]));
				return;
			}
			spar.goes(level);
			// they light one when it stands by a pillar, which is what the lamps are there for
			for (int i = 0; tick >= next[0] && i < DragonPlace.pillars(); i++) {
				if (DragonHall.pillar(middle, i).distanceTo(spar.dragon.position()) < 14.0) {
					hall.touch(spar.hunter, i);
					lit[0] += hall.lit(i) ? 1 : 0;
					next[0] = hall.lit(i) ? tick + 380 : next[0];
				}
			}
			if (spar.dragon.times() != seen[0]) {
				seen[0] = spar.dragon.times();
				blown[0] += spar.dragon.doing() == DragonMove.BLOW_OUT ? 1 : 0;
			}
			boolean goes = spar.dragon.doing() == DragonMove.NONE && spar.dragon.meansToGo() > 1.5F;
			stuck[0] = goes && spar.dragon.position().distanceTo(was[0]) < 0.02 ? stuck[0] + 1 : 0;
			longest[0] = Math.max(longest[0], stuck[0]);
			was[0] = spar.dragon.position();
		});
	}

	/** It fights there as well as anywhere, and finds its way round the pillars. */
	@GameTest(maxTicks = 3300)
	public void itKnowsItsWayAboutItsGround(final GameTestHelper helper) {
		onItsGround(helper, 0, DragonSpar.Style.LEFT, came -> {
			helper.assertTrue(came.spar.busy() > 0.55 && came.spar.longest() < 220, "it is at it for " + came.spar.busy() + " of the time, and does nothing for " + came.spar.longest() + " ticks");
			helper.assertTrue(came.stuck < 60, "it stands against something for " + came.stuck + " ticks");
			helper.assertTrue(came.lit >= 4, "no more than " + came.lit + " lamps are lit against it");
			helper.succeed();
		});
	}

	/** A lamp lit against it is blown out if it is let: whether it is, in any one fight, hangs on where that finds it, so there are three. */
	@GameTest(maxTicks = 3300)
	public void itBlowsOutWhatIsLitAgainstIt(final GameTestHelper helper) {
		int[] sum = new int[3];
		for (int nth = 1; nth <= 3; nth++) {
			onItsGround(helper, nth, DragonSpar.Style.FAR, came -> {
				sum[0] += came.lit;
				sum[1] += came.blown;
				if (++sum[2] == 3) {
					helper.assertTrue(sum[0] >= 12 && sum[1] >= 2, "of " + sum[0] + " lamps lit against it, it blows out " + sum[1]);
					helper.succeed();
				}
			});
		}
	}

	/** No dice: the same fight fought twice is the same fight, move for move, and nothing it thinks with knows how to throw any. */
	@GameTest(maxTicks = 3800)
	public void noDiceAreThrown(final GameTestHelper helper) {
		for (String each : DragonSpar.THINKS) {
			helper.assertTrue(!DragonSpar.throwsDice(each), each + " throws dice");
		}
		BlockPos middle = ground(helper.getLevel(), 6);
		spar(helper, middle, DragonSpar.Style.LEFT, DragonPhase.LIT, 1600, first -> helper.runAfterDelay(20, () -> spar(helper, middle, DragonSpar.Style.LEFT, DragonPhase.LIT, 1600, second -> {
			Mistinn.LOGGER.info("[spar twice] {}", first.apart(second));
			int most = Math.max(first.choices.size(), second.choices.size());
			for (int i = 0; i < most; i++) {
				String one = i < first.choices.size() ? first.choices.get(i).at + " " + first.choices.get(i).told : "nothing";
				String two = i < second.choices.size() ? second.choices.get(i).at + " " + second.choices.get(i).told : "nothing";
				helper.assertTrue(one.equals(two), "the same fight went another way at the " + i + "th: " + one + " and then " + two + "; " + first.apart(second));
			}
			helper.succeed();
		})));
	}

	/** It learns: from the very same place it means the very same moment for wherever this one has always gone, and does something else about one who stays. */
	@GameTest(maxTicks = 200)
	public void itMeansItForWhereTheyGo(final GameTestHelper helper) {
		DragonSpar spar = meet(helper, ground(helper.getLevel(), 7), DragonSpar.Style.GUARD, DragonPhase.WHITE);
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

	/** How much of what it strikes with is its teeth, before it or to a side: wherever the hunter is, it has a bite for there. */
	private static double bites(final DragonSpar spar) {
		return spar.share(DragonMove.BITES, DragonMove.SIDE_BITE_LEFT);
	}

	/** And how much goes all the way round it, tail or wing. */
	private static double sweeps(final DragonSpar spar) {
		return spar.share(DragonMove.TAIL_ROUND_LEFT, DragonMove.WING_DRAG_LEFT);
	}

	/** And what it learns tells in what it fights with: one who rolls is swept for longer than a roll lasts, one who stands behind a guard bitten until it is down. */
	@GameTest(maxTicks = 5000)
	public void itLearnsHowTheyAnswer(final GameTestHelper helper) {
		Map<DragonSpar.Style, DragonSpar> done = new EnumMap<>(DragonSpar.Style.class);
		for (DragonSpar.Style style : new DragonSpar.Style[] {DragonSpar.Style.LEFT, DragonSpar.Style.GUARD}) {
			spar(helper, ground(helper.getLevel(), 8 + style.ordinal()), style, DragonPhase.WHITE, 4800, spar -> {
				done.put(style, spar);
				Mistinn.LOGGER.info("[spar] {}: bites {}, sweeps {}", style, bites(spar), sweeps(spar));
				if (done.size() < 2) {
					return;
				}
				DragonSpar rolls = done.get(DragonSpar.Style.LEFT);
				DragonSpar guard = done.get(DragonSpar.Style.GUARD);
				helper.assertTrue(bites(guard) > bites(rolls) * 1.3, "it does not bite the more at one who stands: " + bites(guard) + " and " + bites(rolls));
				helper.assertTrue(sweeps(rolls) > sweeps(guard) * 1.3, "it does not sweep the more at one who rolls: " + sweeps(rolls) + " and " + sweeps(guard));
				helper.succeed();
			});
		}
	}
}
