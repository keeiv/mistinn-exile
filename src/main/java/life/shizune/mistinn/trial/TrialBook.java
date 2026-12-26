package life.shizune.mistinn.trial;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.loader.api.FabricLoader;

/**
 * What a hunter met head on. Every head-on world is a new one and nothing in it is kept, so the challenges met there are
 * written down beside the game's settings, outside every world, and each world of the hunter's own is told of them as
 * they come into it ({@link Trials}). The salt of one is paid once: the world it was paid in is written down with it, and
 * only that world, if it turns out not to have kept it, pays it again.
 */
public final class TrialBook {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Path file = FabricLoader.getInstance().getConfigDir().resolve("mistinn-trials.json");

	/** One hunter's page. */
	private static final class Page {
		List<String> met = new ArrayList<>();
		/** Those beaten head on at the hardest, by their ids. */
		List<String> names = new ArrayList<>();
		/** For each challenge whose salt was paid, the folder of the world it was paid in. */
		Map<String, String> paid = new HashMap<>();
	}

	private static final class Book {
		Map<String, Page> hunters = new HashMap<>();
	}

	private TrialBook() {
	}

	/** Where the book is kept: for a test, which must not write into a player's own. */
	public static void keepAt(final Path path) {
		file = path;
	}

	/** Every challenge this hunter met head on. */
	public static synchronized List<Trial> met(final UUID hunter) {
		List<String> ids = page(read(), hunter).met;
		return java.util.Arrays.stream(Trial.values()).filter(trial -> ids.contains(trial.id)).toList();
	}

	public static synchronized void meet(final UUID hunter, final Trial trial) {
		Book book = read();
		Page page = page(book, hunter);
		if (!page.met.contains(trial.id)) {
			page.met.add(trial.id);
			write(book);
		}
	}

	/** How many of the list this hunter has beaten at the hardest. */
	public static synchronized int names(final UUID hunter) {
		return page(read(), hunter).names.size();
	}

	/** One more of the list beaten: how many that makes. */
	public static synchronized int beaten(final UUID hunter, final String name) {
		Book book = read();
		Page page = page(book, hunter);
		if (!page.names.contains(name)) {
			page.names.add(name);
			write(book);
		}
		return page.names.size();
	}

	/** Whether the salt for this one is to be paid in the world of this folder; it is written down as paid there. */
	public static synchronized boolean pays(final UUID hunter, final Trial trial, final String save) {
		Book book = read();
		Page page = page(book, hunter);
		String where = page.paid.get(trial.id);
		if (where != null) {
			// paid here before, and the world does not know of it: it was closed badly, and never had the salt either
			return where.equals(save);
		}
		page.paid.put(trial.id, save);
		return write(book);
	}

	private static Page page(final Book book, final UUID hunter) {
		return book.hunters.computeIfAbsent(hunter.toString(), id -> new Page());
	}

	private static Book read() {
		if (!Files.isRegularFile(file)) {
			return new Book();
		}
		try {
			Book book = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Book.class);
			if (book == null || book.hunters == null) {
				return new Book();
			}
			book.hunters.values().removeIf(java.util.Objects::isNull);
			for (Page page : book.hunters.values()) {
				page.met = page.met == null ? new ArrayList<>() : page.met;
				page.names = page.names == null ? new ArrayList<>() : page.names;
				page.paid = page.paid == null ? new HashMap<>() : page.paid;
			}
			return book;
		} catch (IOException | JsonParseException e) {
			Mistinn.LOGGER.warn("Could not read the book of challenges", e);
			try {
				// set aside, not written over: what it held may still be read by hand
				Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException unkept) {
				Mistinn.LOGGER.warn("Could not set the unread book aside", unkept);
			}
			return new Book();
		}
	}

	/** Written whole to a file beside it and moved over the old one, so that the book is never left half written. */
	private static boolean write(final Book book) {
		try {
			Files.createDirectories(file.toAbsolutePath().getParent());
			Path fresh = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(fresh, GSON.toJson(book), StandardCharsets.UTF_8);
			try {
				Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING);
			}
			return true;
		} catch (IOException e) {
			Mistinn.LOGGER.warn("Could not write the book of challenges", e);
			return false;
		}
	}
}
