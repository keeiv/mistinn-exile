package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.hunt.HuntChain;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.hunt.Rageheart;
import life.shizune.mistinn.registry.HuntItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/** 連續狩獵, between two beasts: what is in the pot, the two that may come next, and the way home with it. The server decides. */
public final class ChainScreen extends Screen {
	private static final int WIDTH = 236;
	private static final int HEIGHT = 146;
	/** The room a line of words has, and what a beast's line leaves for its name and level. */
	public static final int LINE = WIDTH - 16;
	public static final int NAME = LINE - 60;
	private static final int ROW = 26;
	private static final int PANEL = 0xF01A120E;
	private static final int EDGE = 0xFF6B4A2B;
	private static final int TITLE = 0xFFF2C14E;
	private static final int TEXT = 0xFFE9E2D0;
	private static final int DIM = 0xFF8F8674;
	private static final int RED = 0xFFE0483C;

	private final HuntChain.OfferPayload offer;
	private int ticks;
	private boolean rest = true;
	private int left;
	private int top;
	private int tall;

	public ChainScreen(final HuntChain.OfferPayload offer) {
		super(Component.translatable("gui.mistinn.chain.title", offer.wins()));
		this.offer = offer;
		this.ticks = offer.ticks();
	}

	@Override
	protected void init() {
		this.left = (this.width - WIDTH) / 2;
		this.tall = HEIGHT + (this.offer.nexts().size() - 1) * ROW;
		this.top = (this.height - this.tall) / 2;
		for (int i = 0; i < this.offer.nexts().size(); i++) {
			int pick = i;
			this.addRenderableWidget(Button.builder(Component.translatable("gui.mistinn.ledger.go"), b -> this.pick(pick))
				.bounds(this.left + WIDTH - 60, this.row(i), 52, 20).build());
		}
		this.addRenderableWidget(Button.builder(this.before(), b -> {
			this.rest(!this.rest);
			b.setMessage(this.before());
		}).bounds(this.left + 8, this.row(this.offer.nexts().size()), LINE, 20).build());
		this.addRenderableWidget(Button.builder(Component.translatable("gui.mistinn.chain.home"), b -> this.pick(-1))
			.bounds(this.left + 8, this.top + this.tall - 26, LINE, 20).build());
	}

	private Component before() {
		return this.rest ? Component.translatable("gui.mistinn.chain.rest", Math.round(HuntChain.RESTED * 100)) : Component.translatable("gui.mistinn.chain.stake", HuntChain.STAKE);
	}

	/** Whether they rest before the next, or go straight on for more in the pot. */
	public void rest(final boolean on) {
		this.rest = on;
	}

	private int row(final int i) {
		return this.top + 64 + i * ROW;
	}

	/** Sends which of them is to come, by its place, or the way home under 0. */
	public void pick(final int which) {
		ClientPlayNetworking.send(new HuntChain.PickPayload(which, this.rest));
		this.onClose();
	}

	@Override
	public void tick() {
		if (--this.ticks <= 0) {
			this.onClose();
		}
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		g.fill(this.left - 1, this.top - 1, this.left + WIDTH + 1, this.top + this.tall + 1, EDGE);
		g.fill(this.left, this.top, this.left + WIDTH, this.top + this.tall, PANEL);
		int x = this.left + 8;
		g.text(this.font, this.title, x, this.top + 7, TITLE, false);
		String time = String.valueOf(this.ticks / 20);
		g.text(this.font, time, this.left + WIDTH - 8 - this.font.width(time), this.top + 7, this.ticks < 200 ? RED : DIM, false);
		g.fill(this.left + 6, this.top + 19, this.left + WIDTH - 6, this.top + 20, EDGE);
		g.item(new ItemStack(HuntItems.CORE_SHARD), x - 2, this.top + 23);
		g.text(this.font, Component.translatable("gui.mistinn.chain.pot", this.offer.pot()), x + 17, this.top + 27, TEXT, false);
		g.text(this.font, Component.translatable("gui.mistinn.chain.more", this.offer.more()), x, this.top + 43, DIM, false);
		for (int i = 0; i < this.offer.nexts().size(); i++) {
			this.next(g, this.offer.nexts().get(i), x, this.row(i));
		}
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private void next(final GuiGraphicsExtractor g, final HuntChain.Next next, final int x, final int y) {
		EntityType<?> type = HuntSpawns.rules().stream().map(HuntSpawns.Rule::type).filter(each -> HuntersLedgerScreen.kind(each).equals(next.kind())).findFirst().orElse(null);
		if (type == null) {
			return;
		}
		g.text(this.font, next.scarred() ? Component.translatable("hunt.mistinn.mark.scarred", type.getDescription()) : type.getDescription(), x, y + 1, TEXT, false);
		g.text(this.font, next.level() == 0 ? Component.translatable("gui.mistinn.ledger.plain") : Component.translatable("gui.mistinn.ledger.level", next.level()), x, y + 12,
			next.level() == 0 ? DIM : RED, false);
		if (next.scarred()) {
			ItemStack more = new ItemStack(HuntItems.CORE_SHARD, HuntChain.SCARRED);
			g.item(more, this.left + WIDTH - 102, y + 2);
			g.itemDecorations(this.font, more, this.left + WIDTH - 102, y + 2);
		}
		if (next.level() > 0) {
			ItemStack heart = new ItemStack(Rageheart.of(type).item(), Rageheart.hearts(next.level()));
			g.item(heart, this.left + WIDTH - 82, y + 2);
			g.itemDecorations(this.font, heart, this.left + WIDTH - 82, y + 2);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
