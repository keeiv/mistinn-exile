package life.shizune.mistinn.fix;

import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.mixin.LivingEntityInvoker;
import life.shizune.mistinn.mixin.PlayerHeldAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * An attack that arrives in the same tick as a change of held item (MC-28289). Vanilla brings a player's attribute
 * modifiers and attack charge up to the item in the hand only once a tick, so a swap made just before the blow struck
 * with the old item's damage, speed and full charge and the new item's enchantments. Before the blow is handled the
 * player is brought up to date as the tick would have done: modifiers follow the slots, and a different item starts
 * its charge from nothing.
 */
public final class HeldSwap {
	private HeldSwap() {
	}

	/** Brings the player's attributes and attack charge up to the item now in the hand, unless the mend is switched off. */
	public static void catchUp(final ServerPlayer player) {
		if (!VanillaFixes.on(VanillaFixes.ATTRIBUTE_SWAP)) {
			return;
		}
		((LivingEntityInvoker) player).mistinn$detectEquipmentUpdates();
		Edge.settle(player);
		// the same test Player#tick makes: another item altogether starts its charge again
		PlayerHeldAccessor held = (PlayerHeldAccessor) player;
		ItemStack hand = player.getMainHandItem();
		ItemStack last = held.mistinn$lastItemInMainHand();
		if (!ItemStack.matches(last, hand)) {
			if (!ItemStack.isSameItem(last, hand)) {
				player.resetAttackStrengthTicker();
			}
			held.mistinn$setLastItemInMainHand(hand.copy());
		}
	}
}
