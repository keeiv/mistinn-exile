package life.shizune.mistinn.client.work;

import java.util.List;
import life.shizune.mistinn.awakening.Awakening;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.Rageheart;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.work.FoundryService;
import life.shizune.mistinn.work.WorkService;
import life.shizune.mistinn.work.WorksPostBlockEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** 鑄場 at work: the hearts a hunter has and the one picked, what it may be melted or cast into, and below, the weapon whose awakening may move. */
public final class FoundryScreen extends Screen {
	private static final int WIDTH = 300;
	private static final int HEIGHT = 190;
	private static final int SLOT = 24;
	/** The room a button's words have, and a sentence. */
	public static final int BUTTON = 120;
	public static final int LINE = WIDTH - BUTTON - 30;
	private static final int[] ROWS = {40, 84, 142};
	private static final int PANEL = 0xF01E1510;
	private static final int EDGE = 0xFF6B4A2B;
	private static final int TITLE = 0xFFE8A84A;
	private static final int TEXT = 0xFFEDE6D8;
	private static final int DIM = 0xFF9A948A;
	private static final int BACK = 0xFF0E0A08;

	private final BlockPos post;
	private final Button[] buttons = new Button[FoundryService.Act.values().length];
	private Rageheart from = Rageheart.EMBER;
	private Rageheart to = Rageheart.RIME;
	private int left;
	private int top;

	public FoundryScreen(final BlockPos post) {
		super(Component.translatable("work.mistinn.foundry"));
		this.post = post;
	}

	private int built() {
		return this.minecraft.level != null && this.minecraft.level.getBlockEntity(this.post) instanceof WorksPostBlockEntity there ? FoundryService.built(there) : 0;
	}

	@Override
	protected void init() {
		this.left = (this.width - WIDTH) / 2;
		this.top = Math.max(2, (this.height - HEIGHT) / 2);
		for (FoundryService.Act act : FoundryService.Act.values()) {
			this.buttons[act.ordinal()] = this.addRenderableWidget(Button.builder(words(act), b -> this.act(act))
				.bounds(this.left + WIDTH - 8 - BUTTON, this.top + ROWS[act.ordinal()] + 1, BUTTON, 20).build());
		}
		this.tick();
	}

	/** What the button for this says, with what it costs. */
	private static Component words(final FoundryService.Act act) {
		return switch (act) {
			case MELT -> Component.translatable("gui.mistinn.foundry.melt", FoundryService.MELTED);
			case RECAST -> Component.translatable("gui.mistinn.foundry.recast", FoundryService.RECAST_SALT);
			case MOVE -> Component.translatable("gui.mistinn.foundry.move", FoundryService.MOVE_SALT);
		};
	}

	/** Picks the heart to melt or cast, and the kind it is to be. */
	public void pick(final Rageheart from, final Rageheart to) {
		this.from = from;
		this.to = to;
		this.tick();
	}

	public void act(final FoundryService.Act act) {
		ClientPlayNetworking.send(new FoundryService.ActPayload(this.post, act, this.from, this.to));
	}

	@Override
	public void tick() {
		Player hunter = this.minecraft.player;
		if (hunter == null || this.built() == 0 || !this.post.closerToCenterThan(hunter.position(), WorkService.AT)) {
			this.onClose();
			return;
		}
		for (FoundryService.Act act : FoundryService.Act.values()) {
			this.buttons[act.ordinal()].active = FoundryService.allowed(hunter, this.built(), act, this.from, this.to) == FoundryService.Result.DONE;
		}
	}

	private int slotX(final int i) {
		return this.left + 10 + i * (SLOT + 4);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubled) {
		for (Rageheart heart : Rageheart.values()) {
			int x = this.slotX(heart.ordinal());
			for (int row = 0; row < 2; row++) {
				int y = this.top + ROWS[row];
				if (event.x() >= x && event.x() < x + SLOT && event.y() >= y && event.y() < y + SLOT) {
					this.pick(row == 0 ? heart : this.from, row == 0 ? this.to : heart);
					this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.4F));
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		Player hunter = this.minecraft.player;
		if (hunter == null) {
			return;
		}
		g.fill(this.left - 1, this.top - 1, this.left + WIDTH + 1, this.top + HEIGHT + 1, EDGE);
		g.fill(this.left, this.top, this.left + WIDTH, this.top + HEIGHT, PANEL);
		g.text(this.font, this.title, this.left + 8, this.top + 7, TITLE, false);
		Component held = Component.translatable("gui.mistinn.foundry.held", WorkService.salt(hunter), Carried.count(hunter, HuntItems.CORE_SHARD));
		g.text(this.font, held, this.left + WIDTH - 8 - this.font.width(held), this.top + 7, DIM, false);
		g.fill(this.left + 6, this.top + 19, this.left + WIDTH - 6, this.top + 20, EDGE);
		String[] heads = {"from", "to", "weapon"};
		for (int row = 0; row < heads.length; row++) {
			boolean open = this.built() > row;
			Component head = open ? Component.translatable("gui.mistinn.foundry." + heads[row]) : Component.translatable("gui.mistinn.foundry.closed", row + 1);
			g.text(this.font, head, this.left + 10, this.top + ROWS[row] - 12, open ? TEXT : DIM, false);
		}
		g.fill(this.left + 6, this.top + 122, this.left + WIDTH - 6, this.top + 123, EDGE);
		for (Rageheart heart : Rageheart.values()) {
			int count = Carried.count(hunter, heart.item());
			this.slot(g, new ItemStack(heart.item()), this.slotX(heart.ordinal()), ROWS[0], heart == this.from, String.valueOf(Math.min(count, 999)), count > 0);
			this.slot(g, new ItemStack(heart.item()), this.slotX(heart.ordinal()), ROWS[1], heart == this.to, "", heart != this.from);
			if (mouseX >= this.slotX(heart.ordinal()) && mouseX < this.slotX(heart.ordinal()) + SLOT && this.over(mouseY)) {
				g.setTooltipForNextFrame(this.font, new ItemStack(heart.item()).getHoverName(), mouseX, mouseY);
			}
		}
		this.weapons(g, hunter);
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private boolean over(final int mouseY) {
		return mouseY >= this.top + ROWS[0] && mouseY < this.top + ROWS[0] + SLOT || mouseY >= this.top + ROWS[1] && mouseY < this.top + ROWS[1] + SLOT;
	}

	private void slot(final GuiGraphicsExtractor g, final ItemStack stack, final int x, final int row, final boolean picked, final String count, final boolean there) {
		int y = this.top + row;
		g.fill(x, y, x + SLOT, y + SLOT, picked ? TITLE : EDGE);
		g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, BACK);
		g.item(stack, x + 4, y + 4);
		if (!there) {
			g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0xA00E0A08);
		}
		g.text(this.font, count, x + SLOT - 2 - this.font.width(count), y + SLOT - 9, there ? TEXT : DIM, true);
	}

	/** The weapon in hand and the one its awakening would move to, or what is missing for that. */
	private void weapons(final GuiGraphicsExtractor g, final Player hunter) {
		int slot = FoundryService.other(hunter);
		if (slot >= 0) {
			this.slot(g, hunter.getMainHandItem(), this.slotX(0), ROWS[2], false, String.valueOf(Awakening.traits(hunter.getMainHandItem()).size()), true);
			g.text(this.font, "→", this.slotX(1) + 4, this.top + ROWS[2] + 8, TITLE, false);
			this.slot(g, hunter.getInventory().getItem(slot), this.slotX(2) - 8, ROWS[2], false, "", true);
			return;
		}
		List<FormattedCharSequence> lines = this.font.split(Component.translatable("gui.mistinn.foundry.no_weapon"), LINE);
		for (int i = 0; i < lines.size(); i++) {
			g.text(this.font, lines.get(i), this.left + 10, this.top + ROWS[2] + i * 10, DIM, false);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
