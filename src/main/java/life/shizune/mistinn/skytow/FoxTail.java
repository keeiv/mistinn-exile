package life.shizune.mistinn.skytow;

import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.world.item.ItemStack;

/**
 * 狐尾: worn where the case is, and better than one. Four bugs have made their home in the fur and stay there. No recipe
 * makes it and no page of the guide speaks of it; {@code Hirari} knows how a hunter comes by one.
 */
public final class FoxTail {
	/** How many bugs live in it. */
	public static final int BUGS = 4;
	/** What is told of a worn one to whoever draws it, where a case tells how many bugs are at home: in the fur nobody can count them. */
	public static final int WORN = 100;

	private FoxTail() {
	}

	public static boolean is(final ItemStack stack) {
		return stack.is(MistinnItems.FOX_TAIL);
	}

	/** What bugs may live in: this, or the case they are bred in. */
	public static boolean houses(final ItemStack stack) {
		return is(stack) || stack.is(MistinnItems.SKYTOW_CASE);
	}
}
