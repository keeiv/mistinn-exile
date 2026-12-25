package life.shizune.mistinn.training;

import java.util.Set;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.body.Wounds;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.medical.Treatment;
import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import static life.shizune.mistinn.training.TrainingService.announce;

/** What the training range hands a recruit: the kit chest stocked with gear, practice supplies topped up, and the infirmary's lesson on treating a wound. */
public final class TrainingKit {
	private TrainingKit() {
	}

	static void equipment(final ServerPlayer player, final ServerLevel level, final TrainingLesson lesson) {
		GridInventory grid = GridService.get(player);
		Item armor = MistinnItems.ARMORS.get(3);
		Item backpack = MistinnItems.BACKPACKS.get(2);
		Item rig = MistinnItems.RIGS.getFirst();
		Item mask = MistinnItems.MASKS.getFirst();
		if (level.getBlockEntity(TrainingLesson.KIT) instanceof Container chest) {
			stock(player, chest, 0, armor);
			stock(player, chest, 2, backpack);
			stock(player, chest, 4, rig);
			stock(player, chest, 6, mask);
			stock(player, chest, 8, MistinnItems.SPLINT);
		}
		if (grid.backpack().isEmpty() || grid.rig().isEmpty() || grid.mask().isEmpty() && grid.mouth().isEmpty()
			|| player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
			return;
		}
		if (lesson == TrainingLesson.GEAR) {
			announce(player, TrainingLesson.PACK);
		} else if (grid.items(Area.BACKPACK).stream().anyMatch(placed -> placed.rotated() && placed.stack().is(MistinnItems.SPLINT))) {
			announce(player, TrainingLesson.HEAVY);
		}
	}

	private static void stock(final ServerPlayer player, final Container chest, final int slot, final Item item) {
		if (chest.getItem(slot).isEmpty() && !chest.hasAnyOf(Set.of(item)) && !has(player, item, 1)) {
			chest.setItem(slot, new ItemStack(item));
		}
	}

	static boolean has(final ServerPlayer player, final Item item, final int count) {
		Inventory inventory = player.getInventory();
		ItemStack carried = player.containerMenu.getCarried();
		int found = carried.is(item) ? carried.getCount() : 0;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.is(item)) {
				found += stack.getCount();
			}
		}
		GridInventory grid = GridService.get(player);
		if (grid.backpack().is(item) || grid.rig().is(item) || grid.mask().is(item) || grid.mouth().is(item) || grid.belt().is(item) || grid.scabbard().is(item)) {
			return true;
		}
		for (Area area : Area.values()) {
			for (life.shizune.mistinn.grid.Placed placed : grid.items(area)) {
				if (placed.stack().is(item)) {
					found += placed.stack().getCount();
				}
			}
		}
		return found >= count;
	}

	static void supply(final ServerPlayer player, final Item item, final int count) {
		if (has(player, item, count)) {
			return;
		}
		Inventory inventory = player.getInventory();
		for (int slot = 1; slot < Inventory.getSelectionSize(); slot++) {
			if (inventory.getItem(slot).isEmpty()) {
				inventory.setItem(slot, new ItemStack(item, count));
				return;
			}
		}
		// a full hotbar: into the rest of the inventory
		inventory.add(new ItemStack(item, count));
	}

	static void infirmary(final ServerPlayer player, final TrainingLesson lesson) {
		Wounds wounds = WoundService.get(player);
		Wounds.Wound arm = wounds.get(BodyPart.LEFT_ARM);
		Wounds.Wound leg = wounds.get(BodyPart.LEFT_LEG);
		switch (lesson) {
			case TOURNIQUET -> {
				if (!arm.bleeding() && !arm.tied()) {
					WoundService.set(player, wounds.with(BodyPart.LEFT_ARM, arm.bleeding(true)));
				}
				supply(player, MistinnItems.TOURNIQUET, 1);
			}
			case SPLINT, SURGERY -> {
				if (!leg.fractured()) {
					WoundService.set(player, wounds.with(BodyPart.LEFT_LEG, leg.fractured(true)));
				}
				supply(player, lesson == TrainingLesson.SPLINT ? MistinnItems.SPLINT : MistinnItems.SURGERY_KIT, 1);
			}
			case PAINKILLER -> supply(player, MistinnItems.PAINKILLERS, 1);
			case INJECTOR -> {
				Body body = BodyService.get(player);
				if (body.total() >= Body.whole(BodyService.max(player)).total()) {
					BodyService.set(player, body.with(BodyPart.LEFT_ARM, BodyService.max(player) / 2.0F));
				}
				supply(player, MistinnItems.POTENT_INJECTOR, 1);
			}
			case REPAIR -> {
				ItemStack armor = player.getItemBySlot(EquipmentSlot.CHEST);
				if (armor.isEmpty()) {
					armor = new ItemStack(MistinnItems.ARMORS.get(3));
					player.setItemSlot(EquipmentSlot.CHEST, armor);
				}
				if (!armor.isDamaged()) {
					armor.setDamageValue(armor.getMaxDamage() / 3);
				}
				supply(player, MistinnItems.ARMOR_REPAIR_KITS.getFirst(), 1);
			}
			default -> {
			}
		}
	}

	/** Credits a completed timed treatment, not a click that started or interrupted one. */
	public static void treated(final ServerPlayer player, final Treatment treatment) {
		TrainingLesson current = switch (treatment) {
			case TOURNIQUET -> TrainingLesson.TOURNIQUET;
			case SPLINT -> TrainingLesson.SPLINT;
			case PILLS -> TrainingLesson.PAINKILLER;
			case SURGERY -> TrainingLesson.SURGERY;
			case INJECT -> TrainingLesson.INJECTOR;
			case ARMOR_REPAIR -> TrainingLesson.REPAIR;
			case HELMET_REPAIR -> null;
		};
		// wherever they walked to while it ran: a wound tied off cannot be tied again beside the bed
		if (current != null && TrainingService.on(player, current)) {
			announce(player, current == TrainingLesson.REPAIR ? StationRefit.afterRepair(player.level()) : TrainingLesson.values()[current.ordinal() + 1]);
		}
	}
}
