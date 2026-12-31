package life.shizune.mistinn.test;

import life.shizune.mistinn.living.Body;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.rouge.Rougeveil;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The rougeveil, of which there is only the body so far: it stands where it was put and breathes, and can be opened and shut. */
public final class MistinnRougeTest {
	private static final BlockPos MIDDLE = new BlockPos(-800, 200, -27000);
	/** How long it is looked at: longer than it takes to open everything it has and shut it again. */
	private static final int LASTS = 400;

	@GameTest(maxTicks = 900)
	public void onlyABody(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		MockHunter.force(level, MIDDLE, 48, true);
		Rougeveil[] one = {null};
		float[] most = {0.0F};
		helper.onEachTick(() -> {
			if (one[0] == null) {
				if (!level.isPositionEntityTicking(MIDDLE.offset(32, 0, 32)) || !level.isPositionEntityTicking(MIDDLE.offset(-32, 0, -32))) {
					return;
				}
				for (BlockPos each : BlockPos.betweenClosed(MIDDLE.offset(-32, -1, -32), MIDDLE.offset(32, -1, 32))) {
					level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
				}
				one[0] = HuntEntities.ROUGEVEIL.create(level, EntitySpawnReason.COMMAND);
				one[0].snapTo(MIDDLE.getX() + 0.5, MIDDLE.getY(), MIDDLE.getZ() + 0.5, 70.0F, 0.0F);
				level.addFreshEntity(one[0]);
				return;
			}
			Rougeveil rouge = one[0];
			if (rouge.isRemoved()) {
				return;
			}
			if (rouge.tickCount == 60) {
				rouge.opens();
			}
			this.stands(helper, rouge);
			most[0] = Math.max(most[0], this.apart(rouge));
			if (rouge.tickCount == 80) {
				helper.assertFalse(rouge.hurtServer(level, rouge.damageSources().generic(), 500.0F), "something hurt what is only a body");
			}
			if (rouge.tickCount >= LASTS) {
				float now = this.apart(rouge);
				helper.assertTrue(most[0] > now + 1.2F, "it never opened: its tails came " + most[0] + " apart at most and lie " + now + " apart shut");
				rouge.kill(level);
				helper.assertTrue(rouge.isRemoved(), "it cannot be got rid of");
				helper.succeed();
			}
		});
	}

	/** Where it was put, facing as it did, on its feet, and every joint of it somewhere. */
	private void stands(final GameTestHelper helper, final Rougeveil rouge) {
		Vec3 off = rouge.position().subtract(MIDDLE.getX() + 0.5, MIDDLE.getY(), MIDDLE.getZ() + 0.5);
		helper.assertTrue(off.length() < 0.2, "it went " + off + " from where it was put");
		helper.assertTrue(Math.abs(rouge.getYRot() - 70.0F) < 1.0F, "it turned to " + rouge.getYRot());
		Body body = rouge.body();
		for (int i = 0; i < body.pose.bones.size(); i++) {
			Vector3f at = body.pose.at[i];
			helper.assertTrue(at.isFinite(), "a joint of it is nowhere");
			helper.assertTrue(at.y > -0.3F && at.length() < 34.0F, "a joint of it is at " + at);
		}
	}

	/** How far apart the outermost two of the nine are at their ends. */
	private float apart(final Rougeveil rouge) {
		return (float) rouge.where("plume1c").distanceTo(rouge.where("plume9c"));
	}
}
