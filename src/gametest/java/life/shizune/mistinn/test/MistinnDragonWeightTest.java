package life.shizune.mistinn.test;

import life.shizune.mistinn.dragon.DragonMove;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Build;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.living.Skeleton;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import org.joml.Vector3f;

/** The bones of the white dragon on the salt, measured before the camera and the network come into it. */
public final class MistinnDragonWeightTest {
	private static final float STEP = 0.05F / 3;

	private static Body standing() {
		return standing(true);
	}

	private static Body standing(final boolean detail) {
		Body body = new Body(Skeleton.of("dragon"), Build.DRAGON, (x, z, from) -> 0.0);
		body.followThrough = detail;
		body.bearing[Channel.HEAD_Y.ordinal()] = -5.0F;
		body.bearing[Channel.HEAD_Z.ordinal()] = 1.4F;
		body.breaths = 12.0F;
		body.stand(0, 0, 0, 0);
		body.aim(0, 1, 20);
		body.settle();
		return body;
	}

	private static void go(final Body body, final int steps) {
		for (int i = 0; i < steps; i++) {
			body.step(0, 0, 0, 0, STEP);
		}
	}

	@GameTest
	public void theCoilClearsThePillarBehindTheDragon(final GameTestHelper helper) {
		// the pillar at (6, -21) stands eight blocks behind the mark and has a lamp one block nearer
		Body body = new Body(Skeleton.of("dragon"), Build.DRAGON, (x, z, from) -> {
			int across = (int) Math.floor(x + 0.5) - 6;
			int along = (int) Math.floor(z + 0.5) + 8;
			if (Math.abs(across) <= 1 && Math.abs(along) <= 1) {
				int top = Math.min(7, (int) Math.floor(from));
				return across != 0 && along != 0 && top < 7 ? Math.min(3, top) : top;
			}
			return across == 0 && along == 2 ? Math.min(2, Math.floor(from)) : 0;
		});
		body.followThrough = true;
		body.stand(0, 0, 0, 0);
		body.play(DragonMove.COILED.clip, 0);
		go(body, 16 * 60);
		int ring = body.pose.bones.find("ring");
		int middle = body.pose.bones.find("tail7");
		body.play(DragonMove.WAKES.clip, 0);
		Vector3f last = new Vector3f(body.pose.at[ring]);
		for (int i = 0; i < 15 * 60; i++) {
			go(body, 1);
			Vector3f now = body.pose.at[ring];
			helper.assertTrue(body.pose.at[middle].x < 3.0F && now.y < 2.0F, "the tail climbed the pillar: " + now);
			helper.assertTrue(last.distance(now) < 0.24F, "the tail snapped free of the pillar: " + now);
			last.set(now);
		}
		helper.succeed();
	}

	@GameTest
	public void theTailStaysWoundWhileTheWingsOpen(final GameTestHelper helper) {
		Body body = standing();
		body.play(DragonMove.COILED.clip, 0);
		go(body, 8 * 60);
		int ring = body.pose.bones.find("ring");
		Vector3f resting = new Vector3f(body.pose.at[ring]);
		body.play(DragonMove.WAKES.clip, 0);
		for (int i = 0; i < 5 * 60; i++) {
			go(body, 1);
			float far = resting.distance(body.pose.at[ring]);
			helper.assertTrue(far < 0.6F, "the ring crossed the salt before the hips rose: " + far);
		}
		go(body, 10 * 60);
		helper.assertTrue(resting.distance(body.pose.at[ring]) > 6.0F, "the tail never unwound");
		helper.succeed();
	}

	@GameTest
	public void theRingFollowsTheRoarAndComesToRest(final GameTestHelper helper) {
		Body body = standing();
		body.play(DragonMove.KINDLES.clip, 0);
		go(body, 91 * 3);
		int ring = body.pose.bones.find("ring");
		body.play(DragonMove.ROAR.clip, 0);
		float high = 0.0F;
		float travel = 0.0F;
		float height = body.pose.at[ring].y;
		for (int i = 0; i < 162 * 3; i++) {
			go(body, 1);
			float next = body.pose.at[ring].y;
			high = Math.max(high, next);
			travel += Math.abs(next - height);
			height = next;
		}
		helper.assertTrue(high > 2.0F && high < body.pose.bones.rest(body.pose.bones.find("chest")).y, "the ring should lift but stay below the shoulders: " + high);
		helper.assertTrue(travel < 8.0F, "the tail rose and fell repeatedly: " + travel);
		body.play(DragonMove.GROWL.clip, 0);
		Vector3f last = new Vector3f(body.pose.at[ring]);
		for (int i = 0; i < 240; i++) {
			go(body, 1);
			Vector3f now = body.pose.at[ring];
			helper.assertTrue(last.distance(now) < 0.09F && now.y > 1.0F && now.y < 2.0F, "the ring lashed or bounced during the growl: " + now);
			last.set(now);
		}
		helper.succeed();
	}

	@GameTest
	public void theNearShoulderTakesTheLandingFirst(final GameTestHelper helper) {
		Body body = standing();
		int left = body.pose.bones.find("arm_l");
		int right = body.pose.bones.find("arm_r");
		body.play(DragonMove.ROAR.clip, 0);
		boolean landed = false;
		for (int i = 0; i < 70; i++) {
			go(body, 1);
			if (body.gait.legs[1].struck > 0.0F) {
				landed = true;
				break;
			}
		}
		helper.assertTrue(landed, "the left forefoot did not come down");
		Vector3f foot = new Vector3f(body.pose.at[body.pose.bones.find("hoof1_l")]);
		go(body, 5);
		float near = body.pose.swell[left].x;
		helper.assertTrue(near > body.pose.swell[right].x + 0.02F, "the landing has no local compression");
		helper.assertTrue(foot.distance(body.pose.at[body.pose.bones.find("hoof1_l")]) < 0.1F, "the planted forefoot slid");
		go(body, 35);
		helper.assertTrue(body.pose.swell[left].x < near - 0.01F, "the shoulder did not release");
		helper.succeed();
	}

	@GameTest
	public void theChestDrawsBackAfterTheFirstRoar(final GameTestHelper helper) {
		Body body = standing();
		body.play(DragonMove.ROAR.clip, 0);
		int chest = body.pose.bones.find("chest");
		go(body, 96);
		float forward = body.pose.at[chest].z;
		go(body, 28);
		float back = body.pose.at[chest].z;
		helper.assertTrue(forward - back > 0.15F, "the chest held still through the recoil: " + forward + " to " + back);
		helper.succeed();
	}

	@GameTest
	public void aBlowToTheHeadReachesTheHindLegsLate(final GameTestHelper helper) {
		Body body = standing();
		int head = body.pose.bones.find("head");
		int hip = body.pose.bones.find("pelvis");
		int hoof = body.pose.bones.find("hoof2_l");
		float high = body.pose.at[hip].y;
		float ahead = body.pose.at[head].z;
		Vector3f foot = new Vector3f(body.pose.at[hoof]);
		body.play(DragonMove.FLINCH_HEAD.clip, 0);
		go(body, 9);
		helper.assertTrue(ahead - body.pose.at[head].z > 1.0F && high - body.pose.at[hip].y < 0.08F, "the head must give first");
		go(body, 20);
		helper.assertTrue(high - body.pose.at[hip].y > 0.16F, "the hind legs did not catch the recoil");
		helper.assertTrue(foot.distance(body.pose.at[hoof]) < 0.1F, "the planted hind foot slid");
		go(body, 47);
		helper.assertTrue(Math.abs(high - body.pose.at[hip].y) < 0.06F, "the hip did not settle");
		helper.succeed();
	}

	@GameTest
	public void theChargeLandsWhereTheHeadIsShown(final GameTestHelper helper) {
		Body shown = standing(true);
		Body striking = standing(false);
		shown.followThrough = !DragonMove.CHARGE.strikes();
		int head = shown.pose.bones.find("head");
		int foot = shown.pose.bones.find("toes1_l");
		var charge = DragonMove.CHARGE.clip;
		shown.play(charge, 0);
		striking.play(charge, 0);
		float far = 0.0F;
		for (int i = 1; i <= 189; i++) {
			float z = charge.at(Channel.GO_AHEAD, i * STEP);
			shown.step(0, 0, z, 0, STEP);
			striking.step(0, 0, z, 0, STEP);
			if (i * STEP >= 1.28F) {
				far = Math.max(far, shown.pose.at[head].distance(striking.pose.at[head]));
				far = Math.max(far, shown.pose.at[foot].distance(striking.pose.at[foot]));
			}
		}
		helper.assertTrue(far < 0.01F, "the charging body left the reach of its blow: " + far);
		helper.succeed();
	}

	@GameTest
	public void theForefeetTakeMoreWeightWhenBraking(final GameTestHelper helper) {
		Body body = standing();
		double z = 0;
		float pushing = 0;
		float braking = 0;
		for (int i = 0; i < 240; i++) {
			float pace = (120 - Math.abs(120 - i)) * 0.075F;
			z += pace * STEP;
			body.step(0, 0, z, 0, STEP);
			float fore = body.gait.legs[1].load + body.gait.legs[3].load;
			if (i < 120) {
				pushing += fore;
			} else {
				braking += fore;
			}
		}
		helper.assertTrue((braking - pushing) / 120 > 0.07F, "the forefeet took the same load setting off as stopping: " + pushing / 120 + " and " + braking / 120);
		helper.succeed();
	}
}
