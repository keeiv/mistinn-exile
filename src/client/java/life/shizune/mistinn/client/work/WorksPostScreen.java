package life.shizune.mistinn.client.work;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.work.FoundryService;
import life.shizune.mistinn.work.Work;
import life.shizune.mistinn.work.WorkService;
import life.shizune.mistinn.work.WorkSite;
import life.shizune.mistinn.work.WorksPostBlockEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

/** The plan on a builder's stake: first which work is to go up, then how far it has come and what its next stage still wants. */
public final class WorksPostScreen extends Screen {
	private static final int WIDTH = 300;
	private static final int HEIGHT = 190;
	private static final int ICON = 16;
	/** The room a work's name, a stage's sentence and a button's words have, and how many lines a sentence may take. */
	public static final int NAME = 120;
	public static final int LINE = WIDTH - 40;
	public static final int LINES = 2;
	public static final int BUTTON = 90;
	private static final int ROW = 28;
	/** The room for the words on the button into a foundry. */
	public static final int USE = 130;
	private static final int PANEL = 0xF01E1510;
	private static final int EDGE = 0xFF6B4A2B;
	private static final int TITLE = 0xFFE8A84A;
	private static final int TEXT = 0xFFEDE6D8;
	private static final int DIM = 0xFF9A948A;
	private static final int GREEN = 0xFF8FBF6A;
	private static final int BACK = 0xFF0E0A08;

	private final BlockPos post;
	private final List<Button> buttons = new ArrayList<>();
	private int left;
	private int top;
	private boolean chosen;
	private Button foundry;

	public WorksPostScreen(final BlockPos post) {
		super(Component.translatable("block.mistinn.works_post"));
		this.post = post;
	}

	private WorksPostBlockEntity stake() {
		return this.minecraft.level != null && this.minecraft.level.getBlockEntity(this.post) instanceof WorksPostBlockEntity there ? there : null;
	}

	private WorkSite site() {
		WorksPostBlockEntity stake = this.stake();
		return stake == null ? null : stake.site();
	}

	@Override
	protected void init() {
		this.left = (this.width - WIDTH) / 2;
		this.top = Math.max(2, (this.height - HEIGHT) / 2);
		this.buttons.clear();
		this.chosen = this.site() != null;
		this.foundry = this.addRenderableWidget(Button.builder(Component.translatable("gui.mistinn.work.foundry"), b -> this.minecraft.gui.setScreen(new FoundryScreen(this.post)))
			.bounds(this.left + WIDTH - 8 - USE, this.top + 23, USE, 20).build());
		if (this.chosen) {
			String[] words = {"salt", "hides", "innards"};
			WorkService.Act[] acts = {WorkService.Act.SALT, WorkService.Act.HIDES, WorkService.Act.INNARDS};
			for (int i = 0; i < words.length; i++) {
				WorkService.Act act = acts[i];
				this.buttons.add(this.addRenderableWidget(Button.builder(Component.translatable("gui.mistinn.work." + words[i]), b -> this.act(act, this.site().work()))
					.bounds(this.left + 8 + i * (BUTTON + 7), this.top + HEIGHT - 28, BUTTON, 20).build()));
			}
			this.buttons.add(this.addRenderableWidget(Button.builder(Component.translatable("gui.mistinn.work.raise"), b -> this.act(WorkService.Act.RAISE, this.site().work()))
				.bounds(this.left + (WIDTH - 2 * BUTTON) / 2, this.top + HEIGHT - 28, 2 * BUTTON, 20).build()));
		} else {
			for (Work work : Work.values()) {
				this.addRenderableWidget(Button.builder(Component.translatable("gui.mistinn.work.choose"), b -> this.act(WorkService.Act.CHOOSE, work))
					.tooltip(Tooltip.create(told(work))).bounds(this.left + WIDTH - 8 - BUTTON, this.top + 40 + work.ordinal() * ROW, BUTTON, 20).build());
			}
		}
		this.tick();
	}

	/** All that a work does, a stage to a line. */
	private static Component told(final Work work) {
		MutableComponent all = work.title().copy();
		for (int stage = 1; stage <= Work.STAGES; stage++) {
			all.append("\n" + stage + ". ").append(work.told(stage));
		}
		return all;
	}

	/** Does this at the stake. */
	public void act(final WorkService.Act act, final Work work) {
		ClientPlayNetworking.send(new WorkService.ActPayload(this.post, act, work));
	}

	@Override
	public void tick() {
		if (this.minecraft.player == null || this.stake() == null || !this.post.closerToCenterThan(this.minecraft.player.position(), WorkService.AT)) {
			this.onClose();
			return;
		}
		this.foundry.visible = FoundryService.built(this.stake()) > 0;
		WorkSite site = this.site();
		if (this.chosen != (site != null)) {
			this.rebuildWidgets();
			return;
		}
		if (site == null) {
			return;
		}
		boolean waits = this.stake().standing() < site.stage();
		boolean free = this.minecraft.player.isCreative();
		boolean[] can = {site.saltWanted() > 0 && (free || WorkService.salt(this.minecraft.player) > 0),
			site.sharesWanted() > 0 && (free || WorkService.carried(this.minecraft.player, HuntItems.HIDES) > 0),
			site.sharesWanted() > 0 && (free || WorkService.carried(this.minecraft.player, HuntItems.INNARDS) > 0)};
		for (int i = 0; i < can.length; i++) {
			this.buttons.get(i).visible = !waits && !site.whole();
			this.buttons.get(i).active = can[i];
		}
		this.buttons.getLast().visible = waits;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		g.fill(this.left - 1, this.top - 1, this.left + WIDTH + 1, this.top + HEIGHT + 1, EDGE);
		g.fill(this.left, this.top, this.left + WIDTH, this.top + HEIGHT, PANEL);
		g.text(this.font, this.title, this.left + 8, this.top + 7, TITLE, false);
		g.fill(this.left + 6, this.top + 19, this.left + WIDTH - 6, this.top + 20, EDGE);
		WorkSite site = this.site();
		if (site == null) {
			g.text(this.font, Component.translatable("gui.mistinn.work.which"), this.left + 8, this.top + 26, DIM, false);
			for (Work work : Work.values()) {
				int y = this.top + 40 + work.ordinal() * ROW;
				icon(g, work, this.left + 10, y + 2);
				g.text(this.font, work.title(), this.left + 34, y + 6, TEXT, false);
			}
			List<FormattedCharSequence> lines = this.font.split(Component.translatable("gui.mistinn.work.once"), WIDTH - 16);
			for (int i = 0; i < lines.size(); i++) {
				g.text(this.font, lines.get(i), this.left + 8, this.top + 46 + Work.values().length * ROW + i * 10, DIM, false);
			}
		} else {
			this.progress(g, site);
		}
		super.extractRenderState(g, mouseX, mouseY, a);
	}

	private static void icon(final GuiGraphicsExtractor g, final Work work, final int x, final int y) {
		g.blit(RenderPipelines.GUI_TEXTURED, Mistinn.id("textures/gui/work/" + work.getSerializedName() + ".png"), x, y, 0.0F, 0.0F, ICON, ICON, ICON, ICON);
	}

	private void progress(final GuiGraphicsExtractor g, final WorkSite site) {
		icon(g, site.work(), this.left + 10, this.top + 24);
		g.text(this.font, site.work().title(), this.left + 32, this.top + 29, TEXT, false);
		int y = this.top + 48;
		for (int stage = 1; stage <= Work.STAGES; stage++) {
			boolean done = site.stage() >= stage;
			boolean next = site.stage() + 1 == stage;
			g.fill(this.left + 10, y, this.left + 20, y + 10, done ? GREEN : next ? TITLE : EDGE);
			g.text(this.font, String.valueOf(stage), this.left + 13, y + 1, BACK, false);
			int at = y + 1;
			for (FormattedCharSequence line : this.font.split(site.work().told(stage), LINE)) {
				g.text(this.font, line, this.left + 28, at, done ? GREEN : next ? TEXT : DIM, false);
				at += 10;
			}
			y += 25;
		}
		if (site.whole()) {
			g.text(this.font, Component.translatable("gui.mistinn.work.whole"), this.left + 10, this.top + 130, GREEN, false);
			return;
		}
		this.bar(g, Component.translatable("gui.mistinn.work.salt_so_far", site.salt(), Work.salt(site.stage() + 1)), site.salt(), Work.salt(site.stage() + 1), this.top + 125);
		this.bar(g, Component.translatable("gui.mistinn.work.shares_so_far", site.shares(), Work.shares(site.stage() + 1)), site.shares(), Work.shares(site.stage() + 1),
			this.top + 142);
	}

	private void bar(final GuiGraphicsExtractor g, final Component words, final int has, final int wants, final int y) {
		int whole = WIDTH - 20;
		g.fill(this.left + 10, y, this.left + 10 + whole, y + 13, BACK);
		g.fill(this.left + 10, y, this.left + 10 + whole * Math.min(has, wants) / wants, y + 13, EDGE);
		g.text(this.font, words, this.left + 14, y + 3, TEXT, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
