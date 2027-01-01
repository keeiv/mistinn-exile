package life.shizune.mistinn.fix;

import com.mojang.logging.LogUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import life.shizune.mistinn.mixin.EntityStorageAccessor;
import life.shizune.mistinn.mixin.PersistentEntitySectionManagerAccessor;
import life.shizune.mistinn.mixin.ServerLevelEntitiesAccessor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.storage.EntityStorage;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.TagValueOutput;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Narrows MC-63 where it bites hardest, at a death. A player's file was written only at the five-minute autosave or on
 * leaving, while the chunk the drops lay in could reach the disk much sooner (it unloads once the player respawns far
 * off), so a crash in between gave the hunter their things back in the bag and on the ground both.
 *
 * After a death the world and every player are taken down together, the way the autosave does, but in the safe order:
 * the chunks and entity sections are queued first and each player's state is copied in the same tick; the copies go to
 * their files only once the world's writes have landed. A crash before then rolls everyone back to before the death,
 * nothing doubled or lost; after it, the files and the ground agree. Vanilla's own autosave writes the players first,
 * so a crash inside that gap would have left an empty bag and no drops on disk. A copy is dropped when vanilla has
 * saved that player again since, so an older copy never lands over a newer file. At most one such save every ten
 * seconds; deaths closer than that share the next one.
 */
public final class DeathSnapshot {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int SPACING = 200;
	private static final Map<UUID, Integer> VANILLA_SAVES = new ConcurrentHashMap<>();
	private static volatile boolean enabled = true;
	private static volatile boolean requested;
	private static volatile boolean inFlight;
	private static int lastTaken;
	// the server these marks belong to: a singleplayer world left and another opened starts afresh
	private static @Nullable MinecraftServer owner;

	private DeathSnapshot() {
	}

	/** A player died with something to drop: the world and the players are written down at the next chance. */
	public static void request() {
		requested = enabled;
	}

	/** Turns the save after a death off and on again, to compare against vanilla in tests. */
	public static void enable(final boolean on) {
		enabled = on;
	}

	/** Vanilla wrote this player's file itself: any copy taken before now is older than what is on disk. */
	public static void vanillaSaved(final UUID player) {
		VANILLA_SAVES.merge(player, 1, Integer::sum);
	}

	/** Called at the end of each server tick. */
	public static void tick(final MinecraftServer server) {
		if (owner != server) {
			owner = server;
			inFlight = false;
			lastTaken = -SPACING;
			// counted for the last world's files
			VANILLA_SAVES.clear();
		}
		if (!requested || inFlight || server.getTickCount() - lastTaken < SPACING) {
			return;
		}
		requested = false;
		inFlight = true;
		lastTaken = server.getTickCount();
		take(server);
	}

	/** The world is closed: nothing more is asked of it, and it is not kept. */
	public static void closed(final MinecraftServer server) {
		if (owner == server) {
			owner = null;
		}
	}

	/** Whether a death's save is still waiting for its turn or for the world's writes; for tests. */
	public static boolean pending() {
		return requested || inFlight;
	}

	private record Copy(UUID id, String name, CompoundTag data, int savesAtCopy) {
	}

	private static void take(final MinecraftServer server) {
		List<CompletableFuture<Void>> writes = new ArrayList<>();
		for (ServerLevel level : server.getAllLevels()) {
			if (level.noSave()) {
				continue;
			}
			level.getChunkSource().save(false);
			PersistentEntitySectionManager<Entity> entities = ((ServerLevelEntitiesAccessor) level).mistinn$entities();
			entities.autoSave();
			writes.add(level.getChunkSource().chunkMap.synchronize(false));
			if (((PersistentEntitySectionManagerAccessor) entities).mistinn$storage() instanceof EntityStorage storage) {
				writes.add(((EntityStorageAccessor) storage).mistinn$regions().synchronize(false));
			}
		}
		List<Copy> copies = new ArrayList<>();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(player.problemPath(), LOGGER)) {
				TagValueOutput output = TagValueOutput.createWithContext(reporter, player.registryAccess());
				player.saveWithoutId(output);
				copies.add(new Copy(player.getUUID(), player.getPlainTextName(), output.buildResult(), VANILLA_SAVES.getOrDefault(player.getUUID(), 0)));
			}
		}
		Path dir = server.getWorldPath(LevelResource.PLAYER_DATA_DIR);
		CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new)).whenCompleteAsync((ignored, failure) -> {
			try {
				if (failure != null) {
					// the world did not reach the disk: leave the players' files as they were, in step with it
					LOGGER.warn("The world could not be written after a death; the players' files are left as they were", failure);
					return;
				}
				for (Copy copy : copies) {
					if (VANILLA_SAVES.getOrDefault(copy.id(), 0) != copy.savesAtCopy()) {
						continue;
					}
					write(dir, copy);
				}
			} finally {
				if (owner == server) {
					inFlight = false;
				}
			}
		}, server);
	}

	private static void write(final Path dir, final Copy copy) {
		// an autosave from before the copy may still be on its way to the same file
		SaveAside.settle();
		try {
			String id = copy.id().toString();
			Path tmp = Files.createTempFile(dir, id + "-", ".dat");
			NbtIo.writeCompressed(copy.data(), tmp);
			Util.safeReplaceFile(dir.resolve(id + ".dat"), tmp, dir.resolve(id + ".dat_old"));
		} catch (Exception e) {
			LOGGER.warn("Failed to save player data for {} after a death", copy.name(), e);
		}
	}
}
