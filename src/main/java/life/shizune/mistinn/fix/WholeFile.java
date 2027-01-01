package life.shizune.mistinn.fix;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * A text file written beside the one it is to replace, and moved over it only once everything meant for it is in. Closed
 * before that ({@link #done()} never called, or the last of it would not go to the disk), it is thrown away and the
 * earlier file stays as it was.
 */
public final class WholeFile extends BufferedWriter {
	private final Path file;
	private final Path beside;
	private boolean done;
	private boolean closed;

	/** Written to {@code out}, which is open on {@link #beside(Path)}. */
	public WholeFile(final Path file, final Writer out) {
		super(out);
		this.file = file;
		this.beside = beside(file);
	}

	/** Where a file is written until it is whole. */
	public static Path beside(final Path file) {
		return file.resolveSibling(file.getFileName() + ".tmp");
	}

	/** What is to be written into a file. */
	@FunctionalInterface
	public interface Filling {
		void into(Writer out) throws IOException;
	}

	/** Writes a file whole, its folder made first where there is none: if the filling fails, the earlier file is left as it was. */
	public static void write(final Path file, final Filling filling) throws IOException {
		if (file.getParent() != null) {
			Files.createDirectories(file.getParent());
		}
		try (WholeFile out = new WholeFile(file, Files.newBufferedWriter(beside(file)))) {
			filling.into(out);
			out.done();
		}
	}

	/** Everything meant for the file has been written. */
	public void done() {
		this.done = true;
	}

	@Override
	public void close() throws IOException {
		if (this.closed) {
			return;
		}
		this.closed = true;
		try {
			super.close();
			if (this.done) {
				replace(this.beside, this.file);
			}
		} finally {
			// gone already when the move went through
			Files.deleteIfExists(this.beside);
		}
	}

	/** Moves a finished file over the earlier one, in one step where the disk can. */
	public static void replace(final Path beside, final Path file) throws IOException {
		try {
			Files.move(beside, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(beside, file, StandardCopyOption.REPLACE_EXISTING);
		}
	}
}
