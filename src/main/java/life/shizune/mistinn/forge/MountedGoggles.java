package life.shizune.mistinn.forge;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.gear.NightVision;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

/**
 * 盔鏡: night-vision goggles lashed to a helmet's brow with a lead at the goggle bench. The helmet carries the goggles
 * whole (their wear goes on as it would on the face), and they work as goggles in the mask's place do: flicked on and
 * off, pushed into the stalking mode. Lashed down they guard the upper face better than loose ones, and the mask's place
 * is left free. A pair worn in the mask's place as well is the one that counts.
 */
public final class MountedGoggles {
	/** The goggles a helmet carries. */
	public static final DataComponentType<ItemStack> COMPONENT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
		Mistinn.id("mounted_goggles"),
		DataComponentType.<ItemStack>builder().persistent(ItemStack.CODEC).networkSynchronized(ItemStack.STREAM_CODEC).build());
	/** The upper face's armour from goggles lashed to the helmet (loose ones give {@link NightVision#ARMOR}). */
	public static final int ARMOR = 4;

	private MountedGoggles() {
	}

	/** Whether a helmet can take goggles: worn on the head, worn down by use, and carrying none yet. */
	public static boolean takes(final ItemStack helmet) {
		Equippable equippable = helmet.get(DataComponents.EQUIPPABLE);
		return equippable != null && equippable.slot() == EquipmentSlot.HEAD && helmet.isDamageableItem() && !helmet.has(COMPONENT);
	}

	/** The helmet with these goggles lashed on. */
	public static ItemStack mount(final ItemStack helmet, final ItemStack goggles) {
		ItemStack out = helmet.copyWithCount(1);
		out.set(COMPONENT, goggles.copyWithCount(1));
		return out;
	}

	/** The goggles this helmet carries, or an empty stack. */
	public static ItemStack of(final ItemStack helmet) {
		ItemStack goggles = helmet.get(COMPONENT);
		return goggles == null ? ItemStack.EMPTY : goggles;
	}

	/** The goggles on this hunter's helmet, or an empty stack. */
	public static ItemStack worn(final Player player) {
		return of(player.getItemBySlot(EquipmentSlot.HEAD));
	}

	/** Puts the goggles back on the hunter's helmet as they now are: worn through, the helmet carries none. */
	public static void set(final Player player, final ItemStack goggles) {
		ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
		if (!helmet.has(COMPONENT)) {
			return;
		}
		ItemStack changed = helmet.copy();
		if (goggles.isEmpty()) {
			changed.remove(COMPONENT);
		} else {
			changed.set(COMPONENT, goggles.copyWithCount(1));
		}
		player.setItemSlot(EquipmentSlot.HEAD, changed);
	}

	public static void init() {
		// loading the class registers the component; and goggles lashed to a helmet show on the head, which nothing else
		// announces when only the helmet is changed (the worn mask is sent only when what it shows has changed)
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 10 == 0) {
				for (net.minecraft.server.level.ServerPlayer player : server.getPlayerList().getPlayers()) {
					life.shizune.mistinn.grid.GridService.showWorn(player, life.shizune.mistinn.grid.GridService.get(player));
				}
			}
		});
	}
}
