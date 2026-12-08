package life.shizune.mistinn.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Land that is still to be turned is not shown to anyone until it has been. Whatever reshapes chunks after the game has
 * made them signs on here; a chunk about to be sent to a hunter is looked at first, and one with work left on it is
 * put at the head of that work's queue and sent a tick or so later, done. This is also what keeps any chunk from being
 * passed over: the queues may let one go, but none is ever seen without having been asked about here.
 */
public final class ChunkGate {
	/** Ticks a chunk is kept back at the most: work that cannot be done yet is not waited on for ever. */
	private static final int PATIENCE = 100;

	/** Something that reshapes chunks. */
	public interface Work {
		/** Whether this chunk still has work to be done on it. */
		boolean waits(ServerLevel level, LevelChunk chunk);

		/** Someone is waiting to see it: next, please. */
		void hurry(ServerLevel level, LevelChunk chunk);
	}

	private static final List<Work> WORKS = new ArrayList<>();
	/** The chunks kept back, and the tick each first was. */
	private static final Map<LevelChunk, Integer> HELD = new WeakHashMap<>();

	private ChunkGate() {
	}

	public static void register(final Work work) {
		if (WORKS.isEmpty()) {
			ServerLifecycleEvents.SERVER_STOPPED.register(server -> HELD.clear());
		}
		WORKS.add(work);
	}

	/** Whether a chunk about to be sent has to be kept back a while; if so its work is hurried along. */
	public static boolean holds(final LevelChunk chunk) {
		if (!(chunk.getLevel() instanceof ServerLevel level)) {
			return false;
		}
		boolean waits = false;
		for (Work work : WORKS) {
			if (work.waits(level, chunk)) {
				work.hurry(level, chunk);
				waits = true;
			}
		}
		if (!waits) {
			HELD.remove(chunk);
			return false;
		}
		int now = level.getServer().getTickCount();
		return now - HELD.computeIfAbsent(chunk, c -> now) < PATIENCE;
	}

	/**
	 * Whether every chunk round this one is loaded. A block set at a chunk's edge looks across it, and a chunk that is not
	 * there is made on the spot to be looked at and then let go again: slow, and it leaves that chunk half forgotten.
	 * So a chunk is only worked on once it has its neighbours, as every chunk anyone can see does.
	 */
	public static boolean surrounded(final ServerLevel level, final ChunkPos pos) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (level.getChunkSource().getChunkNow(pos.x() + dx, pos.z() + dz) == null) {
					return false;
				}
			}
		}
		return true;
	}
}
