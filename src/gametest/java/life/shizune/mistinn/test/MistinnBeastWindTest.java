package life.shizune.mistinn.test;

import life.shizune.mistinn.hunt.BeastMark;
import life.shizune.mistinn.hunt.BeastWind;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.hunt.Trap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A great beast runs out of breath: slower, calmer, and stopping for it after every few blows, until it has it back. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBeastWindTest {
	private static HuntBeast beast(final GameTestHelper helper, final BeastMark mark) {
		BlockPos.betweenClosed(-8, 1, -8, 16, 1, 16).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
		HuntBeast beast = (HuntBeast) HuntKinds.byId("stormhide").type().create(helper.getLevel(), EntitySpawnReason.COMMAND);
		beast.snapTo(helper.absoluteVec(new Vec3(4.5, 2.0, 4.5)));
		beast.setSize(1.0F);
		if (mark != BeastMark.NONE) {
			beast.setMark(mark);
		}
		helper.getLevel().addFreshEntity(beast);
		// something it can fight for as long as it takes
		Mob quarry = EntityTypes.IRON_GOLEM.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		quarry.snapTo(helper.absoluteVec(new Vec3(4.5, 2.0, 8.5)));
		quarry.setNoAi(true);
		quarry.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20000.0);
		quarry.setHealth(20000.0F);
		helper.getLevel().addFreshEntity(quarry);
		beast.setTarget(quarry);
		return beast;
	}

	/** Has it throw blow after blow, more than it has breath for. */
	private static void wearOut(final HuntBeast beast) {
		int move = beast.heaviest()[0];
		for (float t = 0.0F; t < BeastWind.BREATH * 3.0F; t += beast.lasting(move)) {
			beast.perform(move);
		}
	}

	private static void clear(final GameTestHelper helper, final HuntBeast beast) {
		if (beast.getTarget() != null) {
			beast.getTarget().discard();
		}
		beast.discard();
	}

	/** Out of breath it calms and slows; it stops after every few blows and does nothing then; and it gets over it. */
	@GameTest(maxTicks = 700)
	public void outOfBreath(final GameTestHelper helper) {
		HuntBeast beast = beast(helper, BeastMark.NONE);
		double own = beast.getAttributeValue(Attributes.MOVEMENT_SPEED);
		beast.breakPart(helper.getLevel(), 0);
		helper.assertTrue(beast.angry(), "it is in a rage");
		wearOut(beast);
		int[] seen = new int[4];
		helper.onEachTick(() -> {
			BeastWind.State state = BeastWind.of(beast);
			if (state == BeastWind.State.FRESH) {
				seen[seen[1] > 0 ? 3 : 0]++;
				return;
			}
			helper.assertTrue(!beast.angry(), "the rage is out of it");
			if (state == BeastWind.State.TIRED) {
				seen[1]++;
				helper.assertTrue(Math.abs(beast.getAttributeValue(Attributes.MOVEMENT_SPEED) / own - 0.6) < 0.01, "slower: " + beast.getAttributeValue(Attributes.MOVEMENT_SPEED));
			} else {
				seen[2]++;
				helper.assertTrue(beast.move() == 0, "it does nothing while it gets its breath back: " + beast.move());
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(seen[3] > 0, "it is over it: " + seen[0] + ", " + seen[1] + ", " + seen[2]);
			int tired = seen[1] + seen[2];
			helper.assertTrue(Math.abs(tired - BeastWind.TIRED) < 5 && seen[2] >= BeastWind.STOPS - 2, "tired for " + tired + ", stopped for " + seen[2]);
			helper.assertTrue(Math.abs(beast.getAttributeValue(Attributes.MOVEMENT_SPEED) - own) < 1.0E-4, "as quick as before");
			clear(helper, beast);
		});
	}

	/** One the mist has eaten goes on and on. */
	@GameTest(maxTicks = 200)
	public void theMistbittenNeverTire(final GameTestHelper helper) {
		HuntBeast beast = beast(helper, BeastMark.MISTBITTEN);
		wearOut(beast);
		helper.runAfterDelay(150, () -> {
			boolean fresh = BeastWind.of(beast) == BeastWind.State.FRESH && beast.angry();
			clear(helper, beast);
			helper.assertTrue(fresh, "still raging");
			helper.succeed();
		});
	}

	/** A trap has a tired one for longer, than one with its breath about it. */
	@GameTest
	public void aTrapHoldsItLonger(final GameTestHelper helper) {
		HuntBeast beast = beast(helper, BeastMark.NONE);
		int before = beast.ailments().traps().holds(Trap.SINKSTAKE);
		beast.ailments().wind().tire(helper.getLevel());
		int tired = beast.ailments().traps().holds(Trap.SINKSTAKE);
		clear(helper, beast);
		helper.assertTrue(tired == Math.round(before * BeastWind.HELD), before + " to " + tired);
		helper.succeed();
	}
}
