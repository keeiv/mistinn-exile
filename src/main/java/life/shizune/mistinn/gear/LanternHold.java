package life.shizune.mistinn.gear;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LanternBlock;

/**
 * A lantern in the off hand is carried, not set down: the arm holds it out by its ring to see by, and using the hand on
 * a block does not put it there. To stand one on the ground or hang it, it is taken in the working hand. Any lantern
 * the game has, of iron, of soul fire or of copper however weathered.
 */
public final class LanternHold {
	private LanternHold() {
	}

	/** Whether this is a lantern: something that is set down as one. */
	public static boolean lantern(final ItemStack stack) {
		return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof LanternBlock;
	}

	public static void init() {
		// on both sides, so the client never shows one set down that the server then takes back
		UseBlockCallback.EVENT.register((player, level, hand, hit) ->
			hand == InteractionHand.OFF_HAND && !player.isSpectator() && lantern(player.getItemInHand(hand)) ? InteractionResult.FAIL : InteractionResult.PASS);
	}
}
