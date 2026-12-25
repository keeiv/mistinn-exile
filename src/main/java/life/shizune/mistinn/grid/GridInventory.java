package life.shizune.mistinn.grid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import life.shizune.mistinn.gear.Gear;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What a hunter carries outside the hotbar: pockets, the safe box, and the equipped backpack
 * (whose contents are stored inside the backpack item, so they travel with it). Immutable: every
 * change makes a new value, which is what the attachment sync expects. The safe box is square:
 * {@code safeSize} cells a side, 2 normally and 3 in a Rust Anchor world. The face is worn in two places:
 * {@code mask} over the upper half (or a whole-face mask over all of it) and {@code mouth} over the lower half.
 * The belt holds one skytow case, and beside it one scabbard, and the neck one necklace, outside all storage grids.
 */
public record GridInventory(List<Placed> pockets, List<Placed> safe, ItemStack backpack, ItemStack rig, ItemStack mask, ItemStack mouth, int safeSize, ItemStack belt,
	ItemStack scabbard, ItemStack necklace) {
	public static final GridShape POCKET_SHAPE = GridShape.repeat(4, 1, 1);
	/** Cells a side of the safe box in a normal world. */
	public static final int SAFE_SIZE = 2;
	/** Cells a side of the safe box in a Rust Anchor world. */
	public static final int RUST_ANCHOR_SAFE_SIZE = 3;
	public static final GridInventory EMPTY = new GridInventory(List.of(), List.of(), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, SAFE_SIZE);

	public GridInventory(final List<Placed> pockets, final List<Placed> safe, final ItemStack backpack, final ItemStack rig, final ItemStack mask,
		final ItemStack mouth, final int safeSize) {
		this(pockets, safe, backpack, rig, mask, mouth, safeSize, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
	}

	/** Every field is optional, so earlier saves still load with the new sockets empty. */
	public static final Codec<GridInventory> CODEC = RecordCodecBuilder.create(
		i -> i.group(
				Placed.LIST_CODEC.optionalFieldOf("pockets", List.of()).forGetter(GridInventory::pockets),
				Placed.LIST_CODEC.optionalFieldOf("safe", List.of()).forGetter(GridInventory::safe),
				ItemStack.OPTIONAL_CODEC.optionalFieldOf("backpack", ItemStack.EMPTY).forGetter(GridInventory::backpack),
				ItemStack.OPTIONAL_CODEC.optionalFieldOf("rig", ItemStack.EMPTY).forGetter(GridInventory::rig),
				ItemStack.OPTIONAL_CODEC.optionalFieldOf("mask", ItemStack.EMPTY).forGetter(GridInventory::mask),
				ItemStack.OPTIONAL_CODEC.optionalFieldOf("mouth", ItemStack.EMPTY).forGetter(GridInventory::mouth),
				Codec.INT.optionalFieldOf("safe_size", SAFE_SIZE).forGetter(GridInventory::safeSize),
				ItemStack.OPTIONAL_CODEC.optionalFieldOf("belt", ItemStack.EMPTY).forGetter(GridInventory::belt),
				ItemStack.OPTIONAL_CODEC.optionalFieldOf("scabbard", ItemStack.EMPTY).forGetter(GridInventory::scabbard),
				ItemStack.OPTIONAL_CODEC.optionalFieldOf("necklace", ItemStack.EMPTY).forGetter(GridInventory::necklace)
			)
			.apply(i, GridInventory::new)
	);
	// the belt, the scabbard and the necklace travel separately to the owner so earlier releases can still read the grid packet
	public static final StreamCodec<RegistryFriendlyByteBuf, GridInventory> STREAM_CODEC = StreamCodec.composite(
		Placed.LIST_STREAM_CODEC, GridInventory::pockets,
		Placed.LIST_STREAM_CODEC, GridInventory::safe,
		ItemStack.OPTIONAL_STREAM_CODEC, GridInventory::backpack,
		ItemStack.OPTIONAL_STREAM_CODEC, GridInventory::rig,
		ItemStack.OPTIONAL_STREAM_CODEC, GridInventory::mask,
		ItemStack.OPTIONAL_STREAM_CODEC, GridInventory::mouth,
		ByteBufCodecs.VAR_INT, GridInventory::safeSize,
		GridInventory::new
	);

	public static Gear.@Nullable Backpack backpackOf(final ItemStack stack) {
		int index = MistinnItems.BACKPACKS.indexOf(stack.getItem());
		return index < 0 ? null : Gear.BACKPACKS.get(index);
	}

	public static Gear.@Nullable ChestRig rigOf(final ItemStack stack) {
		int index = MistinnItems.RIGS.indexOf(stack.getItem());
		return index < 0 ? null : Gear.RIGS.get(index);
	}

	public static Gear.@Nullable Mask maskOf(final ItemStack stack) {
		int index = MistinnItems.MASKS.indexOf(stack.getItem());
		return index < 0 ? null : Gear.MASKS.get(index);
	}

	/** Which half of the face this is worn over: a mask's own; goggles over the eyes; the mouth plate over the mouth. */
	public static Gear.@Nullable Face faceOf(final ItemStack stack) {
		Gear.Mask mask = maskOf(stack);
		if (mask != null) {
			return mask.face();
		}
		if (life.shizune.mistinn.gear.Detector.is(stack) || life.shizune.mistinn.gear.NightVision.is(stack)) {
			return Gear.Face.UPPER;
		}
		return life.shizune.mistinn.gear.MouthPlate.is(stack) ? Gear.Face.LOWER : null;
	}

	/** Whether this is worn on the face at all. */
	public static boolean wornOnFace(final ItemStack stack) {
		return faceOf(stack) != null;
	}

	/** What guards this half of the face: the lower half's own piece, or a whole-face mask in the upper half's place. */
	public ItemStack guarding(final boolean lower) {
		if (!lower) {
			return this.mask;
		}
		return !this.mouth.isEmpty() || faceOf(this.mask) != Gear.Face.FULL ? this.mouth : this.mask;
	}

	public GridShape shape(final Area area) {
		return switch (area) {
			case POCKETS -> POCKET_SHAPE;
			case SAFE -> GridShape.of(this.safeSize, this.safeSize);
			case BACKPACK -> {
				Gear.Backpack pack = backpackOf(this.backpack);
				yield pack == null ? GridShape.EMPTY : pack.shape();
			}
			case RIG -> {
				Gear.ChestRig rig = rigOf(this.rig);
				yield rig == null ? GridShape.EMPTY : rig.shape();
			}
		};
	}

	public List<Placed> items(final Area area) {
		return switch (area) {
			case POCKETS -> this.pockets;
			case SAFE -> this.safe;
			case BACKPACK -> this.backpack.getOrDefault(MistinnComponents.BACKPACK_CONTENTS, List.of());
			case RIG -> this.rig.getOrDefault(MistinnComponents.BACKPACK_CONTENTS, List.of());
		};
	}

	public GridInventory with(final Area area, final List<Placed> items) {
		List<Placed> copy = List.copyOf(items);
		return switch (area) {
			case POCKETS -> new GridInventory(copy, this.safe, this.backpack, this.rig, this.mask, this.mouth, this.safeSize, this.belt, this.scabbard, this.necklace);
			case SAFE -> new GridInventory(this.pockets, copy, this.backpack, this.rig, this.mask, this.mouth, this.safeSize, this.belt, this.scabbard, this.necklace);
			case BACKPACK -> this.backpack.isEmpty() ? this : this.withBackpack(holding(this.backpack, copy));
			case RIG -> this.rig.isEmpty() ? this : this.withRig(holding(this.rig, copy));
		};
	}

	private static ItemStack holding(final ItemStack container, final List<Placed> items) {
		ItemStack copy = container.copy();
		copy.set(MistinnComponents.BACKPACK_CONTENTS, items);
		return copy;
	}

	public GridInventory withBackpack(final ItemStack pack) {
		return new GridInventory(this.pockets, this.safe, pack, this.rig, this.mask, this.mouth, this.safeSize, this.belt, this.scabbard, this.necklace);
	}

	public GridInventory withRig(final ItemStack rig) {
		return new GridInventory(this.pockets, this.safe, this.backpack, rig, this.mask, this.mouth, this.safeSize, this.belt, this.scabbard, this.necklace);
	}

	/** Everything carried gone but the safe box, as death leaves it. */
	public GridInventory onlySafe() {
		return new GridInventory(List.of(), this.safe, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, this.safeSize);
	}

	/** A safe box with {@code size} cells a side; what it holds stays where it is. */
	public GridInventory withSafeSize(final int size) {
		return new GridInventory(this.pockets, this.safe, this.backpack, this.rig, this.mask, this.mouth, size, this.belt, this.scabbard, this.necklace);
	}

	public GridInventory withMask(final ItemStack mask) {
		return new GridInventory(this.pockets, this.safe, this.backpack, this.rig, mask, this.mouth, this.safeSize, this.belt, this.scabbard, this.necklace);
	}

	public GridInventory withMouth(final ItemStack mouth) {
		return new GridInventory(this.pockets, this.safe, this.backpack, this.rig, this.mask, mouth, this.safeSize, this.belt, this.scabbard, this.necklace);
	}

	public static boolean fitsBelt(final ItemStack stack) {
		return life.shizune.mistinn.skytow.FoxTail.houses(stack) && stack.getCount() == 1;
	}

	public static boolean fitsScabbard(final ItemStack stack) {
		return stack.getItem() instanceof life.shizune.mistinn.weapon.flow.ScabbardItem;
	}

	public GridInventory withScabbard(final ItemStack scabbard) {
		return new GridInventory(this.pockets, this.safe, this.backpack, this.rig, this.mask, this.mouth, this.safeSize, this.belt, scabbard, this.necklace);
	}

	public static boolean fitsNecklace(final ItemStack stack) {
		return life.shizune.mistinn.hunt.WishPendant.is(stack);
	}

	public GridInventory withNecklace(final ItemStack necklace) {
		return new GridInventory(this.pockets, this.safe, this.backpack, this.rig, this.mask, this.mouth, this.safeSize, this.belt, this.scabbard, necklace);
	}

	/** Everything worn in a place of its own, the empty places left out. */
	public List<ItemStack> worn() {
		return java.util.stream.Stream.of(this.backpack, this.rig, this.mask, this.mouth, this.belt, this.scabbard, this.necklace).filter(stack -> !stack.isEmpty()).toList();
	}

	public GridInventory withBelt(final ItemStack belt) {
		return new GridInventory(this.pockets, this.safe, this.backpack, this.rig, this.mask, this.mouth, this.safeSize, belt, this.scabbard, this.necklace);
	}
}
