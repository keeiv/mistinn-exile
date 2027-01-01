package life.shizune.mistinn.living;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The world's blocks as a creature's feet find them, in the creature's own metres: one of twice the size has feet twice as far apart. */
final class BlockGround implements Ground {
	/** How far down it is felt for before there is said to be none. */
	private static final int DEEP = 6;

	/** How high in its block still water stands, for whatever is borne by it. */
	static final double SURFACE = 0.5;
	static final VoxelShape STILL = Block.column(16.0, 0.0, 8.0);

	private final Level level;
	private final DoubleSupplier scale;
	private final BooleanSupplier borne;
	private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();

	BlockGround(final Level level, final DoubleSupplier scale, final BooleanSupplier borne) {
		this.level = level;
		this.scale = scale;
		this.borne = borne;
	}

	@Override
	public double top(final double x, final double z, final double from) {
		double by = this.scale.getAsDouble();
		double height = from * by;
		int bx = (int) Math.floor(x * by);
		int bz = (int) Math.floor(z * by);
		int high = (int) Math.floor(height);
		for (int y = high; y > high - DEEP; y--) {
			this.at.set(bx, y, bz);
			BlockState state = this.level.getBlockState(this.at);
			// it does not stand on leaves: they give under it
			if (state.isAir() || state.is(BlockTags.LEAVES)) {
				continue;
			}
			VoxelShape shape = state.getCollisionShape(this.level, this.at);
			if (shape.isEmpty()) {
				if (this.borne.getAsBoolean() && state.getFluidState().is(FluidTags.WATER) && y + SURFACE <= height + 1.0E-4) {
					return (y + SURFACE) / by;
				}
				continue;
			}
			double top = y + shape.max(Direction.Axis.Y);
			if (top <= height + 1.0E-4) {
				return top / by;
			}
		}
		return from - NOWHERE;
	}

	@Override
	public float water(final double x, final double y, final double z) {
		double by = this.scale.getAsDouble();
		int from = (int) Math.floor(y * by + 0.01);
		int bx = (int) Math.floor(x * by);
		int bz = (int) Math.floor(z * by);
		for (int up = 3; up >= 0; up--) {
			this.at.set(bx, from + up, bz);
			FluidState fluid = this.level.getFluidState(this.at);
			if (fluid.is(FluidTags.WATER)) {
				return (float) ((from + up + fluid.getHeight(this.level, this.at)) / by - y);
			}
		}
		return 0.0F;
	}

	@Override
	public float slick(final double x, final double y, final double z) {
		BlockState under = this.under(x, y, z);
		if (under.is(Blocks.MUD) || under.is(Blocks.MUDDY_MANGROVE_ROOTS) || under.is(Blocks.CLAY)) {
			return 0.6F;
		}
		return under.is(BlockTags.ICE) ? 0.85F : 0.0F;
	}

	/** What lies under a foot set down here. */
	BlockState under(final double x, final double y, final double z) {
		double by = this.scale.getAsDouble();
		return this.level.getBlockState(this.at.set((int) Math.floor(x * by), (int) Math.floor(y * by - 0.05), (int) Math.floor(z * by)));
	}
}
