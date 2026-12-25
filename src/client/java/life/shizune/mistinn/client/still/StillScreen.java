package life.shizune.mistinn.client.still;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.network.chat.CommonComponents;
import org.jspecify.annotations.Nullable;

/**
 * A screen nobody opened. It holds the game's own achievements page as long as {@link OpeningPart} wants it there, and
 * nothing once it does not; the pointer on it is not the system's but the one {@link StillPointer} draws.
 */
final class StillScreen extends Screen {
	private @Nullable AdvancementsScreen page;

	StillScreen(final AdvancementsScreen page) {
		super(CommonComponents.EMPTY);
		this.page = page;
	}

	@Override
	protected void init() {
		if (this.page != null) {
			this.page.init(this.width, this.height);
		}
		// the system's own pointer is kept hidden: the one that is seen is drawn
		InputConstants.grabMouse(this.minecraft.getWindow(), this.minecraft.getWindow().getScreenWidth() / 2.0, this.minecraft.getWindow().getScreenHeight() / 2.0);
	}

	/** The page is gone; the screen stays, with nothing on it. */
	void shut() {
		if (this.page != null) {
			this.page.removed();
			this.page = null;
		}
	}

	boolean open() {
		return this.page != null;
	}

	@Override
	public void removed() {
		this.shut();
		Minecraft mc = this.minecraft;
		InputConstants.releaseMouse(mc.getWindow(), mc.getWindow().getScreenWidth() / 2.0, mc.getWindow().getScreenHeight() / 2.0);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		if (this.page != null) {
			super.extractBackground(g, mouseX, mouseY, a);
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		if (this.page != null) {
			this.page.extractRenderState(g, -1000, -1000, a);
		}
	}
}
