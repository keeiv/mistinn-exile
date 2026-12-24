package life.shizune.mistinn.client.hunt;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.client.guide.GuideHuntLeaf;
import life.shizune.mistinn.hunt.HuntPlaque;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

/** A plaque read close to: the beast, whose hunts these were and the day it was cut, and the records. */
public final class HuntPlaqueScreen extends Screen {
	private static final int WIDTH = 190;
	private static final int HEIGHT = 160;
	private static final int LIKENESS = 32;
	private static final int ROW = 15;
	/** The room the beast's name and the line under it have. */
	public static final int HEAD = WIDTH - LIKENESS - 26;
	private static final int PANEL = 0xF0241610;
	private static final int EDGE = 0xFFB08838;
	private static final int TITLE = 0xFFE8C46A;
	private static final int TEXT = 0xFFEDE6D8;
	private static final int DIM = 0xFFA89A84;

	private final HuntPlaque plaque;

	public HuntPlaqueScreen(final HuntPlaque plaque) {
		super(Component.translatable("block.mistinn.hunt_plaque"));
		this.plaque = plaque;
	}

	/** What a plaque in the hand says of itself. */
	static List<Component> told(final HuntPlaque plaque) {
		List<Component> lines = new ArrayList<>();
		lines.add(plaque.beast().copy().withStyle(ChatFormatting.GOLD));
		lines.add(by(plaque).copy().withStyle(ChatFormatting.GRAY));
		for (GuideHuntLeaf.Row row : GuideHuntLeaf.rows(plaque.line(), plaque.length())) {
			lines.add(Component.empty().append(row.name()).append("  " + row.value()).withStyle(ChatFormatting.GRAY));
		}
		return lines;
	}

	private static Component by(final HuntPlaque plaque) {
		return Component.translatable("gui.mistinn.plaque.by", plaque.hunter(), plaque.date().toString());
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		int left = (this.width - WIDTH) / 2;
		int top = (this.height - HEIGHT) / 2;
		g.fill(left - 2, top - 2, left + WIDTH + 2, top + HEIGHT + 2, EDGE);
		g.fill(left, top, left + WIDTH, top + HEIGHT, PANEL);
		g.blit(RenderPipelines.GUI_TEXTURED, HuntPlaqueRenderer.likeness(this.plaque.kind()), left + 9, top + 9, 0.0F, 0.0F, LIKENESS, LIKENESS, LIKENESS, LIKENESS);
		int x = left + LIKENESS + 18;
		g.text(this.font, this.plaque.beast(), x, top + 14, TITLE, false);
		g.text(this.font, by(this.plaque), x, top + 28, DIM, false);
		g.fill(left + 8, top + 48, left + WIDTH - 8, top + 49, EDGE);
		int y = top + 59;
		for (GuideHuntLeaf.Row row : GuideHuntLeaf.rows(this.plaque.line(), this.plaque.length())) {
			g.text(this.font, row.name(), left + 12, y, DIM, false);
			int at = left + WIDTH - 12 - this.font.width(row.value());
			g.text(this.font, row.value(), at, y, row.mark() != null ? TITLE : TEXT, false);
			y += ROW;
		}
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
