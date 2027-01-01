package life.shizune.mistinn.fix;

import com.mojang.logging.LogUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.util.Util;
import org.slf4j.Logger;

/**
 * The autosave's small files, written off the server's thread. Every five minutes the chunks are handed to the disk and,
 * in the same breath, each player's file, their advancements and statistics and level.dat were written by the server
 * itself; with the disk busy taking the chunks, renaming a file of five hundred bytes kept the whole world waiting for
 * twenty to fifty milliseconds, and now and then for two hundred. What goes into them is still taken down in that very
 * tick; only the writing is done behind it, one file after another, in the order they were asked for.
 *
 * Nothing but the autosave is put off. Any other save (a player leaving, the world closing, a command) and any reading
 * of a player's file first waits for what is still being written ({@link #settle()}), so an older copy never lands over a
 * newer one, and nobody reads a file about to be replaced.
 */
public final class SaveAside {
	private static final Logger LOGGER = LogUtils.getLogger();
	/** An autosave is going on: for the server's thread alone. */
	private static boolean going;
	private static CompletableFuture<Void> last = CompletableFuture.completedFuture(null);

	private SaveAside() {
	}

	/** Runs an autosave, with what it writes put aside. */
	public static void during(final Runnable autosave) {
		if (!VanillaFixes.on(VanillaFixes.SAVE_ASIDE)) {
			autosave.run();
			return;
		}
		going = true;
		try {
			autosave.run();
		} finally {
			going = false;
		}
	}

	/** Whether what is saved now is to be written aside. */
	public static boolean going() {
		return going;
	}

	/** Writes something once all asked for before it is written. */
	public static synchronized void later(final Runnable write) {
		last = last.thenRunAsync(() -> {
			try {
				write.run();
			} catch (RuntimeException e) {
				LOGGER.error("Could not finish an autosave's file", e);
			}
		}, Util.ioPool());
	}

	/** Waits until everything put aside is on the disk; at once when there is nothing. */
	public static void settle() {
		CompletableFuture<Void> waiting;
		synchronized (SaveAside.class) {
			waiting = last;
		}
		waiting.join();
	}

	/** Puts aside the writing of one file, done as the game does it: whole beside it, the earlier one kept as {@code old}. */
	public static void replace(final Path file, final CompoundTag data, final Path old) {
		later(() -> {
			try {
				Path fresh = Files.createTempFile(file.getParent(), file.getFileName().toString(), ".dat");
				NbtIo.writeCompressed(data, fresh);
				Util.safeReplaceFile(file, fresh, old);
			} catch (Exception e) {
				LOGGER.error("Could not write {}", file, e);
			}
		});
	}
}
