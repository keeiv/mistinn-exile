package life.shizune.mistinn.world;

import life.shizune.mistinn.Mistinn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

/**
 * Land brought in before something is built on it. Asked for one chunk at a time, each is waited for before the next is
 * even begun, and the whole server stands still for the sum of them: the fire's village took two seconds to go up, and
 * all but a fortieth of that was waiting for the ground. Here every chunk is asked for first, so that they are read or
 * made side by side, and only then waited for.
 */
public final class Land {
	private static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, Mistinn.id("land"),
		new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING));

	private Land() {
	}

	/** Registered as the game starts: the list of tickets is closed soon after. */
	public static void init() {
	}

	/** Brings in every chunk within this many blocks of a place, east and west, north and south. */
	public static void bring(final ServerLevel level, final BlockPos middle, final int reach) {
		bring(level, middle.offset(-reach, 0, -reach), middle.offset(reach, 0, reach));
	}

	/** Brings in every chunk between two corners, the first the north-west one. They are there until the end of the tick. */
	public static void bring(final ServerLevel level, final BlockPos from, final BlockPos to) {
		ChunkPos first = ChunkPos.containing(from);
		ChunkPos last = ChunkPos.containing(to);
		ChunkPos.rangeClosed(first, last).forEach(at -> level.getChunkSource().addTicketWithRadius(TICKET, at, 0));
		try {
			// each leaves the game's own short ticket behind, which holds it for the rest of the tick
			ChunkPos.rangeClosed(first, last).forEach(at -> level.getChunk(at.x(), at.z()));
		} finally {
			ChunkPos.rangeClosed(first, last).forEach(at -> level.getChunkSource().removeTicketWithRadius(TICKET, at, 0));
		}
	}
}
