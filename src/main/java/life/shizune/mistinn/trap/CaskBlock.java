package life.shizune.mistinn.trap;

import life.shizune.mistinn.hunt.CaskBlast;
import life.shizune.mistinn.registry.GearBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * 開山藥桶: a barrel of powder as high as a hunter's waist. Struck, its fuse is lit, and it goes off three seconds after;
 * shot, or caught in another blast, or run into by a great beast, it goes off at once. One whose fuse is not lit is
 * picked up again with the use key; none can be dug up, for whoever strikes it lights it.
 */
public final class CaskBlock extends BaseEntityBlock {
	/** Whether its fuse is burning. */
	public static final BooleanProperty LIT = BooleanProperty.create("lit");
	private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 17.0, 15.0);

	public CaskBlock(final Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIT);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected float getDestroyProgress(final BlockState state, final Player player, final BlockGetter level, final BlockPos pos) {
		return 0.0F;
	}

	@Override
	public void setPlacedBy(final Level level, final BlockPos pos, final BlockState state, final @Nullable LivingEntity by, final ItemStack stack) {
		super.setPlacedBy(level, pos, state, by, stack);
		if (by instanceof ServerPlayer hunter && level.getBlockEntity(pos) instanceof CaskBlockEntity cask) {
			cask.by(hunter);
		}
	}

	@Override
	protected void attack(final BlockState state, final Level level, final BlockPos pos, final Player player) {
		if (player instanceof ServerPlayer hunter) {
			light(hunter.level(), pos, CaskBlockEntity.FUSE, hunter);
		}
	}

	/** Lights its fuse, which has this many ticks to burn, or no more than are left of it if it was lit already. */
	public static void light(final ServerLevel level, final BlockPos pos, final int fuse, final @Nullable ServerPlayer by) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof CaskBlock) || !(level.getBlockEntity(pos) instanceof CaskBlockEntity cask)) {
			return;
		}
		if (by != null) {
			cask.by(by);
		}
		if (!state.getValue(LIT)) {
			level.setBlockAndUpdate(pos, state.setValue(LIT, true));
			level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.4F, 0.9F);
			cask.burns(fuse);
		} else {
			cask.burns(Math.min(fuse, cask.left()));
		}
	}

	/** It goes off, and sets off any near it a moment after. */
	static void burst(final ServerLevel level, final BlockPos pos, final @Nullable ServerPlayer by) {
		if (!level.removeBlock(pos, false)) {
			return;
		}
		CaskBlast.burst(level, Vec3.atCenterOf(pos), by);
		int reach = (int) CaskBlast.REACH;
		int next = 0;
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-reach, -reach, -reach), pos.offset(reach, reach, reach))) {
			if (level.getBlockState(near).getBlock() instanceof CaskBlock) {
				light(level, near.immutable(), CaskBlockEntity.CATCHES * ++next, by);
			}
		}
	}

	@Override
	protected void onProjectileHit(final Level world, final BlockState state, final BlockHitResult hit, final Projectile shot) {
		if (world instanceof ServerLevel level) {
			burst(level, hit.getBlockPos(), shot.getOwner() instanceof ServerPlayer hunter ? hunter : CaskBlockEntity.whose(level, hit.getBlockPos()));
		}
	}

	@Override
	public void wasExploded(final ServerLevel level, final BlockPos pos, final Explosion explosion) {
		// its block is gone already with the rest of what that blast took
		CaskBlast.burst(level, Vec3.atCenterOf(pos), explosion.getIndirectSourceEntity() instanceof ServerPlayer hunter ? hunter : null);
	}

	@Override
	public boolean dropFromExplosion(final Explosion explosion) {
		return false;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (state.getValue(LIT)) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel && level.removeBlock(pos, false)) {
			ItemStack cask = new ItemStack(this);
			if (!player.getInventory().add(cask)) {
				Block.popResource(level, pos, cask);
			}
			level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8F, 0.8F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new CaskBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, GearBlocks.CASK_ENTITY, CaskBlockEntity::tick);
	}
}
