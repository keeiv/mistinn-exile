package life.shizune.mistinn.test;

import life.shizune.mistinn.client.body.BodyHud;
import life.shizune.mistinn.client.skytow.SkytowHud;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.HumanoidArm;
import static life.shizune.mistinn.test.MistinnClientGameTest.check;

/** 曳空蟲 beside the hotbar: however many there are, and whichever hand the hunter favours, none is drawn over the body or over another. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBugRowTest implements FabricClientGameTest {
	private static final int WIDE = 427;
	private static final int HIGH = 240;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		for (HumanoidArm arm : HumanoidArm.values()) {
			int left = BodyHud.left(WIDE, arm);
			int[] body = {left, BodyHud.top(HIGH), left + 24, HIGH - 1};
			for (int held = 1; held <= 6; held++) {
				for (int bug = 0; bug < held; bug++) {
					int[] at = SkytowHud.place(WIDE, HIGH, arm, bug, held);
					check(apart(at, body), "bug " + bug + " of " + held + " is clear of the body, main hand " + arm);
					for (int other = 0; other < bug; other++) {
						check(apart(at, SkytowHud.place(WIDE, HIGH, arm, other, held)), "bugs " + other + " and " + bug + " of " + held + " are apart");
					}
				}
			}
		}
	}

	private static boolean apart(final int[] a, final int[] b) {
		return a[2] <= b[0] || b[2] <= a[0] || a[3] <= b[1] || b[3] <= a[1];
	}
}
