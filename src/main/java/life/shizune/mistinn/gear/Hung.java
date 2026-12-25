package life.shizune.mistinn.gear;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.naval.FlintlockItem;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.Weapons;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TridentItem;

/**
 * 掛在身上: the weapons and tools of a hunter's hotbar, each where a hunter would carry it. What is in the hand keeps its place, so it is seen there
 * until it has been taken out. A place holds one thing; what finds every place it could go taken is not seen.
 *
 * @param on what is in each place, by {@link Place#ordinal}, empty where there is nothing
 * @param held the number of the place whose thing is in the hand, or -1
 */
public record Hung(List<ItemStack> on, int held) {
	/** The places on the body. */
	public enum Place {
		/** In the scabbard, or through the belt where there is none. */
		SCABBARD,
		/** The belt on the weapon hand's side. */
		HIP,
		/** Across the small of the back, under the pack. */
		SMALL,
		/** Down the back, or the side of the pack, with its grip over the weapon shoulder; then the other. */
		BACK,
		BACK_OFF,
		/** Over all else on the back. */
		OUTSIDE
	}

	public static final Hung NONE = new Hung(java.util.Collections.nCopies(Place.values().length, ItemStack.EMPTY), -1);
	public static final StreamCodec<RegistryFriendlyByteBuf, Hung> STREAM_CODEC = StreamCodec.composite(
		ItemStack.OPTIONAL_LIST_STREAM_CODEC, Hung::on, ByteBufCodecs.VAR_INT, Hung::held, Hung::new);

	/** What of a thing can be seen on it. The rest stays the hunter's own, and does not go out again with every point of wear. */
	private static final List<DataComponentType<?>> SEEN = List.of(DataComponents.CUSTOM_MODEL_DATA, DataComponents.ITEM_MODEL, DataComponents.DYED_COLOR,
		DataComponents.BASE_COLOR, DataComponents.BANNER_PATTERNS);

	private static final List<Place> SWORD = List.of(Place.SCABBARD, Place.BACK, Place.BACK_OFF);
	private static final List<Place> SHORT = List.of(Place.SMALL, Place.HIP);
	private static final List<Place> LONG = List.of(Place.BACK, Place.BACK_OFF);
	private static final List<Place> BLADE = List.of(Place.BACK, Place.HIP, Place.BACK_OFF);
	private static final List<Place> AXE = List.of(Place.HIP, Place.BACK_OFF, Place.BACK);
	private static final List<Place> TOOL = List.of(Place.BACK_OFF, Place.HIP, Place.BACK);
	private static final List<Place> SHOT = List.of(Place.BACK_OFF, Place.BACK);
	private static final List<Place> PISTOL = List.of(Place.HIP, Place.SMALL);
	private static final List<Place> SHIELD = List.of(Place.OUTSIDE);

	/** What is in one of the places. */
	public ItemStack at(final Place place) {
		return place.ordinal() < this.on.size() ? this.on.get(place.ordinal()) : ItemStack.EMPTY;
	}

	/** Whether this place's own is the one in the hand. */
	public boolean holds(final Place place) {
		return this.held == place.ordinal();
	}

	/** Lays a hunter's hotbar out on them: the long sword in the hand first, since it is the one the scabbard is for, then in the order of the slots. */
	public static Hung lay(final Player hunter) {
		Inventory inventory = hunter.getInventory();
		int selected = inventory.getSelectedSlot();
		List<ItemStack> on = new ArrayList<>(NONE.on);
		int held = -1;
		boolean first = WeaponStyle.of(inventory.getItem(selected)) == WeaponStyle.DRAW;
		if (first) {
			held = put(on, inventory.getItem(selected));
		}
		for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
			if (slot == selected && first) {
				continue;
			}
			int at = put(on, inventory.getItem(slot));
			held = slot == selected ? at : held;
		}
		return held < 0 && on.stream().allMatch(ItemStack::isEmpty) ? NONE : new Hung(List.copyOf(on), held);
	}

	private static int put(final List<ItemStack> on, final ItemStack stack) {
		for (Place place : places(stack)) {
			if (on.get(place.ordinal()).isEmpty()) {
				on.set(place.ordinal(), shown(stack));
				return place.ordinal();
			}
		}
		return -1;
	}

	/** Where a thing may be carried, the likeliest place first; nowhere for one that stays in a pocket. */
	public static List<Place> places(final ItemStack stack) {
		if (stack.isEmpty()) {
			return List.of();
		}
		Weapons.Profile profile = Weapons.profile(stack);
		if (profile != null) {
			return switch (profile.style()) {
				case DRAW -> SWORD;
				case FLURRY -> SHORT;
				case SLASH -> BLADE;
				default -> LONG;
			};
		}
		if (stack.getItem() instanceof FlintlockItem) {
			return stack.is(MistinnItems.FLINTLOCK_PISTOL) ? PISTOL : SHOT;
		}
		if (stack.getItem() instanceof ShieldItem) {
			return SHIELD;
		}
		if (stack.is(ItemTags.SWORDS)) {
			return BLADE;
		}
		if (stack.is(ItemTags.AXES) || stack.is(ItemTags.HOES) || stack.getItem() instanceof MaceItem) {
			return AXE;
		}
		if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS)) {
			return TOOL;
		}
		if (stack.is(ItemTags.SPEARS) || stack.getItem() instanceof TridentItem) {
			return LONG;
		}
		return stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem || stack.getItem() instanceof FishingRodItem ? SHOT : List.of();
	}

	/** The thing as others see it, without what is written on it and how worn it is. */
	private static ItemStack shown(final ItemStack stack) {
		ItemStack shown = new ItemStack(stack.getItem());
		for (DataComponentType<?> seen : SEEN) {
			copy(stack, shown, seen);
		}
		if (stack.hasFoil()) {
			shown.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		}
		return shown;
	}

	private static <T> void copy(final ItemStack from, final ItemStack to, final DataComponentType<T> type) {
		T value = from.get(type);
		if (value != null) {
			to.set(type, value);
		}
	}

	/** Whether the two look the same on a body. */
	public boolean same(final Hung other) {
		if (this.held != other.held || this.on.size() != other.on.size()) {
			return false;
		}
		for (int i = 0; i < this.on.size(); i++) {
			if (!ItemStack.matches(this.on.get(i), other.on.get(i))) {
				return false;
			}
		}
		return true;
	}
}
