package life.shizune.mistinn.field;

import life.shizune.mistinn.Mistinn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * 拒馬: sharpened stakes lashed to a beam. Creatures go round it if there is a way round. Whatever walks into the points
 * is hurt by them, the more the faster it came; a heavy beast that charges one has the worst of it, and the barricade
 * does not outlast that.
 */
public class BarricadeBlock extends Block implements SimpleWaterloggedBlock {
	public static final ResourceKey<DamageType> STAKES = ResourceKey.create(Registries.DAMAGE_TYPE, Mistinn.id("stakes"));
	/** What the points do to whatever only touches them, for each block a tick it was moving towards them, and at most. */
	public static final float PRICK = 1.0F;
	private static final float FASTER = 8.0F;
	private static final float MOST = 6.0F;
	/** What a charge onto them does, and being thrown onto them. */
	public static final float CHARGED = 14.0F;
	public static final float THROWN = 6.0F;

	/** The way its beam runs; the points look to either side of it. */
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	private static final VoxelShape ALONG_X = Block.box(0.0, 0.0, 1.0, 16.0, 14.0, 15.0);
	private static final VoxelShape ALONG_Z = Block.box(1.0, 0.0, 0.0, 15.0, 14.0, 16.0);
	private static final VoxelShape HARD_X = Block.box(0.0, 0.0, 3.0, 16.0, 13.0, 13.0);
	private static final VoxelShape HARD_Z = Block.box(3.0, 0.0, 0.0, 13.0, 13.0, 16.0);

	public BarricadeBlock(final Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(WATERLOGGED, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, WATERLOGGED);
	}

	/** Set down across the way the hunter looks, so that the points are towards whatever they are looking at. */
	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis())
			.setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
	}

	@Override
	protected VoxelShape getCollisionShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return state.getValue(AXIS) == Direction.Axis.X ? HARD_X : HARD_Z;
	}

	/** Only the points themselves reach a body, not the whole of the block they stand in. */
	@Override
	protected VoxelShape getEntityInsideCollisionShape(final BlockState state, final BlockGetter level, final BlockPos pos, final Entity entity) {
		return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return canSupportCenter(level, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(final BlockState state, final LevelReader level, final ScheduledTickAccess ticks, final BlockPos pos, final Direction side,
		final BlockPos neighbourPos, final BlockState neighbour, final RandomSource random) {
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, level, ticks, pos, side, neighbourPos, neighbour, random);
	}

	@Override
	protected void entityInside(final BlockState state, final Level level, final BlockPos pos, final Entity entity, final InsideBlockEffectApplier effects, final boolean precise) {
		if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
			return;
		}
		entity.makeStuckInBlock(state, new Vec3(0.6, 0.85, 0.6));
		if (level instanceof ServerLevel server) {
			// one that brushes past the end of it is only slowed
			Vec3 moved = entity.isClientAuthoritative() ? entity.getKnownMovement() : entity.position().subtract(entity.oldPosition());
			Vec3 middle = Vec3.atCenterOf(pos);
			double towards = state.getValue(AXIS) == Direction.Axis.X ? moved.z * Math.signum(middle.z - entity.getZ()) : moved.x * Math.signum(middle.x - entity.getX());
			if (towards >= 0.03) {
				living.hurtServer(server, stakes(server, null), Math.min(MOST, PRICK + (float) towards * FASTER));
			}
		}
	}

	@Override
	public void fallOn(final Level level, final BlockState state, final BlockPos pos, final Entity entity, final double distance) {
		if (level instanceof ServerLevel server) {
			entity.causeFallDamage(distance + 2.0, 1.5F, stakes(server, null));
		}
	}

	private static DamageSource stakes(final ServerLevel level, final @Nullable Entity by) {
		return new DamageSource(level.registryAccess().getOrThrow(STAKES), by);
	}

	/** A body run onto the points: by a charge of its own, which breaks the barricade, or thrown by somebody. Whether there was one there. */
	public static boolean impale(final ServerLevel level, final BlockPos pos, final LivingEntity body, final @Nullable Entity by, final boolean charge) {
		if (!(level.getBlockState(pos).getBlock() instanceof BarricadeBlock)) {
			return false;
		}
		body.damageCooldownTime = 0;
		body.hurtServer(level, stakes(level, by), charge ? CHARGED : THROWN);
		level.playSound(null, pos, SoundEvents.TRIDENT_HIT, SoundSource.BLOCKS, 1.2F, 0.6F);
		if (charge) {
			level.destroyBlock(pos, false, body);
		}
		return true;
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90
			? state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : state;
	}

	@Override
	protected FluidState getFluidState(final BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	@Override
	protected boolean isPathfindable(final BlockState state, final PathComputationType type) {
		return false;
	}
}
