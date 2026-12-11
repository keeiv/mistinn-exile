package life.shizune.mistinn.board;

import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What a hunter is handed for the kind of piece they play, and what a court does for whoever stands in their own.
 * Everything handed out here is the board's: it is gone when the hunter gets up, with the rest of the game.
 */
final class BoardKind {
	/** How long after a blow a court does nothing for whoever stands in it. */
	private static final int QUIET = 80;

	/** The kind a hunter asked to play. */
	record Choice(BoardSlot.Kind kind) {
	}

	private BoardKind() {
	}

	/** What each kind fights with. */
	static Item weapon(final BoardSlot.Kind kind) {
		return switch (kind) {
			case BLADE -> MistinnItems.ANCHOR_BLADE;
			case SHIELD -> MistinnItems.BELL_GREATSWORD;
			case BOW -> Items.BOW;
			case GUN -> MistinnItems.FLINTLOCK;
			case MENDER -> MistinnItems.MIST_SPEAR;
			case SCOUT -> MistinnItems.SALT_FANG;
		};
	}

	/** Lays out a hunter's kit for their place: empty hands first, then the kind's own things. */
	static void equip(final ServerPlayer player, final BoardSlot slot) {
		Inventory inventory = player.getInventory();
		inventory.clearContent();
		player.containerMenu.setCarried(ItemStack.EMPTY);
		GridService.set(player, GridInventory.EMPTY.withRig(new ItemStack(MistinnItems.RIGS.getFirst())));
		BoardSlot.Kind kind = slot.kind;
		boolean heavy = kind == BoardSlot.Kind.SHIELD;
		boolean light = kind == BoardSlot.Kind.SCOUT || kind == BoardSlot.Kind.BOW || kind == BoardSlot.Kind.GUN;
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(MistinnItems.HELMETS.get(heavy ? 2 : 1)));
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(MistinnItems.ARMORS.get(heavy ? 2 : light ? 0 : 1)));
		inventory.setItem(0, new ItemStack(weapon(kind)));
		// the rest of a kind is its three skills: nothing else is carried, since nothing else can be used from above
		if (kind == BoardSlot.Kind.SHIELD) {
			player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
		}
		inventory.setSelectedSlot(0);
		slot.fit(player, false);
		GridService.applyWeight(player);
		player.inventoryMenu.broadcastChanges();
	}

	/** A second stood in one's own court: an eighth of oneself back, but not in the middle of a fight there. */
	static void rest(final LivingEntity body, final BoardSlot slot) {
		long since = body instanceof ServerPlayer ? BoardPlay.now() - slot.struckAt : body.tickCount - body.getLastHurtByMobTimestamp();
		if (since < QUIET) {
			return;
		}
		BoardSlot.mend(body, 0.125F);
	}
}
