package life.shizune.mistinn.duel;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

/**
 * 火札: what the fire's village keeps its accounts in. A small iron tally with the furnace's mark burnt into it, given
 * for a fight won out past the hills and spent at the store by the gate. What is bought is not carried in the village,
 * where a hunter wants for nothing: it is put down to one of the hunter's other worlds, and the porter has it there
 * when they next come to it ({@link VillageParcels}). Salt is not taken here, and the store says why.
 */
public final class VillagePurse {
	/**
	 * How many tallies the hunter holds, as their own client is told it. The count itself is kept in the village's book,
	 * outside every world ({@link VillageParcels}): a head-on world is a new one each time, and would forget.
	 */
	public static final AttachmentType<Integer> TALLIES = Synced.of(AttachmentRegistry.<Integer>builder()
		.persistent(Codec.INT)
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("fire_tallies")), ByteBufCodecs.VAR_INT, Synced.Reach.SELF);

	/** What a win is worth at each of the four ways of fighting: a 試手 is thanked, and little more. */
	private static final int[] WORTH = {10, 30, 60, 90};

	/** What the store keeps: the village's subsidy to those who fight for it, priced so that it eases a journey and does not make one. */
	public enum Good {
		PAINKILLERS("painkillers", 40, 2, () -> MistinnItems.PAINKILLERS),
		TOURNIQUET("tourniquet", 40, 2, () -> MistinnItems.TOURNIQUET),
		SPLINT("splint", 40, 2, () -> MistinnItems.SPLINT),
		LAMP_OIL("lamp_oil", 30, 4, () -> MistinnItems.LAMP_OIL),
		FLARE("flare", 50, 3, () -> MistinnItems.FLARE),
		PAPER_CARTRIDGE("paper_cartridge", 60, 8, () -> MistinnItems.PAPER_CARTRIDGE),
		FLASHBANG("flashbang", 90, 2, () -> MistinnItems.FLASHBANG),
		WHETSTONE("whetstone", 80, 1, () -> MistinnItems.CRYSTAL_WHETSTONE),
		SURGERY_KIT("surgery_kit", 150, 1, () -> MistinnItems.SURGERY_KIT),
		INJECTOR("injector", 200, 1, () -> MistinnItems.POTENT_INJECTOR);

		public final String id;
		public final int price;
		public final int count;
		private final Supplier<Item> item;

		Good(final String id, final int price, final int count, final Supplier<Item> item) {
			this.id = id;
			this.price = price;
			this.count = count;
			this.item = item;
		}

		/** One of it, to be shown. */
		public ItemStack stack() {
			return new ItemStack(this.item.get());
		}

		/** What one buying of it is: as many as the price pays for, in as few places as they will lie in. */
		public List<ItemStack> stacks() {
			List<ItemStack> all = new ArrayList<>();
			int most = this.stack().getMaxStackSize();
			for (int left = this.count; left > 0; left -= most) {
				all.add(new ItemStack(this.item.get(), Math.min(left, most)));
			}
			return all;
		}

		static Good byId(final String id) {
			for (Good good : values()) {
				if (good.id.equals(id)) {
					return good;
				}
			}
			return null;
		}
	}

	private VillagePurse() {
	}

	/** Loads the class with the mod, and hears the store's two questions: what there is, and one thing bought. */
	public static void register() {
		java.util.Objects.requireNonNull(TALLIES);
		PayloadTypeRegistry.serverboundPlay().register(BrowsePayload.TYPE, BrowsePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(BuyPayload.TYPE, BuyPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ShopPayload.TYPE, ShopPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(BrowsePayload.TYPE, (payload, context) -> browse(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(BuyPayload.TYPE, (payload, context) -> buy(context.player(), payload.good(), payload.save()));
	}

	/** How many tallies this hunter holds. */
	public static int held(final Player player) {
		return player.getAttachedOrElse(TALLIES, 0);
	}

	/** Tells the hunter's client what the book holds for them: as they come to the village, and whenever it changes. */
	public static void show(final ServerPlayer player) {
		player.setAttached(TALLIES, VillageParcels.tallies(player.getUUID()));
	}

	/** What a win over this one is worth: more the harder it was asked for, and half as much again for one that is no beast. */
	public static int worth(final Duel duel, final int level) {
		int base = WORTH[Math.clamp(level, 0, WORTH.length - 1)];
		return duel.stage == null ? base * 3 / 2 : base;
	}

	/** The village pays for a fight won, and says so on the welcome home. Returns what was paid. */
	public static int pay(final ServerPlayer player, final Duel duel, final int level) {
		int paid = worth(duel, level);
		player.setAttached(TALLIES, VillageParcels.credit(player.getUUID(), paid));
		return paid;
	}

	/** The store is asked what it has: the hunter's own other worlds are named with it, to send to. */
	private static void browse(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		if (!selling(player, server) || !ServerPlayNetworking.canSend(player, ShopPayload.TYPE)) {
			return;
		}
		Path all = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getParent();
		if (all != null) {
			int[] back = VillageParcels.recall(player.getUUID(), all);
			if (back[0] > 0) {
				show(player);
				player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("village.mistinn.parcel.returned", back[0], back[1]));
			}
		}
		List<String> saves = saves(server);
		List<Integer> waiting = new ArrayList<>();
		for (String save : saves) {
			waiting.add(VillageParcels.waiting(save));
		}
		ServerPlayNetworking.send(player, new ShopPayload(saves, titles(server, saves), waiting));
	}

	/**
	 * One thing bought for one world. Heard only from the owner of a head-on world standing in the village between
	 * fights, for something the store keeps, with the tallies to pay, for a world that is there to send to. The parcel
	 * and the tallies taken for it are written down together.
	 */
	public static boolean buy(final ServerPlayer player, final String id, final String save) {
		MinecraftServer server = player.level().getServer();
		Good good = Good.byId(id);
		if (good == null || !selling(player, server) || !saves(server).contains(save)) {
			return false;
		}
		boolean bought = VillageParcels.buy(player.getUUID(), save, good);
		show(player);
		return bought;
	}

	private static boolean selling(final ServerPlayer player, final MinecraftServer server) {
		return DuelService.practice(server) && server.isSingleplayerOwner(player.nameAndId())
			&& DuelService.state(player).phase() == DuelService.SELECT;
	}

	/**
	 * The hunter's other worlds, by their folders: everything beside this one that is a world, and is not itself a
	 * head-on world or a training ground (nothing could be carried to those; a hunter wants for nothing there). The one
	 * last played comes first, as in the game's own list of worlds: it is the journey a hunter is most likely stocking.
	 */
	public static List<String> saves(final MinecraftServer server) {
		Path here = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
		Path all = here.getParent();
		List<String> names = new ArrayList<>();
		if (all == null) {
			return names;
		}
		try (Stream<Path> each = Files.list(all)) {
			each.filter(world -> !world.equals(here) && Files.isRegularFile(world.resolve("level.dat")))
				.filter(world -> !Files.isDirectory(world.resolve("dimensions").resolve(Mistinn.MOD_ID).resolve("duel_ground"))
					&& !Files.isDirectory(world.resolve("dimensions").resolve(Mistinn.MOD_ID).resolve("training_ground")))
				.filter(world -> world.getFileName().toString().length() <= ShopPayload.NAME)
				.sorted(java.util.Comparator.comparingLong(VillagePurse::played).reversed().thenComparing(world -> world.getFileName().toString()))
				.limit(ShopPayload.MOST)
				.map(world -> world.getFileName().toString())
				.forEach(names::add);
		} catch (IOException e) {
			Mistinn.LOGGER.warn("Could not read the worlds beside this one", e);
		}
		return names;
	}

	/**
	 * What the hunter calls each of these worlds, as the list of worlds shows it: the name in its level.dat, or the folder
	 * when there is none to read. Two worlds called alike are told apart by their folders.
	 */
	public static List<String> titles(final MinecraftServer server, final List<String> saves) {
		Path all = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getParent();
		List<String> titles = new ArrayList<>();
		for (String save : saves) {
			titles.add(all == null ? save : title(all.resolve(save), save));
		}
		List<String> told = new ArrayList<>();
		for (int i = 0; i < titles.size(); i++) {
			String title = titles.get(i);
			boolean twin = titles.indexOf(title) != titles.lastIndexOf(title);
			told.add(twin && !title.equals(saves.get(i)) ? title + " (" + saves.get(i) + ")" : title);
		}
		return told;
	}

	private static String title(final Path world, final String save) {
		try {
			net.minecraft.nbt.CompoundTag root = net.minecraft.nbt.NbtIo.readCompressed(world.resolve("level.dat"), net.minecraft.nbt.NbtAccounter.create(1L << 21));
			String name = root.getCompoundOrEmpty("Data").getStringOr("LevelName", "").strip();
			return name.isEmpty() ? save : name.substring(0, Math.min(name.length(), ShopPayload.NAME));
		} catch (IOException | RuntimeException e) {
			// a world whose level.dat cannot be read is still there: it goes by its folder
			return save;
		}
	}

	/** When a world was last saved: when its level.dat was last written, or never when that cannot be read. */
	private static long played(final Path world) {
		try {
			return Files.getLastModifiedTime(world.resolve("level.dat")).toMillis();
		} catch (IOException e) {
			return 0L;
		}
	}

	/** Asked of the store: what is there to buy. */
	public record BrowsePayload() implements CustomPacketPayload {
		public static final Type<BrowsePayload> TYPE = new Type<>(Mistinn.id("village_browse"));
		public static final StreamCodec<ByteBuf, BrowsePayload> CODEC = StreamCodec.unit(new BrowsePayload());

		@Override
		public Type<BrowsePayload> type() {
			return TYPE;
		}
	}

	/** One thing bought, and the world it is for. */
	public record BuyPayload(String good, String save) implements CustomPacketPayload {
		public static final Type<BuyPayload> TYPE = new Type<>(Mistinn.id("village_buy"));
		public static final StreamCodec<ByteBuf, BuyPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(32), BuyPayload::good,
			ByteBufCodecs.stringUtf8(ShopPayload.NAME), BuyPayload::save,
			BuyPayload::new);

		@Override
		public Type<BuyPayload> type() {
			return TYPE;
		}
	}

	/**
	 * The store's answer: the worlds a parcel may be sent to, by their folders, what the hunter calls each of them, and
	 * how many parcels are already on their way to each.
	 * What it keeps is the same for everyone, and is not told.
	 */
	public record ShopPayload(List<String> saves, List<String> titles, List<Integer> waiting) implements CustomPacketPayload {
		static final int NAME = 128;
		static final int MOST = 64;
		public static final Type<ShopPayload> TYPE = new Type<>(Mistinn.id("village_shop"));
		public static final StreamCodec<ByteBuf, ShopPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(NAME).apply(ByteBufCodecs.list(MOST)), ShopPayload::saves,
			ByteBufCodecs.stringUtf8(NAME * 3).apply(ByteBufCodecs.list(MOST)), ShopPayload::titles,
			ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(MOST)), ShopPayload::waiting,
			ShopPayload::new);

		@Override
		public Type<ShopPayload> type() {
			return TYPE;
		}
	}
}
