package life.shizune.mistinn.client.bow;

import java.util.List;
import life.shizune.mistinn.weapon.bow.BowDraw;
import life.shizune.mistinn.weapon.bow.BowString;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The client half of the hand on the string ({@link BowString}): the keys for it, and which arrow is on it, under the sight. */
public final class BowStringClient {
	/** From the crosshair down to the arrow on the string, and to each side to those it could be changed for. */
	private static final int BELOW = 22;
	private static final int ASIDE = 17;
	private static final float SMALL = 0.625F;
	private static final int COUNT = 0xFFE9E6EA;

	private static @Nullable LocalPlayer whose;
	/** Set from when a string is let down until the key that drew it has been let go. */
	private static boolean slack;

	private BowStringClient() {
	}

	/** Every client tick. */
	public static void tick(final Minecraft mc) {
		if (mc.player != whose) {
			whose = mc.player;
			BowString.settle(ItemStack.EMPTY);
		}
		slack &= mc.options.keyUse.isDown();
	}

	/** Whether the use key is still down from a string that has been let down: it does not draw it again. */
	public static boolean slack() {
		return slack && Minecraft.getInstance().options.keyUse.isDown();
	}

	/** The guard key with a hunting bow drawn; whether it was meant for this. */
	public static boolean ease(final LocalPlayer hunter) {
		if (!BowString.ease(hunter)) {
			return false;
		}
		slack = true;
		ClientPlayNetworking.send(new BowString.EasePayload());
		return true;
	}

	/** The wheel with a hunting bow drawn: the next kind of arrow that way goes on the string; whether it was meant for this. */
	public static boolean turn(final LocalPlayer hunter, final int way) {
		if (!BowDraw.drawing(hunter)) {
			return false;
		}
		List<ItemStack> kinds = BowString.kinds(hunter, hunter.getUseItem());
		if (kinds.size() > 1) {
			ItemStack next = kinds.get(Math.floorMod(on(hunter, kinds) + way, kinds.size())).copyWithCount(1);
			BowString.settle(next);
			ClientPlayNetworking.send(new BowString.ChosePayload(next));
		}
		return true;
	}

	/** Which of these is on the string. */
	private static int on(final LocalPlayer hunter, final List<ItemStack> kinds) {
		ItemStack now = hunter.getProjectile(hunter.getUseItem());
		for (int i = 0; i < kinds.size(); i++) {
			if (ItemStack.isSameItemSameComponents(kinds.get(i), now)) {
				return i;
			}
		}
		return 0;
	}

	/** Under the sight: the arrow on the string and how many there are of it, and to its sides, smaller, what the wheel would bring. */
	static void draw(final GuiGraphicsExtractor g, final LocalPlayer hunter, final int x, final int y) {
		List<ItemStack> kinds = BowString.kinds(hunter, hunter.getUseItem());
		if (kinds.isEmpty()) {
			return;
		}
		int on = on(hunter, kinds);
		ItemStack now = kinds.get(on);
		g.item(now, x - 8, y + BELOW);
		String count = Integer.toString(now.getCount());
		g.text(Minecraft.getInstance().font, count, x - Minecraft.getInstance().font.width(count) / 2, y + BELOW + 17, COUNT, true);
		if (kinds.size() > 1) {
			small(g, kinds.get(Math.floorMod(on + 1, kinds.size())), x + ASIDE, y + BELOW + 8);
		}
		if (kinds.size() > 2) {
			small(g, kinds.get(Math.floorMod(on - 1, kinds.size())), x - ASIDE, y + BELOW + 8);
		}
	}

	private static void small(final GuiGraphicsExtractor g, final ItemStack kind, final int x, final int y) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(SMALL, SMALL);
		g.item(kind, -8, -8);
		g.pose().popMatrix();
	}
}
