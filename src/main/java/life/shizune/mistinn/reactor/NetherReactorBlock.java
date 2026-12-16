package life.shizune.mistinn.reactor;

import life.shizune.mistinn.registry.ReactorBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * 地獄反應器核心: the heart of a nether reactor, as the old pocket worlds had it. Set in its frame of gold and cobblestone
 * and tapped, it lights a reaction ({@link NetherReactorBlockEntity}); it burns red while that runs and goes dark when it
 * has run its course.
 */
public class NetherReactorBlock extends BaseEntityBlock {
	public static final EnumProperty<ReactorStage> STAGE = EnumProperty.create("stage", ReactorStage.class);

	public NetherReactorBlock(final Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(STAGE, ReactorStage.NORMAL));
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (level instanceof ServerLevel server && player instanceof ServerPlayer hunter && level.getBlockEntity(pos) instanceof NetherReactorBlockEntity reactor) {
			reactor.tap(server, hunter);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(STAGE);
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new NetherReactorBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, ReactorBlocks.CORE_ENTITY, NetherReactorBlockEntity::tick);
	}

	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		if (state.getValue(STAGE) != ReactorStage.INITIALIZED) {
			return;
		}
		for (int i = 0; i < 2; i++) {
			level.addParticle(random.nextBoolean() ? ParticleTypes.FLAME : ParticleTypes.LAVA, pos.getX() + random.nextDouble(),
				pos.getY() + 1.05, pos.getZ() + random.nextDouble(), 0.0, 0.04, 0.0);
		}
	}
}
