package life.shizune.mistinn.hunt;

import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A great beast that cannot get where it is going: once it has come to the end of the way, no further search is made from
 * there, neither by a narrow body nor by the widest, until the goal has moved.
 */
public final class MistinnBeastWayTest {
	private static final BlockPos MIDDLE = new BlockPos(-800, 200, -27400);
	private static final int HALF = 14;

	@GameTest
	public void aNarrowOneLooksOnce(final GameTestHelper helper) {
		looksOnce(helper, "cinderback", MIDDLE);
	}

	@GameTest
	public void theWidestLooksOnce(final GameTestHelper helper) {
		looksOnce(helper, "mistcrown", MIDDLE.offset(160, 0, 0));
	}

	private static void looksOnce(final GameTestHelper helper, final String kind, final BlockPos middle) {
		ServerLevel level = helper.getLevel();
		for (BlockPos at : BlockPos.betweenClosed(middle.offset(-HALF, -1, -HALF), middle.offset(HALF, -1, HALF))) {
			level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
		}
		// the goal is on ground of its own, a gap too wide for any of them away
		BlockPos across = middle.offset(HALF + 24, 0, 0);
		for (BlockPos at : BlockPos.betweenClosed(across.offset(-3, -1, -3), across.offset(3, -1, 3))) {
			level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
		}
		GreatBeast beast = (GreatBeast) BuiltInRegistries.ENTITY_TYPE.getValue(Mistinn.id(kind)).create(level, EntitySpawnReason.EVENT);
		stand(beast, Vec3.atBottomCenterOf(middle));
		BeastWay way = new BeastWay();
		Vec3 goal = Vec3.atBottomCenterOf(across);
		int searches = 0;
		for (int i = 0; i < 8; i++) {
			beast.getNavigation().stop();
			way.toward(beast, goal, 1.0);
			Path part = beast.getNavigation().getPath();
			if (part == null) {
				break;
			}
			helper.assertFalse(part.canReach(), kind + " found a way over the gap");
			searches++;
			// it has walked as far as that goes
			stand(beast, Vec3.atBottomCenterOf(part.getEndNode().asBlockPos()));
		}
		helper.assertTrue(searches > 0 && searches < 5, kind + " looked " + searches + " times for a way that is not there");
		beast.getNavigation().stop();
		way.toward(beast, Vec3.atBottomCenterOf(middle), 1.0);
		helper.assertTrue(beast.getNavigation().getPath() != null, kind + " sets off again once the goal is somewhere else");
		helper.succeed();
	}

	private static void stand(final GreatBeast beast, final Vec3 at) {
		beast.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		beast.setOnGround(true);
	}
}
