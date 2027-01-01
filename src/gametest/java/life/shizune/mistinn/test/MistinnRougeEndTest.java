package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.rouge.RougeHand;
import life.shizune.mistinn.rouge.RougeMove;
import life.shizune.mistinn.rouge.Rougeveil;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** How the rougeveil ends: in its own time and on the ground, whatever it was about, and nothing it has set goes on without it. */
public final class MistinnRougeEndTest {
	private static final int SHOWS = 40;
	private static final int LIES = 500;

	private static void ends(final GameTestHelper helper, final int nth, final RougeMove was, final int into, final Set<RougeMove> after) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = MistinnRougeTest.ground(level, 20 + nth);
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		MistinnRougeTest.stands(level, hunter, middle, new Vec3(0.0, 0.0, 12.0));
		Rougeveil rouge = HuntEntities.ROUGEVEIL.create(level, EntitySpawnReason.COMMAND);
		rouge.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		RougeHand.bides(rouge, true);
		level.addFreshEntity(rouge);
		int[] at = {0};
		float[] struck = {0.0F};
		StringBuilder told = new StringBuilder();
		RougeMove[] last = {null};
		helper.onEachTick(() -> {
			at[0]++;
			int since = at[0] - SHOWS - into;
			if (at[0] == SHOWS) {
				if (was == RougeMove.VEIL) {
					RougeHand.veils(rouge, rouge.position().add(0.0, 0.0, 20.0));
				} else {
					RougeHand.shows(rouge, was);
				}
			}
			if (since == -1) {
				RougeHand.flowers(rouge, hunter.position());
				RougeHand.others(rouge, rouge.position().add(14.0, 0.0, 0.0), hunter.position());
			}
			if (since == 0) {
				hunter.setHealth(hunter.getMaxHealth());
				struck[0] = hunter.getHealth();
				rouge.hurtServer(level, rouge.damageSources().genericKill(), Float.MAX_VALUE);
				helper.assertTrue(rouge.isDeadOrDying(), "it is not dead");
			}
			if (since < 0) {
				return;
			}
			if (rouge.doing() != last[0]) {
				last[0] = rouge.doing();
				told.append(' ').append(since).append(' ').append(last[0]);
			}
			helper.assertTrue(!rouge.veiled(), "there is nothing of it to be seen as it dies");
			if (since == 60) {
				helper.assertTrue(rouge.high() < 0.4F, "it hangs " + rouge.high() + " over the ground");
				helper.assertTrue(hunter.getHealth() >= struck[0], "a flower it had set came up after it was dead");
				helper.assertTrue(level.getEntitiesOfClass(life.shizune.mistinn.rouge.RougeHollow.class, rouge.getBoundingBox().inflate(60.0)).isEmpty(), "there is still another of it");
			}
			if (rouge.isRemoved()) {
				Mistinn.LOGGER.info("[rouge end] from {}: gone after {} ticks,{}", was, since, told);
				level.getServer().getPlayerList().remove(hunter);
				helper.assertTrue(after.contains(last[0]), "it is not lying down at the end of it: " + told);
				helper.assertTrue(since >= LIES, "it lies there for no more than " + since);
				helper.succeed();
			}
		});
	}

	@GameTest(maxTicks = 1200)
	public void itGoesDownFromItsFeet(final GameTestHelper helper) {
		ends(helper, 0, RougeMove.NONE, 5, Set.of(RougeMove.DIES));
	}

	@GameTest(maxTicks = 1200)
	public void itStaysDownIfItWasDown(final GameTestHelper helper) {
		ends(helper, 1, RougeMove.DOWN_LEFT, 20, Set.of(RougeMove.DOWN_LEFT, RougeMove.DOWN_RIGHT));
	}

	@GameTest(maxTicks = 1200)
	public void itGoesDownInTheMiddleOfALeap(final GameTestHelper helper) {
		ends(helper, 2, RougeMove.POUNCE, 24, Set.of(RougeMove.DIES));
	}

	/** Out of its petals as well: whatever ends it there, it is itself again to lie down. */
	@GameTest(maxTicks = 1200)
	public void itGoesDownOutOfItsPetals(final GameTestHelper helper) {
		ends(helper, 3, RougeMove.VEIL, 22, Set.of(RougeMove.DIES));
	}

	@GameTest(maxTicks = 1200)
	public void itGoesDownInItsSleep(final GameTestHelper helper) {
		ends(helper, 4, RougeMove.SLEEPS, 30, Set.of(RougeMove.DIES));
	}
}
