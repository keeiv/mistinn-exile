package life.shizune.mistinn.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

/** A lamp that burns of itself: what lies in it gives the light, and a redstone signal hushes it, the other way round from a redstone lamp. */
public class QuietLampBlock extends Block {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/** How long it stays dark after the signal is gone, so that a flickering one does not make it stutter. */
	private static final int WAKES = 4;

	public QuietLampBlock(final Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(LIT, true));
	}

	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(LIT, !context.getLevel().hasNeighborSignal(context.getClickedPos()));
	}

	@Override
	protected void neighborChanged(final BlockState state, final Level level, final BlockPos pos, final Block block,
		final @Nullable Orientation orientation, final boolean movedByPiston) {
		if (level.isClientSide() || state.getValue(LIT) != level.hasNeighborSignal(pos)) {
			return;
		}
		if (state.getValue(LIT)) {
			level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
		} else {
			level.scheduleTick(pos, this, WAKES);
		}
	}

	@Override
	protected void tick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (!state.getValue(LIT) && !level.hasNeighborSignal(pos)) {
			level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIT);
	}
}
