package life.shizune.mistinn.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/**
 * Whether a place is in the world with whoever stands in it. A chunk's creatures are read after its blocks, and are gone
 * from the world while it is unloaded: until this says yes, one that cannot be found is not to be counted dead.
 */
public final class Present {
	private Present() {
	}

	/** Whether every chunk within {@code reach} blocks of {@code centre}, each way, is there and its creatures with it. */
	public static boolean around(final ServerLevel level, final BlockPos centre, final int reach) {
		for (int x = centre.getX() - reach >> 4; x <= centre.getX() + reach >> 4; x++) {
			for (int z = centre.getZ() - reach >> 4; z <= centre.getZ() + reach >> 4; z++) {
				if (!level.hasChunk(x, z) || !level.areEntitiesLoaded(ChunkPos.pack(x, z))) {
					return false;
				}
			}
		}
		return true;
	}
}
