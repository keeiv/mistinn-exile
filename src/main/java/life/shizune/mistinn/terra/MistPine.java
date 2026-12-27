package life.shizune.mistinn.terra;

import java.util.function.Predicate;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The shape of a mist pine, the same whether the highland grew it or someone planted it. */
public final class MistPine {
	/** How high the trunk is at least, and how many heights there are from there up. */
	public static final int LOWEST = 7;
	public static final int HEIGHTS = 5;

	private MistPine() {
	}

	/** Whether there is air for a trunk this high, the lowest block of it left out if something is meant to stand there. */
	static boolean room(final Predicate<BlockPos> clear, final BlockPos base, final int height, final int from) {
		for (int i = from; i < height; i++) {
			if (!clear.test(base.above(i))) {
				return false;
			}
		}
		return true;
	}

	/** A trunk, and a narrow cone of needles: ring by ring from the top down, two wide then one, as pines grow. */
	static void raise(final ServerLevel level, final Predicate<BlockPos> clear, final BlockPos base, final int height, final int flags) {
		for (int i = 0; i < height; i++) {
			level.setBlock(base.above(i), MistinnBlocks.MIST_PINE_LOG.defaultBlockState(), flags);
		}
		BlockState needles = MistinnBlocks.MIST_PINE_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1);
		if (clear.test(base.above(height))) {
			level.setBlock(base.above(height), needles, flags);
		}
		for (int layer = 1; layer < height - 2; layer++) {
			int y = height - layer;
			int reach = layer < 2 ? 1 : (layer % 2 == 0 ? 2 : 1);
			for (int dx = -reach; dx <= reach; dx++) {
				for (int dz = -reach; dz <= reach; dz++) {
					if ((dx == 0 && dz == 0) || Math.abs(dx) + Math.abs(dz) > reach + 1 || (reach == 2 && Math.abs(dx) == 2 && Math.abs(dz) == 2)) {
						continue;
					}
					BlockPos leaf = base.offset(dx, y, dz);
					if (clear.test(leaf)) {
						level.setBlock(leaf, needles, flags);
					}
				}
			}
		}
	}

	/** Grows one where a sapling stands, if the trunk has the air for it. Says whether it did. */
	public static boolean grow(final ServerLevel level, final BlockPos sapling, final int height) {
		Predicate<BlockPos> clear = at -> level.getBlockState(at).canBeReplaced() && level.getFluidState(at).isEmpty() && level.isInsideBuildHeight(at);
		if (!room(clear, sapling, height + 1, 1)) {
			return false;
		}
		raise(level, clear, sapling, height, net.minecraft.world.level.block.Block.UPDATE_ALL);
		return true;
	}
}
