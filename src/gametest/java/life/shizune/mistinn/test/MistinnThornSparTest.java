package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.thorn.ThornMove;
import life.shizune.mistinn.thorn.ThornSpar;
import life.shizune.mistinn.thorn.ThornTrial;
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

/** The thorncrown left to think for itself, against hunters who always do the same. */
public final class MistinnThornSparTest {
	/** What a hunter is left unhurt for as they come into the world, and a little. */
	private static final int SETTLES = 70;
	private static final int LASTS = 2000;

	/** Ground to fight on, the {@code nth} of them. */
	private static BlockPos ground(final ServerLevel level, final int nth) {
		BlockPos middle = new BlockPos(-800 + 160 * nth, 200, -14000);
		MockHunter.force(level, middle, 64, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-56, -1, -56), middle.offset(56, -1, 56))) {
			level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
		}
		return middle;
	}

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

	private static ThornSpar meet(final GameTestHelper helper, final BlockPos middle, final Vec3 where, final ThornSpar.Style style, final float health, final float harm) {
		ServerLevel level = helper.getLevel();
		level.getEntitiesOfClass(Mob.class, new AABB(middle).inflate(70.0)).forEach(Mob::discard);
		Thorncrown crown = HuntEntities.THORNCROWN.create(level, EntitySpawnReason.COMMAND);
		crown.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		hunter.teleportTo(level, middle.getX() + 0.5 + where.x, middle.getY() + where.y, middle.getZ() + 0.5 + where.z, Set.of(), 180.0F, 0.0F, true);
		crown.commission(List.of(hunter));
		crown.setHealth(crown.getMaxHealth() * health);
		level.addFreshEntity(crown);
		return new ThornSpar(crown, hunter, style, harm);
	}

	private static void spar(final GameTestHelper helper, final BlockPos middle, final Vec3 where, final ThornSpar.Style style, final float health, final float harm, final Consumer<ThornSpar> then) {
		ThornSpar[] met = {null};
		int[] at = {0};
		helper.onEachTick(() -> {
			if (at[0] < 0 || met[0] == null && !ready(helper.getLevel(), middle)) {
				return;
			}
			met[0] = met[0] == null ? meet(helper, middle, where, style, health, harm) : met[0];
			ThornSpar spar = met[0];
			at[0]++;
			if (at[0] == SETTLES) {
				spar.begins();
			}
			spar.goes(helper.getLevel());
			if (at[0] >= SETTLES + LASTS || spar.crown.isDeadOrDying()) {
				at[0] = Integer.MIN_VALUE;
				Mistinn.LOGGER.info("[thorn spar] {}", spar.told());
				spar.ends(helper.getLevel());
				helper.assertTrue(spar.wrong.isEmpty(), style + ": " + spar.wrong);
				then.accept(spar);
				helper.succeed();
			}
		});
	}

	/** However it is fought, it goes on fighting: never a long while of nothing, and never one thing over and over. */
	private static void fights(final GameTestHelper helper, final ThornSpar.Style style, final float health, final float harm) {
		spar(helper, ground(helper.getLevel(), style.ordinal()), new Vec3(0.0, 0.0, 24.0), style, health, harm, spar -> {
			helper.assertTrue(spar.longest() < 200, style + ": it does nothing for " + spar.longest() + " ticks");
			helper.assertTrue(spar.busy() > 0.55, style + ": it is at it for no more than " + spar.busy() + " of the time");
			helper.assertTrue(spar.kinds() >= 7, style + ": it knows no more than " + spar.kinds() + " things to do");
			helper.assertTrue(spar.oftenest() < 0.4, style + ": it does one thing " + spar.oftenest() + " of the time");
			helper.assertTrue(spar.struck() >= 4, style + ": it lands no more than " + spar.struck() + " blows on somebody who never learns");
		});
	}

	@GameTest(maxTicks = 2400)
	public void theOneWhoRollsLeft(final GameTestHelper helper) {
		fights(helper, ThornSpar.Style.LEFT, 1.0F, 6.0F);
	}

	@GameTest(maxTicks = 2400)
	public void theOneWhoRollsEarly(final GameTestHelper helper) {
		fights(helper, ThornSpar.Style.EARLY, 0.7F, 0.0F);
	}

	@GameTest(maxTicks = 2400)
	public void theOneBehindAGuard(final GameTestHelper helper) {
		fights(helper, ThornSpar.Style.GUARD, 0.45F, 0.0F);
	}

	@GameTest(maxTicks = 2400)
	public void theOneWhoKeepsOff(final GameTestHelper helper) {
		fights(helper, ThornSpar.Style.FAR, 0.45F, 0.0F);
	}

	@GameTest(maxTicks = 2400)
	public void theOneWhoIsGreedy(final GameTestHelper helper) {
		fights(helper, ThornSpar.Style.GREEDY, 0.22F, 0.0F);
	}

	@GameTest(maxTicks = 2400)
	public void theOneAtItsHindLegs(final GameTestHelper helper) {
		spar(helper, ground(helper.getLevel(), ThornSpar.Style.BEHIND.ordinal()), new Vec3(0.0, 0.0, 24.0), ThornSpar.Style.BEHIND, 0.7F, 3.0F, spar -> {
			// this one rolls to the tick, every time: what it can do about them is give them nothing for it
			helper.assertTrue(spar.within() < 0.2, "whoever keeps there gets at it " + spar.within() + " of the time");
			// few of its moves come to somebody there at all: thirty of these fights went from six to eleven kinds
			helper.assertTrue(spar.longest() < 200 && spar.busy() > 0.55 && spar.kinds() >= 6 && spar.oftenest() < 0.42, "it does not know what to do about them: " + spar.told());
		});
	}

	/** Nobody is out of its reach for having something under them that it cannot climb. */
	@GameTest(maxTicks = 2400)
	public void theOneOnATower(final GameTestHelper helper) {
		BlockPos middle = ground(helper.getLevel(), 8);
		for (int y = 0; y < 11; y++) {
			helper.getLevel().setBlock(middle.offset(0, y, 20), Blocks.BEDROCK.defaultBlockState(), 2);
		}
		spar(helper, middle, new Vec3(0.0, 11.0, 20.0), ThornSpar.Style.STAYS, 0.7F, 0.0F, spar -> {
			helper.assertTrue(spar.highest() > 9.0, "it never goes higher than " + spar.highest());
			helper.assertTrue(spar.struck() >= 2, "it lands no more than " + spar.struck() + " blows on somebody up there");
		});
	}

	/** Nor for being out in the water. */
	@GameTest(maxTicks = 2400)
	public void theOneInTheLake(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ground(level, 9);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-40, -9, 14), middle.offset(40, -1, 54))) {
			boolean edge = each.getY() == middle.getY() - 9 || each.getZ() == middle.getZ() + 14 || each.getZ() == middle.getZ() + 54 || Math.abs(each.getX() - middle.getX()) == 40;
			level.setBlock(each, edge ? Blocks.BEDROCK.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
		}
		spar(helper, middle, new Vec3(0.0, -1.6, 38.0), ThornSpar.Style.STAYS, 0.7F, 0.0F, spar -> {
			helper.assertTrue(spar.swam() > 0.4, "it swims for no more than " + spar.swam() + " of the time");
			helper.assertTrue(spar.times(ThornMove.LUNGE) >= 3 && spar.struck() >= 2, "in the water it comes for them " + spar.times(ThornMove.LUNGE) + " times, and lands " + spar.struck());
		});
	}

	/** No dice: nothing it thinks with knows how to throw any. */
	@GameTest(maxTicks = 40)
	public void noDiceAreThrown(final GameTestHelper helper) {
		for (String each : ThornSpar.THINKS) {
			helper.assertTrue(!ThornSpar.throwsDice(each), each + " throws dice");
		}
		helper.succeed();
	}

	/** The bones go where it thought they would: what it plans with is what a hunter meets. */
	@GameTest(maxTicks = 300)
	public void theBonesGoWhereItThought(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = new BlockPos(-800, 100, -16000);
		MockHunter.force(level, middle, 64, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-34, -1, -34), middle.offset(34, -1, 34))) {
			level.setBlock(each, Blocks.STONE.defaultBlockState(), 2);
		}
		List<ThornTrial> trials = new ArrayList<>();
		for (Object way : ThornTrial.ways(3)) {
			Thorncrown crown = HuntEntities.THORNCROWN.create(level, EntitySpawnReason.COMMAND);
			crown.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, trials.size() * 23.0F, 0.0F);
			level.addFreshEntity(crown);
			trials.add(ThornTrial.of(crown, way));
		}
		helper.runAfterDelay(2, () -> trials.forEach(trial -> trial.waits(level)));
		helper.runAfterDelay(50, () -> trials.forEach(ThornTrial::begins));
		helper.onEachTick(() -> trials.forEach(ThornTrial::sees));
		helper.runAfterDelay(170, () -> {
			trials.sort(Comparator.comparingDouble(ThornTrial::worst).reversed());
			trials.forEach(trial -> Mistinn.LOGGER.info("[thorn trial] {}", trial));
			trials.forEach(ThornTrial::ends);
			MockHunter.force(level, middle, 64, false);
			helper.assertTrue(trials.size() > 14, "there is something to compare: " + trials.size());
			// a claw goes three metres in a tick: half a tick of difference is as near as the two can be told
			helper.assertTrue(trials.getFirst().worst() < 1.4F, "it is wrong about itself: " + trials.getFirst());
			helper.succeed();
		});
	}
}
