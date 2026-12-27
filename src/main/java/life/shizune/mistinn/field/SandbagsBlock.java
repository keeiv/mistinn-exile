package life.shizune.mistinn.field;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * 沙包: laid half a block at a time. No creeper opens a wall of them, and little is heard through it. A gun held behind
 * one of the height of a hunter's chest rests on it, and is steady sooner.
 */
public class SandbagsBlock extends SlabBlock {
	/** How much of a sound a full block of them and half a block swallow, where a block of stone is one. */
	public static final float SWALLOWS = 1.5F;
	public static final float HALF_SWALLOWS = 0.8F;
	/** How far in front of the hunter they may stand, and how far below the eyes their top may be. */
	private static final double WITHIN = 0.85;
	private static final double HIGHEST = 0.05;
	private static final double LOWEST = 0.75;

	public SandbagsBlock(final Properties properties) {
		super(properties);
	}

	/** Its rounded edges leave gaps to look into, but none to look through: no light gets past a full block of them. */
	@Override
	protected int getLightDampening(final BlockState state) {
		return state.getValue(TYPE) == SlabType.DOUBLE ? 15 : super.getLightDampening(state);
	}

	/** How much of a sound this one swallows. */
	public static float swallows(final BlockState state) {
		return state.getValue(TYPE) == SlabType.DOUBLE ? SWALLOWS : HALF_SWALLOWS;
	}

	/** Whether this one stands behind sandbags, and what they hold can rest on them. */
	public static boolean rests(final LivingEntity holder) {
		Level level = holder.level();
		Direction ahead = holder.getDirection();
		double eyes = holder.getEyeY();
		double x = holder.getX() + ahead.getStepX() * WITHIN;
		double z = holder.getZ() + ahead.getStepZ() * WITHIN;
		for (BlockPos at = BlockPos.containing(x, eyes, z); at.getY() >= eyes - 2.0; at = at.below()) {
			BlockState state = level.getBlockState(at);
			if (state.getBlock() instanceof SandbagsBlock) {
				double below = eyes - top(state, level, at);
				return below >= HIGHEST && below <= LOWEST;
			}
			if (!state.getCollisionShape(level, at).isEmpty()) {
				return false;
			}
		}
		return false;
	}

	private static double top(final BlockState state, final BlockGetter level, final BlockPos at) {
		return at.getY() + state.getCollisionShape(level, at).max(Direction.Axis.Y);
	}
}
