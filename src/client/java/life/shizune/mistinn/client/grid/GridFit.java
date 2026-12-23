package life.shizune.mistinn.client.grid;

import com.mojang.blaze3d.platform.Window;
import life.shizune.mistinn.client.mixin.ContainerSizeAccessor;
import life.shizune.mistinn.client.mixin.RecipeBookScreenAccessor;
import life.shizune.mistinn.grid.GridInventory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the whole of a hunter's gear on the screen. The largest rigs and packs take more room than a small window has at the
 * player's interface size, and cells past its edge cannot be reached; while a screen that shows them is open, the interface is
 * drawn one size smaller, and goes back when it is shut.
 */
public final class GridFit {
	/** What the recipe book takes beside a window that has it open, as the game lays the two out. */
	private static final int BOOK_LEFT = 177;
	private static final int BOOK_ROOM = 200;

	private static boolean smaller;

	private GridFit() {
	}

	/** Before a screen takes its size: the interface as the player has it, or one smaller if this screen's gear needs that. */
	public static void before(final @Nullable Screen screen) {
		Minecraft mc = Minecraft.getInstance();
		Window window = mc.getWindow();
		int own = own(mc);
		if (smaller) {
			window.setGuiScale(own);
			smaller = false;
		}
		if (screen != null && own > 1 && !fits(mc, screen, own)) {
			window.setGuiScale(own - 1);
			smaller = true;
		}
	}

	/** While a screen is open: what is worn may have grown, or the recipe book been opened. It never grows back under the pointer. */
	public static void during(final Screen screen) {
		Minecraft mc = Minecraft.getInstance();
		int own = own(mc);
		if (!smaller && own > 1 && !fits(mc, screen, own)) {
			mc.resizeGui();
		}
	}

	/** The size the player's settings ask for in this window. */
	private static int own(final Minecraft mc) {
		return mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode());
	}

	private static boolean fits(final Minecraft mc, final Screen screen, final int scale) {
		if (mc.player == null || !(screen instanceof AbstractContainerScreen<?>) || !GridPanel.active()) {
			return true;
		}
		// as the window counts them: a part of a pixel left over is one more
		int width = Math.ceilDiv(mc.getWindow().getWidth(), scale);
		int height = Math.ceilDiv(mc.getWindow().getHeight(), scale);
		GridInventory inv = GridPanel.inventory(mc.player);
		if (screen instanceof HunterScreen) {
			return HunterScreen.fits(inv, width, height);
		}
		ContainerSizeAccessor size = (ContainerSizeAccessor) screen;
		int left = (width - size.mistinn$imageWidth()) / 2;
		boolean book = screen instanceof AbstractRecipeBookScreen<?> && ((RecipeBookScreenAccessor) screen).mistinn$book().isVisible();
		if (book) {
			left = BOOK_LEFT + (width - size.mistinn$imageWidth() - BOOK_ROOM) / 2;
		}
		return GridSidebar.beside(inv, left, (height - size.mistinn$imageHeight()) / 2, size.mistinn$imageWidth(), width, height, book, mc.font)
			.fits(left, width, height);
	}
}
