package life.shizune.mistinn.block;

import life.shizune.mistinn.registry.MistinnBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A plant of the Rust Reef (chain kelp): it grows on the reef's moss and stone, and on end stone. */
public class ReefPlantBlock extends VegetationBlock {
	private static final VoxelShape SHAPE = Block.column(10.0, 0.0, 15.0);

	public ReefPlantBlock(final Properties properties) {
		super(properties);
	}

	@Override
	protected boolean mayPlaceOn(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return state.is(MistinnBlocks.TIDE_MOSS) || state.is(MistinnBlocks.RUST_TIDE_STONE) || state.is(Blocks.END_STONE);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}
}
