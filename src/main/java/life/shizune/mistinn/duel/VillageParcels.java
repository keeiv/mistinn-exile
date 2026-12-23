package life.shizune.mistinn.duel;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.mojang.serialization.Codec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

/**
 * The fire's village's book: what each hunter holds in 火札, and what was bought and has not yet reached the world it
 * was bought for. It lives beside the game's settings, outside every world, and each parcel has a name of its own. In the world it is for, the owner is
 * handed it and the world itself writes the name down; the parcel leaves the list only once a later look finds the
 * name already written there. A world that closes badly before it is saved is so handed the parcel again, and a world
 * that was saved is never handed one twice. A parcel that will not all go in is not handed over by halves: the porter waits.
 */
public final class VillageParcels {
	/** The names of the parcels this hunter has been handed in this world. */
	public static final AttachmentType<List<String>> RECEIVED = AttachmentRegistry.<List<String>>create(Mistinn.id("parcels_received"), builder -> builder
		.persistent(Codec.STRING.listOf())
		.copyOnDeath());

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	/** How often the porter looks again for a hunter who had no room, in ticks. */
	private static final int AGAIN = 200;
	/** Whether the porter still stands with something the owner had no room for. */
	private static boolean owed;
	private static Path file = FabricLoader.getInstance().getConfigDir().resolve("mistinn-parcels.json");

	/** One buying on its way: its own name, the world's folder, what it is, and who paid for it. */
	private static final class Parcel {
		String id;
		String save;
		String good;
		/** The hunter's id; {@link #NOBODY} for one nobody paid for; missing on one bought before payers were written. */
		String payer;
		/**
		 * Whether it has been put in the owner's hands. It stays on the list until the world is known to have kept it,
		 * but it is no longer on its way, and it is never paid back.
		 */
		boolean handed;
	}

	/** Written as the payer of a parcel put down without paying, which is never paid back. */
	private static final String NOBODY = "-";

	/** The whole list, as it is written. */
	private static final class Book {
		List<Parcel> parcels = new ArrayList<>();
		/** What each hunter holds in 火札, by their id: every head-on world is a new one, so it cannot be kept in any of them. */
		java.util.Map<String, Integer> tallies = new java.util.HashMap<>();
	}

	private VillageParcels() {
	}

	/** Loads the class with the mod; the porter looks for the owner of an ordinary world as they come in and now and then after. */
	public static void register() {
		java.util.Objects.requireNonNull(RECEIVED);
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.player;
			if (!server.isSingleplayerOwner(player.nameAndId())) {
				return;
			}
			if (DuelService.practice(server)) {
				VillagePurse.show(player);
			} else {
				// what the world holds now is what it had saved: only here may a parcel be struck from the list
				deliver(player, server, true);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (!owed || server.getTickCount() % AGAIN != 40 || DuelService.practice(server)) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (server.isSingleplayerOwner(player.nameAndId())) {
					deliver(player, server, false);
				}
			}
		});
	}

	/** Where the list is kept: for a test, which must not write into a player's own. */
	public static void keepAt(final Path path) {
		file = path;
	}

	/** Puts one parcel down for a world, paid for by nobody: for a test of the handing over. */
	public static boolean send(final String save, final VillagePurse.Good good) {
		return send(save, good, null);
	}

	/** Puts one parcel down for a world as if this hunter had paid for it, without taking a tally: for a test. */
	public static synchronized boolean send(final String save, final VillagePurse.Good good, final UUID payer) {
		Book book = read();
		Parcel parcel = parcel(save, good);
		parcel.payer = payer == null ? NOBODY : payer.toString();
		book.parcels.add(parcel);
		return write(book);
	}

	/**
	 * One thing bought: the tallies taken and the parcel put down in one writing, so that neither is ever there without
	 * the other. Returns whether it was done: not when the hunter holds too little, nor when the list could not be written.
	 */
	static synchronized boolean buy(final UUID hunter, final String save, final VillagePurse.Good good) {
		Book book = read();
		int held = book.tallies.getOrDefault(hunter.toString(), 0);
		if (held < good.price) {
			return false;
		}
		book.tallies.put(hunter.toString(), held - good.price);
		Parcel parcel = parcel(save, good);
		parcel.payer = hunter.toString();
		book.parcels.add(parcel);
		return write(book);
	}

	private static Parcel parcel(final String save, final VillagePurse.Good good) {
		Parcel parcel = new Parcel();
		parcel.id = UUID.randomUUID().toString();
		parcel.save = save;
		parcel.good = good.id;
		return parcel;
	}

	/** How many tallies the village has written against this hunter. */
	public static synchronized int tallies(final UUID hunter) {
		return read().tallies.getOrDefault(hunter.toString(), 0);
	}

	/** Writes tallies to a hunter's account (or, less than nothing, off it; never below none). Returns what they hold after. */
	public static synchronized int credit(final UUID hunter, final int amount) {
		Book book = read();
		int held = Math.max(0, book.tallies.getOrDefault(hunter.toString(), 0) + amount);
		book.tallies.put(hunter.toString(), held);
		write(book);
		return held;
	}

	/**
	 * Takes back what this hunter paid for and can never be carried: parcels for a world no longer there, deleted or
	 * renamed, among the worlds in {@code all}. What they cost is written back to the hunter's account. Returns how many
	 * parcels and how many tallies, in that order.
	 */
	public static synchronized int[] recall(final UUID hunter, final Path all) {
		Book book = read();
		int count = 0;
		int paid = 0;
		boolean struck = false;
		for (java.util.Iterator<Parcel> each = book.parcels.iterator(); each.hasNext();) {
			Parcel parcel = each.next();
			boolean theirs = parcel.payer == null || parcel.payer.equals(hunter.toString());
			if (!theirs || Files.isRegularFile(all.resolve(parcel.save).resolve("level.dat"))) {
				continue;
			}
			each.remove();
			struck = true;
			if (parcel.handed) {
				// the hunter had it: the world it went into is gone, and the parcel with it
				continue;
			}
			count++;
			// one with no payer written was bought before payers were: on a hunter's own machine, by its owner
			VillagePurse.Good good = VillagePurse.Good.byId(parcel.good);
			if (good != null) {
				paid += good.price;
			}
		}
		if (count == 0) {
			if (struck) {
				write(book);
			}
			return new int[] {0, 0};
		}
		book.tallies.merge(hunter.toString(), paid, Integer::sum);
		return write(book) ? new int[] {count, paid} : new int[] {0, 0};
	}

	/** How many parcels are on their way to a world: bought for it, and not yet in the owner's hands. */
	public static synchronized int waiting(final String save) {
		int count = 0;
		for (Parcel parcel : read().parcels) {
			if (save.equals(parcel.save) && !parcel.handed) {
				count++;
			}
		}
		return count;
	}

	/** How many parcels for a world are still on the list, handed over or not. */
	public static synchronized int listed(final String save) {
		int count = 0;
		for (Parcel parcel : read().parcels) {
			if (save.equals(parcel.save)) {
				count++;
			}
		}
		return count;
	}

	/**
	 * Hands the owner what waits for this world and has the world write each parcel's name down. As the owner comes in
	 * ({@code joined}), parcels whose names the world already holds are struck from the list: only then is what it holds
	 * known to have been saved. Returns how many were handed over now.
	 */
	public static synchronized int deliver(final ServerPlayer player, final MinecraftServer server, final boolean joined) {
		String save = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString();
		Book book = read();
		List<String> held = new ArrayList<>(player.getAttachedOrElse(RECEIVED, List.of()));
		List<Parcel> due = new ArrayList<>();
		boolean struck = false;
		for (java.util.Iterator<Parcel> each = book.parcels.iterator(); each.hasNext();) {
			Parcel parcel = each.next();
			if (!save.equals(parcel.save)) {
				continue;
			}
			if (held.contains(parcel.id) || VillagePurse.Good.byId(parcel.good) == null) {
				if (joined) {
					// handed over on an earlier visit, and the world kept its name: it is done with
					each.remove();
					struck = true;
				}
			} else {
				due.add(parcel);
			}
		}
		if (struck) {
			write(book);
		}
		if (due.isEmpty()) {
			owed = false;
			return 0;
		}
		if (life.shizune.mistinn.board.Seat.taken(player)) {
			// what they carry at the salt board is put away when they rise: the porter waits
			owed = true;
			return 0;
		}
		int handed = 0;
		for (Parcel parcel : due) {
			if (!hand(player, VillagePurse.Good.byId(parcel.good))) {
				break;
			}
			held.add(parcel.id);
			parcel.handed = true;
			handed++;
		}
		if (handed > 0) {
			write(book);
			player.setAttached(RECEIVED, List.copyOf(held));
			player.sendSystemMessage(Component.translatable("village.mistinn.parcel.arrived", handed));
		}
		owed = handed < due.size();
		if (owed && joined) {
			player.sendSystemMessage(Component.translatable("village.mistinn.parcel.room", due.size() - handed));
		}
		return handed;
	}

	/**
	 * Puts one parcel among what the hunter carries, in the inventory and then the grid. If any of it will not go in,
	 * both are put back exactly as they were and the parcel is not handed over: nothing is left on the ground, nothing
	 * goes by halves, and nothing of the hunter's own (a half-used pack of the same pills) is taken in its place.
	 */
	private static boolean hand(final ServerPlayer player, final VillagePurse.Good good) {
		net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
		List<ItemStack> was = new ArrayList<>(inventory.getContainerSize());
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			was.add(inventory.getItem(slot).copy());
		}
		life.shizune.mistinn.grid.GridInventory grid = life.shizune.mistinn.grid.GridService.get(player);
		for (ItemStack stack : good.stacks()) {
			if (!inventory.add(stack) && !stack.isEmpty()) {
				life.shizune.mistinn.grid.GridService.insert(player, stack);
			}
			if (!stack.isEmpty()) {
				for (int slot = 0; slot < was.size(); slot++) {
					inventory.setItem(slot, was.get(slot));
				}
				life.shizune.mistinn.grid.GridService.set(player, grid);
				return false;
			}
		}
		return true;
	}

	private static Book read() {
		if (!Files.isRegularFile(file)) {
			return new Book();
		}
		try {
			Book book = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Book.class);
			if (book == null) {
				return new Book();
			}
			if (book.parcels == null) {
				book.parcels = new ArrayList<>();
			}
			if (book.tallies == null) {
				book.tallies = new java.util.HashMap<>();
			}
			book.parcels.removeIf(parcel -> parcel == null || parcel.id == null || parcel.save == null || parcel.good == null);
			return book;
		} catch (IOException | JsonParseException e) {
			Mistinn.LOGGER.warn("Could not read the village's parcels", e);
			try {
				// set aside, not written over: what it held may still be read by hand
				Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException unkept) {
				Mistinn.LOGGER.warn("Could not set the unread parcels aside", unkept);
			}
			return new Book();
		}
	}

	/** Written whole to a file beside it and moved over the old one, so that a list is never left half written. */
	private static boolean write(final Book book) {
		try {
			Files.createDirectories(file.toAbsolutePath().getParent());
			Path fresh = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(fresh, GSON.toJson(book), StandardCharsets.UTF_8);
			try {
				Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (java.nio.file.AtomicMoveNotSupportedException e) {
				Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING);
			}
			return true;
		} catch (IOException e) {
			Mistinn.LOGGER.warn("Could not write the village's parcels", e);
			return false;
		}
	}
}
