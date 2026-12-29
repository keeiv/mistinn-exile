package life.shizune.mistinn.trap;

import com.google.common.collect.ImmutableMap;
import life.shizune.mistinn.hunt.BeastAilment;
import life.shizune.mistinn.hunt.BeastMeal;
import life.shizune.mistinn.registry.GearBlocks;
import life.shizune.mistinn.weapon.ElementArrowItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * 帶血肉餌: a haunch of raw meat on the ground, for a great beast to come to ({@link BeastMeal}). {@link #ARROWS} arrows
 * steeped in one thing can be stuck into it. As long as nothing has been at it, it is picked up again with the use key, and
 * the arrows with it.
 */
public final class HaunchBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	/** How much of it has been eaten: none, some, or all but the bone. */
	public static final IntegerProperty EATEN = IntegerProperty.create("eaten", 0, BeastMeal.BITES - 1);
	/** How many arrows go into one. */
	public static final int ARROWS = 2;
	private static final ImmutableMap<Direction.Axis, VoxelShape> SHAPES = ImmutableMap.of(Direction.Axis.Z, Block.box(3.0, 0.0, 0.0, 13.0, 8.0, 16.0),
		Direction.Axis.X, Block.box(0.0, 0.0, 3.0, 16.0, 8.0, 13.0));

	public HaunchBlock(final Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(EATEN, 0));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, EATEN);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		BlockState state = this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
		return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return Block.canSupportCenter(level, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(final BlockState state, final LevelReader level, final ScheduledTickAccess ticks, final BlockPos pos, final Direction side,
		final BlockPos near, final BlockState there, final RandomSource random) {
		return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, level, ticks, pos, side, near, there, random);
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(final BlockState state, final Mirror mirror) {
		return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPES.get(state.getValue(FACING).getAxis());
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected InteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level world, final BlockPos pos, final Player player, final InteractionHand hand,
		final BlockHitResult hit) {
		BeastAilment steeped = ElementArrowItem.steeped(stack);
		if (steeped == null || !(world.getBlockEntity(pos) instanceof HaunchBlockEntity meat) || state.getValue(EATEN) > 0) {
			return super.useItemOn(stack, state, world, pos, player, hand, hit);
		}
		if (world instanceof ServerLevel level) {
			boolean enough = player.hasInfiniteMaterials() || stack.getCount() >= ARROWS;
			if (enough && meat.lace(steeped, player)) {
				stack.consume(ARROWS, player);
				level.playSound(null, pos, SoundEvents.TRIDENT_HIT, SoundSource.BLOCKS, 0.7F, 1.4F);
			} else if (player instanceof ServerPlayer hunter) {
				hunter.sendOverlayMessage(Component.translatable("message.mistinn.haunch." + (enough ? "laced" : "few"), ARROWS));
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (state.getValue(EATEN) > 0) {
			return InteractionResult.PASS;
		}
		ItemStack arrows = level.getBlockEntity(pos) instanceof HaunchBlockEntity meat ? meat.arrows() : ItemStack.EMPTY;
		if (level instanceof ServerLevel && level.removeBlock(pos, false)) {
			for (ItemStack each : new ItemStack[] {new ItemStack(this), arrows}) {
				if (!each.isEmpty() && !player.getInventory().add(each)) {
					Block.popResource(level, pos, each);
				}
			}
			level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.8F, 0.9F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new HaunchBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, GearBlocks.HAUNCH_ENTITY, HaunchBlockEntity::tick);
	}
}
