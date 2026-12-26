package life.shizune.mistinn.duel;

import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.enemy.ExecutionService;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.SkytowService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What a hunter is handed before every head-on fight: the same kit each time, whole and full, whatever the last
 * fight cost. The anchor blade is in hand (it is the blade drawn in the openings); the other three named weapons
 * ride on the hotbar for a hunter who would rather practise with them. A hunter who has said otherwise carries
 * what they chose in those places instead ({@link DuelLoadout}); what heals (stowed in the rig, for the wheel), the food and what is stowed are always the
 * same, and every bug on the belt begins at home.
 */
public final class DuelKit {
	/** The hotbar slot the anchor blade is in, and the one a fight begins on. */
	public static final int BLADE_SLOT = 0;
	/** Where what is stowed looks for room: first where the quick-use wheel reaches it. */
	private static final Area[] REACHED_FIRST = {Area.RIG, Area.POCKETS, Area.BACKPACK};

	private DuelKit() {
	}

	/** Heals the hunter entirely and lays the kit out again, replacing whatever they carried. */
	public static void equip(final ServerPlayer player) {
		mend(player);
		Inventory inventory = player.getInventory();
		inventory.clearContent();
		player.containerMenu.setCarried(ItemStack.EMPTY);
		GridService.set(player, GridInventory.EMPTY
			.withBackpack(DuelLoadout.stack(player, DuelLoadout.Slot.BACKPACK))
			.withRig(DuelLoadout.stack(player, DuelLoadout.Slot.RIG))
			.withMask(DuelLoadout.stack(player, DuelLoadout.Slot.MASK))
			.withScabbard(DuelLoadout.stack(player, DuelLoadout.Slot.SCABBARD))
			.withBelt(DuelLoadout.stack(player, DuelLoadout.Slot.BELT)));
		player.setItemSlot(EquipmentSlot.HEAD, DuelLoadout.stack(player, DuelLoadout.Slot.HEAD));
		player.setItemSlot(EquipmentSlot.CHEST, DuelLoadout.stack(player, DuelLoadout.Slot.CHEST));
		player.setItemSlot(EquipmentSlot.LEGS, DuelLoadout.stack(player, DuelLoadout.Slot.LEGS));
		player.setItemSlot(EquipmentSlot.FEET, DuelLoadout.stack(player, DuelLoadout.Slot.FEET));
		inventory.setItem(BLADE_SLOT, DuelLoadout.stack(player, DuelLoadout.Slot.BLADE));
		inventory.setItem(1, DuelLoadout.stack(player, DuelLoadout.Slot.SECOND));
		inventory.setItem(2, DuelLoadout.stack(player, DuelLoadout.Slot.THIRD));
		inventory.setItem(3, DuelLoadout.stack(player, DuelLoadout.Slot.FOURTH));
		inventory.setItem(4, DuelLoadout.stack(player, DuelLoadout.Slot.POUCH_ONE));
		inventory.setItem(5, DuelLoadout.stack(player, DuelLoadout.Slot.POUCH_TWO));
		inventory.setItem(6, DuelLoadout.stack(player, DuelLoadout.Slot.POUCH_THREE));
		inventory.setItem(7, DuelLoadout.stack(player, DuelLoadout.Slot.POUCH_FOUR));
		inventory.setItem(8, new ItemStack(Items.COOKED_BEEF, 16));
		stowAll(player);
		inventory.setSelectedSlot(BLADE_SLOT);
		SkytowService.rest(player);
		GridService.applyWeight(player);
		player.inventoryMenu.broadcastChanges();
	}

	/** Every part whole, no wound, nothing holding them, fed and rested. */
	public static void mend(final ServerPlayer player) {
		ExecutionService.release(player);
		life.shizune.mistinn.path.Floored.release(player);
		player.removeAttached(LostLimbs.LOST);
		player.removeAttached(life.shizune.mistinn.body.IronLimbs.FITTED);
		WoundService.clearAll(player);
		BodyService.restoreAll(player);
		TreatmentService.reset(player);
		player.removeAllEffects();
		player.clearFire();
		player.setHealth(player.getMaxHealth());
		player.getFoodData().setFoodLevel(20);
		player.getFoodData().setSaturation(8.0F);
		player.fallDistance = 0.0;
	}

	/** What is not on the hotbar, medicine first, so that a small rig has room for it. */
	public static void stowAll(final ServerPlayer player) {
		stow(player, MistinnItems.SURGERY_KIT, 1);
		stow(player, MistinnItems.SPLINT, 2);
		stow(player, MistinnItems.TOURNIQUET, 2);
		stow(player, MistinnItems.ARMOR_REPAIR_KITS.getFirst(), 1);
		stow(player, MistinnItems.WHETSTONE, 1);
	}

	private static void stow(final ServerPlayer player, final Item item, final int count) {
		ItemStack stack = new ItemStack(item, count);
		if (!GridService.insert(player, stack, REACHED_FIRST) || !stack.isEmpty()) {
			player.getInventory().add(stack);
		}
	}
}
