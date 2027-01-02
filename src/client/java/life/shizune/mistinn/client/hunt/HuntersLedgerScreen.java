package life.shizune.mistinn.client.hunt;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.FrenzyMoves;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntMark;
import life.shizune.mistinn.hunt.HuntPlaque;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.hunt.Rageheart;
import life.shizune.mistinn.hunt.RunRecord;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnAttachments;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/**
 * 狩獵桌: the hunters' ledger as it is read. On the left every kind the hunter has brought down, on the right the one picked: how
 * far into its frenzy to go, what it does there, what it leaves, and what going after it costs. The server decides.
 */
public final class HuntersLedgerScreen extends Screen {
	private static final int WIDTH = 312;
	private static final int HEIGHT = 196;
	private static final int LIST = 124;
	/** The room its title has beside the buttons over the page. */
	public static final int TITLE_ROOM = WIDTH - 152 - 12;
	/** How wide the page on the right is: each line of what a level brings fits on one line of it. */
	public static final int PAGE = WIDTH - 8 - LIST - 14;
	/** The letters that may be folded into it, as they look from outside, and how wide the button for each is. */
	private static final String[] SEALS = {"letter_thorn", "letter_dawn", "letter_rouge"};
	private static final int SEAL = 18;
	/** The room its title has beside the letters. */
	public static final int SEALED_ROOM = WIDTH - 156 - SEALS.length * (SEAL + 2) - 12;
	private static final int ROW = 13;
	private static final int ROWS = 12;
	private static final int PANEL = 0xF0140F0C;
	private static final int EDGE = 0xFF6B4A2C;
	private static final int PICKED = 0x50C88A4A;
	private static final int TITLE = 0xFFE0A050;
	private static final int TEXT = 0xFFEDE6D8;
	private static final int DIM = 0xFF9A948A;
	private static final int RED = 0xFFD8453C;
	/** The levels something new begins at, for the words that say what. */
	public static final int[] TURNS = {FrenzyMoves.CHASE_FROM, FrenzyMoves.SCARS_FROM, FrenzyMoves.STAND_FROM, FrenzyMoves.RISE_FROM, Frenzy.MOST};

	private final BlockPos ledger;
	private final int week;
	private final int lodge;
	private final boolean letter;
	private final List<EntityType<?>> kinds = new ArrayList<>();
	private HuntLog.Log log = HuntLog.Log.EMPTY;
	private int left;
	private int top;
	private int first;
	private int picked;
	private int level;
	private Button down;
	private Button up;
	private Button go;
	private Button run;
	private boolean chain;

	public HuntersLedgerScreen(final BlockPos ledger, final int week, final int lodge) {
		this(ledger, week, lodge, false);
	}

	public HuntersLedgerScreen(final BlockPos ledger, final int week, final int lodge, final boolean letter) {
		super(Component.translatable("block.mistinn.hunters_ledger"));
		this.letter = letter;
		this.ledger = ledger;
		this.week = week;
		this.lodge = lodge;
	}

	public static String kind(final EntityType<?> type) {
		return EntityType.getKey(type).getPath();
	}

	@Override
	protected void init() {
		this.left = (this.width - WIDTH) / 2;
		this.top = Math.max(2, (this.height - HEIGHT) / 2);
		this.log = this.minecraft.player == null ? HuntLog.Log.EMPTY : HuntLog.get(this.minecraft.player);
		this.kinds.clear();
		for (HuntSpawns.Rule rule : HuntSpawns.rules()) {
			if (Departure.open(this.log, kind(rule.type()), 0)) {
				this.kinds.add(rule.type());
			}
		}
		int x = this.left + LIST + 14;
		if (this.letter) {
			this.seal(0, "thorncrown", new ThornLetterScreen(this, this.ledger));
			this.seal(1, "dawnmane", new DawnLetterScreen(this, this.ledger));
			this.seal(2, "rougeveil", new RougeLetterScreen(this, this.ledger));
		}
		this.down = this.addRenderableWidget(Button.builder(Component.literal("−"), b -> this.step(-1)).bounds(x, this.top + 40, 20, 20).build());
		this.up = this.addRenderableWidget(Button.builder(Component.literal("+"), b -> this.step(1)).bounds(this.left + WIDTH - 28, this.top + 40, 20, 20).build());
		this.go = this.addRenderableWidget(Button.builder(Component.translatable("gui.mistinn.ledger.go"), b -> this.depart())
			.bounds(this.left + WIDTH - 88, this.top + HEIGHT - 28, 80, 20).build());
		this.run = this.addRenderableWidget(Button.builder(this.run(), b -> this.chain(!this.chain))
			.bounds(this.left + WIDTH - 78, this.top + 3, 70, 15).tooltip(Tooltip.create(this.told())).build());
		this.addRenderableWidget(Button.builder(Component.translatable("gui.mistinn.writ"), b -> this.minecraft.gui.setScreen(new WritScreen(this.ledger, this.week)))
			.bounds(this.left + WIDTH - 152, this.top + 3, 70, 15).build());
		this.run.visible = !this.kinds.isEmpty();
		this.down.visible = !this.kinds.isEmpty();
		this.up.visible = !this.kinds.isEmpty();
		this.go.visible = !this.kinds.isEmpty();
		this.pick(Mth.clamp(this.picked, 0, Math.max(0, this.kinds.size() - 1)));
	}

	/** One of the letters that are folded into it, by what its beast is called. */
	private void seal(final int nth, final String kind, final LetterScreen letter) {
		this.addRenderableWidget(Button.builder(Component.empty(), b -> this.minecraft.gui.setScreen(letter))
			.bounds(this.sealed(nth), this.top + 3, SEAL, 15).tooltip(Tooltip.create(Component.translatable("gui.mistinn." + kind + ".title")))
			.createNarration(said -> letter.getTitle().copy()).build());
	}

	private int sealed(final int nth) {
		return this.left + WIDTH - 156 - (SEALS.length - nth) * (SEAL + 2);
	}

	/** Turns to the kind at this place in the list, at the highest level open. */
	public void pick(final int index) {
		this.picked = index;
		this.level = this.most();
		this.step(0);
	}

	/** What a run is, and the hunter's best on one. */
	private Component told() {
		RunRecord best = this.minecraft.player == null ? RunRecord.NONE : RunRecord.of(this.minecraft.player);
		MutableComponent all = Component.translatable("gui.mistinn.chain.told");
		return best.most() == 0 ? all : all.append("\n\n").append(best.told());
	}

	private Component run() {
		return Component.translatable(this.chain ? "gui.mistinn.chain.on" : "gui.mistinn.chain.off");
	}

	/** One beast, or a run of them. */
	public void chain(final boolean on) {
		this.chain = on;
		this.run.setMessage(this.run());
	}

	private int most() {
		return this.kinds.isEmpty() ? 0 : Frenzy.open(this.log, kind(this.kinds.get(this.picked)));
	}

	/** A level more or fewer, as far as is open. */
	public void step(final int by) {
		this.level = Mth.clamp(this.level + by, 0, this.most());
		this.down.active = this.level > 0;
		this.up.active = this.level < this.most();
		this.go.active = !this.kinds.isEmpty() && this.afforded();
	}

	public int level() {
		return this.level;
	}

	private boolean afforded() {
		return this.minecraft.player != null && (this.minecraft.player.isCreative()
			|| this.minecraft.player.getAttachedOrElse(MistinnAttachments.SALT, 0) >= Departure.fee(this.level, this.lodge));
	}

	private void depart() {
		ClientPlayNetworking.send(new Departure.AskPayload(this.ledger, kind(this.kinds.get(this.picked)), this.level, this.chain));
		this.onClose();
	}

	/** Whether all the marks of the kind picked are earned, so that a plaque may be cut. */
	private boolean marked() {
		return !this.kinds.isEmpty() && HuntMark.all(this.log.line(kind(this.kinds.get(this.picked))));
	}

	/** Asks for a plaque of the kind picked. */
	public void plaque() {
		ClientPlayNetworking.send(new HuntPlaque.AskPayload(this.ledger, kind(this.kinds.get(this.picked))));
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubled) {
		if (this.marked() && HuntMarks.under(this.left + WIDTH - 11 - HuntMarks.WIDTH, this.top + 25, event.x(), event.y()) != null) {
			this.plaque();
			return true;
		}
		int row = Mth.floor((event.y() - this.top - 24) / ROW);
		if (event.x() >= this.left + 6 && event.x() < this.left + 6 + LIST && row >= 0 && row < ROWS && this.first + row < this.kinds.size()) {
			this.pick(this.first + row);
			this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1.0F));
			return true;
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double across, final double along) {
		this.first = Mth.clamp(this.first - (int) Math.signum(along), 0, Math.max(0, this.kinds.size() - ROWS));
		return true;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		g.fill(this.left - 1, this.top - 1, this.left + WIDTH + 1, this.top + HEIGHT + 1, EDGE);
		g.fill(this.left, this.top, this.left + WIDTH, this.top + HEIGHT, PANEL);
		g.text(this.font, this.title, this.left + 8, this.top + 7, TITLE, false);
		g.fill(this.left + 6, this.top + 19, this.left + WIDTH - 6, this.top + 20, EDGE);
		g.fill(this.left + LIST + 8, this.top + 24, this.left + LIST + 9, this.top + HEIGHT - 6, EDGE);
		if (this.kinds.isEmpty()) {
			this.wrapped(g, Component.translatable("gui.mistinn.ledger.empty"), this.left + LIST + 14, this.top + 70, DIM);
		} else {
			this.list(g);
			this.page(g);
			HuntMark mark = HuntMarks.under(this.left + WIDTH - 11 - HuntMarks.WIDTH, this.top + 25, mouseX, mouseY);
			if (mark != null) {
				Component words = this.marked() ? Component.translatable("gui.mistinn.plaque.cut", HuntPlaque.SALT) : Component.translatable("gui.mistinn.mark." + mark.id());
				g.setTooltipForNextFrame(this.font, words, mouseX, mouseY);
			}
		}
		super.extractRenderState(g, mouseX, mouseY, a);
		for (int i = 0; this.letter && i < SEALS.length; i++) {
			g.blit(RenderPipelines.GUI_TEXTURED, Mistinn.id("textures/gui/" + SEALS[i] + ".png"), this.sealed(i) + 4, this.top + 4, 0.0F, 0.0F, 16, 12, 16, 12);
		}
	}

	private void list(final GuiGraphicsExtractor g) {
		for (int i = 0; i < ROWS && this.first + i < this.kinds.size(); i++) {
			EntityType<?> type = this.kinds.get(this.first + i);
			int y = this.top + 24 + i * ROW;
			if (this.first + i == this.picked) {
				g.fill(this.left + 6, y, this.left + 6 + LIST, y + ROW, PICKED);
			}
			String best = String.valueOf(this.log.line(kind(type)).frenzy());
			int room = LIST - 10 - this.font.width(best);
			String name = type.getDescription().getString();
			g.text(this.font, this.font.width(name) <= room ? name : this.font.plainSubstrByWidth(name, room - this.font.width("…")) + "…", this.left + 9, y + 3, TEXT, false);
			g.text(this.font, best, this.left + 3 + LIST - this.font.width(best), y + 3, best.equals("0") ? DIM : RED, false);
		}
	}

	private void page(final GuiGraphicsExtractor g) {
		EntityType<?> type = this.kinds.get(this.picked);
		int x = this.left + LIST + 14;
		g.text(this.font, type.getDescription(), x, this.top + 26, TITLE, false);
		if (this.marked()) {
			int strip = this.left + WIDTH - 11 - HuntMarks.WIDTH;
			g.fill(strip - 4, this.top + 22, strip + HuntMarks.WIDTH + 4, this.top + 28 + HuntMarks.SIZE, TITLE);
		}
		HuntMarks.row(g, this.log.line(kind(type)), this.left + WIDTH - 11 - HuntMarks.WIDTH, this.top + 25);
		Component chosen = this.level == 0 ? Component.translatable("gui.mistinn.ledger.plain") : Component.translatable("gui.mistinn.ledger.level", this.level);
		int middle = (x + this.left + WIDTH - 8) / 2;
		g.text(this.font, chosen, middle - this.font.width(chosen) / 2, this.top + 46, this.level == 0 ? TEXT : RED, false);
		int y = this.top + 66;
		if (this.level > 0) {
			y = this.wrapped(g, Component.translatable("gui.mistinn.ledger.stronger", Math.round(Frenzy.HEALTH * 100 * this.level), Math.round(Frenzy.POWER * 100 * this.level)), x, y, DIM);
		}
		for (int turn : TURNS) {
			if (this.level >= turn) {
				y = this.wrapped(g, Component.translatable("gui.mistinn.ledger.turn." + turn), x, y, TEXT);
			}
		}
		int foot = this.top + HEIGHT - 24;
		if (Rageheart.first(this.log.line(kind(type)), this.level)) {
			g.text(this.font, Component.translatable("gui.mistinn.ledger.first", Rageheart.SHARDS), x, foot - 36, TITLE, false);
		}
		if (this.level > 0) {
			g.text(this.font, Component.translatable("gui.mistinn.ledger.leaves"), x, foot - 21, DIM, false);
			ItemStack heart = new ItemStack(Rageheart.of(type).item(), Rageheart.hearts(this.level));
			ItemStack shard = new ItemStack(HuntItems.CORE_SHARD, Rageheart.shards(this.level));
			int at = this.left + WIDTH - 50;
			for (ItemStack stack : new ItemStack[] {heart, shard}) {
				g.item(stack, at, foot - 25);
				g.itemDecorations(this.font, stack, at, foot - 25);
				at += 22;
			}
		}
		g.text(this.font, Component.translatable("gui.mistinn.ledger.fee", Departure.fee(this.level, this.lodge)), x, foot + 2, this.afforded() ? TEXT : RED, false);
	}

	/** Words broken over as many lines as they need; where the next ones go. */
	private int wrapped(final GuiGraphicsExtractor g, final Component words, final int x, final int y, final int colour) {
		int at = y;
		for (FormattedCharSequence line : this.font.split(words, PAGE)) {
			g.text(this.font, line, x, at, colour, false);
			at += 10;
		}
		return at + 1;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
