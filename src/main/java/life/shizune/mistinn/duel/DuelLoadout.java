package life.shizune.mistinn.duel;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.Weapons;
import life.shizune.mistinn.weapon.flow.Scabbards;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * 配裝: what a hunter would rather carry into a head-on fight. Four weapons and four pouches on the hotbar and nine
 * places on the body, each either left as the kit has it, left bare where that is allowed, or given any piece the mod has for
 * that place. Nothing chosen is the kit as it always was. A head-on world is made new each visit, so the choice is
 * the client's to keep: it is told again before each fight, checked here, and held in memory only.
 */
public final class DuelLoadout {
	/** A place told as this is left as the kit has it. */
	public static final String STANDARD = "";
	/** A place told as this is left bare, where the place allows it. */
	public static final String BARE = "none";

	/** The places a hunter may fill: the four weapons first, as they lie on the hotbar, then what is worn. */
	public enum Slot {
		BLADE("blade", false),
		SECOND("second", true),
		THIRD("third", true),
		FOURTH("fourth", true),
		// what is reached for in the middle of it: a medicine or something thrown, in the count the kit gives of it
		POUCH_ONE("pouch1", true),
		POUCH_TWO("pouch2", true),
		POUCH_THREE("pouch3", true),
		POUCH_FOUR("pouch4", true),
		HEAD("head", true),
		CHEST("chest", true),
		// bare is what the kit has here already
		LEGS("legs", false),
		FEET("feet", false),
		MASK("mask", true),
		// what is stowed for the fight has to lie somewhere
		RIG("rig", false),
		BACKPACK("backpack", false),
		// each in the place of its own it has in the pack
		SCABBARD("scabbard", true),
		BELT("belt", true);

		public final String id;
		/** Whether the place may be left with nothing in it. */
		public final boolean bare;

		Slot(final String id, final boolean bare) {
			this.id = id;
			this.bare = bare;
		}

		public boolean weapon() {
			return this.ordinal() <= FOURTH.ordinal();
		}

		/** Whether the place is one of the four pouches. */
		public boolean pouch() {
			return this.ordinal() >= POUCH_ONE.ordinal() && this.ordinal() <= POUCH_FOUR.ordinal();
		}

		/** Whether the place lies on the hotbar. */
		public boolean hotbar() {
			return this.ordinal() <= POUCH_FOUR.ordinal();
		}
	}

	/** Every place as the hunter would have it, in the order of {@link Slot}; see {@link #STANDARD} and {@link #BARE}. */
	public record Payload(List<String> picks) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(Mistinn.id("duel_loadout"));
		public static final StreamCodec<ByteBuf, Payload> CODEC = ByteBufCodecs.stringUtf8(96)
			.apply(ByteBufCodecs.list(Slot.values().length)).map(Payload::new, Payload::picks);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** What a pouch may hold, and how many of it the kit gives: one pouch to a kind, so no hunter goes in with a dozen injectors. */
	private static final Map<Item, Integer> POUCHES = new LinkedHashMap<>();

	static {
		POUCHES.put(MistinnItems.POTENT_INJECTOR, 3);
		POUCHES.put(MistinnItems.PAINKILLERS, 2);
		POUCHES.put(MistinnItems.FLASHBANG, 4);
		POUCHES.put(MistinnItems.RING_SMOKE, 4);
		POUCHES.put(MistinnItems.TOURNIQUET, 2);
		POUCHES.put(MistinnItems.SPLINT, 2);
	}

	/** What each hunter last asked for; a place not in the map is as the kit has it, one holding air is bare. */
	private static final Map<UUID, Map<Slot, Item>> CHOSEN = new HashMap<>();
	private static @Nullable List<Item> weapons;

	private DuelLoadout() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(Payload.TYPE, Payload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Payload.TYPE, (payload, context) -> accept(context.player(), payload.picks()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CHOSEN.remove(handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> CHOSEN.clear());
	}

	/** Every weapon the mod adds: those with a name of their own, the long swords, then the rest as they were registered. */
	private static List<Item> weapons() {
		if (weapons == null) {
			List<Item> found = new ArrayList<>();
			for (Item item : BuiltInRegistries.ITEM) {
				Weapons.Profile profile = Weapons.profile(item);
				if (profile != null && BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Mistinn.MOD_ID)) {
					found.add(item);
				}
			}
			found.sort(Comparator.comparingInt(DuelLoadout::rank));
			weapons = List.copyOf(found);
		}
		return weapons;
	}

	private static int rank(final Item weapon) {
		if (MistinnItems.WEAPONS.values().stream().noneMatch(each -> each.containsValue(weapon))) {
			return 0;
		}
		return Scabbards.sword(new ItemStack(weapon)) ? 1 : 2;
	}

	/** A place's own pieces, and after them the one of the seventh tier: its helmet, chestplate, leggings or boots. */
	private static List<Item> withSet(final List<Item> own, final int piece) {
		List<Item> all = new ArrayList<>(own);
		all.add(HuntItems.MELLOW_WISH_ARMOR.get(piece));
		return List.copyOf(all);
	}

	/** Everything a place may be given. */
	public static List<Item> options(final Slot slot) {
		return switch (slot) {
			case BLADE, SECOND, THIRD, FOURTH -> weapons();
			case POUCH_ONE, POUCH_TWO, POUCH_THREE, POUCH_FOUR -> List.copyOf(POUCHES.keySet());
			case HEAD -> withSet(MistinnItems.HELMETS, 0);
			case CHEST -> withSet(MistinnItems.ARMORS, 1);
			case LEGS -> withSet(MistinnItems.LEGGINGS, 2);
			case FEET -> withSet(MistinnItems.BOOTS, 3);
			case MASK -> MistinnItems.MASKS;
			case RIG -> MistinnItems.RIGS;
			case BACKPACK -> MistinnItems.BACKPACKS;
			case SCABBARD -> Arrays.stream(WeaponMaterial.values()).map(MistinnItems.SCABBARDS::get).toList();
			case BELT -> List.of(MistinnItems.SKYTOW_CASE, MistinnItems.FOX_TAIL);
		};
	}

	/** What the kit has in a place when nothing is chosen, or null where it has nothing. */
	public static @Nullable Item standard(final Slot slot) {
		return switch (slot) {
			case BLADE -> MistinnItems.ANCHOR_BLADE;
			case SECOND -> MistinnItems.BELL_GREATSWORD;
			case THIRD -> MistinnItems.MIST_SPEAR;
			case FOURTH -> MistinnItems.SALT_FANG;
			case POUCH_ONE -> MistinnItems.POTENT_INJECTOR;
			case POUCH_TWO -> MistinnItems.PAINKILLERS;
			case POUCH_THREE -> MistinnItems.FLASHBANG;
			case POUCH_FOUR -> MistinnItems.RING_SMOKE;
			case HEAD -> MistinnItems.HELMETS.get(3);
			case CHEST -> MistinnItems.ARMORS.get(3);
			// a scabbard comes with a long sword, if one is carried
			case LEGS, FEET, SCABBARD -> null;
			case MASK -> MistinnItems.MASKS.get(4);
			case RIG -> MistinnItems.RIGS.get(2);
			case BACKPACK -> MistinnItems.BACKPACKS.get(2);
			case BELT -> MistinnItems.SKYTOW_CASE;
		};
	}

	/** The scabbard the first long sword among these brings, one of its own metal, or null where there is none. */
	public static @Nullable Item scabbardFor(final Function<Slot, @Nullable Item> carried) {
		for (Slot slot : Slot.values()) {
			Item item = slot.weapon() ? carried.apply(slot) : null;
			Weapons.Profile profile = item == null ? null : Weapons.profile(item);
			if (profile != null && Scabbards.sword(new ItemStack(item))) {
				return MistinnItems.SCABBARDS.get(profile.material());
			}
		}
		return null;
	}

	/** A piece as it is carried: one of anything, and of what a pouch holds as many as the kit gives. */
	public static ItemStack piece(final Item item) {
		return new ItemStack(item, POUCHES.getOrDefault(item, 1));
	}

	/** How a piece is told from one side to the other. */
	public static String id(final Item item) {
		return BuiltInRegistries.ITEM.getKey(item).toString();
	}

	/**
	 * What a telling means for a place: the piece, air for bare, or null for the kit's own. Anything the place does not
	 * allow (a piece of another place, something not the mod's, bare where bare is not allowed) is the kit's own.
	 */
	public static @Nullable Item read(final Slot slot, final @Nullable String pick) {
		if (pick == null || pick.isEmpty()) {
			return null;
		}
		if (pick.equals(BARE)) {
			return slot.bare ? Items.AIR : null;
		}
		for (Item item : options(slot)) {
			if (id(item).equals(pick)) {
				return item;
			}
		}
		return null;
	}

	/**
	 * A hunter on the quay of their own head-on world says what they would carry, and is dressed in it there; said
	 * anywhere else it is not heard.
	 */
	public static void accept(final ServerPlayer player, final List<String> picks) {
		MinecraftServer server = player.level().getServer();
		if (!DuelService.practice(server) || !server.isSingleplayerOwner(player.nameAndId()) || DuelService.state(player).phase() != DuelService.SELECT) {
			return;
		}
		Map<Slot, Item> chosen = new EnumMap<>(Slot.class);
		for (Slot slot : Slot.values()) {
			Item item = read(slot, slot.ordinal() < picks.size() ? picks.get(slot.ordinal()) : null);
			if (item != null) {
				chosen.put(slot, item);
			}
		}
		apart(chosen);
		if (chosen.isEmpty()) {
			CHOSEN.remove(player.getUUID());
		} else {
			CHOSEN.put(player.getUUID(), chosen);
		}
		// worn at once, there on the quay: the hunter sees what they chose before they carry it in
		DuelKit.equip(player);
	}

	/**
	 * One pouch to a kind: a kind chosen keeps the first pouch it was chosen for, and is not carried again in another;
	 * a pouch left as the kit has it is left empty instead of carrying a kind chosen elsewhere.
	 */
	private static void apart(final Map<Slot, Item> chosen) {
		java.util.Set<Item> carried = new java.util.HashSet<>();
		for (Slot slot : Slot.values()) {
			Item item = chosen.get(slot);
			if (slot.pouch() && item != null && item != Items.AIR && !carried.add(item)) {
				chosen.put(slot, Items.AIR);
			}
		}
		for (Slot slot : Slot.values()) {
			if (slot.pouch() && chosen.get(slot) == null && !carried.add(standard(slot))) {
				chosen.put(slot, Items.AIR);
			}
		}
	}

	/** What goes into a place for this hunter: their own choice, or the kit's; empty where it is bare. */
	public static ItemStack stack(final ServerPlayer player, final Slot slot) {
		Map<Slot, Item> chosen = CHOSEN.get(player.getUUID());
		Item item = chosen(chosen, slot);
		if (item == null && slot == Slot.SCABBARD) {
			item = scabbardFor(each -> chosen(chosen, each));
		}
		if (item == null || item == Items.AIR) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = piece(item);
		if (Scabbards.sword(stack)) {
			// its scabbard has a place of its own here, and it brings no second one
			stack.set(MistinnComponents.UNSHEATHED, Unit.INSTANCE);
		}
		return stack;
	}

	private static @Nullable Item chosen(final @Nullable Map<Slot, Item> chosen, final Slot slot) {
		Item item = chosen == null ? null : chosen.get(slot);
		return item == null ? standard(slot) : item;
	}
}
