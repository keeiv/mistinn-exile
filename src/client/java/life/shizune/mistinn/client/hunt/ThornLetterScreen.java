package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.ThornLetter;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** The folded page inside the ledger. The sender left a drawing where their signature should be. */
public final class ThornLetterScreen extends Screen {
	private static final int INK = 0xFF352331;
	private static final int RED = 0xFF85272C;
	private static final int WIDTH = 310;
	private static final int HEIGHT = 216;
	private boolean last;
	private final Screen ledger;
	private final BlockPos at;
	private int left;
	private int top;

	public ThornLetterScreen(final Screen ledger, final BlockPos at) {
		super(Component.translatable("gui.mistinn.thorncrown.title").withStyle(ChatFormatting.ITALIC));
		this.ledger = ledger;
		this.at = at;
	}

	@Override
	protected void init() {
		this.left = (this.width - WIDTH) / 2;
		this.top = (this.height - HEIGHT) / 2;
		this.addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> {
			if (this.last) {
				this.last = false;
				this.rebuildWidgets();
			} else {
				this.onClose();
			}
		})
			.bounds(this.left + 108, this.top + 185, 72, 20).build());
		this.addRenderableWidget(Button.builder(Component.translatable(this.last ? "gui.mistinn.thorncrown.accept" : "gui.mistinn.thorncrown.next"), b -> {
			if (!this.last) {
				this.turn();
				return;
			}
			ClientPlayNetworking.send(new Departure.AskPayload(this.at, ThornLetter.KIND, 0, false));
			this.minecraft.gui.setScreen(null);
		}).bounds(this.left + 184, this.top + 185, 114, 20).build());
	}

	public void turn() {
		this.last = true;
		this.rebuildWidgets();
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.ledger);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float partial) {
		int x = this.left + 108;
		int y = this.top;
		g.fill(this.left - 2, y - 2, this.left + WIDTH + 2, y + HEIGHT + 2, 0xFF331F27);
		g.fill(this.left, y, this.left + WIDTH, y + HEIGHT, 0xFFE4CFA9);
		g.blit(RenderPipelines.GUI_TEXTURED, Mistinn.id("textures/gui/thorn_letter.png"), this.left, y, 0.0F, 0.0F, 96, HEIGHT, 96, HEIGHT);
		g.text(this.font, this.title, x, y + 12, RED, false);
		g.fill(x, y + 26, x + 190, y + 27, 0xFFAE825F);
		g.text(this.font, Component.translatable("gui.mistinn.thorncrown.sender"), x, y + 34, INK, false);
		g.text(this.font, this.last ? "II" : "I", x + 180, y + 34, RED, false);
		int next = y + 50;
		for (int i = 1; i <= 3; i++) {
			next = this.lines(g, "line" + (this.last ? i + 3 : i), next, INK) + 4;
		}
		g.fill(x, y + 145, x + 190, y + 146, 0xFFAE825F);
		g.text(this.font, Component.translatable("gui.mistinn.thorncrown.slay"), x, y + 150, INK, false);
		Component kin = Component.translatable("gui.mistinn.thorncrown.kin");
		g.text(this.font, kin, x + 190 - this.font.width(kin), y + 150, INK, false);
		this.lines(g, "target", y + 161, RED);
		super.extractRenderState(g, mouseX, mouseY, partial);
	}

	private int lines(final GuiGraphicsExtractor g, final String key, final int y, final int colour) {
		int atY = y;
		for (FormattedCharSequence line : this.font.split(Component.translatable("gui.mistinn.thorncrown." + key), 190)) {
			g.text(this.font, line, this.left + 108, atY, colour, false);
			atY += 10;
		}
		return atY;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
