package life.shizune.mistinn.body;

import life.shizune.mistinn.gear.Gear;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Protection worn outside the vanilla equipment slots: the face, kept with the grid inventory, in two halves (the upper
 * half, the eyes and the brow; the lower half, the mouth and the jaw), each guarded by what is worn over it.
 */
public final class BodyGear {
	private BodyGear() {
	}

	/** Armour this half of the face has: what is worn over it, and a heavy helmet's visor over both. */
	public static float faceArmor(final ServerPlayer player, final boolean lower) {
		int visor = life.shizune.mistinn.gear.GearBurden.face(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD));
		return armorOf(GridService.get(player).guarding(lower)) + visor;
	}

	/** The face armour a piece gives the half (or the whole) of the face it is worn over. */
	public static int armorOf(final ItemStack worn) {
		Gear.Mask mask = GridInventory.maskOf(worn);
		if (mask != null) {
			return mask.armor();
		}
		if (life.shizune.mistinn.gear.NightVision.is(worn)) {
			return life.shizune.mistinn.gear.NightVision.ARMOR;
		}
		return life.shizune.mistinn.gear.MouthPlate.is(worn) ? life.shizune.mistinn.gear.MouthPlate.ARMOR : 0;
	}

	/**
	 * A hit on one half of the face wears down what guards that half, like any armour piece; a broken one is gone. The
	 * detector's wear is its charge, spent by touching it, not by blows.
	 */
	public static void wearMask(final ServerPlayer player, final float damage, final boolean lower) {
		GridInventory inv = GridService.get(player);
		// the lower half's own piece, or else what is in the upper half's place (a whole-face mask)
		boolean own = lower && !inv.mouth().isEmpty();
		ItemStack piece = inv.guarding(lower).copy();
		if (piece.isEmpty() || damage <= 0.0F || life.shizune.mistinn.gear.Detector.is(piece)) {
			return;
		}
		boolean goggles = life.shizune.mistinn.gear.NightVision.is(piece);
		piece.hurtAndBreak((int) Math.max(1.0F, damage / 4.0F), player.level(), player, item -> {
		});
		ItemStack left = piece.isEmpty() ? ItemStack.EMPTY : piece;
		GridService.set(player, own ? inv.withMouth(left) : inv.withMask(left));
		// night-vision goggles worn through on the face burst there, and take the hunter's sight a while
		if (goggles && left.isEmpty()) {
			life.shizune.mistinn.gear.FlashBlind.burst(player);
		}
	}
}
