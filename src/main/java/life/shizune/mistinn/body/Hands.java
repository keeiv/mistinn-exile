package life.shizune.mistinn.body;

import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.team.RescueService;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.ParryService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 一雙手: a hunter has one pair of hands, and every move that needs them asks here for them. Whatever they were at (a wound
 * being bound, a meal from the pouch or the hand, a heavy blow being charged, a guard, a teammate being lifted or dragged) is
 * put down for the next thing, so a new move has only to say what it is, and not to know everything it might be in the way of.
 */
public final class Hands {
	private Hands() {
	}

	/** The hands are wanted at once, for a blow or a guard, or are no longer the hunter's own: treatment, meal and teammate are let go. */
	public static void free(final ServerPlayer player) {
		TreatmentService.interrupt(player);
		QuickUse.stopEating(player);
		RescueService.letGo(player);
	}

	/** The hands take up something that keeps them for a while: whatever the item in them was doing stops, and the guard comes down. */
	public static void take(final ServerPlayer player) {
		free(player);
		player.stopUsingItem();
		ParryService.lower(player);
	}

	/** The hunter threw themself out of the way: all of it is let go, but a field medic goes on treating through it. */
	public static void moved(final ServerPlayer player) {
		TreatmentService.moved(player);
		QuickUse.stopEating(player);
		RescueService.letGo(player);
		HeavyService.breakCharge(player);
		ParryService.lower(player);
	}

	/** Whether the hunter eats or drinks from the hand now. */
	public static boolean feeding(final Player player) {
		if (!player.isUsingItem()) {
			return false;
		}
		ItemStack using = player.getUseItem();
		return using.has(DataComponents.FOOD) || using.has(DataComponents.CONSUMABLE);
	}

	/** Whether the hunter has stopped to treat a wound, eat or drink, from the hand or the pouch: what every creature that waits for it looks for. */
	public static boolean mending(final Player player) {
		return TreatmentService.active(player) || QuickUse.eating(player) || feeding(player);
	}

	/** The game's own uses ask nobody: one begun in the hand puts down whatever else was in them. */
	private static void tick(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.isUsingItem()) {
				free(player);
			}
		}
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Hands::tick);
	}
}
