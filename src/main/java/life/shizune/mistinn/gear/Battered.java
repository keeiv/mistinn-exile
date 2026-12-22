package life.shizune.mistinn.gear;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridRules;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * 破損: the mod's own weapons and armour are not gone when they wear through. The piece comes away from the hunter with a
 * single point of durability left, into the backpack if there is room and to the ground if not; mended, it serves again.
 * What it was guarding is bare from that moment, so wearing through still costs the fight. The base game's gear breaks as ever.
 */
public final class Battered {
	private Battered() {
	}

	/** Whether this is a piece that comes away instead of breaking: the mod's own weapon, armour or face piece. */
	public static boolean outlasts(final ItemStack stack) {
		return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(Mistinn.MOD_ID)
			&& (WeaponStyle.of(stack) != null || stack.has(DataComponents.EQUIPPABLE) || GridInventory.maskOf(stack) != null || MouthPlate.is(stack))
			// the goggles burst on the face, and a detector's wear is its charge
			&& !NightVision.is(stack) && !Detector.is(stack);
	}

	/** One of the hunter's pieces has just worn through: if it outlasts that, it comes away from them. Returns whether it did. */
	public static boolean comeAway(final ServerPlayer player, final ItemStack worn) {
		if (!outlasts(worn) || !worn.isDamageableItem()) {
			return false;
		}
		ItemStack left = worn.copyWithCount(1);
		left.setDamageValue(left.getMaxDamage() - 1);
		Component name = left.getHoverName();
		if (GridRules.usesGrid(player)) {
			GridService.insert(player, left);
		}
		if (!left.isEmpty()) {
			player.drop(left, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		player.sendSystemMessage(Component.translatable("message.mistinn.gear.battered", name).withStyle(ChatFormatting.RED));
		return true;
	}
}
