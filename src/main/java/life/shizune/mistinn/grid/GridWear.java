package life.shizune.mistinn.grid;

import life.shizune.mistinn.gear.Gear;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import static life.shizune.mistinn.grid.GridService.applyWeight;
import static life.shizune.mistinn.grid.GridService.cue;
import static life.shizune.mistinn.grid.GridService.gear;
import static life.shizune.mistinn.grid.GridService.get;
import static life.shizune.mistinn.grid.GridService.insert;
import static life.shizune.mistinn.grid.GridService.set;
import static life.shizune.mistinn.grid.GridService.store;
import static life.shizune.mistinn.grid.GridService.unnest;

/** What a hunter wears out of the grid: the backpack, the rig and the two halves of the face, put on from the cursor or a slot and taken off again, and the slots the grid hides swept clean. */
public final class GridWear {
	private GridWear() {
	}

	/** Lets a held backpack, rig, case, scabbard, necklace or face piece be put on with the use key, as armour is. */
	public static void register() {
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (!wearable(player.getItemInHand(hand)) || !GridRules.usesGrid(player)) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer server) {
				return wearFromHand(server, hand) ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL;
			}
			return InteractionResult.SUCCESS;
		});
	}

	/** Whether this belongs in a socket outside the grid. */
	public static boolean wearable(final ItemStack stack) {
		return GridInventory.backpackOf(stack) != null || GridInventory.rigOf(stack) != null || GridInventory.faceOf(stack) != null || GridInventory.fitsBelt(stack)
			|| GridInventory.fitsScabbard(stack) || GridInventory.fitsNecklace(stack);
	}

	/**
	 * Puts on what is held in this hand, and hands back what was worn there before, as swapping armour does. A whole-face mask
	 * waits for the mouth to be bare, and nothing goes over the mouth under one. Returns true when it was put on.
	 */
	public static boolean wearFromHand(final ServerPlayer player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		GridInventory inv = get(player);
		ItemStack worn;
		if (GridInventory.fitsBelt(held)) {
			worn = inv.belt();
			set(player, inv.withBelt(held.copy()));
			gear(player, MistinnSounds.EQUIP_RIG);
		} else if (GridInventory.fitsScabbard(held)) {
			worn = inv.scabbard();
			set(player, inv.withScabbard(held.copyWithCount(1)));
			gear(player, MistinnSounds.LONGSWORD_SHEATHE);
		} else if (GridInventory.fitsNecklace(held)) {
			worn = inv.necklace();
			set(player, inv.withNecklace(held.copyWithCount(1)));
			gear(player, MistinnSounds.EQUIP_MASK);
		} else if (GridInventory.backpackOf(held) != null) {
			worn = inv.backpack();
			set(player, inv.withBackpack(held.copyWithCount(1)));
			gear(player, MistinnSounds.EQUIP_BACKPACK);
		} else if (GridInventory.rigOf(held) != null) {
			worn = inv.rig();
			set(player, inv.withRig(held.copyWithCount(1)));
			gear(player, MistinnSounds.EQUIP_RIG);
		} else {
			Gear.Face face = GridInventory.faceOf(held);
			if (face == null) {
				return false;
			}
			boolean lower = face == Gear.Face.LOWER;
			if (!fitsFace(inv, held, lower)) {
				cue(player, MistinnSounds.GRID_REJECT);
				player.sendOverlayMessage(Component.translatable(lower ? "message.mistinn.face.full_mask" : "message.mistinn.face.mouth_first"));
				return false;
			}
			worn = lower ? inv.mouth() : inv.mask();
			set(player, lower ? inv.withMouth(held.copyWithCount(1)) : inv.withMask(held.copyWithCount(1)));
			gear(player, MistinnSounds.EQUIP_MASK);
		}
		held.shrink(1);
		if (!worn.isEmpty()) {
			if (held.isEmpty()) {
				player.setItemInHand(hand, worn.copy());
			} else if (!insert(player, worn.copy())) {
				player.drop(worn.copy(), false, Prediction.SERVER_ONLY);
			}
		}
		applyWeight(player);
		// a bag from an old save may hold another
		unnest(player);
		player.containerMenu.broadcastChanges();
		return true;
	}

	/** Clicking the backpack slot: equip the backpack on the cursor, or take the worn one off. */
	public static void backpackSlot(final ServerPlayer player) {
		AbstractContainerMenu menu = player.containerMenu;
		ItemStack carried = menu.getCarried();
		if (!carried.isEmpty() && GridInventory.backpackOf(carried) == null) {
			cue(player, MistinnSounds.GRID_REJECT);
			return;
		}
		GridInventory inv = get(player);
		ItemStack worn = inv.backpack();
		if (carried.isEmpty() && worn.isEmpty()) {
			return;
		}
		set(player, inv.withBackpack(carried.copy()));
		menu.setCarried(worn.copy());
		menu.broadcastChanges();
		gear(player, MistinnSounds.EQUIP_BACKPACK);
		applyWeight(player);
		// a bag from an old save may hold another
		unnest(player);
	}

	/** Clicking the rig slot: wear the rig on the cursor, or take the worn one off. */
	public static void rigSlot(final ServerPlayer player) {
		AbstractContainerMenu menu = player.containerMenu;
		ItemStack carried = menu.getCarried();
		if (!carried.isEmpty() && GridInventory.rigOf(carried) == null) {
			cue(player, MistinnSounds.GRID_REJECT);
			return;
		}
		GridInventory inv = get(player);
		ItemStack worn = inv.rig();
		if (carried.isEmpty() && worn.isEmpty()) {
			return;
		}
		set(player, inv.withRig(carried.copy()));
		menu.setCarried(worn.copy());
		menu.broadcastChanges();
		gear(player, MistinnSounds.EQUIP_RIG);
		applyWeight(player);
		unnest(player);
	}

	/** Both the inventory and the container sidebar use the current menu's cursor. */
	public static void beltSlot(final ServerPlayer player) {
		if (!GridRules.usesGrid(player) || !player.isAlive()) {
			return;
		}
		AbstractContainerMenu menu = player.containerMenu;
		ItemStack carried = menu.getCarried();
		GridInventory inv = get(player);
		if (!carried.isEmpty() && !GridInventory.fitsBelt(carried)) {
			cue(player, MistinnSounds.GRID_REJECT);
			return;
		}
		if (!carried.isEmpty() || !inv.belt().isEmpty()) {
			set(player, inv.withBelt(carried.copy()));
			menu.setCarried(inv.belt().copy());
			menu.broadcastChanges();
			gear(player, MistinnSounds.EQUIP_RIG);
		}
	}

	/** Clicking the scabbard's place: hang the one carried at the hip, or take off the one there. */
	public static void scabbardSlot(final ServerPlayer player) {
		if (!GridRules.usesGrid(player) || !player.isAlive()) {
			return;
		}
		AbstractContainerMenu menu = player.containerMenu;
		ItemStack carried = menu.getCarried();
		GridInventory inv = get(player);
		if (!carried.isEmpty() && !GridInventory.fitsScabbard(carried)) {
			cue(player, MistinnSounds.GRID_REJECT);
			return;
		}
		if (!carried.isEmpty() || !inv.scabbard().isEmpty()) {
			set(player, inv.withScabbard(carried.copy()));
			menu.setCarried(inv.scabbard().copy());
			menu.broadcastChanges();
			gear(player, MistinnSounds.LONGSWORD_SHEATHE);
		}
	}

	/** Clicking the neck's place: put on the necklace carried there, or take off the one worn. */
	public static void necklaceSlot(final ServerPlayer player) {
		if (!GridRules.usesGrid(player) || !player.isAlive()) {
			return;
		}
		AbstractContainerMenu menu = player.containerMenu;
		ItemStack carried = menu.getCarried();
		GridInventory inv = get(player);
		if (!carried.isEmpty() && !GridInventory.fitsNecklace(carried)) {
			cue(player, MistinnSounds.GRID_REJECT);
			return;
		}
		if (!carried.isEmpty() || !inv.necklace().isEmpty()) {
			set(player, inv.withNecklace(carried.copy()));
			menu.setCarried(inv.necklace().copy());
			menu.broadcastChanges();
			gear(player, MistinnSounds.EQUIP_MASK);
		}
	}

	/** Clicking the upper face's place: put on what is carried there, or take the worn one off. */
	public static void maskSlot(final ServerPlayer player) {
		faceSlot(player, false);
	}

	/** Clicking the lower face's place (the mouth and the jaw). */
	public static void mouthSlot(final ServerPlayer player) {
		faceSlot(player, true);
	}

	/**
	 * Clicking one half of the face: put on what the cursor carries if it is worn over that half, or take off what is
	 * worn there. A whole-face mask goes in the upper half's place, and only while the lower half is bare.
	 */
	private static void faceSlot(final ServerPlayer player, final boolean lower) {
		AbstractContainerMenu menu = player.containerMenu;
		ItemStack carried = menu.getCarried();
		GridInventory inv = get(player);
		if (!carried.isEmpty() && !fitsFace(inv, carried, lower)) {
			cue(player, MistinnSounds.GRID_REJECT);
			Gear.Face face = GridInventory.faceOf(carried);
			if (face == Gear.Face.FULL && !lower) {
				player.sendOverlayMessage(Component.translatable("message.mistinn.face.mouth_first"));
			} else if (face == Gear.Face.LOWER && GridInventory.faceOf(inv.mask()) == Gear.Face.FULL) {
				player.sendOverlayMessage(Component.translatable("message.mistinn.face.full_mask"));
			}
			return;
		}
		ItemStack worn = lower ? inv.mouth() : inv.mask();
		if (carried.isEmpty() && worn.isEmpty()) {
			return;
		}
		set(player, lower ? inv.withMouth(carried.copy()) : inv.withMask(carried.copy()));
		menu.setCarried(worn.copy());
		menu.broadcastChanges();
		gear(player, MistinnSounds.EQUIP_MASK);
	}

	/** Whether this can be worn over that half of the face, given what the other half wears. */
	public static boolean fitsFace(final GridInventory inv, final ItemStack stack, final boolean lower) {
		Gear.Face face = GridInventory.faceOf(stack);
		if (face == null) {
			return false;
		}
		if (lower) {
			return face == Gear.Face.LOWER && GridInventory.faceOf(inv.mask()) != Gear.Face.FULL;
		}
		return face == Gear.Face.UPPER || face == Gear.Face.FULL && inv.mouth().isEmpty();
	}

	/**
	 * A piece for the lower half left in the upper half's place (by a save from before the face had two halves) moves
	 * down to the mouth's place, when that is free.
	 */
	public static void settleFace(final ServerPlayer player) {
		GridInventory inv = get(player);
		if (GridInventory.faceOf(inv.mask()) == Gear.Face.LOWER && inv.mouth().isEmpty()) {
			set(player, inv.withMask(ItemStack.EMPTY).withMouth(inv.mask()));
		}
	}

	/**
	 * Shift-click on a menu slot: a stack from the hotbar goes into the grid; one from a chest goes
	 * where a pickup would (the hotbar first, then pockets, backpack and rig).
	 */
	public static void grabSlot(final ServerPlayer player, final int slotIndex) {
		AbstractContainerMenu menu = player.containerMenu;
		if (slotIndex < 0 || slotIndex >= menu.slots.size()) {
			return;
		}
		Slot slot = menu.slots.get(slotIndex);
		// only ordinary storage slots: taking from a result slot would skip using up the ingredients
		if (!slot.hasItem() || !slot.mayPickup(player) || !slot.mayPlace(slot.getItem()) && !(slot instanceof life.shizune.mistinn.expedition.SearchMenu.CacheSlot)) {
			return;
		}
		ItemStack moving = slot.getItem().copy();
		boolean fromHotbar = slot.container == player.getInventory() && slot.getContainerSlot() < Inventory.getSelectionSize();
		if (fromHotbar && wearFromSlot(player, slot, moving)) {
			return;
		}
		// what it is, kept before the move takes the stack down to nothing
		ItemStack kind = moving.copyWithCount(1);
		int before = moving.getCount();
		if (fromHotbar ? insert(player, moving) : store(player, moving)) {
			int moved = before - moving.getCount();
			slot.safeTake(moved, moved, player);
			menu.broadcastChanges();
			cue(player, GridSounds.place(kind));
		}
	}

	/**
	 * Shift-click on a backpack, a rig or a mask on the hotbar: it is put on, as armour is, when
	 * nothing is worn there yet. Returns true when it was.
	 */
	private static boolean wearFromSlot(final ServerPlayer player, final Slot slot, final ItemStack stack) {
		GridInventory inv = get(player);
		if (GridInventory.fitsBelt(stack) && inv.belt().isEmpty()) {
			set(player, inv.withBelt(stack.copy()));
			gear(player, MistinnSounds.EQUIP_RIG);
		} else if (GridInventory.fitsScabbard(stack) && inv.scabbard().isEmpty()) {
			set(player, inv.withScabbard(stack.copyWithCount(1)));
			gear(player, MistinnSounds.LONGSWORD_SHEATHE);
		} else if (GridInventory.fitsNecklace(stack) && inv.necklace().isEmpty()) {
			set(player, inv.withNecklace(stack.copyWithCount(1)));
			gear(player, MistinnSounds.EQUIP_MASK);
		} else if (GridInventory.backpackOf(stack) != null && inv.backpack().isEmpty()) {
			set(player, inv.withBackpack(stack.copyWithCount(1)));
			gear(player, MistinnSounds.EQUIP_BACKPACK);
			applyWeight(player);
		} else if (GridInventory.rigOf(stack) != null && inv.rig().isEmpty()) {
			set(player, inv.withRig(stack.copyWithCount(1)));
			gear(player, MistinnSounds.EQUIP_RIG);
			applyWeight(player);
		} else if (inv.mask().isEmpty() && fitsFace(inv, stack, false)) {
			set(player, inv.withMask(stack.copyWithCount(1)));
			gear(player, MistinnSounds.EQUIP_MASK);
		} else if (inv.mouth().isEmpty() && fitsFace(inv, stack, true)) {
			set(player, inv.withMouth(stack.copyWithCount(1)));
			gear(player, MistinnSounds.EQUIP_MASK);
		} else {
			return false;
		}
		slot.safeTake(1, 1, player);
		player.containerMenu.broadcastChanges();
		unnest(player);
		return true;
	}

	/**
	 * Empties the 27 hidden vanilla storage slots into the grid. Anything that reaches them by a
	 * route the grid does not cover (commands, other mods, a switch out of creative) is moved
	 * into pockets and backpack, then an empty hotbar slot, and what still does not fit is
	 * dropped at the hunter's feet, so no item ever sits where the hunter cannot reach it.
	 */
	public static void sweepHiddenSlots(final ServerPlayer player) {
		if (!GridRules.usesGrid(player) || !player.isAlive()) {
			return;
		}
		Inventory inventory = player.getInventory();
		boolean changed = false;
		for (int slot = Inventory.getSelectionSize(); slot < Inventory.INVENTORY_SIZE; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.isEmpty()) {
				continue;
			}
			ItemStack moving = stack.copy();
			inventory.setItem(slot, ItemStack.EMPTY);
			insert(player, moving);
			if (!moving.isEmpty()) {
				int free = inventory.getFreeSlot();
				if (free >= 0) {
					inventory.setItem(free, moving);
				} else {
					player.drop(moving, false, Prediction.SERVER_ONLY);
				}
			}
			changed = true;
		}
		if (changed) {
			player.containerMenu.broadcastChanges();
		}
	}
}
