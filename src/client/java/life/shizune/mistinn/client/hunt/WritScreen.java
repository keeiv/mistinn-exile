package life.shizune.mistinn.client.hunt;

import java.util.List;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.Rageheart;
import life.shizune.mistinn.hunt.Writ;
import life.shizune.mistinn.registry.HuntItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** 獵令 as they hang by the ledger: this week's, and last week's beside it until it is done or its week is out. The server decides. */
public final class WritScreen extends Screen {
	private static final int CARD = 150;
	private static final int GAP = 10;
	private static final int HEIGHT = 178;
	/** The room the words on a card have, and how many lines the name and what is unlike about it may take. */
	public static final int LINE = CARD - 16;
	public static final int NAMES = 2;
	public static final int LINES = 4;
	private static final int PAPER = 0xFFD8C8A0;
	private static final int EDGE = 0xFF6B4A2B;
	private static final int INK = 0xFF3A2A1C;
	private static final int FADED = 0xFF7D6A50;
	private static final int RED = 0xFFA2281E;

	private final BlockPos ledger;
	private final int week;
	private final List<Writ> writs;
	private int left;
	private int top;

	public WritScreen(final BlockPos ledger, final int week) {
		super(Component.translatable("gui.mistinn.writ"));
		this.ledger = ledger;
		this.week = week;
		this.writs = List.of(Writ.of(week), Writ.of(week - 1));
	}

	@Override
	protected void init() {
		this.left = (this.width - 2 * CARD - GAP) / 2;
		this.top = (this.height - HEIGHT) / 2;
		for (int i = 0; i < this.writs.size(); i++) {
			Writ writ = this.writs.get(i);
			Button go = this.addRenderableWidget(Button.builder(Component.translatable(this.done(writ) ? "gui.mistinn.writ.done" : "gui.mistinn.ledger.go"), b -> this.go(writ))
				.bounds(this.x(i) + 8, this.top + HEIGHT - 28, LINE, 20).build());
			go.active = !this.done(writ);
		}
	}

	private boolean done(final Writ writ) {
		return this.minecraft.player != null && Writ.done(this.minecraft.player, writ.week());
	}

	/** Goes after this one's quarry. */
	public void go(final Writ writ) {
		ClientPlayNetworking.send(new Writ.AskPayload(this.ledger, writ.week()));
		this.onClose();
	}

	public List<Writ> writs() {
		return this.writs;
	}

	private int x(final int i) {
		return this.left + i * (CARD + GAP);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		for (int i = 0; i < this.writs.size(); i++) {
			this.card(g, this.writs.get(i), this.x(i));
		}
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private void card(final GuiGraphicsExtractor g, final Writ writ, final int cardX) {
		g.fill(cardX - 1, this.top - 1, cardX + CARD + 1, this.top + HEIGHT + 1, EDGE);
		g.fill(cardX, this.top, cardX + CARD, this.top + HEIGHT, PAPER);
		int x = cardX + 8;
		g.text(this.font, Component.translatable(writ.week() == this.week ? "gui.mistinn.writ.now" : "gui.mistinn.writ.last"), x, this.top + 8, FADED, false);
		g.fill(x, this.top + 19, cardX + CARD - 8, this.top + 20, EDGE);
		int y = this.lines(g, writ.called(writ.quarry().type().getDescription()), x, this.top + 26, RED) + 2;
		Player hunter = this.minecraft.player;
		int level = writ.level(hunter == null ? HuntLog.Log.EMPTY : HuntLog.get(hunter));
		y = this.lines(g, Component.translatable("gui.mistinn.ledger.level", level), x, y, INK) + 6;
		this.lines(g, writ.twist().told(), x, y, INK);
		int foot = this.top + HEIGHT - 50;
		ItemStack[] all = {new ItemStack(HuntItems.CORE_SHARD, Writ.SHARDS), new ItemStack(Rageheart.of(writ.quarry().type()).item(), Rageheart.hearts(level))};
		int at = x - 2;
		for (ItemStack stack : all) {
			g.item(stack, at, foot);
			g.itemDecorations(this.font, stack, at, foot);
			at += 22;
		}
		Component salt = Component.translatable("gui.mistinn.ledger.fee", Writ.SALT);
		g.text(this.font, salt, cardX + CARD - 8 - this.font.width(salt), foot + 5, INK, false);
	}

	private int lines(final GuiGraphicsExtractor g, final Component text, final int x, final int y, final int colour) {
		int at = y;
		for (FormattedCharSequence line : this.font.split(text, LINE)) {
			g.text(this.font, line, x, at, colour, false);
			at += 10;
		}
		return at;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
