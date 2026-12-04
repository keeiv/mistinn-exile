package life.shizune.mistinn.duel;

import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.enemy.ExecutionService;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What a hunter is handed before every head-on fight: the same kit each time, whole and full, whatever the last
 * fight cost. The anchor blade is in hand (it is the blade drawn in the openings); the other three named weapons
 * ride on the hotbar for a hunter who would rather practise with them.
 */
public final class DuelKit {
	/** The hotbar slot the anchor blade is in, and the one a fight begins on. */
	public static final int BLADE_SLOT = 0;

	private DuelKit() {
	}

	/** Heals the hunter entirely and lays the kit out again, replacing whatever they carried. */
	public static void equip(final ServerPlayer player) {
		mend(player);
		Inventory inventory = player.getInventory();
		inventory.clearContent();
		player.containerMenu.setCarried(ItemStack.EMPTY);
		GridService.set(player, GridInventory.EMPTY
			.withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(2)))
			.withRig(new ItemStack(MistinnItems.RIGS.get(2)))
			.withMask(new ItemStack(MistinnItems.MASKS.get(4))));
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(MistinnItems.HELMETS.get(3)));
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(MistinnItems.ARMORS.get(3)));
		inventory.setItem(BLADE_SLOT, new ItemStack(MistinnItems.ANCHOR_BLADE));
		inventory.setItem(1, new ItemStack(MistinnItems.BELL_GREATSWORD));
		inventory.setItem(2, new ItemStack(MistinnItems.MIST_SPEAR));
		inventory.setItem(3, new ItemStack(MistinnItems.SALT_FANG));
		inventory.setItem(4, new ItemStack(MistinnItems.POTENT_INJECTOR, 3));
		inventory.setItem(5, new ItemStack(MistinnItems.PAINKILLERS, 2));
		inventory.setItem(6, new ItemStack(MistinnItems.FLASHBANG, 4));
		inventory.setItem(7, new ItemStack(MistinnItems.RING_SMOKE, 4));
		inventory.setItem(8, new ItemStack(Items.COOKED_BEEF, 16));
		stow(player, MistinnItems.TOURNIQUET, 2);
		stow(player, MistinnItems.SPLINT, 2);
		stow(player, MistinnItems.SURGERY_KIT, 1);
		stow(player, MistinnItems.ARMOR_REPAIR_KITS.getFirst(), 1);
		inventory.setSelectedSlot(BLADE_SLOT);
		GridService.applyWeight(player);
		player.inventoryMenu.broadcastChanges();
	}

	/** Every part whole, no wound, nothing holding them, fed and rested. */
	public static void mend(final ServerPlayer player) {
		ExecutionService.release(player);
		player.removeAttached(LostLimbs.LOST);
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

	private static void stow(final ServerPlayer player, final Item item, final int count) {
		ItemStack stack = new ItemStack(item, count);
		if (!GridService.insert(player, stack) || !stack.isEmpty()) {
			player.getInventory().add(stack);
		}
	}
}
