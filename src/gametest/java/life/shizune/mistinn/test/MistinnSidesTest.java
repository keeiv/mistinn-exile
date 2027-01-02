package life.shizune.mistinn.test;

import java.util.UUID;
import life.shizune.mistinn.boss.Observation;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.boss.Study;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;

/** Which way somebody rolled, as it is learned by something so large that they may stand right up against it, or under it. */
public final class MistinnSidesTest {
	private static final int SIGHT = 3;
	private static final int BEGINS = 5;
	private static final int ROLLS = 12;
	private static final int STRIKES = 25;
	private static final double WALK = 0.2;
	private static final double ROLL = 0.38;

	/** One roll out of a walk, and what is learned of it. */
	private static Response learned(final Vec3 away, final double near, final Vec3 walks, final Vec3 rolls) {
		Study study = new Study();
		study.sight(SIGHT);
		UUID who = new UUID(0L, 1L);
		Vec3 at = new Vec3(100.0, 64.0, -40.0);
		for (int tick = 0; tick < STRIKES + 20; tick++) {
			if (tick == BEGINS) {
				study.lesson("sides", who, at, away, near, tick, STRIKES, STRIKES + 4, STRIKES + 12);
			}
			boolean rolling = tick >= ROLLS && tick < ROLLS + 12;
			Vec3 goes = rolling ? rolls.scale(ROLL) : tick < ROLLS ? walks.scale(WALK) : Vec3.ZERO;
			at = at.add(goes);
			study.watch(new Observation(tick, at, goes, 0.0F, rolling ? PlayerAction.ROLL : PlayerAction.WALK, 100.0F, false, 3.0), tick, at, false);
		}
		return study.model().last();
	}

	/** Whichever way its body lies, however near they are to it, and wherever they were walking as it began. */
	@GameTest(maxTicks = 40)
	public void leftIsLeftRightUpAgainstIt(final GameTestHelper helper) {
		for (int turn = 0; turn < 360; turn += 15) {
			double round = Math.toRadians(turn);
			Vec3 away = new Vec3(Math.sin(round), 0.0, Math.cos(round));
			Vec3 left = new Vec3(-away.z, 0.0, away.x);
			for (double near : new double[] {0.0, 0.4, 3.0}) {
				for (Vec3 walks : new Vec3[] {Vec3.ZERO, away, away.scale(-1.0), left, left.scale(-1.0)}) {
					this.is(helper, Response.ROLL_LEFT, away, near, walks, left);
					this.is(helper, Response.ROLL_RIGHT, away, near, walks, left.scale(-1.0));
					this.is(helper, Response.ROLL_BACK, away, near, walks, away);
					this.is(helper, Response.ROLL_IN, away, near, walks, away.scale(-1.0));
				}
			}
		}
		helper.succeed();
	}

	private void is(final GameTestHelper helper, final Response answer, final Vec3 away, final double near, final Vec3 walks, final Vec3 rolls) {
		Response learned = learned(away, near, walks, rolls);
		helper.assertTrue(learned == answer, answer + " is taken for " + learned + ", " + near + " off it, away being " + away + " and they walking " + walks);
	}
}
