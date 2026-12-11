package life.shizune.mistinn.test;

import life.shizune.mistinn.fix.VanillaFixes;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * One totem a tick (MC-309606). A zombie holds a totem in each hand and takes two killing blows in the same tick, the
 * second harder than the first so it gets through the moment's protection. Vanilla used both totems; with the mend
 * the first totem saves it and the second blow leaves it on its last point of health, the other totem still in hand.
 * The next tick is a new tick: a killing blow then uses the second totem as usual. The mend is off unless switched on.
 */
public final class MistinnTotemTickTest {
	/** With the mend on, the second blow of the tick spends no totem, and the next tick's blow does. */
	@GameTest(maxTicks = 20)
	public void oneTotemATick(final GameTestHelper helper) {
		VanillaFixes.set(VanillaFixes.TOTEM_TICK, true);
		Zombie zombie;
		try {
			zombie = twoBlows(helper, 1);
			helper.assertTrue(zombie.isAlive(), "the zombie lives through both blows");
			helper.assertTrue(zombie.getHealth() == 1.0F, "the second blow leaves it on its last point (" + zombie.getHealth() + ")");
			helper.assertTrue(totems(zombie) == 1, "one totem is left in hand (" + totems(zombie) + ")");
		} finally {
			VanillaFixes.set(VanillaFixes.TOTEM_TICK, false);
		}
		helper.runAfterDelay(1, () -> {
			VanillaFixes.set(VanillaFixes.TOTEM_TICK, true);
			try {
				blow(helper, zombie, 2000.0F);
				helper.assertTrue(zombie.isAlive() && totems(zombie) == 0, "a tick later the next killing blow spends the other totem (" + totems(zombie) + " left, "
					+ (zombie.isRemoved() ? "removed " + zombie.getRemovalReason() : "health " + zombie.getHealth()) + ")");
			} finally {
				VanillaFixes.set(VanillaFixes.TOTEM_TICK, false);
			}
			helper.succeed();
		});
	}

	/** Off, as it ships, vanilla spends both totems in the one tick. */
	@GameTest(maxTicks = 20)
	public void offByDefaultKeepsVanillasWay(final GameTestHelper helper) {
		helper.assertFalse(VanillaFixes.on(VanillaFixes.TOTEM_TICK), "the mend is off unless switched on");
		Zombie zombie = twoBlows(helper, 2);
		helper.assertTrue(zombie.isAlive() && totems(zombie) == 0, "with the mend off, both totems go in one tick (" + totems(zombie) + " left)");
		helper.succeed();
	}

	/** A zombie with a totem in each hand, struck to death twice in this tick. */
	private static Zombie twoBlows(final GameTestHelper helper, final int x) {
		ServerLevel level = helper.getLevel();
		BlockPos pos = helper.absolutePos(new BlockPos(x, 1, 1));
		Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
		zombie.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		zombie.setNoAi(true);
		// kept: another test's mock player anywhere in the level otherwise despawns it between the ticks
		zombie.setPersistenceRequired();
		zombie.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
		zombie.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
		level.addFreshEntity(zombie);
		blow(helper, zombie, 100.0F);
		blow(helper, zombie, 1000.0F);
		return zombie;
	}

	private static void blow(final GameTestHelper helper, final Zombie zombie, final float damage) {
		zombie.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), damage);
	}

	private static int totems(final Zombie zombie) {
		int count = 0;
		for (InteractionHand hand : InteractionHand.values()) {
			if (zombie.getItemInHand(hand).is(Items.TOTEM_OF_UNDYING)) {
				count += zombie.getItemInHand(hand).getCount();
			}
		}
		return count;
	}
}
