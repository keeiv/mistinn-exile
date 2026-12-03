package life.shizune.mistinn.block;

import life.shizune.mistinn.wild.LanternLurker;
import life.shizune.mistinn.wild.LanternToad;
import life.shizune.mistinn.wild.MireLeech;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
 * Whoever stands still in it too long is taken: the mud closes over the shin with a wet suck, and it takes a few hard steps to
 * pull free. A hunter who keeps moving is never held.
 */
public class FenMireBlock extends Block {
	/** How far a walker sinks in. */
	private static final VoxelShape SUNK = Block.box(0.0, 0.0, 0.0, 16.0, 10.0, 16.0);
	/** How much of each step and jump the mire lets through. */
	private static final Vec3 DRAG = new Vec3(0.7, 0.8, 0.7);
	/** How much of a fall's harm the mud takes. */
	private static final float CUSHION = 0.5F;
	/** How long a walker may stand still in it before it takes them, and how hard it holds. */
	public static final int GRIPS = 60;
	private static final int HOLDS = GRIPS + 40;
	private static final Vec3 HELD = new Vec3(0.3, 0.5, 0.3);
	/** Each walker's stillness and the tick it was last seen in the mire, apart for each side so neither thread shares it. */
	private static final Map<Entity, Still> SERVER = new WeakHashMap<>();
	private static final Map<Entity, Still> CLIENT = new WeakHashMap<>();

	/** How long one walker has stood still, when it was last in the mire, and where it stood then. */
	private static final class Still {
		private int count;
		private int seen;
		private Vec3 at;

		private Still(final Entity entity) {
			this.seen = entity.tickCount;
			this.at = entity.position();
		}
	}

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
		boolean held = this.hold(level, pos, entity);
		entity.makeStuckInBlock(state, held ? HELD : DRAG);
		// a wading step throws up a little of the mud
		Vec3 moved = entity.getDeltaMovement();
		RandomSource random = level.getRandom();
		if (level.isClientSide() && moved.horizontalDistanceSqr() > 1.0E-4 && random.nextInt(4) == 0) {
			level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), entity.getX() + (random.nextDouble() - 0.5) * entity.getBbWidth(),
				pos.getY() + 1.0, entity.getZ() + (random.nextDouble() - 0.5) * entity.getBbWidth(), 0.0, 0.05, 0.0);
		}
	}

	/** Counts how long this one has stood still in the mire, and whether it has them now. */
	private boolean hold(final Level level, final BlockPos pos, final Entity entity) {
		Map<Entity, Still> stills = level.isClientSide() ? CLIENT : SERVER;
		Still still = stills.computeIfAbsent(entity, Still::new);
		if (still.seen == entity.tickCount && still.count > 0) {
			// it can be asked more than once a tick: count each tick once
			return still.count >= GRIPS;
		}
		if (entity.tickCount - still.seen > 2) {
			// out of the mire for a while: it starts afresh
			still.count = 0;
		}
		still.seen = entity.tickCount;
		boolean was = still.count >= GRIPS;
		// the mire eats the motion itself, so it is judged by where the walker has got to
		Vec3 now = entity.position();
		double across = now.subtract(still.at).horizontalDistanceSqr();
		boolean climbing = now.y - still.at.y > 0.05;
		still.at = now;
		if (across > 2.0E-4 || climbing) {
			// every hard step or jump pulls a little more of the leg free
			still.count = Math.max(0, still.count - 3);
		} else if (still.count < HOLDS) {
			still.count = was ? Math.min(HOLDS, still.count + 2) : still.count + 1;
		}
		boolean taken = still.count >= GRIPS;
		if (taken != was && !level.isClientSide()) {
			// a wet suck as the mud closes over the shin, or lets go of it
			level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), taken ? SoundEvents.MUD_STEP : SoundEvents.MUD_BREAK,
				SoundSource.BLOCKS, taken ? 1.0F : 0.8F, taken ? 0.55F : 0.8F);
		}
		if (taken && level.isClientSide() && level.getRandom().nextInt(8) == 0) {
			level.addParticle(ParticleTypes.BUBBLE_POP, entity.getX(), pos.getY() + 1.0, entity.getZ(), 0.0, 0.02, 0.0);
		}
		return taken;
	}

	/** Whether the mire has taken this one: stood still in it long enough that it holds them, on this side. */
	public static boolean taken(final Entity entity) {
		Still still = (entity.level().isClientSide() ? CLIENT : SERVER).get(entity);
		return still != null && still.count >= GRIPS && entity.tickCount - still.seen <= 2;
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
