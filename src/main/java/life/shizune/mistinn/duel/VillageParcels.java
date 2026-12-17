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
 * What was bought in the fire's village and has not yet reached the world it was bought for. The list lives beside the
 * game's settings, outside every world, and each parcel has a name of its own. In the world it is for, the owner is
 * handed it and the world itself writes the name down; the parcel leaves the list only once a later look finds the
 * name already written there. A world that closes badly before it is saved is so handed the parcel again, and a world
 * that was saved is never handed one twice. A parcel that will not all go in is not handed over by halves: the porter waits.
 */
public final class VillageParcels {
	/** The names of the parcels this hunter has been handed in this world. */
	public static final AttachmentType<List<String>> RECEIVED = AttachmentRegistry.<List<String>>builder()
		.persistent(Codec.STRING.listOf())
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("parcels_received"));

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	/** How often the porter looks again for a hunter who had no room, in ticks. */
	private static final int AGAIN = 200;
	private static Path file = FabricLoader.getInstance().getConfigDir().resolve("mistinn-parcels.json");

	/** One buying on its way: its own name, the world's folder, what it is. */
	private static final class Parcel {
		String id;
		String save;
		String good;
	}

	/** The whole list, as it is written. */
	private static final class Book {
		List<Parcel> parcels = new ArrayList<>();
	}

	private VillageParcels() {
	}

	/** Loads the class with the mod; the porter looks for the owner of an ordinary world as they come in and now and then after. */
	public static void register() {
		java.util.Objects.requireNonNull(RECEIVED);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % AGAIN != 40 || DuelService.practice(server)) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (server.isSingleplayerOwner(player.nameAndId())) {
					deliver(player, server);
				}
			}
		});
	}

	/** Where the list is kept: for a test, which must not write into a player's own. */
	public static void keepAt(final Path path) {
		file = path;
	}

	/** Puts one buying down for a world. Returns whether it was written: nothing is owed for a parcel that was not. */
	public static synchronized boolean send(final String save, final VillagePurse.Good good) {
		Book book = read();
		Parcel parcel = new Parcel();
		parcel.id = UUID.randomUUID().toString();
		parcel.save = save;
		parcel.good = good.id;
		book.parcels.add(parcel);
		return write(book);
	}

	/** How many parcels wait for a world. */
	public static synchronized int waiting(final String save) {
		int count = 0;
		for (Parcel parcel : read().parcels) {
			if (save.equals(parcel.save)) {
				count++;
			}
		}
		return count;
	}

	/**
	 * Hands the owner what waits for this world, if all of it fits, and has the world write each parcel's name down;
	 * parcels whose names it already holds are struck from the list. Returns how many were handed over now.
	 */
	public static synchronized int deliver(final ServerPlayer player, final MinecraftServer server) {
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
				// handed over on an earlier visit, and the world kept its name: it is done with
				each.remove();
				struck = true;
			} else {
				due.add(parcel);
			}
		}
		if (struck) {
			write(book);
		}
		if (due.isEmpty()) {
			return 0;
		}
		int handed = 0;
		for (Parcel parcel : due) {
			if (!hand(player, VillagePurse.Good.byId(parcel.good))) {
				break;
			}
			held.add(parcel.id);
			handed++;
		}
		if (handed > 0) {
			player.setAttached(RECEIVED, List.copyOf(held));
			player.sendSystemMessage(Component.translatable("village.mistinn.parcel.arrived", handed));
		}
		if (handed < due.size()) {
			player.sendSystemMessage(Component.translatable("village.mistinn.parcel.room", due.size() - handed));
		}
		return handed;
	}

	/**
	 * Puts one parcel among what the hunter carries, in the inventory and then the grid. If any of it will not go in,
	 * what did go in is taken back and the parcel is not handed over: nothing is left on the ground, and nothing by halves.
	 */
	private static boolean hand(final ServerPlayer player, final VillagePurse.Good good) {
		int placed = 0;
		boolean whole = true;
		for (ItemStack stack : good.stacks()) {
			int count = stack.getCount();
			if (!player.getInventory().add(stack) && !stack.isEmpty()) {
				life.shizune.mistinn.grid.GridService.insert(player, stack);
			}
			placed += count - stack.getCount();
			if (!stack.isEmpty()) {
				whole = false;
				break;
			}
		}
		if (!whole && placed > 0) {
			life.shizune.mistinn.grid.Carried.take(player, good.stack().getItem(), placed);
		}
		return whole;
	}

	private static Book read() {
		if (!Files.isRegularFile(file)) {
			return new Book();
		}
		try {
			Book book = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Book.class);
			if (book == null || book.parcels == null) {
				return new Book();
			}
			book.parcels.removeIf(parcel -> parcel == null || parcel.id == null || parcel.save == null || parcel.good == null);
			return book;
		} catch (IOException | JsonParseException e) {
			Mistinn.LOGGER.warn("Could not read the village's parcels", e);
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
