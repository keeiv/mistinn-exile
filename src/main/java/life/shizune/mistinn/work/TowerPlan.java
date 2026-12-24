package life.shizune.mistinn.work;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** How 瞭望塔 goes up: four legs and a deck; as high again; then a roof with a lamp under it. */
final class TowerPlan {
	private static final int HALF = 2;
	private static final int NEAR = 1;
	private static final int MIDDLE = 3;
	private static final int FAR = 5;
	private static final int DECK = 5;
	private static final int TOP = 10;

	private TowerPlan() {
	}

	static List<WorkPlan> stages() {
		return List.of(tier(0, DECK), tier(DECK, TOP), roof());
	}

	private static BlockState log(final Direction.Axis along) {
		return Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, along);
	}

	/** One tier: its legs with braces half way, the pole with the ladder up it, and a railed deck over them. */
	private static WorkPlan tier(final int low, final int deck) {
		WorkPlan plan = new WorkPlan();
		BlockState fence = Blocks.SPRUCE_FENCE.defaultBlockState();
		plan.fill(-HALF, HALF, deck, deck, NEAR, FAR, Blocks.SPRUCE_PLANKS.defaultBlockState());
		for (int up = low; up <= deck; up++) {
			plan.both(HALF, up, NEAR, log(Direction.Axis.Y)).both(HALF, up, FAR, log(Direction.Axis.Y));
			plan.put(0, up, MIDDLE, log(Direction.Axis.Y)).put(0, up, MIDDLE - 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
		}
		int brace = low + 2;
		plan.fill(-1, 1, brace, brace, FAR, FAR, fence);
		for (int back = NEAR + 1; back < FAR; back++) {
			plan.both(HALF, brace, back, fence);
		}
		plan.fill(-1, 1, deck + 1, deck + 1, NEAR, NEAR, fence).fill(-1, 1, deck + 1, deck + 1, FAR, FAR, fence);
		for (int back = NEAR; back <= FAR; back++) {
			plan.both(HALF, deck + 1, back, fence);
		}
		return plan;
	}

	private static WorkPlan roof() {
		WorkPlan plan = new WorkPlan();
		int eaves = TOP + 4;
		for (int up = TOP + 1; up < eaves; up++) {
			plan.both(HALF, up, NEAR, log(Direction.Axis.Y)).both(HALF, up, FAR, log(Direction.Axis.Y));
		}
		for (int row = 0; row < 3; row++) {
			int out = HALF + 1 - row;
			for (int along = -out; along <= out; along++) {
				plan.put(along, eaves + row, MIDDLE - out, stairs(Direction.NORTH)).put(along, eaves + row, MIDDLE + out, stairs(Direction.SOUTH));
			}
			for (int back = MIDDLE - out + 1; back < MIDDLE + out; back++) {
				plan.put(-out, eaves + row, back, stairs(Direction.EAST)).put(out, eaves + row, back, stairs(Direction.WEST));
			}
		}
		Block cap = Blocks.DARK_OAK_PLANKS;
		plan.put(0, eaves + 2, MIDDLE, cap).put(0, eaves + 3, MIDDLE, Blocks.DARK_OAK_FENCE);
		plan.put(0, eaves + 1, MIDDLE, Blocks.DARK_OAK_FENCE).put(0, eaves, MIDDLE, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
		return plan.both(1, TOP + 1, FAR - 1, Blocks.HAY_BLOCK.defaultBlockState());
	}

	private static BlockState stairs(final Direction up) {
		return Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up);
	}
}
