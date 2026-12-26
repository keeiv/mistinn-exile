package life.shizune.mistinn.test;

import java.io.IOException;
import java.nio.file.Files;
import life.shizune.mistinn.trial.TrialBook;

/** Lets a run pick its test classes with {@code -Dmistinn.only=SimpleClassName[,Another]} (build.gradle: -PonlyTest). */
final class TestFilter {
	static {
		freshBook();
	}

	private TestFilter() {
	}

	/** No test writes into the book of challenges a player's own worlds are given from, nor finds what another left in it. */
	static void freshBook() {
		try {
			TrialBook.keepAt(Files.createTempDirectory("mistinn-trials").resolve("book.json"));
		} catch (IOException e) {
			throw new AssertionError("no room for a book", e);
		}
	}

	static boolean skip(final Class<?> test) {
		String only = System.getProperty("mistinn.only");
		return only != null && !only.isBlank() && !java.util.List.of(only.split(",")).contains(test.getSimpleName());
	}
}
