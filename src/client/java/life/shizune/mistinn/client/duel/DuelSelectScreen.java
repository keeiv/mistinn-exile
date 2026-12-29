package life.shizune.mistinn.client.duel;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.dragon.DragonPortrait;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelLevel;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.living.Embodied;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 正面交鋒的清單: who to meet head on. The list is on the left; on the right the one chosen stands in its pose, its
 * emblem turning slowly behind it in its own light, embers rising past. Up and down (or the pointer) choose, left
 * and right say how hard (試手, 切磋, 夢魘), Enter begins, Tab goes on to what is carried ({@link DuelLoadoutScreen}),
 * Esc opens the game's own menu.
 */
public class DuelSelectScreen extends Screen {
	private static final int GOLD = 0xE0AF63;
	private static final int PAPER = 0xECE3D2;
	private static final int ASH = 0xB8B0A0;
	private static final int FADED = 0x8E887C;
	private static final int ROW_H = 30;
	private static final int LIST_X = 26;
	private static final int LIST_TOP = 62;
	/** Ticks the picture takes to go dark once a fight is picked, before it is asked for. */
	private static final int LEAVE = 12;
	/** Ticks to wait for the fight before giving the list back. */
	private static final int PATIENCE = DuelService.ARRIVE_TICKS + DuelService.LEAD + 20;
	private static final int EMBERS = 34;
	private static final int LEVEL_GAP = 14;
	/** The level last chosen: the list comes back to it after a fight. */
	private static DuelLevel remembered = DuelLevel.SPAR;

	/** The one metal of each emblem, lit: the colour of its light and its embers. */
	private static final Map<Duel, Integer> METAL = new EnumMap<>(Duel.class);

	static {
		METAL.put(Duel.SNUFFER, 0xE8B45A);
		METAL.put(Duel.SUNKEN_BELL, 0x7FCDB0);
		METAL.put(Duel.RUST_WHEEL, 0xD27A45);
		METAL.put(Duel.RUST_APOSTLE, 0xCFD6E6);
		METAL.put(Duel.WHITE_DRAGON, 0x6FBEFF);
	}

	private final long opened = System.nanoTime();
	private int selected;
	/** The first row shown: the list scrolls when it is longer than the page. */
	private int top;
	private long chosenAt = System.nanoTime();
	private DuelLevel level = remembered;
	private long levelAt = System.nanoTime();
	private int ticks;
	/** Ticks since a fight was picked, or -1. */
	private int leaving = -1;
	private @Nullable LivingEntity model;
	private @Nullable Duel modelOf;

	/** The list, opened on {@code first}, or at its head. */
	public DuelSelectScreen(final @Nullable Duel first) {
		super(Component.translatable("duel.mistinn.title"));
		this.selected = first != null ? first.ordinal() : 0;
	}

	@Override
	public boolean isPauseScreen() {
		// the fight is asked of the world, which must be running to answer
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void removed() {
		DuelStage.portrait(null, null);
	}

	@Override
	public void tick() {
		this.ticks++;
		DragonPortrait.tick(this.model);
		if (this.leaving >= 0) {
			this.leaving++;
			if (this.leaving == LEAVE) {
				// what is carried is told first: the kit is laid out as the fight is picked
				DuelSteps.tells(this.duel());
				ClientPlayNetworking.send(new DuelService.PickPayload(this.duel().ordinal(), this.level().ordinal()));
			} else if (this.leaving > LEAVE + PATIENCE) {
				this.leaving = -1;
			}
		}
	}

	/** The fight the list is on. */
	public Duel duel() {
		return Duel.all().get(Mth.clamp(this.selected, 0, Duel.all().size() - 1));
	}

	private static int metal(final Duel duel) {
		return duel.stage != null ? duel.stage.metal : METAL.getOrDefault(duel, GOLD);
	}

	private float seconds() {
		return (System.nanoTime() - this.opened) / 1.0E9F;
	}

	// ── Choosing ─────────────────────────────────────────────────

	private void choose(final int index) {
		int to = Math.floorMod(index, Duel.all().size());
		if (to != this.selected && this.leaving < 0) {
			this.selected = to;
			// the row chosen is always on the page
			this.top = Mth.clamp(this.top, to - this.rows() + 1, to);
			this.chosenAt = System.nanoTime();
			play(MistinnSounds.DUEL_MOVE, 1.0F);
		}
	}

	/** Whether a fight has been picked and the list is on its way out. */
	public boolean leaving() {
		return this.leaving >= 0;
	}

	/** Picks the fight the list is on. */
	void begin() {
		if (this.leaving < 0 && !this.open(this.level(), this.duel())) {
			// 歷戰 before 3412 knows the hunter: the line under the levels says what it waits for
			play(MistinnSounds.DUEL_MOVE, 0.6F);
		} else if (this.leaving < 0) {
			this.leaving = 0;
			play(MistinnSounds.DUEL_PICK, 1.0F);
		}
	}

	private static void play(final SoundEvent sound, final float pitch) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.8F));
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		int key = event.key();
		if (key == InputConstants.KEY_TAB) {
			// before the game takes it to move between buttons
			this.loadout(DuelSteps.WEAPONS);
		} else if (key == InputConstants.KEY_UP || key == InputConstants.KEY_W) {
			this.choose(this.selected - 1);
		} else if (key == InputConstants.KEY_DOWN || key == InputConstants.KEY_S) {
			this.choose(this.selected + 1);
		} else if (key == InputConstants.KEY_PAGEUP || key == InputConstants.KEY_Q) {
			this.choose(Duel.kind(this.selected, -1));
		} else if (key == InputConstants.KEY_PAGEDOWN || key == InputConstants.KEY_E) {
			this.choose(Duel.kind(this.selected, 1));
		} else if (key == InputConstants.KEY_HOME) {
			this.choose(0);
		} else if (key == InputConstants.KEY_END) {
			this.choose(Duel.all().size() - 1);
		} else if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_A) {
			this.harder(-1);
		} else if (key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_D) {
			this.harder(1);
		} else if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER || key == InputConstants.KEY_SPACE) {
			this.begin();
		} else if (key == InputConstants.KEY_ESCAPE) {
			if (this.leaving < 0 && this.minecraft != null) {
				// back to the village: the board is still there
				this.minecraft.gui.setScreen(null);
			}
		} else {
			return super.keyPressed(event);
		}
		return true;
	}

	/** Goes on to a page of what is carried; the list is come back to as it was left. */
	private void loadout(final int step) {
		if (this.leaving < 0 && this.minecraft != null) {
			play(MistinnSounds.DUEL_MOVE, 1.2F);
			this.minecraft.gui.setScreen(DuelSteps.page(this, step));
		}
	}

	/** Where the middle of a step's row at the top right is, for a pointer sent there: 1 the weapons, 2 what is worn. */
	public double[] stepCentre(final int step) {
		return DuelSteps.centre(this.width - 14, 6, step);
	}

	/** Which of the steps at the top right is under a point; see {@link DuelSteps#at}. */
	private int stepAt(final double x, final double y) {
		return DuelSteps.at(DuelSteps.count(this.duel()), this.width - 14, 6, x, y);
	}

	/** The row under a point, or -1. */
	private int rowAt(final double x, final double y) {
		if (x < LIST_X - 6 || x > LIST_X + this.listWidth()) {
			return -1;
		}
		int row = (int) Math.floor((y - LIST_TOP) / ROW_H);
		return y >= LIST_TOP && row < this.rows() && this.top + row < Duel.all().size() ? this.top + row : -1;
	}

	/** How many rows the page has room for, above the levels and what they mean. */
	private int rows() {
		return Mth.clamp((this.height - LIST_TOP - 74) / ROW_H, 3, Duel.all().size());
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double across, final double down) {
		this.choose(this.selected - (int) Math.signum(down));
		return true;
	}

	private int listWidth() {
		return Math.min(168, this.width * 2 / 5 - LIST_X - 12); // (room for the marks at its edge)
	}

	@Override
	public void mouseMoved(final double x, final double y) {
		int row = this.rowAt(x, y);
		if (row >= 0) {
			this.choose(row);
		}
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		int row = this.rowAt(event.x(), event.y());
		if (row >= 0 && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			this.choose(row);
			this.begin();
			return true;
		}
		int step = this.stepAt(event.x(), event.y());
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && step > DuelSteps.FOE) {
			this.loadout(step == DuelSteps.ON ? DuelSteps.WEAPONS : step);
			return true;
		}
		DuelLevel pointed = this.levelAt(event.x(), event.y());
		if (pointed != null && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			this.level(pointed);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	// ── How hard ─────────────────────────────────────────────────

	/** How hard the fight the list is on would be fought: the level chosen, or the lowest that fight allows. */
	public DuelLevel level() {
		return this.level.fit(this.duel());
	}

	/** Whether a level can be chosen for this fight by this hunter: allowed by the fight, and earned. */
	private boolean open(final DuelLevel each, final Duel duel) {
		return each.allows(duel) && (this.minecraft == null || this.minecraft.player == null || each.earned(this.minecraft.player, duel));
	}

	private void harder(final int by) {
		this.level(DuelLevel.values()[Mth.clamp(this.level().ordinal() + by, 0, DuelLevel.values().length - 1)]);
	}

	/** Chooses a level, if the fight the list is on allows it. */
	public void level(final DuelLevel to) {
		if (this.leaving >= 0 || to == this.level() && to == this.level) {
			return;
		}
		if (!to.allows(this.duel())) {
			play(MistinnSounds.DUEL_MOVE, 0.6F);
			return;
		}
		this.level = to;
		remembered = to;
		this.levelAt = System.nanoTime();
		play(MistinnSounds.DUEL_MOVE, 1.2F);
	}

	private static Component name(final DuelLevel level) {
		return Component.translatable("duel.mistinn.level." + level.id);
	}

	private int levelsTop() {
		return LIST_TOP + this.rows() * ROW_H + 4;
	}

	/** The left edge of a level's name in the row under the list. */
	private int levelX(final int index) {
		return LIST_X + Math.round(this.levelsWide(index) * this.levelScale());
	}

	/** How wide the first so many names are at their own size, with the gap after each. */
	private int levelsWide(final int count) {
		int wide = 0;
		for (int i = 0; i < count; i++) {
			wide += this.font.width(name(DuelLevel.values()[i])) + LEVEL_GAP;
		}
		return wide;
	}

	/** Names too long for the list's width are all drawn smaller together, clear of the telling beside them. */
	private float levelScale() {
		return Math.min(1.0F, this.listWidth() / (float) (this.levelsWide(DuelLevel.values().length) - LEVEL_GAP));
	}

	private int levelWide(final DuelLevel level) {
		return Math.round(this.font.width(name(level)) * this.levelScale());
	}

	/** The level whose name is under a point, or null. */
	private @Nullable DuelLevel levelAt(final double x, final double y) {
		int top = this.levelsTop();
		if (y < top - 3 || y > top + 12) {
			return null;
		}
		for (DuelLevel each : DuelLevel.values()) {
			int left = this.levelX(each.ordinal());
			if (x >= left - 4 && x <= left + this.levelWide(each) + 4) {
				return each;
			}
		}
		return null;
	}

	/** Under the list: the three levels, the one chosen lit and one the fight does not allow struck through, and what the choice means. */
	private void levels(final GuiGraphicsExtractor g, final float in) {
		Duel duel = this.duel();
		DuelLevel chosen = this.level();
		int y = this.levelsTop();
		float mine = in * ease(Mth.clamp((this.seconds() - 0.12F - this.rows() * 0.07F) / 0.35F, 0.0F, 1.0F));
		for (DuelLevel each : DuelLevel.values()) {
			Component name = name(each);
			int x = this.levelX(each.ordinal());
			int wide = this.levelWide(each);
			if (!this.open(each, duel)) {
				DuelSteps.fitted(g, this.font, name, x, y, wide, alpha(mine * 0.45F) | FADED, false);
				g.fill(x - 1, y + 4, x + wide + 1, y + 5, alpha(mine * 0.6F) | FADED);
			} else if (each == chosen) {
				float lit = ease(Mth.clamp((System.nanoTime() - this.levelAt) / 0.18E9F, 0.0F, 1.0F));
				DuelSteps.fitted(g, this.font, name, x, y, wide, alpha(mine) | PAPER, true);
				g.fill(x, y + 10, x + Math.round(wide * lit), y + 11, alpha(mine) | metal(duel));
			} else {
				DuelSteps.fitted(g, this.font, name, x, y, wide, alpha(mine * 0.7F) | ASH, false);
			}
		}
		// a fight asked for below what it allows says so, and is fought at the lowest it does
		boolean barred = !this.open(this.level, duel);
		// 歷戰 asked for before 3412 knows the hunter well enough says what it waits for
		String why = this.level.allows(duel) ? "duel.mistinn.level." + this.level.id + ".locked" : "duel.mistinn.level.barred";
		Component under = Component.translatable(barred ? why : "duel.mistinn.level." + chosen.id + ".under");
		int line = y + 15;
		for (FormattedCharSequence row : this.font.split(under, this.listWidth() + 6)) {
			g.text(this.font, row, LIST_X, line, alpha(mine * 0.85F) | (barred ? metal(duel) : FADED), false);
			line += 10;
		}
	}

	// ── The picture ──────────────────────────────────────────────

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		// a dark of its own: nothing of the quay or the HUD behind it
		g.fill(0, 0, this.width, this.height, 0xFF07090D);
		g.fillGradient(0, 0, this.width, this.height / 3, 0x90000000, 0x00000000);
		g.fillGradient(0, this.height * 2 / 3, this.width, this.height, 0x00000000, 0xB0000000);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		float t = this.seconds();
		float in = ease(Mth.clamp(t / 0.45F, 0.0F, 1.0F));
		Duel duel = this.duel();
		float turned = ease(Mth.clamp((System.nanoTime() - this.chosenAt) / 0.32E9F, 0.0F, 1.0F));
		this.stage(g, duel, t, in, turned, a);
		this.heading(g, in);
		this.list(g, in);
		this.levels(g, in);
		this.words(g, duel, turned);
		Component hint = Component.translatable("duel.mistinn.hint");
		DuelSteps.fitted(g, this.font, hint, LIST_X, this.height - 20, this.width - LIST_X - 26 - this.font.width(Component.translatable("duel.mistinn.begin")), alpha(in * 0.8F) | FADED, false);
		DuelSteps.draw(g, this.font, DuelSteps.count(this.duel()), this.width - 14, 6, DuelSteps.FOE, this.stepAt(mouseX, mouseY), Component.translatable("duel.mistinn.loadout.next"), in);
		if (this.leaving >= 0) {
			float gone = Mth.clamp((this.leaving + a) / LEAVE, 0.0F, 1.0F);
			g.fill(0, 0, this.width, this.height, alpha(gone));
		}
	}

	private void heading(final GuiGraphicsExtractor g, final float in) {
		int x = LIST_X - Math.round((1.0F - in) * 14.0F);
		g.pose().pushMatrix();
		g.pose().translate(x, 20.0F);
		g.pose().scale(2.0F, 2.0F);
		g.text(this.font, this.title, 0, 0, alpha(in) | PAPER, true);
		g.pose().popMatrix();
		int wide = this.font.width(this.title) * 2;
		g.fill(LIST_X, 41, LIST_X + Math.round((wide + 30) * in), 42, alpha(in) | GOLD);
		DuelSteps.fitted(g, this.font, Component.translatable("duel.mistinn.subtitle"), LIST_X, 46, this.width - 22 - DuelSteps.WIDE - LIST_X, alpha(in) | FADED, false);
	}

	private void list(final GuiGraphicsExtractor g, final float in) {
		int wide = this.listWidth();
		java.util.List<Duel> all = Duel.all();
		int last = Math.min(all.size(), this.top + this.rows());
		for (int i = this.top; i < last; i++) {
			Duel each = all.get(i);
			int shown = i - this.top;
			// the rows come in one after another
			float mine = ease(Mth.clamp((this.seconds() - 0.12F - shown * 0.07F) / 0.35F, 0.0F, 1.0F));
			int x = LIST_X - Math.round((1.0F - mine) * 20.0F);
			int y = LIST_TOP + shown * ROW_H;
			boolean on = i == this.selected;
			float lit = on ? ease(Mth.clamp((System.nanoTime() - this.chosenAt) / 0.18E9F, 0.0F, 1.0F)) : 0.0F;
			int push = Math.round(lit * 6.0F);
			g.fill(x - 6, y, x + wide, y + ROW_H - 4, alpha(mine * (on ? 0.82F : 0.45F)) | (on ? 0x1A1610 : 0x101418));
			if (on) {
				g.fill(x - 6, y, x - 3, y + ROW_H - 4, alpha(mine) | metal(each));
				g.fill(x - 3, y + ROW_H - 5, x - 3 + Math.round((wide + 3) * lit), y + ROW_H - 4, alpha(mine * 0.7F) | metal(each));
			}
			g.blit(RenderPipelines.GUI_TEXTURED, Mistinn.id("textures/gui/duel/icon_" + each.id + ".png"), x + 3 + push, y + 5, 0.0F, 0.0F, 16, 16, 16, 16,
				alpha(mine * (on ? 1.0F : 0.55F)) | 0xFFFFFF);
			int room = wide - 31 - push;
			DuelSteps.fitted(g, this.font, each.title(), x + 25 + push, y + 4, room, alpha(mine) | (on ? PAPER : ASH), true);
			DuelSteps.fitted(g, this.font, Component.translatable("duel.mistinn." + each.clip + ".pretext"), x + 25 + push, y + 15, room,
				alpha(mine * (on ? 0.9F : 0.6F)) | (on ? metal(each) : FADED), false);
		}
		// more above or below: a small mark at the list's edge
		if (this.top > 0) {
			g.text(this.font, "\u25B2", LIST_X + wide + 1, LIST_TOP + 2, alpha(in * 0.7F) | FADED, false);
		}
		if (last < all.size()) {
			g.text(this.font, "\u25BC", LIST_X + wide + 1, LIST_TOP + this.rows() * ROW_H - 12, alpha(in * 0.7F) | FADED, false);
		}
	}

	/** The right side: the emblem in its light, the embers, the floor's line and the one chosen standing on it. */
	private void stage(final GuiGraphicsExtractor g, final Duel duel, final float t, final float in, final float turned, final float partial) {
		int left = this.width * 2 / 5;
		int cx = (left + this.width) / 2 + 6;
		int floor = this.floor(duel);
		int top = 14;
		int tall = floor - top;
		int cy = top + tall * 9 / 20;
		int metal = metal(duel);
		float shown = in * turned;
		// the emblem: three soft copies for its light, then itself, turning once in a hundred seconds
		Identifier emblem = Mistinn.id("textures/gui/duel/emblem_" + duel.clip + ".png");
		float size = Math.min(tall * 1.02F, (this.width - left) * 0.92F) / 128.0F * (0.94F + 0.06F * turned);
		float angle = t * Mth.TWO_PI / 100.0F;
		float breath = 0.5F + 0.5F * Mth.sin(t * 1.3F);
		emblem(g, emblem, cx, cy, size * 1.16F, angle, alpha(shown * (0.035F + 0.02F * breath)) | metal);
		emblem(g, emblem, cx, cy, size * 1.08F, angle, alpha(shown * (0.06F + 0.03F * breath)) | metal);
		emblem(g, emblem, cx, cy, size * 1.03F, angle, alpha(shown * 0.10F) | metal);
		emblem(g, emblem, cx, cy, size, angle, alpha(shown * (0.30F + 0.06F * breath)) | 0xFFFFFF);
		// embers: each on a course of its own, worked out from the time alone
		for (int i = 0; i < EMBERS; i++) {
			float life = 4.0F + hash(i, 1) * 4.0F;
			float age = (t + hash(i, 2) * life) % life / life;
			float sway = Mth.sin(t * (0.5F + hash(i, 3)) + i) * (6.0F + 10.0F * hash(i, 4));
			int x = Math.round(left + 10 + hash(i, 5) * (this.width - left - 20) + sway);
			int y = Math.round(floor + 6 - age * (tall + 10) * (0.55F + 0.45F * hash(i, 6)));
			float glow = Mth.sin(age * Mth.PI) * (0.35F + 0.5F * hash(i, 7)) * shown;
			int px = hash(i, 8) > 0.72F ? 2 : 1;
			g.fill(x, y, x + px, y + px, alpha(glow) | (hash(i, 9) > 0.5F ? metal : 0xFFE9C8));
		}
		// the floor: a line drawn out from under the feet, and the dark the body stands in
		int half = Math.round((this.width - left) * 0.36F * shown);
		g.fill(cx - half, floor, cx + half, floor + 1, alpha(shown * 0.85F) | metal);
		g.fillGradient(cx - half, floor + 1, cx + half, floor + 9, alpha(shown * 0.28F) | metal, metal);
		LivingEntity body = this.model(duel);
		if (body != null) {
			Clip clip = Clip.get("duel/" + duel.clip + "/portrait");
			float length = clip.number("length", 80.0F);
			body.tickCount = this.ticks;
			DuelStage.portrait(body, new DuelStage.Pose(clip, (this.ticks + partial) % length, length, 180.0F + clip.number("turn", 28.0F), true, false));
			float tallness = clip.number("height", body.getBbHeight());
			float scale = tall * 0.80F / tallness;
			int slide = Math.round((1.0F - turned) * 16.0F);
			float middle = (left + this.width) * 0.5F + slide;
			DragonPortrait.fires(g, body, middle, floor, scale, partial, shown, false);
			this.body(g, body, left + slide, floor - Math.round(tallness * scale) - 8, this.width + slide, floor, scale, tallness, partial);
			DragonPortrait.fires(g, body, middle, floor, scale, partial, shown, true);
		}
	}

	private static void emblem(final GuiGraphicsExtractor g, final Identifier texture, final int cx, final int cy, final float scale, final float angle, final int colour) {
		if ((colour >>> 24) < 4) {
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate(angle);
		g.pose().scale(scale, scale);
		g.blit(RenderPipelines.GUI_TEXTURED, texture, -64, -64, 0.0F, 0.0F, 128, 128, 128, 128, colour);
		g.pose().popMatrix();
	}

	/** Draws the body with its feet on the bottom of the box, as it stands: no following of the pointer. */
	private void body(final GuiGraphicsExtractor g, final LivingEntity body, final int x0, final int y0, final int x1, final int y1, final float scale, final float tallness,
		final float partial) {
		Minecraft mc = Minecraft.getInstance();
		EntityRenderer<? super LivingEntity, ?> renderer = mc.getEntityRenderDispatcher().getRenderer(body);
		EntityRenderState state = renderer.createRenderState(body, body instanceof Embodied ? partial : 1.0F);
		state.shadowPieces.clear();
		state.outlineColor = 0;
		state.lightCoords = 0xF000F0;
		Quaternionf upright = new Quaternionf().rotateZ(Mth.PI);
		Quaternionf tilt = new Quaternionf().rotateX(-4.0F * Mth.DEG_TO_RAD);
		upright.mul(tilt);
		g.entity(state, scale, new Vector3f(0.0F, tallness / 2.0F, 0.0F), upright, tilt, x0, y0, x1, y1);
	}

	private @Nullable LivingEntity model(final Duel duel) {
		if (this.modelOf == duel) {
			return this.model;
		}
		this.modelOf = duel;
		this.model = DuelStage.made(duel);
		return this.model;
	}

	private List<FormattedCharSequence> described(final Duel duel) {
		return this.font.split(Component.translatable("duel.mistinn." + duel.clip + ".desc"), this.width - this.width * 2 / 5 - 20);
	}

	/** Where the floor's line lies: high enough that every row of the telling, and the record under it, fit under it, clear of the keys. */
	private int floor(final Duel duel) {
		return this.height - 44 - 10 * this.described(duel).size();
	}

	/** The chosen one's name, large, and what the fight is, at the lower right: the name over the floor's line, the telling under it. */
	private void words(final GuiGraphicsExtractor g, final Duel duel, final float turned) {
		int left = this.width * 2 / 5;
		Component name = duel.title();
		int x = left + 8 - Math.round((1.0F - turned) * 10.0F);
		// a long name is drawn smaller, never off the page
		float scale = Math.min(2.0F, (this.width - left - 22) / (float) Math.max(1, this.font.width(name)));
		int floor = this.floor(duel);
		g.text(this.font, Component.translatable("duel.mistinn." + duel.clip + ".epithet"), x, floor - 32, alpha(turned * 0.9F) | metal(duel), true);
		g.pose().pushMatrix();
		g.pose().translate(x, floor - 21);
		g.pose().scale(scale, scale);
		g.text(this.font, name, 0, 0, alpha(turned) | PAPER, true);
		g.pose().popMatrix();
		int line = floor + 6;
		for (FormattedCharSequence row : this.described(duel)) {
			g.text(this.font, row, x, line, alpha(turned * 0.85F) | ASH, false);
			line += 10;
		}
		// and what this one remembers of the hunter, under the telling
		int[] record = this.minecraft == null || this.minecraft.player == null ? new int[3]
			: life.shizune.mistinn.path.ApostleMemory.record(this.minecraft.player, duel);
		Component kept = record[0] == 0 ? Component.translatable("duel.mistinn.record.none") : record[2] == 0
			? Component.translatable("duel.mistinn.record.plain", record[0], record[1]) : Component.translatable("duel.mistinn.record", record[0], record[1], record[2]);
		DuelSteps.fitted(g, this.font, kept, x, line + 2, this.width - x - 14, alpha(turned * 0.85F) | metal(duel), false);
		Component enter = Component.translatable("duel.mistinn.begin");
		float beat = 0.6F + 0.4F * Mth.sin(this.seconds() * 3.2F);
		g.text(this.font, enter, this.width - this.font.width(enter) - 14, this.height - 20, alpha(turned * beat) | metal(duel), true);
	}

	private static float ease(final float t) {
		float u = 1.0F - t;
		return 1.0F - u * u * u;
	}

	private static int alpha(final float a) {
		return Mth.clamp(Math.round(a * 255.0F), 4, 255) << 24;
	}

	/** A number from 0 to 1, always the same for the same two numbers. */
	private static float hash(final int i, final int salt) {
		int h = (i * 374761393 + salt * 668265263) ^ 0x5BF03635;
		h = (h ^ h >>> 13) * 1274126177;
		return ((h ^ h >>> 16) & 0xFFFF) / 65535.0F;
	}
}
