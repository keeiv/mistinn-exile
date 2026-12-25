package life.shizune.mistinn.gear;

import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.tier.Tier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;

/**
 * 予願胸掛: everything in it comes to hand at once. Whatever its wearer treats, mends, eats or drinks is done in about a
 * third of the time.
 */
public final class WishRig {
	/** What a treatment or a repair takes of its time. */
	private static final float TIME = 0.3F;
	/** The least a treatment comes to, in ticks: the hands still have to move. */
	private static final int LEAST = 6;
	/** Ticks a mouthful gains on each one that passes. */
	private static final int GAINED = 2;

	private WishRig() {
	}

	/** Whether it is worn; known on either side, and of every hunter in sight. */
	public static boolean worn(final Player player) {
		int rig = player.getAttachedOrElse(MistinnAttachments.WORN_RIG, -1);
		return rig >= 0 && rig < Gear.RIGS.size() && Gear.RIGS.get(rig).tier() == Tier.VII;
	}

	/** A treatment's time for this hunter, after everything else that shortens it. */
	public static int ticks(final Player player, final int ticks) {
		return worn(player) ? Math.min(ticks, Math.max(LEAST, Math.round(ticks * TIME))) : ticks;
	}

	/** What is left of a use before this tick is taken from it. The last tick is never skipped: it is the one that finishes. */
	public static int left(final LivingEntity user, final ItemStack stack, final int remaining) {
		if (remaining <= 1 || !(user instanceof Player player) || !worn(player)) {
			return remaining;
		}
		ItemUseAnimation animation = stack.getUseAnimation();
		return animation == ItemUseAnimation.EAT || animation == ItemUseAnimation.DRINK ? Math.max(1, remaining - GAINED) : remaining;
	}
}
