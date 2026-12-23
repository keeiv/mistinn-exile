package life.shizune.mistinn.client.duel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The screen up while an opening plays: it takes the hunter's hands off the game, draws the black bars and the
 * words over the world, and ends the opening early on Esc.
 */
public class DuelCutsceneScreen extends Screen {
	/** Height of each black bar when fully in, as a share of the screen. */
	private static final float BAR = 0.125F;
	private static final int GOLD = 0xE0AF63;
	private static final int PAPER = 0xECE3D2;

	private final DuelCutscene scene;

	public DuelCutsceneScreen(final DuelCutscene scene) {
		super(Component.empty());
		this.scene = scene;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void removed() {
		// closed by anything but its own end: the opening is skipped, never left half played
		DuelCutscene.skip(Minecraft.getInstance());
	}

	@Override
	public void onClose() {
		DuelCutscene.skip(Minecraft.getInstance());
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		// the world shows through: no blur, no dimming
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float time = this.scene.time(partial);
		int bar = Math.round(this.height * BAR * this.scene.bars(partial));
		g.fill(0, 0, this.width, bar, 0xFF000000);
		g.fill(0, this.height - bar, this.width, this.height, 0xFF000000);
		for (DuelScript.Card card : this.scene.script.cards) {
			if (time >= card.from() && time <= card.to()) {
				float in = Mth.clamp((time - card.from()) / 8.0F, 0.0F, 1.0F);
				float out = Mth.clamp((card.to() - time) / 10.0F, 0.0F, 1.0F);
				this.card(g, card, in, Math.min(in, out), bar);
			}
		}
		int dark = (int) (this.scene.dark(partial) * 255.0F);
		if (dark > 0) {
			g.fill(0, 0, this.width, this.height, dark << 24);
		}
		if (time > 30.0F && time < this.scene.script.length - 20.0F) {
			Component hint = Component.translatable("duel.mistinn.skip");
			g.text(this.font, hint, this.width - this.font.width(hint) - 8, this.height - Math.max(bar, 14) + (Math.max(bar, 14) - 8) / 2, 0x66FFFFFF, false);
		}
	}

	/** A card's words: the pretext small at the lower left, the other's name large with a rule drawn out under it. */
	private void card(final GuiGraphicsExtractor g, final DuelScript.Card card, final float in, final float alpha, final int bar) {
		Font font = this.font;
		int a = Math.max(4, (int) (alpha * 255.0F));
		// a great beast's opening is its body's, played for each of its kinds: its name card names the one met
		life.shizune.mistinn.duel.Duel shown = this.scene.duel;
		boolean foe = card.key().equals("@foe");
		Component text = foe ? shown.title() : Component.translatable(card.key());
		if (card.style().equals("name")) {
			// the one met at 歷戰 is named as the one who remembers (a great beast is named so at every level already)
			if (this.veteran() != null && shown.stage == null) {
				text = Component.translatable("duel.mistinn.veteran.name", text);
			}
			float scale = life.shizune.mistinn.client.TitleFit.scale(text, 3.0F, this.width - this.width / 10);
			float ease = 1.0F - (1.0F - in) * (1.0F - in) * (1.0F - in);
			int wide = (int) (font.width(text) * scale);
			int x = this.width / 10;
			int y = this.height - bar - 20 - (int) (9 * scale);
			g.pose().pushMatrix();
			g.pose().translate(x - (1.0F - ease) * 18.0F, y);
			g.pose().scale(scale, scale);
			g.text(font, text, 0, 0, a << 24 | PAPER, true);
			g.pose().popMatrix();
			int rule = (int) ((wide + 24) * ease);
			g.fill(x, y + (int) (9 * scale) + 3, x + rule, y + (int) (9 * scale) + 4, a << 24 | GOLD);
			Component under = Component.translatable(foe ? "duel.mistinn." + shown.clip + ".epithet" : card.key() + ".under");
			g.text(font, under, x, y + (int) (9 * scale) + 8, a << 24 | GOLD, true);
		} else {
			int x = this.width / 10;
			// a line higher at 歷戰, for the line it adds
			int y = this.height - bar - 30 - (this.veteran() != null ? 11 : 0);
			g.fill(x, y - 4, x + 2, y + 21, a << 24 | GOLD);
			g.text(font, text, x + 8, y, a << 24 | PAPER, true);
			DuelSteps.fitted(g, font, Component.translatable(card.key() + ".under"), x + 8, y + 11, this.width - x - 16, a << 24 | 0xB8B0A0, true);
			life.shizune.mistinn.duel.Duel duel = this.veteran();
			if (duel != null && this.minecraft.player != null) {
				// at 歷戰 the telling ends on how many times this has been fought, and that it is remembered
				int fought = life.shizune.mistinn.path.ApostleMemory.record(this.minecraft.player, duel)[0];
				g.fill(x, y + 21, x + 2, y + 32, a << 24 | GOLD);
				Component count = fought == 0 ? Component.translatable("duel.mistinn.veteran.pretext.first")
					: Component.translatable("duel.mistinn.veteran.pretext", fought + 1);
				DuelSteps.fitted(g, font, count, x + 8, y + 22, this.width - x - 16, a << 24 | GOLD, true);
			}
		}
	}

	/** The fight being opened, when it is met at 歷戰; null at any other level. */
	private life.shizune.mistinn.duel.@org.jspecify.annotations.Nullable Duel veteran() {
		if (this.minecraft.player == null) {
			return null;
		}
		life.shizune.mistinn.duel.DuelService.State state = this.minecraft.player.getAttachedOrElse(life.shizune.mistinn.duel.DuelService.STATE,
			life.shizune.mistinn.duel.DuelService.State.WAITING);
		return state.level() == life.shizune.mistinn.duel.DuelLevel.VETERAN.ordinal() ? life.shizune.mistinn.duel.Duel.byIndex(state.duel()) : null;
	}
}
