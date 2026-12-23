package life.shizune.mistinn.residue;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/** Where a gravestone can stand: at the death, near it, on the ground below it, or on the nearest ground there is. */
public final class StoneSpot {
	private static final int SEARCH_RADIUS = 3;
	/** How far up a stone looks for room when nothing round the death spot will hold it. */
	private static final int CLIMB = 48;

	private StoneSpot() {
	}

	/**
	 * Where the gravestone goes: the death spot if it is free, otherwise the nearest free spot
	 * around it, and for a fall into the void the top of the nearest column with ground in it.
	 */
	public static BlockPos find(final ServerLevel level, final BlockPos death) {
		int minY = level.getMinY() + 1;
		int maxY = level.getMaxY() - 1;
		BlockPos start = death;
		if (death.getY() < minY || death.getY() > maxY) {
			start = ground(level, death, minY, maxY);
		} else {
			// one who died in the air has their stone on the ground below, if there is any
			BlockPos down = death;
			while (down.getY() > minY && open(level, down.below())) {
				down = down.below();
			}
			start = down.getY() > minY ? down : ground(level, death, minY, maxY);
		}
		for (int r = 0; r <= SEARCH_RADIUS; r++) {
			for (int dy = 0; dy <= SEARCH_RADIUS; dy++) {
				for (int sign : new int[] {1, -1}) {
					for (int dx = -r; dx <= r; dx++) {
						for (int dz = -r; dz <= r; dz++) {
							if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
								continue;
							}
							BlockPos candidate = start.offset(dx, dy * sign, dz);
							if (candidate.getY() >= minY && candidate.getY() <= maxY && canHold(level, candidate)) {
								return candidate;
							}
						}
					}
				}
			}
		}
		return start;
	}

	/** How far from a fall into the void the nearest ground is looked for. */
	private static final int VOID_REACH = 64;

	/**
	 * Where a stone for a hunter who fell out of the world starts looking: the top of their column, or, when that column
	 * has nothing in it at all (the End's void, an island's edge), the top of the nearest column within reach that does,
	 * so the stone stands on ground a hunter can walk to rather than hanging over nothing.
	 */
	private static BlockPos ground(final ServerLevel level, final BlockPos death, final int minY, final int maxY) {
		for (int r = 0; r <= VOID_REACH; r += r < 8 ? 1 : 4) {
			for (int dx = -r; dx <= r; dx += Math.max(1, r / 8)) {
				for (int dz = -r; dz <= r; dz += Math.max(1, r / 8)) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					int x = death.getX() + dx;
					int z = death.getZ() + dz;
					int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
					if (surface > minY) {
						return new BlockPos(x, Math.min(surface, maxY), z);
					}
				}
			}
		}
		return new BlockPos(death.getX(), minY, death.getZ());
	}

	private static boolean open(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty();
	}

	static boolean canHold(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return (state.isAir() || state.canBeReplaced()) && level.getBlockEntity(pos) == null && !state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA);
	}

	/** The last resort: a block of liquid (lava too) that a stone may stand in rather than nowhere. */
	static boolean canDrown(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof LiquidBlock && level.getBlockEntity(pos) == null
			&& pos.getY() > level.getMinY() && pos.getY() < level.getMaxY();
	}

	/** The first spot above {@code from}, in its own column, that can hold a stone (for a death in deep lava or water). */
	static @Nullable BlockPos climb(final ServerLevel level, final BlockPos from) {
		int top = Math.min(level.getMaxY() - 1, from.getY() + CLIMB);
		for (int y = from.getY() + 1; y <= top; y++) {
			BlockPos up = from.atY(y);
			if (canHold(level, up)) {
				return up;
			}
		}
		return null;
	}
}
