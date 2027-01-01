package life.shizune.mistinn.world;

import java.util.function.Supplier;
import life.shizune.mistinn.Mistinn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/**
 * Land brought in before something is built on it. Asked for one chunk at a time, each is waited for before the next is
 * even begun, and the whole server stands still for the sum of them: the fire's village took two seconds to go up, and
 * all but a fortieth of that was waiting for the ground. Here every chunk is asked for first, so that they are read or
 * made side by side, and only then waited for.
 */
public final class Land {
	private static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, Mistinn.id("land"),
		new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING));

	/** Land somebody is looking over from afar: it lets go of itself soon after nobody asks for it any more. */
	private static final TicketType AHEAD = Registry.register(BuiltInRegistries.TICKET_TYPE, Mistinn.id("land_ahead"),
		new TicketType(400L, TicketType.FLAG_LOADING));
	/** Whether what is being looked for now may not wait for land. */
	private static boolean ahead;

	/** Some of the land a search has to see is not there yet. */
	private static final class NotYet extends RuntimeException {
		private static final NotYet IT = new NotYet();

		private NotYet() {
			super(null, null, false, false);
		}
	}

	private Land() {
	}

	/** Registered as the game starts: the list of tickets is closed soon after. */
	public static void init() {
	}

	/**
	 * Looks for something a long way off without the world ever standing still for it: null while some of the land it has
	 * to see is not there yet. That land is asked for, and the same search made again a little later gets further. What
	 * it looks at it must ask for through {@link #chunk}, {@link #wide} or {@link #round}, and it must change nothing.
	 */
	public static <T> @Nullable T ahead(final Supplier<T> search) {
		ahead = true;
		try {
			return search.get();
		} catch (NotYet later) {
			return null;
		} finally {
			ahead = false;
		}
	}

	/** One chunk to look at: waited for, except by somebody looking {@link #ahead}. */
	public static LevelChunk chunk(final ServerLevel level, final int x, final int z) {
		if (!ahead) {
			return level.getChunk(x, z);
		}
		level.getChunkSource().addTicketWithRadius(AHEAD, new ChunkPos(x, z), 1);
		LevelChunk there = level.getChunkSource().getChunkNow(x, z);
		if (there == null) {
			throw NotYet.IT;
		}
		return there;
	}

	/** Somebody looking {@link #ahead} sees all the land round a place, and not only the chunk it is in; whoever has to wait for it makes do with what is there. */
	public static void wide(final ServerLevel level, final BlockPos middle, final int reach) {
		if (ahead) {
			round(level, middle, reach);
		}
	}

	/** All the land within this many blocks of a place, to build on: waited for, except by somebody looking {@link #ahead}. */
	public static void round(final ServerLevel level, final BlockPos middle, final int reach) {
		between(level, middle.offset(-reach, 0, -reach), middle.offset(reach, 0, reach));
	}

	/** All the land between two corners, the first the north-west one: waited for, except by somebody looking {@link #ahead}. */
	public static void between(final ServerLevel level, final BlockPos from, final BlockPos to) {
		ChunkPos first = ChunkPos.containing(from);
		ChunkPos last = ChunkPos.containing(to);
		if (ahead) {
			// asked for again each time, land that is there already too, or it would be let go of before it is built on
			ChunkPos.rangeClosed(first, last).forEach(at -> level.getChunkSource().addTicketWithRadius(AHEAD, at, 0));
		}
		if (ChunkPos.rangeClosed(first, last).allMatch(at -> level.getChunkSource().getChunkNow(at.x(), at.z()) != null)) {
			return;
		}
		if (ahead) {
			throw NotYet.IT;
		}
		bring(level, from, to);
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
