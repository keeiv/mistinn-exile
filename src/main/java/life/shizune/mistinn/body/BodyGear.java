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

	/**
	 * Armour this half of the face has: what is worn over it, a heavy helmet's visor over both, and over the upper half
	 * goggles lashed to the helmet (unless a pair is worn loose in the mask's place too).
	 */
	public static float faceArmor(final ServerPlayer player, final boolean lower) {
		int visor = life.shizune.mistinn.gear.GearBurden.face(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD));
		GridInventory inv = GridService.get(player);
		int lashed = !lower && !life.shizune.mistinn.gear.NightVision.is(inv.mask())
			&& !life.shizune.mistinn.forge.MountedGoggles.worn(player).isEmpty() ? life.shizune.mistinn.forge.MountedGoggles.ARMOR : 0;
		return armorOf(inv.guarding(lower)) + visor + lashed;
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
	 * A hit on one half of the face wears down what guards that half, like any armour piece; one worn through comes away. The
	 * detector's wear is its charge, spent by touching it, not by blows.
	 */
	public static void wearMask(final ServerPlayer player, final float damage, final boolean lower) {
		GridInventory inv = GridService.get(player);
		// the lower half's own piece, or else what is in the upper half's place (a whole-face mask)
		boolean own = lower && !inv.mouth().isEmpty();
		ItemStack piece = inv.guarding(lower).copy();
		if (piece.isEmpty() && !lower && damage > 0.0F) {
			wearLashed(player, damage);
			return;
		}
		if (piece.isEmpty() || damage <= 0.0F || life.shizune.mistinn.gear.Detector.is(piece)) {
			return;
		}
		boolean goggles = life.shizune.mistinn.gear.NightVision.is(piece);
		piece.hurtAndBreak((int) Math.max(1.0F, damage / 4.0F), player.level(), player, item -> {
		});
		ItemStack left = piece.isEmpty() ? ItemStack.EMPTY : piece;
		GridService.set(player, own ? inv.withMouth(left) : inv.withMask(left));
		if (left.isEmpty()) {
			life.shizune.mistinn.gear.Battered.comeAway(player, inv.guarding(lower));
		}
		// night-vision goggles worn through on the face burst there, and take the hunter's sight a while
		if (goggles && left.isEmpty()) {
			life.shizune.mistinn.gear.FlashBlind.burst(player);
		}
	}

	/** A blow to a bare upper face wears the goggles lashed to the helmet, if there are any; worn through, they burst. */
	private static void wearLashed(final ServerPlayer player, final float damage) {
		ItemStack goggles = life.shizune.mistinn.forge.MountedGoggles.worn(player).copy();
		if (goggles.isEmpty()) {
			return;
		}
		goggles.hurtAndBreak((int) Math.max(1.0F, damage / 4.0F), player.level(), player, item -> {
		});
		life.shizune.mistinn.forge.MountedGoggles.set(player, goggles.isEmpty() ? ItemStack.EMPTY : goggles);
		if (goggles.isEmpty()) {
			life.shizune.mistinn.gear.FlashBlind.burst(player);
		}
	}
}
