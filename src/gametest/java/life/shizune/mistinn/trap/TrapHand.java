package life.shizune.mistinn.trap;

import life.shizune.mistinn.hunt.Trap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** Sets a trap down as a hunter's own, without the work of it. */
public final class TrapHand {
	private TrapHand() {
	}

	public static void sets(final ServerPlayer hunter, final Trap trap, final BlockPos at) {
		TrapBlockEntity.set(hunter, trap, at);
	}
}
