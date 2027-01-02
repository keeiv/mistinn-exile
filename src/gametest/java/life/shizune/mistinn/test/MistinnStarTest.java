package life.shizune.mistinn.test;

import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.star.Starwake;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The starwake, of which there is only the body so far: it stands where it was put and breathes, and can be opened and shut. */
public final class MistinnStarTest {
	private static final BlockPos MIDDLE = new BlockPos(-600, 200, -27600);
	/** How long it is looked at: longer than it takes to throw its arms wide and fold them again. */
	private static final int LASTS = 320;
	private static final float FACES = 70.0F;

	@GameTest(maxTicks = 700)
	public void onlyABody(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		MockHunter.force(level, MIDDLE, 48, true);
		Starwake[] one = {null};
		float[] most = {0.0F};
		helper.onEachTick(() -> {
			if (one[0] == null) {
				if (!level.isPositionEntityTicking(MIDDLE.offset(32, 0, 32)) || !level.isPositionEntityTicking(MIDDLE.offset(-32, 0, -32))) {
					return;
				}
				for (BlockPos each : BlockPos.betweenClosed(MIDDLE.offset(-32, -1, -32), MIDDLE.offset(32, -1, 32))) {
					level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
				}
				one[0] = HuntEntities.STARWAKE.create(level, EntitySpawnReason.COMMAND);
				one[0].snapTo(MIDDLE.getX() + 0.5, MIDDLE.getY(), MIDDLE.getZ() + 0.5, FACES, 0.0F);
				level.addFreshEntity(one[0]);
				return;
			}
			Starwake star = one[0];
			if (star.isRemoved()) {
				return;
			}
			if (star.tickCount == 40) {
				star.opens();
			}
			this.stands(helper, star);
			most[0] = Math.max(most[0], this.apart(star));
			if (star.tickCount == 60) {
				helper.assertFalse(star.hurtServer(level, star.damageSources().generic(), 500.0F), "something hurt what is only a body");
			}
			if (star.tickCount >= LASTS) {
				float now = this.apart(star);
				helper.assertTrue(most[0] > now + 12.0F, "it never opened: its blades came " + most[0] + " apart at most and lie " + now + " apart shut");
				star.kill(level);
				helper.assertTrue(star.isRemoved(), "it cannot be got rid of");
				helper.succeed();
			}
		});
	}

	/** Where it was put, facing as it did, on its feet, and every joint of it somewhere. */
	private void stands(final GameTestHelper helper, final Starwake star) {
		Vec3 off = star.position().subtract(MIDDLE.getX() + 0.5, MIDDLE.getY(), MIDDLE.getZ() + 0.5);
		helper.assertTrue(off.length() < 0.2, "it went " + off + " from where it was put");
		helper.assertTrue(Math.abs(star.getYRot() - FACES) < 1.0F, "it turned to " + star.getYRot());
		Body body = star.body();
		for (int i = 0; i < body.pose.bones.size(); i++) {
			Vector3f at = body.pose.at[i];
			String name = body.pose.bones.name(i);
			helper.assertTrue(at.isFinite(), name + " is nowhere");
			helper.assertTrue(at.y > -0.3F && at.length() < 30.0F, name + " is at " + at);
		}
	}

	/** How far apart the long blades of either side are, half way along. */
	private float apart(final Starwake star) {
		return (float) star.where("lance2b_l").distanceTo(star.where("lance2b_r"));
	}
}
