package life.shizune.mistinn.block;

import life.shizune.mistinn.terra.MistPine;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A young mist pine: grows as any sapling does, in the light or with bone meal, into the same tree the highlands grow. */
public class MistPineSaplingBlock extends VegetationBlock implements BonemealableBlock {
	public static final IntegerProperty STAGE = BlockStateProperties.STAGE;
	private static final VoxelShape SHAPE = Block.column(12.0, 0.0, 14.0);
	/** The light it needs, and one chance in how many it takes each time the block is thought of. */
	private static final int LIGHT = 9;
	private static final int SELDOM = 7;
	private static final float MEAL_TAKES = 0.45F;

	public MistPineSaplingBlock(final Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(STAGE, 0));
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (level.getMaxLocalRawBrightness(pos.above()) >= LIGHT && random.nextInt(SELDOM) == 0) {
			this.advance(level, pos, state, random);
		}
	}

	/** It thickens first, then is a tree; where the trunk has no room it waits. */
	private void advance(final ServerLevel level, final BlockPos pos, final BlockState state, final RandomSource random) {
		if (state.getValue(STAGE) == 0) {
			level.setBlock(pos, state.setValue(STAGE, 1), Block.UPDATE_NONE);
		} else {
			MistPine.grow(level, pos, MistPine.LOWEST + random.nextInt(MistPine.HEIGHTS));
		}
	}

	@Override
	public boolean isValidBonemealTarget(final LevelReader level, final BlockPos pos, final BlockState state, final BonemealSource source) {
		return level.isInsideBuildHeight(pos.above(MistPine.LOWEST));
	}

	@Override
	public boolean isBonemealSuccess(final Level level, final RandomSource random, final BlockPos pos, final BlockState state, final BonemealSource source) {
		return random.nextFloat() < MEAL_TAKES;
	}

	@Override
	public void performBonemeal(final ServerLevel level, final RandomSource random, final BlockPos pos, final BlockState state, final BonemealSource source) {
		this.advance(level, pos, state, random);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(STAGE);
	}
}
