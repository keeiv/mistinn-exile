package life.shizune.mistinn.client.duel;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import life.shizune.mistinn.duel.VillagePurse;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The store by the gate, as its keeper lays it out: on the left what there is, each with what it costs in 火札; on the
 * right the tallies the hunter holds and the world a parcel is to go to. Up and down choose a thing, left and right
 * the world, Enter buys one, Esc leaves. The pointer does all of it too. Nothing bought is carried here: the porter
 * has it in the world named when the hunter next comes to it.
 */
public class VillageShopScreen extends Screen {
	private static final int GOLD = 0xE0AF63;
	private static final int PAPER = 0xECE3D2;
	private static final int FADED = 0x8E887C;
	private static final int EMBER = 0xE07A3A;
	private static final int LEFT = 30;
	private static final int TOP = 58;
	private static final int ROW = 22;
	private static final int WIDE = 210;
	/** The world last sent to, kept while the game runs: a hunter stocks one journey at a time. */
	private static String lastSave;

	private final List<String> saves;
	/** What the hunter calls each of those worlds, in the same order. */
	private final List<String> titles;
	/** How many parcels are on their way to each, as the store was opened; one more for each bought since. */
	private final int[] waiting;
	private int cursor;
	/** The first thing shown, when the page is too short for all of them. */
	private int scroll;
	private int save;
	/** What the keeper last said, and how many ticks it has left to be shown. */
	private Component said = Component.empty();
	private int saidFor;
	private int heldBefore = -1;

	public VillageShopScreen(final List<String> saves, final List<String> titles, final List<Integer> waiting) {
		super(Component.translatable("village.mistinn.shop.title"));
		this.saves = List.copyOf(saves);
		this.titles = titles.size() == saves.size() ? List.copyOf(titles) : this.saves;
		this.waiting = new int[saves.size()];
		for (int i = 0; i < Math.min(waiting.size(), saves.size()); i++) {
			this.waiting[i] = waiting.get(i);
		}
		this.save = lastSave == null ? 0 : Math.max(0, this.saves.indexOf(lastSave));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** The thing the page is on. */
	public VillagePurse.Good good() {
		return VillagePurse.Good.values()[this.cursor];
	}

	/** The world a parcel would go to, or {@code null} when the hunter has no other world. */
	public String target() {
		return this.saves.isEmpty() ? null : this.saves.get(this.save);
	}

	/** What the hunter calls the world a parcel would go to, or {@code null} when there is none. */
	public String targetTitle() {
		return this.saves.isEmpty() ? null : this.titles.get(this.save);
	}

	/** The world a parcel would go to, as wide as the page leaves room for, with the arrows when there are others. */
	private Component named(final int side) {
		String arrows = this.saves.size() > 1 ? "◂  ▸" : "";
		int room = Math.max(40, this.width - side - 20 - this.font.width(arrows));
		String title = this.targetTitle();
		if (this.font.width(title) > room) {
			title = this.font.plainSubstrByWidth(title, room - this.font.width("…")) + "…";
		}
		return Component.literal(this.saves.size() > 1 ? "◂ " + title + " ▸" : title);
	}

	private int held() {
		return this.minecraft == null || this.minecraft.player == null ? 0 : VillagePurse.held(this.minecraft.player);
	}

	/** Buys one of what the page is on, for the world named; said aloud when it cannot be. */
	public void buy() {
		VillagePurse.Good good = this.good();
		if (this.target() == null) {
			this.say("village.mistinn.shop.nowhere");
		} else if (this.held() < good.price) {
			this.say("village.mistinn.shop.short");
		} else {
			lastSave = this.target();
			this.heldBefore = this.held();
			ClientPlayNetworking.send(new VillagePurse.BuyPayload(good.id, this.target()));
			play(1.0F);
		}
	}

	private void say(final String key) {
		this.said = Component.translatable(key);
		this.saidFor = 60;
		play(0.6F);
	}

	private void move(final int by) {
		int count = VillagePurse.Good.values().length;
		this.cursor = Math.floorMod(this.cursor + by, count);
		this.scroll = Math.clamp(this.scroll, Math.max(0, this.cursor - this.shown() + 1), this.cursor);
		play(1.2F);
	}

	/** How many things the page has room to show. */
	private int shown() {
		return Math.clamp((this.height - TOP - 30) / ROW, 1, VillagePurse.Good.values().length);
	}

	private void turn(final int by) {
		if (this.saves.size() > 1) {
			this.save = Math.floorMod(this.save + by, this.saves.size());
			play(1.1F);
		}
	}

	private static void play(final float pitch) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(MistinnSounds.DUEL_MOVE, pitch, 0.8F));
	}

	@Override
	public void tick() {
		if (this.saidFor > 0) {
			this.saidFor--;
		}
		// the tallies went down: the keeper has it written, and says where it is going
		if (this.heldBefore >= 0 && this.held() < this.heldBefore) {
			int sent = Math.max(0, this.saves.indexOf(lastSave));
			this.said = Component.translatable("village.mistinn.shop.sent", this.titles.get(sent));
			this.waiting[sent]++;
			this.saidFor = 80;
			this.heldBefore = -1;
		}
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		int key = event.key();
		if (key == InputConstants.KEY_UP || key == InputConstants.KEY_W) {
			this.move(-1);
		} else if (key == InputConstants.KEY_DOWN || key == InputConstants.KEY_S) {
			this.move(1);
		} else if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_A) {
			this.turn(-1);
		} else if (key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_D) {
			this.turn(1);
		} else if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER || key == InputConstants.KEY_SPACE) {
			this.buy();
		} else {
			return super.keyPressed(event);
		}
		return true;
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		double x = event.x();
		double y = event.y();
		int count = VillagePurse.Good.values().length;
		if (x >= LEFT - 6 && x <= LEFT + WIDE && y >= TOP && y < TOP + Math.min(count, this.shown()) * ROW) {
			int row = this.scroll + (int) ((y - TOP) / ROW);
			if (row == this.cursor) {
				this.buy();
			} else {
				this.cursor = row;
				play(1.2F);
			}
			return true;
		}
		int side = LEFT + WIDE + 30;
		if (x >= side && y >= TOP + 44 && y <= TOP + 70) {
			this.turn(x < side + 60 ? -1 : 1);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		g.fill(0, 0, this.width, this.height, 0xD007090D);
		g.fillGradient(0, this.height * 2 / 3, this.width, this.height, 0x00000000, 0xB0000000);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		g.text(this.font, this.title, LEFT, 24, 0xFF000000 | PAPER, true);
		g.fill(LEFT, 37, LEFT + this.font.width(this.title) + 30, 38, 0xFF000000 | GOLD);
		g.text(this.font, Component.translatable("village.mistinn.shop.subtitle"), LEFT, 43, 0xFF000000 | FADED, false);
		int held = this.held();
		VillagePurse.Good[] goods = VillagePurse.Good.values();
		int last = Math.min(goods.length, this.scroll + this.shown());
		for (int i = this.scroll; i < last; i++) {
			VillagePurse.Good good = goods[i];
			int y = TOP + (i - this.scroll) * ROW;
			boolean on = i == this.cursor;
			g.fill(LEFT - 6, y, LEFT + WIDE, y + ROW - 2, (on ? 0xD0 : 0x70) << 24 | (on ? 0x1A1610 : 0x101418));
			if (on) {
				g.fill(LEFT - 6, y, LEFT - 3, y + ROW - 2, 0xFF000000 | GOLD);
			}
			ItemStack stack = good.stack();
			g.item(stack, LEFT, y + 2);
			Component name = good.count > 1 ? Component.translatable("village.mistinn.shop.many", stack.getHoverName(), good.count) : stack.getHoverName();
			g.text(this.font, name, LEFT + 24, y + 6, 0xFF000000 | (on ? PAPER : FADED), false);
			Component price = Component.translatable("village.mistinn.shop.price", good.price);
			g.text(this.font, price, LEFT + WIDE - 8 - this.font.width(price), y + 6, 0xFF000000 | (held >= good.price ? GOLD : EMBER), false);
		}
		if (last < goods.length || this.scroll > 0) {
			Component more = Component.literal((this.cursor + 1) + " / " + goods.length);
			g.text(this.font, more, LEFT, TOP + this.shown() * ROW + 2, 0xFF000000 | FADED, false);
		}
		int side = LEFT + WIDE + 30;
		g.text(this.font, Component.translatable("village.mistinn.shop.held"), side, TOP, 0xFF000000 | FADED, false);
		g.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, life.shizune.mistinn.Mistinn.id("hud/fire_tally"), side, TOP + 8, 16, 16);
		g.text(this.font, Component.translatable("village.mistinn.shop.price", held), side + 19, TOP + 12, 0xFF000000 | GOLD, true);
		g.text(this.font, Component.translatable("village.mistinn.shop.to"), side, TOP + 40, 0xFF000000 | FADED, false);
		Component to = this.target() == null ? Component.translatable("village.mistinn.shop.none") : this.named(side);
		g.text(this.font, to, side, TOP + 52, 0xFF000000 | PAPER, true);
		if (this.target() != null && this.waiting[this.save] > 0) {
			g.text(this.font, Component.translatable("village.mistinn.shop.waiting", this.waiting[this.save]), side, TOP + 64, 0xFF000000 | FADED, false);
		}
		List<net.minecraft.util.FormattedCharSequence> note = this.font.split(Component.translatable("village.mistinn.shop.note"), Math.max(80, this.width - side - 20));
		for (int i = 0; i < note.size(); i++) {
			g.text(this.font, note.get(i), side, TOP + 84 + i * 10, 0xFF000000 | FADED, false);
		}
		if (this.saidFor > 0) {
			g.text(this.font, this.said, side, TOP + 140, Math.min(255, this.saidFor * 12) << 24 | PAPER, true);
		}
		Component hint = Component.translatable("village.mistinn.shop.hint");
		g.text(this.font, hint, this.width - 20 - this.font.width(hint), this.height - 22, 0xFF000000 | FADED, false);
	}
}
