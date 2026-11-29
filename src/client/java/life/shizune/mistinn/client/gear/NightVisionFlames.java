package life.shizune.mistinn.client.gear;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LavaCauldronBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Where a flame or a lamp actually burns, as the goggles show it: only the light itself turns white, not what holds it.
 * A torch shows its burning tip, a lantern the glass band round its middle (the frame and the cap stay dark), a candle
 * the flame over its wick, a furnace the mouth in its front, a pumpkin lantern its eyes and mouth, a campfire the fire
 * over the logs. A block that is light through and through (glowstone, a sea lantern, a lamp) shows whole, and so does
 * anything not known here.
 */
public final class NightVisionFlames {
	/** How far a white box stands out from the faces it covers, so it is drawn in front of them. */
	private static final double OUT = 0.012;
	private static final double PX = 1.0 / 16.0;

	private NightVisionFlames() {
	}

	/** The boxes (in the block's own space) that show white for this burning block. */
	public static List<AABB> core(final BlockState state, final BlockGetter world, final BlockPos pos) {
		Block block = state.getBlock();
		if (block instanceof WallTorchBlock) {
			// the stick leans out from the wall, but its tip is still nearer the wall than the block's middle: the flame
			// sits where the block's own flame rises
			Direction wall = state.getValue(WallTorchBlock.FACING).getOpposite();
			double x = 0.5 + 0.27 * wall.getStepX();
			double z = 0.5 + 0.27 * wall.getStepZ();
			return List.of(around(x, 0.88, z, 1.3 * PX, 2.0 * PX));
		}
		if (block instanceof TorchBlock) {
			// the stick is two pixels across and ten high; its last few pixels burn, and the flame over them
			return List.of(new AABB(6.8 * PX, 8.5 * PX, 6.8 * PX, 9.2 * PX, 11.6 * PX, 9.2 * PX));
		}
		if (block instanceof LanternBlock) {
			// the glass band round the body's middle; the base, the frame's top and the cap stay dark
			double lift = state.getValue(LanternBlock.HANGING) ? PX : 0.0;
			return List.of(new AABB(5 * PX, 1.5 * PX + lift, 5 * PX, 11 * PX, 5.5 * PX + lift, 11 * PX).inflate(OUT));
		}
		if (block instanceof CandleBlock) {
			return wicks(candles(state.getValue(CandleBlock.CANDLES)));
		}
		if (block instanceof CandleCakeBlock) {
			return wicks(List.of(new double[] {8, 16, 8}));
		}
		if (block instanceof AbstractCandleBlock) {
			return whole(state, world, pos);
		}
		if (block instanceof CampfireBlock) {
			// the fire stands over the middle of the logs
			return List.of(new AABB(4 * PX, 4 * PX, 4 * PX, 12 * PX, 13 * PX, 12 * PX));
		}
		if (block instanceof BaseFireBlock) {
			return List.of(new AABB(0.15, 0.0, 0.15, 0.85, 0.8, 0.85));
		}
		if (block instanceof AbstractFurnaceBlock && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			// the mouth low in the front face
			return List.of(front(state.getValue(BlockStateProperties.HORIZONTAL_FACING), 3, 1, 13, 6));
		}
		if (state.is(Blocks.JACK_O_LANTERN) && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			// the carved eyes and mouth
			Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
			return List.of(front(facing, 3, 9, 6, 12), front(facing, 10, 9, 13, 12), front(facing, 3, 4, 13, 7));
		}
		if (block instanceof LavaCauldronBlock) {
			// the lava, not the iron round it
			return List.of(new AABB(2 * PX, 14.5 * PX, 2 * PX, 14 * PX, 15 * PX + OUT, 14 * PX));
		}
		return whole(state, world, pos);
	}

	/** The block's own shape, or a flame's size where it has next to none (a light left by a flare). */
	private static List<AABB> whole(final BlockState state, final BlockGetter world, final BlockPos pos) {
		VoxelShape shape = state.getShape(world, pos);
		if (shape.isEmpty() || shape.bounds().getYsize() < 0.2) {
			return List.of(new AABB(0.15, 0.0, 0.15, 0.85, 0.8, 0.85));
		}
		List<AABB> boxes = new ArrayList<>();
		for (AABB box : shape.toAabbs()) {
			boxes.add(box.inflate(OUT));
		}
		return boxes;
	}

	/** Where each candle's flame burns, by how many candles stand in the block (in pixels, as the game lights them). */
	private static List<double[]> candles(final int count) {
		return switch (count) {
			case 2 -> List.of(new double[] {6, 7, 8}, new double[] {10, 8, 7});
			case 3 -> List.of(new double[] {8, 5, 10}, new double[] {6, 7, 8}, new double[] {9, 8, 7});
			case 4 -> List.of(new double[] {7, 5, 9}, new double[] {10, 7, 9}, new double[] {6, 7, 6}, new double[] {9, 8, 6});
			default -> List.of(new double[] {8, 8, 8});
		};
	}

	/** A small flame over each wick. */
	private static List<AABB> wicks(final List<double[]> flames) {
		List<AABB> boxes = new ArrayList<>();
		for (double[] at : flames) {
			boxes.add(around(at[0] * PX, at[1] * PX + 0.5 * PX, at[2] * PX, 0.9 * PX, 1.3 * PX));
		}
		return boxes;
	}

	/** A box round a point: {@code half} across either way, {@code up} up and down. */
	private static AABB around(final double x, final double y, final double z, final double half, final double up) {
		return new AABB(x - half, y - up, z - half, x + half, y + up, z + half);
	}

	/**
	 * A thin plate on the face the block looks out of, from pixel ({@code x0}, {@code y0}) to ({@code x1}, {@code y1}) as
	 * seen from in front (x across from the viewer's left, y up).
	 */
	private static AABB front(final Direction facing, final double x0, final double y0, final double x1, final double y1) {
		double a = x0 * PX;
		double b = x1 * PX;
		double lo = y0 * PX;
		double hi = y1 * PX;
		return switch (facing) {
			// looking out north, the viewer faces south: their left is east (x = 1 - a)
			case NORTH -> new AABB(1.0 - b, lo, -OUT, 1.0 - a, hi, OUT);
			case SOUTH -> new AABB(a, lo, 1.0 - OUT, b, hi, 1.0 + OUT);
			// looking out west, the viewer's left is north (z = a)
			case WEST -> new AABB(-OUT, lo, a, OUT, hi, b);
			default -> new AABB(1.0 - OUT, lo, 1.0 - b, 1.0 + OUT, hi, 1.0 - a);
		};
	}
}
