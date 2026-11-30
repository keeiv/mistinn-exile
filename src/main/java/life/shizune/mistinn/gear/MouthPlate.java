package life.shizune.mistinn.gear;

import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.world.item.ItemStack;

/** 口部插甲: a hardened steel plate over the mouth and the jaw, worn in the lower half's place. */
public final class MouthPlate {
	/** What the worn lower face is told as while it is worn (a mask's tier is 0 to 6). */
	public static final int WORN = 80;
	/** The armour it gives the lower face, and how many blows it takes. */
	public static final int ARMOR = 3;
	public static final int DURABILITY = 240;

	private MouthPlate() {
	}

	/** How fast stamina comes back behind it: the plate is over the breath as well as the jaw. */
	public static final float BREATH = 0.9F;

	public static boolean is(final ItemStack stack) {
		return stack.is(MistinnItems.MOUTH_PLATE);
	}
}
