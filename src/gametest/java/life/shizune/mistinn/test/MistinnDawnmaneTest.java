package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.dawn.DawnHand;
import life.shizune.mistinn.dawn.DawnSpar;
import life.shizune.mistinn.dawn.Dawnmane;
import life.shizune.mistinn.registry.HuntEntities;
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

/** The dawnmane left to think for itself, against hunters who always do the same. */
public final class MistinnDawnmaneTest {
	/** What a hunter is left unhurt for as they come into the world, and a little. */
	private static final int SETTLES = 70;
	private static final int LASTS = 2000;
	/** How long they stand there before it is let in, and that a fight is over with. */
	private static final int COMES = 20;
	private static final int DONE = Integer.MIN_VALUE;

	/** Ground to fight on, the {@code nth} of them. */
	static BlockPos ground(final ServerLevel level, final int nth) {
		BlockPos middle = new BlockPos(-800 + 176 * nth, 200, -26000);
		MockHunter.force(level, middle, 80, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-64, -1, -64), middle.offset(64, -1, 64))) {
			level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
		}
		return middle;
	}

	static boolean ready(final ServerLevel level, final BlockPos middle) {
		for (int x = -64; x <= 64; x += 16) {
			for (int z = -64; z <= 64; z += 16) {
				if (!level.isPositionEntityTicking(middle.offset(x, 0, z))) {
					return false;
				}
			}
		}
		return true;
	}

	/** Somebody to stand there. */
	private static ServerPlayer comes(final ServerLevel level, final BlockPos middle, final Vec3 where) {
		level.getEntitiesOfClass(Entity.class, new AABB(middle).inflate(80.0), each -> !(each instanceof ServerPlayer)).forEach(Entity::discard);
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		stands(level, hunter, middle, where);
		return hunter;
	}

	private static void stands(final ServerLevel level, final ServerPlayer hunter, final BlockPos middle, final Vec3 where) {
		hunter.teleportTo(level, middle.getX() + 0.5 + where.x, middle.getY() + where.y, middle.getZ() + 0.5 + where.z, Set.of(), 180.0F, 0.0F, true);
		hunter.setDeltaMovement(Vec3.ZERO);
	}

	private static DawnSpar meet(final ServerLevel level, final BlockPos middle, final ServerPlayer hunter, final DawnSpar.Style style, final float health, final float harm) {
		Dawnmane dawn = HuntEntities.DAWNMANE.create(level, EntitySpawnReason.COMMAND);
		dawn.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		dawn.setHealth(dawn.getMaxHealth() * health);
		level.addFreshEntity(dawn);
		return new DawnSpar(dawn, hunter, style, harm);
	}

	private static void spar(final GameTestHelper helper, final BlockPos middle, final Vec3 where, final DawnSpar.Style style, final float health, final float harm, final Consumer<DawnSpar> then) {
		spar(helper, middle, where, style, health, harm, LASTS, spar -> {
			helper.assertTrue(spar.wrong.isEmpty(), style + ": " + spar.wrong);
			then.accept(spar);
			helper.succeed();
		});
	}

	private static void spar(final GameTestHelper helper, final BlockPos middle, final Vec3 where, final DawnSpar.Style style, final float health, final float harm, final int lasts,
		final Consumer<DawnSpar> then) {
		DawnSpar[] met = {null};
		ServerPlayer[] who = {null};
		int[] at = {-COMES};
		helper.onEachTick(() -> {
			if (at[0] == DONE || who[0] == null && !ready(helper.getLevel(), middle)) {
				return;
			}
			if (at[0] < 0) {
				// they have stood there a while before it comes, so that nothing of how they came there is seen of them
				who[0] = who[0] == null ? comes(helper.getLevel(), middle, where) : who[0];
				stands(helper.getLevel(), who[0], middle, where);
				at[0]++;
				return;
			}
			met[0] = met[0] == null ? meet(helper.getLevel(), middle, who[0], style, health, harm) : met[0];
			DawnSpar spar = met[0];
			at[0]++;
			if (at[0] == SETTLES) {
				spar.begins();
			}
			spar.goes(helper.getLevel());
			if (at[0] >= SETTLES + lasts || spar.dawn.isDeadOrDying()) {
				at[0] = DONE;
				Mistinn.LOGGER.info("[dawn spar] {}", spar.told());
				spar.ends(helper.getLevel());
				then.accept(spar);
			}
		});
	}

	/** However it is fought, it goes on fighting: never a long while of nothing, and never one thing over and over. */
	private static void fights(final GameTestHelper helper, final DawnSpar.Style style, final float health, final float harm) {
		spar(helper, ground(helper.getLevel(), style.ordinal()), new Vec3(0.0, 0.0, 24.0), style, health, harm, spar -> {
			helper.assertTrue(spar.longest() < 330, style + ": it does nothing for " + spar.longest() + " ticks");
			helper.assertTrue(spar.busy() > 0.5, style + ": it is at it for no more than " + spar.busy() + " of the time");
			// where it does few things because each of them takes long, half of what it does is still to be something else
			helper.assertTrue(spar.kinds() >= Math.min(7, spar.choices.size() / 2), style + ": it knows no more than " + spar.kinds() + " things to do");
			helper.assertTrue(spar.oftenest() < 0.36, style + ": it does one thing " + spar.oftenest() + " of the time");
			helper.assertTrue(spar.struck() >= 4, style + ": it lands no more than " + spar.struck() + " blows on somebody who never learns");
			helper.assertTrue(spar.prints() >= 3, style + ": it never has more than " + spar.prints() + " prints about them");
		});
	}

	@GameTest(maxTicks = 2500)
	public void theOneWhoRollsLeft(final GameTestHelper helper) {
		fights(helper, DawnSpar.Style.LEFT, 1.0F, 6.0F);
	}

	@GameTest(maxTicks = 2500)
	public void theOneWhoRollsEarly(final GameTestHelper helper) {
		fights(helper, DawnSpar.Style.EARLY, 0.7F, 0.0F);
	}

	@GameTest(maxTicks = 2500)
	public void theOneBehindAGuard(final GameTestHelper helper) {
		fights(helper, DawnSpar.Style.GUARD, 0.45F, 0.0F);
	}

	@GameTest(maxTicks = 2500)
	public void theOneWhoKeepsOff(final GameTestHelper helper) {
		fights(helper, DawnSpar.Style.FAR, 0.45F, 0.0F);
	}

	@GameTest(maxTicks = 2500)
	public void theOneWhoIsGreedy(final GameTestHelper helper) {
		fights(helper, DawnSpar.Style.GREEDY, 0.22F, 0.0F);
	}

	@GameTest(maxTicks = 2500)
	public void theOneAtItsHindLegs(final GameTestHelper helper) {
		spar(helper, ground(helper.getLevel(), DawnSpar.Style.BEHIND.ordinal()), new Vec3(0.0, 0.0, 24.0), DawnSpar.Style.BEHIND, 0.7F, 3.0F, spar -> {
			// this one rolls to the tick, every time: what it can do about them is give them nothing for it
			helper.assertTrue(spar.within() < 0.25, "whoever keeps there gets at it " + spar.within() + " of the time");
			helper.assertTrue(spar.longest() < 330 && spar.busy() > 0.5 && spar.kinds() >= 7 && spar.oftenest() < 0.36, "it does not know what to do about them: " + spar.told());
		});
	}

	/** Nobody is out of its reach for having something under them that it cannot climb. */
	@GameTest(maxTicks = 2500)
	public void theOneOnATower(final GameTestHelper helper) {
		BlockPos middle = ground(helper.getLevel(), 8);
		for (int y = 0; y < 11; y++) {
			helper.getLevel().setBlock(middle.offset(0, y, 20), Blocks.BEDROCK.defaultBlockState(), 2);
		}
		spar(helper, middle, new Vec3(0.0, 11.0, 20.0), DawnSpar.Style.STAYS, 0.7F, 0.0F, spar -> {
			helper.assertTrue(spar.highest() > 9.0, "it never goes higher than " + spar.highest());
			helper.assertTrue(spar.struck() >= 2, "it lands no more than " + spar.struck() + " blows on somebody up there");
		});
	}

	/** Nor for being out in the water. */
	@GameTest(maxTicks = 2500)
	public void theOneInTheLake(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ground(level, 10);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-40, -9, 14), middle.offset(40, -1, 54))) {
			boolean edge = each.getY() == middle.getY() - 9 || each.getZ() == middle.getZ() + 14 || each.getZ() == middle.getZ() + 54 || Math.abs(each.getX() - middle.getX()) == 40;
			level.setBlock(each, edge ? Blocks.BEDROCK.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
		}
		spar(helper, middle, new Vec3(0.0, -1.6, 34.0), DawnSpar.Style.STAYS, 0.7F, 0.0F, spar -> {
			helper.assertTrue(spar.struck() >= 4 && spar.kinds() >= 6, "out there it lands " + spar.struck() + " blows, and knows " + spar.kinds() + " things to do");
		});
	}

	/** Water this deep to one side of the ground, which has a bed and edges to it. */
	private static void floods(final ServerLevel level, final BlockPos middle, final int deep) {
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-40, -deep - 1, 14), middle.offset(40, -1, 54))) {
			BlockPos off = each.subtract(middle);
			boolean edge = off.getY() == -deep - 1 || off.getZ() == 14 || off.getZ() == 54 || Math.abs(off.getX()) == 40;
			level.setBlock(each, edge ? Blocks.BEDROCK.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
		}
	}

	private static void downThere(final GameTestHelper helper, final int nth, final int deep, final double at) {
		BlockPos middle = ground(helper.getLevel(), nth);
		floods(helper.getLevel(), middle, deep);
		spar(helper, middle, new Vec3(0.0, at, 34.0), DawnSpar.Style.STAYS, 0.7F, 0.0F, spar -> {
			helper.assertTrue(spar.struck() >= 8 && spar.kinds() >= 6, "down there it lands " + spar.struck() + " blows, and knows " + spar.kinds() + " things to do");
		});
	}

	/** Nor for having gone down to the bottom of it. */
	@GameTest(maxTicks = 2500)
	public void theOneAtTheBottomOfTheLake(final GameTestHelper helper) {
		downThere(helper, 11, 12, -11.9);
	}

	/** Nor for keeping half way down, with nothing near it for anybody to stand on. */
	@GameTest(maxTicks = 2500)
	public void theOneHalfWayDown(final GameTestHelper helper) {
		downThere(helper, 13, 20, -8.0);
	}

	/** No dice: nothing it thinks with knows how to throw any. */
	@GameTest(maxTicks = 40)
	public void noDiceAreThrown(final GameTestHelper helper) {
		for (String each : DawnSpar.THINKS) {
			helper.assertTrue(!DawnSpar.throwsDice(each), each + " throws dice");
		}
		helper.succeed();
	}

	/** The same fight, fought twice over: whoever does the same again is met with the same again, to the tick. */
	@GameTest(maxTicks = 2500)
	public void theSameIsMetWithTheSame(final GameTestHelper helper) {
		BlockPos middle = ground(helper.getLevel(), 9);
		Vec3 where = new Vec3(0.0, 0.0, 24.0);
		spar(helper, middle, where, DawnSpar.Style.LEFT, 0.7F, 4.0F, 900, first -> spar(helper, middle, where, DawnSpar.Style.LEFT, 0.7F, 4.0F, 900, second -> {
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
		BlockPos middle = new BlockPos(-800, 100, -20000);
		MockHunter.force(level, middle, 80, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-60, -1, -60), middle.offset(60, -1, 60))) {
			level.setBlock(each, Blocks.STONE.defaultBlockState(), 2);
		}
		List<WayTrial> trials = new ArrayList<>(DawnHand.trials(3, nth -> {
			Dawnmane dawn = HuntEntities.DAWNMANE.create(level, EntitySpawnReason.COMMAND);
			dawn.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, nth * 23.0F, 0.0F);
			level.addFreshEntity(dawn);
			return dawn;
		}));
		helper.runAfterDelay(2, () -> trials.forEach(trial -> trial.waits(level)));
		helper.runAfterDelay(50, () -> trials.forEach(WayTrial::begins));
		helper.onEachTick(() -> trials.forEach(WayTrial::sees));
		helper.runAfterDelay(170, () -> {
			trials.sort(Comparator.comparingDouble(WayTrial::worst).reversed());
			trials.forEach(trial -> Mistinn.LOGGER.info("[dawn trial] {}", trial));
			trials.forEach(WayTrial::ends);
			MockHunter.force(level, middle, 80, false);
			helper.assertTrue(trials.size() > 20 && trials.stream().allMatch(trial -> trial.seen() > 1), "there is something to compare: " + trials);
			// the sickle goes four metres in a tick: half a tick of difference is as near as the two can be told
			helper.assertTrue(trials.getFirst().worst() < 2.2F, "it is wrong about itself: " + trials.getFirst());
			helper.succeed();
		});
	}
}
