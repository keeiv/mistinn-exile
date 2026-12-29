package life.shizune.mistinn.trap;

import java.util.Locale;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.hunt.Trap;
import life.shizune.mistinn.registry.GearBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A trap in the ground ({@link Trap}): it takes three blocks by three of open, level ground, and lies there until a great
 * beast treads on it or it has been out for too long. Not yet sprung, a hunter takes it up again as it was; sprung, it
 * holds as long as the beast is in it, and is spent.
 */
public final class TrapBlock extends BaseEntityBlock {
	/** Whether a beast is in it now. */
	public static final BooleanProperty SPRUNG = BooleanProperty.create("sprung");
	private static final VoxelShape STANDS = Block.box(3.0, 0.0, 3.0, 13.0, 12.0, 13.0);
	private static final VoxelShape FLAT = Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);

	/** Whether one can be set in a place, or what is wrong with it. */
	public enum Ground {
		FIT, UNEVEN, HARD, DUEL;

		/** The words for what is wrong. */
		public String told() {
			return "message.mistinn.trap." + this.name().toLowerCase(Locale.ROOT);
		}
	}

	public final Trap trap;

	public TrapBlock(final Trap trap, final Properties properties) {
		super(properties);
		this.trap = trap;
		this.registerDefaultState(this.stateDefinition.any().setValue(SPRUNG, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SPRUNG);
	}

	/** Whether this trap can be set with its middle here. */
	public static Ground ground(final Level level, final BlockPos middle, final Trap trap) {
		if (DuelService.practice(level)) {
			return Ground.DUEL;
		}
		boolean hard = false;
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))) {
			BlockState here = level.getBlockState(pos);
			BlockState under = level.getBlockState(pos.below());
			if (!here.isAir() && !here.canBeReplaced() || !here.getFluidState().isEmpty() || !under.isFaceSturdy(level, pos.below(), Direction.UP)) {
				return Ground.UNEVEN;
			}
			hard |= trap == Trap.SINKSTAKE && !under.is(BlockTags.MINEABLE_WITH_SHOVEL);
		}
		return hard ? Ground.HARD : Ground.FIT;
	}

	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		return ground(context.getLevel(), context.getClickedPos(), this.trap) == Ground.FIT ? this.defaultBlockState() : null;
	}

	@Override
	public void setPlacedBy(final Level level, final BlockPos pos, final BlockState state, final @Nullable LivingEntity by, final ItemStack stack) {
		super.setPlacedBy(level, pos, state, by, stack);
		if (by instanceof ServerPlayer hunter) {
			TrapBlockEntity.set(hunter, this.trap, pos);
		}
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(final BlockState state, final LevelReader level, final ScheduledTickAccess ticks, final BlockPos pos, final Direction side,
		final BlockPos neighbourPos, final BlockState neighbour, final RandomSource random) {
		return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
	}

	@Override
	protected float getDestroyProgress(final BlockState state, final Player player, final BlockGetter level, final BlockPos pos) {
		// nobody gets at it under a beast
		return state.getValue(SPRUNG) ? 0.0F : super.getDestroyProgress(state, player, level, pos);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return state.getValue(SPRUNG) ? FLAT : STANDS;
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new TrapBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, GearBlocks.TRAP_ENTITY, TrapBlockEntity::tick);
	}
}
