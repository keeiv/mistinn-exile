package life.shizune.mistinn.work;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** How 鑄場 goes up: a hearth of three fires; then a stone shed open at the front, its chimney through the roof; then the stack as high again, and what stands about it. */
final class FoundryPlan {
	private static final int HALF = 3;
	private static final int FRONT = 2;
	private static final int BACK = 7;
	private static final int HEARTH = 5;
	private static final int ROOF = 4;

	private FoundryPlan() {
	}

	static List<WorkPlan> stages() {
		return List.of(hearth(), shed(), stack());
	}

	private static BlockState of(final Block block) {
		return block.defaultBlockState();
	}

	private static WorkPlan hearth() {
		WorkPlan plan = new WorkPlan();
		plan.fill(-1, 1, 0, 2, HEARTH, HEARTH + 1, of(Blocks.DEEPSLATE_BRICKS));
		plan.fill(-1, 1, 1, 1, HEARTH, HEARTH, of(Blocks.FURNACE).setValue(FurnaceBlock.FACING, Direction.SOUTH).setValue(FurnaceBlock.LIT, true));
		plan.fill(-1, 1, 3, 3, HEARTH, HEARTH, of(Blocks.DEEPSLATE_BRICK_STAIRS).setValue(StairBlock.FACING, Direction.NORTH));
		plan.fill(-1, 1, 3, 3, HEARTH + 1, HEARTH + 1, of(Blocks.DEEPSLATE_BRICKS));
		return plan.both(2, 0, HEARTH, of(Blocks.COAL_BLOCK)).put(2, 0, HEARTH, of(Blocks.POLISHED_BLACKSTONE));
	}

	/** How high the roof is this far back, sloping up from the front by half a block at a time. */
	private static int height(final int back) {
		return ROOF + (back - FRONT + 1) / 2;
	}

	private static WorkPlan shed() {
		WorkPlan plan = new WorkPlan();
		BlockState brick = of(Blocks.DEEPSLATE_BRICKS);
		BlockState post = of(Blocks.POLISHED_BLACKSTONE_BRICKS);
		for (int up = 0; up < ROOF; up++) {
			plan.both(HALF, up, FRONT, post).both(HALF, up, BACK, post);
		}
		for (int back = FRONT + 1; back < BACK; back++) {
			for (int up = back <= HEARTH - 1 ? ROOF - 1 : 0; up < height(back); up++) {
				plan.both(HALF, up, back, brick);
			}
		}
		plan.fill(-HALF + 1, HALF - 1, 0, height(BACK) - 1, BACK, BACK, brick);
		for (int up = ROOF; up < height(BACK); up++) {
			plan.both(HALF, up, BACK, brick);
		}
		plan.fill(-HALF + 1, HALF - 1, ROOF - 1, ROOF - 1, FRONT, FRONT, post);
		for (int back = FRONT - 1; back <= BACK + 1; back++) {
			BlockState tile = of(Blocks.DEEPSLATE_TILE_SLAB).setValue(SlabBlock.TYPE, (back - FRONT) % 2 == 0 ? SlabType.BOTTOM : SlabType.TOP);
			int up = back < FRONT ? ROOF - 1 : (back - FRONT) % 2 == 0 ? height(back) : height(back) - 1;
			for (int across = -HALF - 1; across <= HALF + 1; across++) {
				if (Math.abs(across) > 1 || back < HEARTH || back > HEARTH + 1) {
					plan.put(across, up, back, tile);
				}
			}
		}
		return plan.fill(-1, 1, ROOF, height(BACK) + 1, HEARTH, HEARTH + 1, brick);
	}

	private static WorkPlan stack() {
		WorkPlan plan = new WorkPlan();
		int foot = height(BACK) + 2;
		plan.fill(-1, 1, foot, foot, HEARTH, HEARTH, of(Blocks.DEEPSLATE_BRICK_STAIRS).setValue(StairBlock.FACING, Direction.NORTH));
		plan.fill(-1, 1, foot, foot, HEARTH + 1, HEARTH + 1, of(Blocks.DEEPSLATE_BRICKS));
		plan.fill(-1, 1, foot + 1, foot + 4, HEARTH + 1, HEARTH + 1, of(Blocks.POLISHED_BLACKSTONE_BRICKS));
		plan.fill(-1, 1, foot + 5, foot + 5, HEARTH + 1, HEARTH + 1, of(Blocks.CAMPFIRE));
		BlockState lamp = of(Blocks.LANTERN).setValue(LanternBlock.HANGING, true);
		// a crucible by the hearth, full, and what is waiting to go in it
		plan.put(-2, 0, 3, of(Blocks.SHROOMLIGHT)).put(-2, 1, 3, of(Blocks.STAINED_GLASS.orange())).put(-2, 0, 4, of(Blocks.POLISHED_BLACKSTONE));
		plan.put(2, 0, 3, of(Blocks.GRINDSTONE)).put(2, 0, 4, of(Blocks.COAL_BLOCK));
		return plan.both(2, ROOF - 2, FRONT, lamp);
	}
}
