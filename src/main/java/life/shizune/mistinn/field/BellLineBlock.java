package life.shizune.mistinn.field;

import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * 鈴繩: a line of small bells across the ground. Whatever walks through it sets the whole line ringing, and it gives a
 * signal while it rings. A hunter who goes through crouched lifts their feet over it. Monsters know the sound of one of
 * their own on the line and take no notice, but anything else that rings it is worth coming to look at.
 */
public class BellLineBlock extends Block {
	/** How long it rings, in ticks, and how many blocks of line to either side ring along. */
	public static final int RINGS = 20;
	public static final int ALONG = 16;
	/** How far off it brings what listens. */
	public static final double HEARD = 16.0;
	/** How much something has to move to set it off, in blocks a tick. */
	private static final double STIRS = 0.01;

	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	public static final BooleanProperty RINGING = BooleanProperty.create("ringing");
	/** Whether the line is pegged down here, at its west or north end and at its east or south one. */
	public static final BooleanProperty START = BooleanProperty.create("start");
	public static final BooleanProperty END = BooleanProperty.create("end");
	private static final VoxelShape ALONG_X = Block.box(0.0, 0.0, 6.0, 16.0, 8.0, 10.0);
	private static final VoxelShape ALONG_Z = Block.box(6.0, 0.0, 0.0, 10.0, 8.0, 16.0);

	public BellLineBlock(final Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(RINGING, false).setValue(START, true).setValue(END, true));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, RINGING, START, END);
	}

	/** Strung across the way the hunter looks, or on along the line it is set down beside. */
	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		LevelReader level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction.Axis across = context.getHorizontalDirection().getClockWise().getAxis();
		Direction.Axis other = across == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
		boolean goesOn = !joins(level, pos, across, false) && !joins(level, pos, across, true) && (joins(level, pos, other, false) || joins(level, pos, other, true));
		return ends(this.defaultBlockState().setValue(AXIS, goesOn ? other : across), level, pos);
	}

	private boolean joins(final LevelReader level, final BlockPos pos, final Direction.Axis axis, final boolean onward) {
		BlockState next = level.getBlockState(pos.relative(axis, onward ? 1 : -1));
		return next.is(this) && next.getValue(AXIS) == axis;
	}

	private BlockState ends(final BlockState state, final LevelReader level, final BlockPos pos) {
		return state.setValue(START, !this.joins(level, pos, state.getValue(AXIS), false)).setValue(END, !this.joins(level, pos, state.getValue(AXIS), true));
	}

	@Override
	protected BlockState updateShape(final BlockState state, final LevelReader level, final ScheduledTickAccess ticks, final BlockPos pos, final Direction side,
		final BlockPos neighbourPos, final BlockState neighbour, final RandomSource random) {
		if (side == Direction.DOWN && !state.canSurvive(level, pos)) {
			return Blocks.AIR.defaultBlockState();
		}
		return side.getAxis() == state.getValue(AXIS) ? this.ends(state, level, pos) : state;
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
	}

	@Override
	protected VoxelShape getEntityInsideCollisionShape(final BlockState state, final BlockGetter level, final BlockPos pos, final Entity entity) {
		return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
	}

	@Override
	protected void entityInside(final BlockState state, final Level level, final BlockPos pos, final Entity entity, final InsideBlockEffectApplier effects, final boolean precise) {
		if (level instanceof ServerLevel server && !state.getValue(RINGING) && trips(entity)) {
			this.ring(server, pos, entity);
		}
	}

	/** Whether this one catches on it: something alive or shot that is moving, and not going carefully. */
	private static boolean trips(final Entity entity) {
		if (!(entity instanceof LivingEntity || entity instanceof Projectile) || entity.isSteppingCarefully() || entity.isIgnoringBlockTriggers() || entity.isSpectator()) {
			return false;
		}
		Vec3 moved = entity.isClientAuthoritative() ? entity.getKnownMovement() : entity.position().subtract(entity.oldPosition());
		// an arrow stuck in the ground under the line has rung it once and lies still
		return (entity instanceof Projectile ? moved.length() : moved.horizontalDistance()) > STIRS;
	}

	/** Sets the whole line ringing from here. */
	public void ring(final ServerLevel level, final BlockPos pos, final @Nullable Entity by) {
		Direction.Axis axis = level.getBlockState(pos).getValue(AXIS);
		this.set(level, pos, true);
		for (int way : new int[] {-1, 1}) {
			BlockPos next = pos.relative(axis, way);
			for (int i = 0; i < ALONG && level.isLoaded(next) && level.getBlockState(next).is(this) && level.getBlockState(next).getValue(AXIS) == axis; i++) {
				this.set(level, next, true);
				next = next.relative(axis, way);
			}
		}
		level.playSound(null, pos, MistinnSounds.BELL_LINE_RING, SoundSource.BLOCKS, 2.0F, 0.95F + level.getRandom().nextFloat() * 0.1F);
		if (!(by instanceof Enemy)) {
			NoiseService.hear(level, Vec3.atCenterOf(pos), HEARD);
		}
	}

	private void set(final ServerLevel level, final BlockPos pos, final boolean ringing) {
		level.setBlock(pos, level.getBlockState(pos).setValue(RINGING, ringing), Block.UPDATE_ALL);
		if (ringing) {
			level.scheduleTick(pos, this, RINGS);
		}
	}

	@Override
	protected void tick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (state.getValue(RINGING)) {
			this.set(level, pos, false);
		}
	}

	@Override
	protected boolean isSignalSource(final BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(final BlockState state, final BlockGetter level, final BlockPos pos, final Direction side) {
		return state.getValue(RINGING) ? 15 : 0;
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		boolean turned = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
		boolean along = state.getValue(AXIS) == Direction.Axis.X;
		// its two ends change places wherever the turn takes one past the other
		boolean swapped = rotation == Rotation.CLOCKWISE_180 || rotation == (along ? Rotation.COUNTERCLOCKWISE_90 : Rotation.CLOCKWISE_90);
		BlockState to = turned ? state.setValue(AXIS, along ? Direction.Axis.Z : Direction.Axis.X) : state;
		return swapped ? to.setValue(START, state.getValue(END)).setValue(END, state.getValue(START)) : to;
	}
}
