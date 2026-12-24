package life.shizune.mistinn.work;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** How 獵棧 goes up: a frame round a fire; then walls and a steep roof; then a chimney, lamps, and a beast's horns on the ridge. */
final class LodgePlan {
	private static final int HALF = 3;
	private static final int FRONT = 2;
	private static final int BACK = 7;

	private LodgePlan() {
	}

	static List<WorkPlan> stages() {
		return List.of(frame(), walls(), whole());
	}

	private static BlockState log(final Direction.Axis along) {
		return Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, along);
	}

	private static BlockState stairs(final Direction up) {
		return Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up);
	}

	private static WorkPlan frame() {
		WorkPlan plan = new WorkPlan();
		for (int back : new int[] {FRONT, BACK}) {
			for (int up = 0; up < 3; up++) {
				plan.both(HALF, up, back, log(Direction.Axis.Y));
			}
			plan.fill(-HALF, HALF, 3, 3, back, back, log(Direction.Axis.X));
		}
		for (int back = FRONT + 1; back < BACK; back++) {
			plan.both(HALF, 3, back, log(Direction.Axis.Z));
		}
		return plan.put(0, 0, 4, Blocks.CAMPFIRE)
			.put(-2, 0, 6, Blocks.HAY_BLOCK.defaultBlockState())
			.put(-1, 0, 6, Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X))
			.put(2, 0, 6, log(Direction.Axis.Z)).put(2, 0, 5, log(Direction.Axis.Z));
	}

	private static WorkPlan walls() {
		WorkPlan plan = new WorkPlan();
		BlockState plank = Blocks.SPRUCE_PLANKS.defaultBlockState();
		BlockState foot = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
		BlockState pane = Blocks.GLASS_PANE.defaultBlockState();
		for (int up = 0; up < 3; up++) {
			BlockState wall = up == 0 ? foot : plank;
			for (int back = FRONT + 1; back < BACK; back++) {
				plan.both(HALF, up, back, up == 1 && (back == 4 || back == 5) ? pane : wall);
			}
			plan.both(1, up, FRONT, wall).both(2, up, FRONT, up == 1 ? pane : wall);
			plan.fill(-HALF + 1, HALF - 1, up, up, BACK, BACK, wall);
		}
		plan.put(0, 2, FRONT, plank);
		for (int up = 4; up <= 6; up++) {
			plan.fill(up - 6, 6 - up, up, up, FRONT, FRONT, plank).fill(up - 6, 6 - up, up, up, BACK, BACK, plank);
		}
		for (int back = FRONT - 1; back <= BACK + 1; back++) {
			for (int row = 0; row < 4; row++) {
				plan.put(4 - row, 3 + row, back, stairs(Direction.WEST)).put(row - 4, 3 + row, back, stairs(Direction.EAST));
			}
			plan.put(0, 7, back, Blocks.DARK_OAK_SLAB);
		}
		return plan;
	}

	private static WorkPlan whole() {
		WorkPlan plan = new WorkPlan();
		plan.fill(2, 2, 0, 8, BACK + 1, BACK + 1, Blocks.COBBLED_DEEPSLATE.defaultBlockState()).put(2, 9, BACK + 1, Blocks.CAMPFIRE);
		BlockState tusk = Blocks.BONE_BLOCK.defaultBlockState();
		BlockState root = tusk.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
		plan.both(1, 7, 1, root).both(2, 7, 1, root).both(3, 7, 1, tusk).both(3, 8, 1, tusk).both(3, 9, 1, Blocks.BIRCH_FENCE.defaultBlockState());
		BlockState lamp = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
		return plan.both(HALF, 3, 1, lamp).put(0, 2, 5, lamp).put(0, 3, 5, log(Direction.Axis.X)).put(-1, 3, 5, log(Direction.Axis.X)).put(1, 3, 5, log(Direction.Axis.X))
			.put(-2, 3, 5, log(Direction.Axis.X)).put(2, 3, 5, log(Direction.Axis.X));
	}
}
