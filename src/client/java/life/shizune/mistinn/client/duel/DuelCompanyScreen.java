package life.shizune.mistinn.client.duel;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import life.shizune.mistinn.client.comrade.ComradeAnswers;
import life.shizune.mistinn.client.comrade.ComradeStore;
import life.shizune.mistinn.comrade.Comrade;
import life.shizune.mistinn.comrade.ComradeArm;
import life.shizune.mistinn.comrade.ComradeMove;
import life.shizune.mistinn.comrade.ComradeParty;
import life.shizune.mistinn.comrade.ComradeSong;
import life.shizune.mistinn.comrade.ComradeWho;
import life.shizune.mistinn.registry.DragonEntities;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 同行: who comes along, the last page before the one fight that others may be asked to. The three of them stand side by side, one
 * who is not asked in the dark; under each are the arms they know, what they bring framed in gold and numbered in the order
 * they reach for it. Whatever is given them they show the use of there and then. Up and down go between them and their arms,
 * left and right along, Enter asks or gives and takes back again, R asks nobody, Tab begins, Esc goes back.
 */
public final class DuelCompanyScreen extends Screen {
	private static final int GOLD = 0xE0AF63;
	private static final int PAPER = 0xECE3D2;
	private static final int ASH = 0xB8B0A0;
	private static final int FADED = 0x8E887C;
	private static final int LIST_X = 26;
	private static final int TOP = 60;
	private static final int CELL = 20;
	private static final int PITCH = 22;
	private static final int ROWS = 2;
	private static final int GAP = 6;
	private static final float TALL = 2.15F;
	/** Which way each of them is turned, how far they look round from there, and how far past the edge of their own place what they swing may be seen. */
	private static final float[] TURNED = {24.0F, -24.0F, -52.0F};
	private static final float[] LOOKS = {0.0F, 0.0F, 34.0F};
	private static final int PAST = 34;
	private static final ComradeWho[] ALL = ComradeWho.values();

	private final DuelSelectScreen list;
	private final ComradeStore store = ComradeStore.get();
	private final ComradeAnswers answers = new ComradeAnswers();
	private final Map<ComradeWho, Comrade> bodies = new EnumMap<>(ComradeWho.class);
	private final float[] lit = new float[ALL.length];
	private final long opened = System.nanoTime();
	private long looked = System.nanoTime();
	private int ticks;
	/** The one the page is on, and which of their arms, or -1 for themselves. */
	private int who;
	private int arm = -1;
	/** When somebody was last asked for more than they can carry. */
	private long refused;

	public DuelCompanyScreen(final DuelSelectScreen list) {
		super(DuelSteps.name(DuelSteps.COMPANY));
		this.list = list;
		for (ComradeWho each : ALL) {
			this.lit[each.ordinal()] = this.store.asks(each) ? 1.0F : 0.0F;
		}
	}

	/** Everything this one knows the use of, in the order it is always laid out in: the horn they all know last. */
	public static List<ComradeArm> known(final ComradeWho who) {
		return Stream.of(ComradeArm.values()).filter(who::knows).sorted(Comparator.comparing(each -> each == ComradeArm.HORN)).toList();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void removed() {
		this.store.save();
	}

	@Override
	public void tick() {
		this.ticks++;
		for (Comrade each : this.bodies.values()) {
			each.tickCount = this.ticks;
			ComradeMove move = each.move();
			if (move != null && each.level().getGameTime() - each.moveStart() >= move.length) {
				each.shown(null);
			}
		}
	}

	private static void play(final SoundEvent sound, final float pitch) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.8F));
	}

	// ── Choosing ─────────────────────────────────────────────────

	private void go(final int to) {
		if (this.minecraft != null && to != DuelSteps.COMPANY) {
			play(MistinnSounds.DUEL_MOVE, 0.8F);
			this.minecraft.gui.setScreen(DuelSteps.page(this.list, to));
		}
	}

	private void on() {
		if (this.minecraft != null) {
			this.minecraft.gui.setScreen(this.list);
			this.list.begin();
		}
	}

	/** Goes to somebody, or to one of their arms. */
	private void point(final int whom, final int which) {
		int to = Math.floorMod(whom, ALL.length);
		int at = Mth.clamp(which, -1, known(ALL[to]).size() - 1);
		if (to != this.who || at != this.arm) {
			this.who = to;
			this.arm = at;
			play(MistinnSounds.DUEL_MOVE, at < 0 ? 1.0F : 1.2F);
		}
	}

	/** Asks whoever the page is on, or no longer; or gives them what it is on, or takes it back. */
	private void take() {
		ComradeWho one = ALL[this.who];
		boolean came = this.store.asks(one);
		List<ComradeArm> had = List.copyOf(this.store.arms(one));
		if (this.arm < 0) {
			this.store.ask(one, !this.store.asks(one));
		} else if (!this.store.take(one, known(one).get(this.arm))) {
			this.refused = System.nanoTime();
			play(MistinnSounds.DUEL_MOVE, 0.6F);
			return;
		}
		this.refused = 0L;
		boolean comes = this.store.asks(one);
		this.answers.changed(one, came, comes, had, this.store.arms(one));
		play(MistinnSounds.DUEL_PICK, comes ? 1.3F : 0.8F);
		this.dresses(one, comes ? this.arm < 0 ? this.store.arms(one).getFirst() : known(one).get(this.arm) : null);
	}

	/** Puts in their hands what they bring now, and has them show what they do with this. */
	private void dresses(final ComradeWho one, final @Nullable ComradeArm shows) {
		Comrade body = this.body(one);
		if (body == null) {
			return;
		}
		List<ComradeArm> brings = this.store.arms(one);
		boolean has = shows != null && brings.contains(shows);
		// what they are showing is in their hands while they do
		body.comes(one, has ? Stream.concat(Stream.of(shows), brings.stream().filter(each -> each != shows)).toList() : brings, null);
		body.shown(has ? Stream.of(ComradeMove.values()).filter(each -> each.kind == ComradeMove.Kind.BLOW && each.fits(one, shows)).findFirst().orElse(null) : null);
	}

	private @Nullable Comrade body(final ComradeWho one) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			return null;
		}
		return this.bodies.computeIfAbsent(one, each -> {
			Comrade made = DragonEntities.COMRADE.create(mc.level, EntitySpawnReason.COMMAND);
			// never in the world, so nobody else has given it one
			made.setId(-3412 - each.ordinal());
			made.comes(each, this.store.arms(each), null);
			return made;
		});
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		int key = event.key();
		int columns = this.columns();
		int most = known(ALL[this.who]).size();
		if (key == InputConstants.KEY_TAB) {
			// before the game takes it to move between buttons
			this.on();
		} else if (key == InputConstants.KEY_ESCAPE) {
			this.go(DuelSteps.GEAR);
		} else if (key == InputConstants.KEY_R) {
			this.store.clear();
			for (ComradeWho each : ALL) {
				this.dresses(each, null);
			}
			play(MistinnSounds.DUEL_PICK, 0.8F);
		} else if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_A) {
			if (this.arm > 0) {
				this.point(this.who, this.arm - 1);
			} else {
				int before = Math.floorMod(this.who - 1, ALL.length);
				this.point(before, this.arm < 0 ? -1 : known(ALL[before]).size() - 1);
			}
		} else if (key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_D) {
			if (this.arm >= 0 && this.arm < most - 1) {
				this.point(this.who, this.arm + 1);
			} else {
				this.point(this.who + 1, this.arm < 0 ? -1 : 0);
			}
		} else if (key == InputConstants.KEY_UP || key == InputConstants.KEY_W) {
			this.point(this.who, this.arm >= columns ? this.arm - columns : -1);
		} else if (key == InputConstants.KEY_DOWN || key == InputConstants.KEY_S) {
			this.point(this.who, this.arm < 0 ? 0 : this.arm + columns < most || this.arm / columns < (most - 1) / columns ? this.arm + columns : this.arm);
		} else if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER || key == InputConstants.KEY_SPACE) {
			this.take();
		} else {
			return super.keyPressed(event);
		}
		return true;
	}

	// ── Where things lie ─────────────────────────────────────────

	/** How wide each of them has it, and where each begins. */
	private int wide() {
		return (this.width - LIST_X - DuelSteps.WIDE - 24 - 2 * GAP) / ALL.length;
	}

	private int left(final int index) {
		return LIST_X + index * (this.wide() + GAP);
	}

	private int columns() {
		return Mth.clamp((this.wide() + PITCH - CELL) / PITCH, 1, 7);
	}

	/** Where what is said of the piece the page is on begins, and the arms over it. */
	private int wordsTop() {
		return this.height - 44;
	}

	/** And how much room there is for them on a page so wide. */
	public static int room(final int width) {
		return width - 14 - DuelSteps.WIDE - 10 - LIST_X;
	}

	private int armsTop() {
		return this.wordsTop() - 6 - ROWS * PITCH;
	}

	private int armX(final int whom, final int which) {
		int count = Math.min(this.columns(), known(ALL[whom]).size());
		return this.left(whom) + (this.wide() - count * PITCH + PITCH - CELL) / 2 + which % this.columns() * PITCH;
	}

	private int armY(final int which) {
		return this.armsTop() + which / this.columns() * PITCH;
	}

	private int stepsTop() {
		return this.height - 8 - DuelSteps.tall(DuelSteps.COMPANY + 1);
	}

	/** Where the middle of a step's row is, for a pointer sent there. */
	public double[] stepCentre(final int step) {
		return DuelSteps.centre(this.width - 14, this.stepsTop(), step);
	}

	/** And where the middle of one of their arms is, or of themselves for -1. */
	public double[] centre(final ComradeWho whom, final int which) {
		int index = whom.ordinal();
		return which < 0 ? new double[] {this.left(index) + this.wide() / 2.0, (TOP + this.armsTop()) / 2.0}
			: new double[] {this.armX(index, which) + CELL / 2.0, this.armY(which) + CELL / 2.0};
	}

	/** Who is under a point, and which of their arms: null for nobody. */
	private int @Nullable [] at(final double x, final double y) {
		for (int i = 0; i < ALL.length; i++) {
			if (x < this.left(i) || x >= this.left(i) + this.wide() || y < TOP || y >= this.wordsTop()) {
				continue;
			}
			if (y < this.armsTop() - 2) {
				return new int[] {i, -1};
			}
			for (int j = 0; j < known(ALL[i]).size(); j++) {
				if (x >= this.armX(i, j) && x < this.armX(i, j) + CELL && y >= this.armY(j) && y < this.armY(j) + CELL) {
					return new int[] {i, j};
				}
			}
		}
		return null;
	}

	@Override
	public void mouseMoved(final double x, final double y) {
		int[] at = this.at(x, y);
		if (at != null) {
			this.point(at[0], at[1]);
		}
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
			return super.mouseClicked(event, doubleClick);
		}
		int[] at = this.at(event.x(), event.y());
		int step = DuelSteps.at(DuelSteps.COMPANY + 1, this.width - 14, this.stepsTop(), event.x(), event.y());
		if (at != null) {
			this.who = at[0];
			this.arm = at[1];
			this.take();
		} else if (step == DuelSteps.ON) {
			this.on();
		} else if (step >= 0) {
			this.go(step);
		} else {
			return super.mouseClicked(event, doubleClick);
		}
		return true;
	}

	// ── The picture ──────────────────────────────────────────────

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		g.fill(0, 0, this.width, this.height, 0xFF07090D);
		g.fillGradient(0, 0, this.width, this.height / 3, 0x90000000, 0x00000000);
		g.fillGradient(0, this.height * 2 / 3, this.width, this.height, 0x00000000, 0xB0000000);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		long now = System.nanoTime();
		float in = ease(Mth.clamp((now - this.opened) / 0.35E9F, 0.0F, 1.0F));
		float step = (now - this.looked) / 0.3E9F;
		this.looked = now;
		for (int i = 0; i < ALL.length; i++) {
			this.lit[i] = Mth.clamp(this.lit[i] + (this.store.asks(ALL[i]) ? step : -step), 0.0F, 1.0F);
			this.place(g, i, in);
			this.arms(g, i, in);
		}
		for (int i = 0; i < ALL.length; i++) {
			this.stands(g, i, in, a);
		}
		for (int i = 0; i < ALL.length; i++) {
			this.named(g, i, in);
		}
		this.heading(g, in);
		this.words(g, in, now);
		int right = this.width - 14;
		DuelSteps.fitted(g, this.font, Component.translatable("duel.mistinn.company.hint"), LIST_X, this.height - 20, right - DuelSteps.WIDE - 10 - LIST_X, alpha(in * 0.8F) | FADED, false);
		DuelSteps.draw(g, this.font, DuelSteps.COMPANY + 1, right, this.stepsTop(), DuelSteps.COMPANY,
			DuelSteps.at(DuelSteps.COMPANY + 1, right, this.stepsTop(), mouseX, mouseY), Component.translatable("duel.mistinn.loadout.fight"), in);
	}

	private void heading(final GuiGraphicsExtractor g, final float in) {
		int x = LIST_X - Math.round((1.0F - in) * 14.0F);
		g.pose().pushMatrix();
		g.pose().translate(x, 20.0F);
		g.pose().scale(2.0F, 2.0F);
		g.text(this.font, this.title, 0, 0, alpha(in) | PAPER, true);
		g.pose().popMatrix();
		g.fill(LIST_X, 41, LIST_X + Math.round((this.font.width(this.title) * 2 + 30) * in), 42, alpha(in) | GOLD);
		int size = this.store.size();
		Component under = size == 0 ? Component.translatable("duel.mistinn.company.subtitle")
			: Component.translatable("duel.mistinn.company.tougher", size, String.format(Locale.ROOT, "%.2f", ComradeParty.tougher(size)));
		DuelSteps.fitted(g, this.font, under, LIST_X, 46, this.width - 22 - LIST_X, alpha(in) | (size == 0 ? FADED : ASH), false);
	}

	/** Where one of them stands on the page, and the line of light for them to stand on. */
	private void place(final GuiGraphicsExtractor g, final int index, final float in) {
		int left = this.left(index);
		int right = left + this.wide();
		int floor = this.armsTop() - 8;
		float shown = ease(this.lit[index]);
		boolean on = index == this.who;
		g.fill(left, TOP, right, floor, alpha(in * (on ? 0.62F : 0.36F)) | (on ? 0x1A1610 : 0x101418));
		g.fillGradient(left, TOP + 14, right, floor, GOLD, alpha(in * shown * 0.16F) | GOLD);
		g.fill(left, floor, right, floor + 1, alpha(in * (0.2F + 0.7F * shown)) | (shown > 0.0F ? GOLD : FADED));
		if (on && this.arm < 0) {
			g.fill(left, TOP, right, TOP + 1, alpha(in) | GOLD);
		}
	}

	/** Over it all, for a horn held up is not to hide whose it is. */
	private void named(final GuiGraphicsExtractor g, final int index, final float in) {
		ComradeWho one = ALL[index];
		int left = this.left(index);
		int right = left + this.wide();
		g.fill(left, TOP + 1, right, TOP + 14, alpha(in * 0.6F) | 0x07090D);
		Component name = Component.translatable("comrade.mistinn." + one.id);
		g.text(this.font, name, left + 5, TOP + 4, alpha(in) | (this.store.asks(one) ? PAPER : FADED), true);
		Component comes = Component.translatable(this.store.asks(one) ? "duel.mistinn.company.asked" : "duel.mistinn.company.unasked");
		int room = this.wide() - this.font.width(name) - 16;
		int wide = Math.min(room, this.font.width(comes));
		DuelSteps.fitted(g, this.font, comes, right - 5 - wide, TOP + 4, wide, alpha(in * 0.9F) | (this.store.asks(one) ? GOLD : FADED), false);
	}

	/** And themselves, in the dark for as long as they are not asked. */
	private void stands(final GuiGraphicsExtractor g, final int index, final float in, final float partial) {
		int left = this.left(index);
		int right = left + this.wide();
		int floor = this.armsTop() - 8;
		float shown = ease(this.lit[index]);
		Comrade body = this.body(ALL[index]);
		if (body == null) {
			return;
		}
		EntityRenderer<? super Comrade, ?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body);
		EntityRenderState state = renderer.createRenderState(body, partial);
		state.shadowPieces.clear();
		state.outlineColor = 0;
		if (state instanceof LivingEntityRenderState living) {
			living.bodyRot = 180.0F + TURNED[index];
			living.yRot = LOOKS[index];
			living.xRot = 0.0F;
		}
		float scale = Math.min((floor - TOP - 18) / TALL, this.wide() * 0.5F);
		Quaternionf upright = new Quaternionf().rotateZ(Mth.PI);
		Quaternionf tilt = new Quaternionf().rotateX(-4.0F * Mth.DEG_TO_RAD);
		upright.mul(tilt);
		int tall = Math.round(TALL * scale);
		g.entity(state, scale, new Vector3f(0.0F, TALL / 2.0F, 0.0F), upright, tilt, left - PAST, floor - tall - PAST, right + PAST, floor + PAST);
		g.fill(left + 1, TOP + 14, right - 1, floor, alpha(in * 0.62F * (1.0F - shown)) | 0x07090D);
	}

	/** Under them, what they know the use of; what they bring in gold, numbered where there is more than one of it. */
	private void arms(final GuiGraphicsExtractor g, final int index, final float in) {
		ComradeWho one = ALL[index];
		List<ComradeArm> all = known(one);
		List<ComradeArm> brings = this.store.arms(one);
		boolean asked = this.store.asks(one);
		for (int i = 0; i < all.size(); i++) {
			int x = this.armX(index, i);
			int y = this.armY(i);
			boolean on = index == this.who && i == this.arm;
			int order = asked ? brings.indexOf(all.get(i)) : -1;
			g.fill(x, y, x + CELL, y + CELL, alpha(in * (on ? 0.9F : 0.5F)) | (on ? 0x2A2418 : 0x101418));
			g.item(new ItemStack(all.get(i) == ComradeArm.SHIELD ? Items.SHIELD : all.get(i).item()), x + 2, y + 2);
			if (order < 0) {
				g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, alpha(in * (on ? 0.2F : 0.5F)) | 0x07090D);
			}
			if (order >= 0 || on) {
				frame(g, x, y, alpha(in * (order >= 0 ? 1.0F : 0.8F)) | (order >= 0 ? GOLD : PAPER));
			}
			if (order >= 0 && one.most > 1) {
				g.text(this.font, Component.literal(Integer.toString(order + 1)), x + CELL - 7, y + CELL - 9, alpha(in) | GOLD, true);
			}
		}
	}

	/** The two lines under it all: whoever the page is on, or what they do with the piece it is on. */
	private void words(final GuiGraphicsExtractor g, final float in, final long now) {
		ComradeWho one = ALL[this.who];
		int room = room(this.width);
		int y = this.wordsTop();
		Component said = now - this.refused < 2.0E9 ? null : this.answers.said(one, now);
		if (said != null) {
			// they answer for themselves, over what is said of them
			List<FormattedCharSequence> rows = this.font.split(said, room);
			for (int i = 0; i < rows.size(); i++) {
				g.text(this.font, rows.get(i), LIST_X, y + i * 11, alpha(in) | PAPER, true);
			}
			return;
		}
		Component head = Component.translatable("comrade.mistinn." + one.id);
		Component under = Component.translatable("duel.mistinn.company." + one.id);
		if (this.arm >= 0) {
			ComradeArm which = known(one).get(this.arm);
			head = new ItemStack(which.item()).getHoverName();
			if (which == ComradeArm.SHIELD) {
				head = Component.translatable("duel.mistinn.company.with", head, new ItemStack(Items.SHIELD).getHoverName());
			}
			under = which == ComradeArm.HORN ? Component.translatable("duel.mistinn.company.songs", songs(one)) : Component.translatable("duel.mistinn.company.arm." + which.id);
		}
		boolean full = now - this.refused < 2.0E9;
		DuelSteps.fitted(g, this.font, head, LIST_X, y, room, alpha(in) | PAPER, true);
		DuelSteps.fitted(g, this.font, full ? Component.translatable("duel.mistinn.company.most") : under, LIST_X, y + 11, room, alpha(in * 0.9F) | (full ? GOLD : FADED), false);
	}

	private static Component songs(final ComradeWho one) {
		MutableComponent all = Component.empty();
		for (ComradeSong each : ComradeSong.values()) {
			if (each.knows(one)) {
				if (!all.getSiblings().isEmpty()) {
					all.append(Component.translatable("duel.mistinn.company.and"));
				}
				all.append(Component.translatable("song.mistinn." + each.id));
			}
		}
		return all;
	}

	private static void frame(final GuiGraphicsExtractor g, final int x, final int y, final int colour) {
		g.fill(x, y, x + CELL, y + 1, colour);
		g.fill(x, y + CELL - 1, x + CELL, y + CELL, colour);
		g.fill(x, y + 1, x + 1, y + CELL - 1, colour);
		g.fill(x + CELL - 1, y + 1, x + CELL, y + CELL - 1, colour);
	}

	private static float ease(final float t) {
		float u = 1.0F - t;
		return 1.0F - u * u * u;
	}

	private static int alpha(final float a) {
		return Mth.clamp(Math.round(a * 255.0F), 4, 255) << 24;
	}
}
