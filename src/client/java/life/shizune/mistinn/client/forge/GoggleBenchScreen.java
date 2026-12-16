package life.shizune.mistinn.client.forge;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.forge.GoggleBenchMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** The goggle bench: a helmet, a lead to lash with and a pair of night vision goggles, and the helmet with them mounted. */
public final class GoggleBenchScreen extends AbstractContainerScreen<GoggleBenchMenu> {
	public static final int WIDTH = 176;
	public static final int HEIGHT = GoggleBenchMenu.HOTBAR_Y + 24;
	private static final Identifier TEXTURE = Mistinn.id("textures/gui/container/goggle_bench.png");

	public GoggleBenchScreen(final GoggleBenchMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.titleLabelX = 8;
		this.titleLabelY = 6;
		this.inventoryLabelY = GoggleBenchMenu.HOTBAR_Y - 11;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(g, mouseX, mouseY, a);
		g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
	}
}
