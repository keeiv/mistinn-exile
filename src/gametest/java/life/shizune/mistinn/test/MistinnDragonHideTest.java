package life.shizune.mistinn.test;

import java.util.Objects;
import life.shizune.mistinn.client.living.DragonHide;
import life.shizune.mistinn.client.living.Skin;
import life.shizune.mistinn.client.living.Skinner;
import life.shizune.mistinn.client.living.Skins;
import life.shizune.mistinn.dragon.DragonMove;
import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.living.Build;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.living.Skeleton;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** A bone clear of the ground can still leave the edge of the wing beneath it. Check the drawn points. */
public final class MistinnDragonHideTest implements FabricClientGameTest {
	private static final float STEP = 0.05F / 3.0F;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		Skin skin = Objects.requireNonNull(Skins.of("white_dragon"));
		Skeleton bones = Skeleton.of("dragon");
		DragonHide hide = new DragonHide(skin, bones);
		float[] pose = new float[bones.size() * Skinner.BONE];
		float[] at = new float[skin.points() * 3];
		int wrist = bones.find("wing3_l");
		// a trailing point past the far face must stay clear when the fold relaxes
		int tip = bones.find("f4b_l");
		int point = 0;
		while (point < skin.points() && Byte.toUnsignedInt(skin.bones()[point * 4]) != tip) {
			point++;
		}
		MistinnDuelTest.check(point < skin.points(), "missing wing tip");
		int end = point * 3;
		at[end] = 6;
		at[end + 2] = -11;
		hide.pillar(at, 6, -8, 7, 1.5F);
		MistinnDuelTest.check(Math.abs(at[end + 2] + 8) >= 1.5F, "wing tip pulled into the far side of the pillar");
		for (DragonMove move : new DragonMove[] {DragonMove.WAKES, DragonMove.ROAR, DragonMove.BOW, DragonMove.GATE, DragonMove.DIES}) {
			Body body = new Body(bones, Build.DRAGON, (x, z, h) -> 0);
			body.fitWings = true;
			body.followThrough = true;
			body.bearing[Channel.HEAD_Y.ordinal()] = -5;
			body.bearing[Channel.HEAD_Z.ordinal()] = 1.4F;
			body.breaths = 12;
			body.stand(0, 0, 0, 0);
			body.aim(0, 1, 20);
			body.look(0, 1.6, 20, 0);
			for (int i = 0; i < 150; i++) {
				body.step(0, 0, 0, 0, STEP);
			}
			if (move == DragonMove.WAKES) {
				body.play(DragonMove.COILED.clip, 0);
				for (int i = 0; i < 360; i++) {
					body.step(0, 0, 0, 0, STEP);
				}
			}
			body.followThrough = !move.strikes();
			body.play(move.clip, 0);
			int length = Math.round(Objects.requireNonNull(move.clip).length / STEP);
			for (int frame = 1; frame <= length; frame++) {
				body.step(0, 0, 0, 0, STEP);
				if (frame % 3 != 0) {
					continue;
				}
				body.pose.write(pose);
				Skinner.lay(skin, pose, at);
				hide.fit(at, pose, -1L, 0);
				if (move == DragonMove.WAKES) {
					hide.pillar(at, 6, -8, 7, 1.5F);
				}
				for (int i = 0; i < skin.points(); i++) {
					int j = i * 3;
					if (!(at[j + 1] >= 0)) {
						throw new AssertionError(move + " below salt at frame " + frame + ", point " + i);
					}
					if (move == DragonMove.GATE && frame == 132 && Byte.toUnsignedInt(skin.bones()[i * 4]) == wrist) {
						MistinnDuelTest.check(at[j] > 0, "left wrist crossed the face");
					}
					if (move == DragonMove.WAKES && at[j + 1] < 7 && Math.abs(at[j] - 6) < 1.5F && Math.abs(at[j + 2] + 8) < 1.5F) {
						throw new AssertionError("pillar at frame " + frame + ", point " + i);
					}
				}
			}
		}
	}
}
