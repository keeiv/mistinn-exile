package life.shizune.mistinn.block;

import life.shizune.mistinn.wild.LanternLurker;
import life.shizune.mistinn.wild.LanternToad;
import life.shizune.mistinn.wild.MireLeech;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 沼泥, fen mire: the soaked peat at the edge of the fen's pools. A walker sinks in to the ankles and drags each step out
 * of it, and a jump from it barely lifts. The fen's own creatures know the ground and cross it as if it were dry, so
 * a hunter caught in the mire by a pool is slower than whatever waits in the water. It breaks a fall as soft mud does, and
 * now and then breathes up a bubble of the gas that a bare flame catches ({@link life.shizune.mistinn.wild.FenGas}).
 */
public class FenMireBlock extends Block {
	/** How far a walker sinks in. */
	private static final VoxelShape SUNK = Block.box(0.0, 0.0, 0.0, 16.0, 10.0, 16.0);
	/** How much of each step and jump the mire lets through. */
	private static final Vec3 DRAG = new Vec3(0.7, 0.8, 0.7);
	/** How much of a fall's harm the mud takes. */
	private static final float CUSHION = 0.5F;

	public FenMireBlock(final Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getCollisionShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SUNK;
	}

	@Override
	protected VoxelShape getBlockSupportShape(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return Shapes.block();
	}

	@Override
	protected VoxelShape getVisualShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return Shapes.block();
	}

	@Override
	protected void entityInside(final BlockState state, final Level level, final BlockPos pos, final Entity entity, final InsideBlockEffectApplier effects,
		final boolean intersects) {
		if (!dragged(entity)) {
			return;
		}
		entity.makeStuckInBlock(state, DRAG);
		// a wading step throws up a little of the mud
		Vec3 moved = entity.getDeltaMovement();
		RandomSource random = level.getRandom();
		if (level.isClientSide() && moved.horizontalDistanceSqr() > 1.0E-4 && random.nextInt(4) == 0) {
			level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), entity.getX() + (random.nextDouble() - 0.5) * entity.getBbWidth(),
				pos.getY() + 1.0, entity.getZ() + (random.nextDouble() - 0.5) * entity.getBbWidth(), 0.0, 0.05, 0.0);
		}
	}

	/** Whether the mire holds this one back: anything that walks, except the fen's own creatures. */
	public static boolean dragged(final Entity entity) {
		return entity instanceof LivingEntity && !(entity instanceof LanternToad) && !(entity instanceof LanternLurker)
			&& !(entity instanceof MireLeech);
	}

	/** Now and then the mire breathes: a bubble of its gas comes up and pops, and with a bare flame near it may catch. */
	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		if (random.nextInt(24) == 0 && level.getBlockState(pos.above()).isAir()) {
			level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + random.nextDouble(), pos.getY() + 1.02, pos.getZ() + random.nextDouble(), 0.0, 0.02, 0.0);
			if (random.nextInt(6) == 0) {
				level.playLocalSound(pos, net.minecraft.sounds.SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, net.minecraft.sounds.SoundSource.BLOCKS,
					0.25F, 0.6F + random.nextFloat() * 0.2F, false);
			}
		}
	}

	@Override
	public void fallOn(final Level level, final BlockState state, final BlockPos pos, final Entity entity, final double fallDistance) {
		entity.causeFallDamage(fallDistance, CUSHION, level.damageSources().fall());
	}
}
