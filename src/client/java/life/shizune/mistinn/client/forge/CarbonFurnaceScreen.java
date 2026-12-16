package life.shizune.mistinn.client.forge;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.forge.CarbonFurnaceMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * The carbon furnace: three inputs across the top (the base, the beast's part that sets it going, the additive), the fuel below
 * them with its flame, and the long arrow to the output that fills over the minutes a batch takes. Over the arrow, the time
 * left.
 */
public final class CarbonFurnaceScreen extends AbstractContainerScreen<CarbonFurnaceMenu> {
	public static final int WIDTH = 176;
	public static final int HEIGHT = CarbonFurnaceMenu.HOTBAR_Y + 24;
	private static final Identifier TEXTURE = Mistinn.id("textures/gui/container/carbon_furnace.png");
	private static final Identifier FLAME = Identifier.withDefaultNamespace("container/furnace/lit_progress");
	private static final Identifier ARROW = Identifier.withDefaultNamespace("container/furnace/burn_progress");
	private static final int FLAME_X = 53;
	private static final int FLAME_Y = 39;
	private static final int ARROW_X = 100;
	private static final int ARROW_Y = 38;

	public CarbonFurnaceScreen(final CarbonFurnaceMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.titleLabelX = 8;
		this.titleLabelY = 6;
		this.inventoryLabelY = CarbonFurnaceMenu.HOTBAR_Y - 11;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(g, mouseX, mouseY, a);
		int x0 = this.leftPos;
		int y0 = this.topPos;
		g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x0, y0, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
		float fire = this.menu.fire();
		if (fire > 0.0F) {
			int shown = Mth.ceil(fire * 13.0F) + 1;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, FLAME, 14, 14, 0, 14 - shown, x0 + FLAME_X, y0 + FLAME_Y + 14 - shown, 14, shown);
		}
		int filled = Mth.ceil(this.menu.batch() * 24.0F);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, ARROW, 24, 16, 0, 0, x0 + ARROW_X, y0 + ARROW_Y, filled, 16);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		int x = mouseX - this.leftPos;
		int y = mouseY - this.topPos;
		if (x >= ARROW_X && x < ARROW_X + 24 && y >= ARROW_Y && y < ARROW_Y + 16 && this.menu.batch() > 0.0F) {
			int left = this.menu.secondsLeft();
			g.setTooltipForNextFrame(Component.translatable("container.mistinn.carbon_furnace.left", left / 60, String.format("%02d", left % 60)),
				mouseX, mouseY);
		}
	}
}
