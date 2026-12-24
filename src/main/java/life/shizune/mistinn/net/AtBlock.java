package life.shizune.mistinn.net;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

/**
 * Whether a hunter may use the block a packet of theirs names. How far off it is comes first: a client may name any place at
 * all, and to look at a block is to load the ground it is on.
 */
public final class AtBlock {
	private AtBlock() {
	}

	/** Whether this hunter is up and about within so many blocks of this place. */
	public static boolean near(final ServerPlayer hunter, final BlockPos at, final double reach) {
		return hunter.isAlive() && !hunter.isSpectator() && at.closerToCenterThan(hunter.position(), reach) && hunter.level().isLoaded(at);
	}

	/** And whether it is this block that is there. */
	public static boolean is(final ServerPlayer hunter, final BlockPos at, final double reach, final Block block) {
		return near(hunter, at, reach) && hunter.level().getBlockState(at).is(block);
	}
}
