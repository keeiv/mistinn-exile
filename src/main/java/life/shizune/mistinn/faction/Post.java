package life.shizune.mistinn.faction;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/** A place a band keeps instead of walking the land: a village ({@link Village}) or a camp ({@link Camp}). */
interface Post {
	/** Which place it is, by where it lies. */
	long key();

	/** Ground to stand on somewhere about it, or null if this try found none. */
	@Nullable BlockPos somewhere(ServerLevel level);

	/** Whether this is the same place, though it may have been built on since. */
	boolean same(Post other);
}
