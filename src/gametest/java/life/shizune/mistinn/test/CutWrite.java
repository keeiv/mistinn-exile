package life.shizune.mistinn.test;

import java.nio.file.Path;

/**
 * A save cut off partway, as a crash or a killed server cuts it: while armed, a compressed write to a file whose name
 * starts with the given prefix stops with an error before its first byte, after the file has been opened.
 */
public final class CutWrite {
	private static volatile String prefix;

	private CutWrite() {
	}

	/** Cuts the next writes to files whose names start with this, until {@link #disarm()}. */
	public static void arm(final String name) {
		prefix = name;
	}

	public static void disarm() {
		prefix = null;
	}

	/** Whether a write to this file is to be cut. */
	public static boolean cuts(final Path file) {
		String armed = prefix;
		return armed != null && file.getFileName().toString().startsWith(armed);
	}
}
