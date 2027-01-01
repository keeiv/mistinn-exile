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
		GreatBeast beast = (GreatBeast) BuiltInRegistries.ENTITY_TYPE.getValue(Mistinn.id(kind)).create(level, EntitySpawnReason.EVENT);
		stand(beast, Vec3.atBottomCenterOf(middle));
		BeastWay way = new BeastWay();
		Vec3 sky = Vec3.atBottomCenterOf(middle.offset(9, 30, 9));
		int searches = 0;
		for (int i = 0; i < 8; i++) {
			beast.getNavigation().stop();
			way.toward(beast, sky, 1.0);
			Path part = beast.getNavigation().getPath();
			if (part == null) {
				break;
			}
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
