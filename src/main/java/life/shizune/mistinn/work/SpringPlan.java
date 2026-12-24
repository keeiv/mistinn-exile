package life.shizune.mistinn.work;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** How 溫泉 goes up: a pool with a rim of rocks and a step to it; then screens round three sides, and lamps; then a roof on posts over it all. */
final class SpringPlan {
	private static final int HALF = 4;
	private static final int RIM = 3;
	private static final int FRONT = 2;
	private static final int BACK = 7;
	private static final int EAVES = 4;

	private SpringPlan() {
	}

	static List<WorkPlan> stages() {
		return List.of(pool(), screens(), roof());
	}

	private static BlockState of(final Block block) {
		return block.defaultBlockState();
	}

	private static BlockState log(final Direction.Axis along) {
		return of(Blocks.STRIPPED_SPRUCE_LOG).setValue(RotatedPillarBlock.AXIS, along);
	}

	private static WorkPlan pool() {
		WorkPlan plan = new WorkPlan();
		BlockState[] rocks = {of(Blocks.ANDESITE), of(Blocks.MOSSY_COBBLESTONE), of(Blocks.STONE), of(Blocks.TUFF)};
		plan.fill(-RIM, RIM, 0, 0, FRONT, BACK, of(Blocks.WATER));
		for (int across = -RIM; across <= RIM; across++) {
			plan.put(across, 0, FRONT, rocks[Math.floorMod(across * 3, rocks.length)]).put(across, 0, BACK, rocks[Math.floorMod(across * 5 + 1, rocks.length)]);
		}
		for (int back = FRONT; back <= BACK; back++) {
			plan.put(-RIM, 0, back, rocks[Math.floorMod(back * 3 + 2, rocks.length)]).put(RIM, 0, back, rocks[Math.floorMod(back * 5, rocks.length)]);
		}
		plan.fill(-1, 1, 0, 0, FRONT - 1, FRONT - 1, of(Blocks.ANDESITE_STAIRS).setValue(StairBlock.FACING, Direction.NORTH));
		return plan.put(-RIM, 1, BACK, of(Blocks.MOSSY_COBBLESTONE)).put(-RIM + 1, 1, BACK, of(Blocks.ANDESITE_SLAB)).put(RIM, 1, BACK - 1, of(Blocks.TUFF_SLAB));
	}

	private static WorkPlan screens() {
		WorkPlan plan = new WorkPlan();
		BlockState cane = of(Blocks.BAMBOO_PLANKS);
		plan.fill(-HALF, HALF, 0, 1, BACK + 1, BACK + 1, cane).fill(-HALF, HALF, 2, 2, BACK + 1, BACK + 1, of(Blocks.BAMBOO_FENCE));
		for (int back = FRONT + 2; back <= BACK; back++) {
			plan.both(HALF, 0, back, cane).both(HALF, 1, back, cane).both(HALF, 2, back, of(Blocks.BAMBOO_FENCE));
		}
		for (int up = 0; up < EAVES; up++) {
			plan.both(HALF, up, FRONT + 1, log(Direction.Axis.Y)).both(HALF, up, BACK + 1, log(Direction.Axis.Y));
		}
		return plan.both(RIM, 1, FRONT, of(Blocks.LANTERN));
	}

	private static WorkPlan roof() {
		WorkPlan plan = new WorkPlan();
		plan.fill(-HALF, HALF, EAVES, EAVES, FRONT + 1, FRONT + 1, log(Direction.Axis.X)).fill(-HALF, HALF, EAVES, EAVES, BACK + 1, BACK + 1, log(Direction.Axis.X));
		for (int back = FRONT + 2; back <= BACK; back++) {
			plan.both(HALF, EAVES, back, log(Direction.Axis.Z));
		}
		for (int row = 0; row < 4; row++) {
			int near = FRONT + row;
			int far = BACK + 2 - row;
			for (int across = -HALF - 1; across <= HALF + 1; across++) {
				plan.put(across, EAVES + row, near, of(Blocks.SPRUCE_STAIRS).setValue(StairBlock.FACING, Direction.NORTH));
				plan.put(across, EAVES + row, far, of(Blocks.SPRUCE_STAIRS).setValue(StairBlock.FACING, Direction.SOUTH));
			}
			for (int back = near + 1; row > 0 && back < far; back++) {
				plan.both(HALF, EAVES + row, back, of(Blocks.BAMBOO_PLANKS));
			}
		}
		plan.fill(-HALF, HALF, EAVES + 2, EAVES + 2, FRONT + 3, FRONT + 3, log(Direction.Axis.X));
		return plan.both(2, EAVES + 1, FRONT + 3, of(Blocks.LANTERN).setValue(LanternBlock.HANGING, true));
	}
}
