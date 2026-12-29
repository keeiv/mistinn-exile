package life.shizune.mistinn.client.duel;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.duel.DuelLoadout;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.weapon.SpecialWeapon;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 正面交鋒的配裝: what to carry head on, in two pages after the list of fights: what lies on the hotbar (four weapons
 * and four pouches), then what is worn.
 * On the left a card to each place; in the middle the piece the page is on and every piece the place may be given,
 * the kit's own first; on the right the hunter as they stand on the quay, wearing what has been chosen; at the lower
 * right the steps and the key that goes on. Up and down choose a place, right or Enter goes among its pieces,
 * Enter takes one, R hands the page's places back to the kit, Tab goes on (and from the last page, begins), Esc goes
 * back. The pointer does all of it too. Nothing chosen is the kit as it always was.
 */
public class DuelLoadoutScreen extends Screen {
	private static final int GOLD = 0xE0AF63;
	private static final int PAPER = 0xECE3D2;
	private static final int ASH = 0xB8B0A0;
	private static final int FADED = 0x8E887C;
	private static final int LIST_X = 26;
	private static final int TOP = 62;
	private static final int GRID_TOP = 88;
	private static final int CELL = 20;
	private static final int PITCH = 22;

	/** One thing a place may be given: how it is told, what is drawn for it, and its name. */
	private record Piece(String pick, ItemStack icon, Component name) {
	}

	private final DuelSelectScreen list;
	private final int step;
	private final List<DuelLoadout.Slot> places = new ArrayList<>();
	private final DuelLoadoutStore store = DuelLoadoutStore.get();
	private final long opened = System.nanoTime();
	private int place;
	private List<Piece> pieces = List.of();
	/** The piece the page is on, among the chosen place's. */
	private int cursor;
	/** Whether the keys move among the pieces and not the places. */
	private boolean among;
	/** The first row of pieces shown. */
	private int scroll;
	/** How far round the hunter has turned to show what is worn behind, and when that was last looked at. */
	private float round;
	private long looked = System.nanoTime();

	/** A page of what is carried: {@link DuelSteps#WEAPONS} or {@link DuelSteps#GEAR}; the list of fights is come back to as it was left. */
	public DuelLoadoutScreen(final DuelSelectScreen list, final int step) {
		super(DuelSteps.name(step));
		this.list = list;
		this.step = step;
		for (DuelLoadout.Slot slot : DuelLoadout.Slot.values()) {
			if (slot.hotbar() == (step == DuelSteps.WEAPONS)) {
				this.places.add(slot);
			}
		}
		this.turn(0);
		// the hunter on the quay is dressed as chosen, to be looked at
		this.tell();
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

	/** The place the page is on. */
	public DuelLoadout.Slot slot() {
		return this.places.get(this.place);
	}

	private void tell() {
		ClientPlayNetworking.send(new DuelLoadout.Payload(this.store.told()));
	}

	/** Goes to a step: the list of fights, or a page of what is carried. */
	private void go(final int to) {
		if (this.minecraft == null || to == this.step) {
			return;
		}
		play(MistinnSounds.DUEL_MOVE, to > this.step ? 1.2F : 0.8F);
		this.minecraft.gui.setScreen(DuelSteps.page(this.list, to));
	}

	private int steps() {
		return DuelSteps.count(this.list.duel());
	}

	/** The key under the steps: on to the next page, and from the last to the fight itself. */
	private void on() {
		if (this.step < this.steps() - 1) {
			this.go(this.step + 1);
		} else if (this.minecraft != null) {
			this.minecraft.gui.setScreen(this.list);
			this.list.begin();
		}
	}

	private static void play(final SoundEvent sound, final float pitch) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.8F));
	}

	private static Component bare() {
		return Component.translatable("duel.mistinn.loadout.bare");
	}

	// ── Choosing ─────────────────────────────────────────────────

	/** Goes to a place: its pieces are laid out, the kit's own first, and the page is on the one it has now. */
	private void turn(final int index) {
		this.place = Math.floorMod(index, this.places.size());
		DuelLoadout.Slot slot = this.slot();
		List<Piece> laid = new ArrayList<>();
		Item standard = this.store.standard(slot);
		laid.add(new Piece(DuelLoadout.STANDARD, standard == null ? ItemStack.EMPTY : DuelLoadout.piece(standard),
			Component.translatable("duel.mistinn.loadout.standard.of", standard == null ? bare() : new ItemStack(standard).getHoverName())));
		if (slot.bare) {
			laid.add(new Piece(DuelLoadout.BARE, ItemStack.EMPTY, bare()));
		}
		for (Item item : DuelLoadout.options(slot)) {
			ItemStack stack = DuelLoadout.piece(item);
			laid.add(new Piece(DuelLoadout.id(item), stack, stack.getHoverName()));
		}
		this.pieces = laid;
		this.cursor = this.held();
		this.scroll = 0;
	}

	/** Which of the pieces the place has now. */
	private int held() {
		Item chosen = this.store.chosen(this.slot());
		if (chosen == null) {
			return 0;
		}
		String told = chosen == Items.AIR ? DuelLoadout.BARE : DuelLoadout.id(chosen);
		for (int i = 1; i < this.pieces.size(); i++) {
			if (this.pieces.get(i).pick().equals(told)) {
				return i;
			}
		}
		return 0;
	}

	private void place(final int index) {
		int to = Math.floorMod(index, this.places.size());
		if (to != this.place) {
			this.turn(to);
			play(MistinnSounds.DUEL_MOVE, 1.0F);
		}
	}

	private void point(final int index) {
		int to = Mth.clamp(index, 0, this.pieces.size() - 1);
		if (to != this.cursor) {
			this.cursor = to;
			play(MistinnSounds.DUEL_MOVE, 1.2F);
		}
	}

	/** Gives the place the piece the page is on. */
	private void take() {
		Piece piece = this.pieces.get(this.cursor);
		this.store.choose(this.slot(), piece.pick().isEmpty() ? null : piece.pick());
		this.tell();
		play(MistinnSounds.DUEL_PICK, 1.3F);
	}

	/** Every place on the page back to the kit's own. */
	private void reset() {
		for (DuelLoadout.Slot slot : this.places) {
			this.store.restore(slot);
		}
		this.cursor = 0;
		this.tell();
		play(MistinnSounds.DUEL_PICK, 0.8F);
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		int key = event.key();
		int columns = this.columns();
		boolean up = key == InputConstants.KEY_UP || key == InputConstants.KEY_W;
		boolean down = key == InputConstants.KEY_DOWN || key == InputConstants.KEY_S;
		boolean left = key == InputConstants.KEY_LEFT || key == InputConstants.KEY_A;
		boolean right = key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_D;
		boolean enter = key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER || key == InputConstants.KEY_SPACE;
		if (key == InputConstants.KEY_TAB) {
			// before the game takes it to move between buttons
			this.on();
		} else if (key == InputConstants.KEY_ESCAPE) {
			if (this.among) {
				this.among = false;
			} else {
				this.go(this.step - 1);
			}
		} else if (key == InputConstants.KEY_R) {
			this.reset();
		} else if (!this.among) {
			if (up) {
				this.place(this.place - 1);
			} else if (down) {
				this.place(this.place + 1);
			} else if (right || enter) {
				this.among = true;
				play(MistinnSounds.DUEL_MOVE, 1.2F);
			} else {
				return super.keyPressed(event);
			}
		} else if (up) {
			this.point(this.cursor >= columns ? this.cursor - columns : this.cursor);
		} else if (down) {
			this.point(this.cursor + columns < this.pieces.size() ? this.cursor + columns : this.cursor);
		} else if (left) {
			if (this.cursor % columns == 0) {
				this.among = false;
			} else {
				this.point(this.cursor - 1);
			}
		} else if (right) {
			this.point(this.cursor + 1);
		} else if (enter) {
			this.take();
		} else {
			return super.keyPressed(event);
		}
		return true;
	}

	// ── Where things lie ─────────────────────────────────────────

	private int listRight() {
		return Math.max(LIST_X + 110, Math.round(this.width * 0.32F));
	}

	private int rowHeight() {
		return Mth.clamp((this.height - TOP - 30) / this.places.size(), 16, 30);
	}

	private int gridLeft() {
		return this.listRight() + 10;
	}

	/** Where the hunter's side of the page begins. */
	private int bodyLeft() {
		return this.width - Math.max(DuelSteps.WIDE + 14, Math.round(this.width * 0.27F));
	}

	private int columns() {
		return Math.max(1, (this.bodyLeft() - this.gridLeft() - 2) / PITCH);
	}

	/** How many rows of pieces there is room for. */
	private int rows() {
		return Math.max(1, (this.height - 30 - GRID_TOP) / PITCH);
	}

	private int stepsTop() {
		return this.height - 8 - DuelSteps.tall(this.steps());
	}

	/** Where the middle of a step's row at the bottom right is, for a pointer sent there: 0 the fights, 1 the weapons, 2 what is worn. */
	public double[] stepCentre(final int step) {
		return DuelSteps.centre(this.width - 14, this.stepsTop(), step);
	}

	/** The place whose card is under a point, or -1. */
	private int rowAt(final double x, final double y) {
		if (x < LIST_X - 6 || x > this.listRight() || y < TOP) {
			return -1;
		}
		int row = (int) Math.floor((y - TOP) / this.rowHeight());
		return row < this.places.size() ? row : -1;
	}

	/** The piece whose square is under a point, or -1. */
	private int pieceAt(final double x, final double y) {
		int left = this.gridLeft();
		if (x < left || y < GRID_TOP) {
			return -1;
		}
		int column = (int) Math.floor((x - left) / PITCH);
		int row = (int) Math.floor((y - GRID_TOP) / PITCH);
		if (column >= this.columns() || row >= this.rows() || x - left - column * PITCH >= CELL || y - GRID_TOP - row * PITCH >= CELL) {
			return -1;
		}
		int index = (row + this.scroll) * this.columns() + column;
		return index < this.pieces.size() ? index : -1;
	}

	@Override
	public void mouseMoved(final double x, final double y) {
		int row = this.rowAt(x, y);
		int piece = this.pieceAt(x, y);
		if (row >= 0) {
			this.among = false;
			this.place(row);
		} else if (piece >= 0) {
			this.among = true;
			this.point(piece);
		}
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
			return super.mouseClicked(event, doubleClick);
		}
		int row = this.rowAt(event.x(), event.y());
		int piece = this.pieceAt(event.x(), event.y());
		int stepAt = DuelSteps.at(this.steps(), this.width - 14, this.stepsTop(), event.x(), event.y());
		if (row >= 0) {
			this.place(row);
			this.among = true;
		} else if (piece >= 0) {
			this.among = true;
			this.cursor = piece;
			this.take();
		} else if (stepAt == DuelSteps.ON) {
			this.on();
		} else if (stepAt >= 0) {
			this.go(stepAt);
		} else {
			return super.mouseClicked(event, doubleClick);
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
		int most = Math.max(0, (this.pieces.size() + this.columns() - 1) / this.columns() - this.rows());
		this.scroll = Mth.clamp(this.scroll - (int) Math.signum(scrollY), 0, most);
		this.among = false;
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
		float in = ease(Mth.clamp((System.nanoTime() - this.opened) / 0.35E9F, 0.0F, 1.0F));
		this.hunter(g, in);
		this.heading(g, in);
		this.cards(g, in);
		this.laid(g, in, mouseX, mouseY);
		int right = this.width - 14;
		DuelSteps.fitted(g, this.font, Component.translatable("duel.mistinn.loadout.hint"), LIST_X, this.height - 20,
			right - DuelSteps.WIDE - 10 - LIST_X, alpha(in * 0.8F) | FADED, false);
		DuelSteps.draw(g, this.font, this.steps(), right, this.stepsTop(), this.step, DuelSteps.at(this.steps(), right, this.stepsTop(), mouseX, mouseY),
			Component.translatable(this.step == this.steps() - 1 ? "duel.mistinn.loadout.fight" : "duel.mistinn.loadout.next"), in);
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
		DuelSteps.fitted(g, this.font, Component.translatable("duel.mistinn.loadout." + (this.step == DuelSteps.WEAPONS ? "weapons" : "gear") + ".subtitle"),
			LIST_X, 46, this.width - 22 - DuelSteps.WIDE - LIST_X, alpha(in) | FADED, false);
	}

	/** The left side: a card to each place with what it has, a place of the hunter's own choosing in gold. */
	private void cards(final GuiGraphicsExtractor g, final float in) {
		int right = this.listRight();
		int tall = this.rowHeight();
		for (int i = 0; i < this.places.size(); i++) {
			DuelLoadout.Slot each = this.places.get(i);
			int y = TOP + i * tall;
			boolean on = i == this.place;
			g.fill(LIST_X - 6, y, right, y + tall - 2, alpha(in * (on ? 0.82F : 0.45F)) | (on ? 0x1A1610 : 0x101418));
			if (on) {
				g.fill(LIST_X - 6, y, LIST_X - 3, y + tall - 2, alpha(in * (this.among ? 0.5F : 1.0F)) | GOLD);
			}
			Item chosen = this.store.chosen(each);
			Item shown = this.store.carried(each);
			boolean none = shown == null || shown == Items.AIR;
			if (!none) {
				ItemStack carried = DuelLoadout.piece(shown);
				g.item(carried, LIST_X, y + (tall - 2 - 16) / 2);
				g.itemDecorations(this.font, carried, LIST_X, y + (tall - 2 - 16) / 2);
			}
			Component name = Component.translatable("duel.mistinn.loadout.slot." + each.id);
			Component has = none ? bare() : new ItemStack(shown).getHoverName();
			int text = LIST_X + 21;
			int room = right - text - 4;
			int colour = alpha(in * (chosen == null ? 0.75F : 1.0F)) | (chosen == null ? ASH : GOLD);
			if (tall >= 24) {
				g.text(this.font, name, text, y + (tall - 2) / 2 - 9, alpha(in * 0.9F) | (on ? PAPER : FADED), false);
				DuelSteps.fitted(g, this.font, has, text, y + (tall - 2) / 2 + 1, room, colour, on);
			} else {
				int line = y + (tall - 2 - 8) / 2;
				g.text(this.font, name, text, line, alpha(in * 0.9F) | (on ? PAPER : FADED), false);
				int taken = this.font.width(name) + 6;
				int wide = Math.min(this.font.width(has), room - taken);
				DuelSteps.fitted(g, this.font, has, right - 4 - wide, line, wide, colour, false);
			}
		}
	}

	/** The middle: the piece the page is on, named, and every piece the place may be given, the one it has framed in gold. */
	private void laid(final GuiGraphicsExtractor g, final float in, final int mouseX, final int mouseY) {
		int left = this.gridLeft();
		int columns = this.columns();
		int rows = this.rows();
		int row = this.cursor / columns;
		if (this.among) {
			// the keys never go where the eye cannot follow
			this.scroll = Mth.clamp(this.scroll, Math.max(0, row - rows + 1), row);
		}
		Piece piece = this.pieces.get(this.cursor);
		int room = this.bodyLeft() - left - 2;
		DuelSteps.fitted(g, this.font, piece.name(), left, TOP, room, alpha(in) | PAPER, true);
		Component under = this.cursor == 0 ? Component.translatable("duel.mistinn.loadout.standard.under")
			: piece.icon().isEmpty() ? Component.translatable("duel.mistinn.loadout.bare.under")
			: SpecialWeapon.of(piece.icon()) != null ? Component.translatable("duel.mistinn.loadout.special")
			: Component.translatable("duel.mistinn.loadout.own.under");
		DuelSteps.fitted(g, this.font, under, left, TOP + 12, room, alpha(in * 0.85F) | FADED, false);
		int held = this.held();
		for (int i = this.scroll * columns; i < this.pieces.size() && i < (this.scroll + rows) * columns; i++) {
			Piece each = this.pieces.get(i);
			int x = left + i % columns * PITCH;
			int y = GRID_TOP + (i / columns - this.scroll) * PITCH;
			boolean on = this.among && i == this.cursor;
			g.fill(x, y, x + CELL, y + CELL, alpha(in * (on ? 0.9F : 0.5F)) | (on ? 0x2A2418 : 0x101418));
			if (i == held) {
				frame(g, x, y, alpha(in) | GOLD);
			} else if (on) {
				frame(g, x, y, alpha(in * 0.8F) | PAPER);
			}
			if (!each.icon().isEmpty()) {
				g.item(each.icon(), x + 2, y + 2);
				g.itemDecorations(this.font, each.icon(), x + 2, y + 2);
			} else {
				// nothing here: a short stroke where the piece would lie
				g.fill(x + 6, y + 9, x + CELL - 6, y + 11, alpha(in * 0.8F) | FADED);
			}
			if (i == 0) {
				// the kit's own is marked at its corner
				g.fill(x + 1, y + 1, x + 5, y + 2, alpha(in) | GOLD);
				g.fill(x + 1, y + 1, x + 2, y + 5, alpha(in) | GOLD);
			}
		}
		if (this.scroll > 0) {
			g.text(this.font, Component.literal("▲"), left + columns * PITCH - 9, GRID_TOP - 9, alpha(in * 0.8F) | FADED, false);
		}
		if ((this.scroll + rows) * columns < this.pieces.size()) {
			g.text(this.font, Component.literal("▼"), left + columns * PITCH - 9, GRID_TOP + rows * PITCH - 1, alpha(in * 0.8F) | FADED, false);
		}
		int pointed = this.pieceAt(mouseX, mouseY);
		if (pointed >= 0 && !this.pieces.get(pointed).icon().isEmpty()) {
			g.setTooltipForNextFrame(this.font, this.pieces.get(pointed).icon(), mouseX, mouseY);
		}
	}

	/** The right side: the hunter as they stand on the quay, in what has been chosen, on a line of their own light. */
	private void hunter(final GuiGraphicsExtractor g, final float in) {
		LocalPlayer body = Minecraft.getInstance().player;
		int left = this.bodyLeft();
		int floor = this.stepsTop() - 8;
		int cx = (left + this.width) / 2;
		int half = Math.round((this.width - left) * 0.40F * in);
		g.fillGradient(cx - half, 20, cx + half, floor, alpha(0.0F) | GOLD, alpha(in * 0.10F) | GOLD);
		g.fill(cx - half, floor, cx + half, floor + 1, alpha(in * 0.85F) | GOLD);
		g.fillGradient(cx - half, floor + 1, cx + half, floor + 6, alpha(in * 0.25F) | GOLD, GOLD);
		if (body == null) {
			return;
		}
		EntityRenderer<? super LocalPlayer, ?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body);
		EntityRenderState state = renderer.createRenderState(body, 1.0F);
		state.shadowPieces.clear();
		state.outlineColor = 0;
		state.lightCoords = 0xF000F0;
		if (state instanceof LivingEntityRenderState living) {
			// turned a little to the page, looking straight ahead, whichever way they face on the quay
			living.bodyRot = 180.0F + 24.0F + 140.0F * ease(this.behind());
			living.yRot = 0.0F;
			living.xRot = 0.0F;
		}
		float tallness = 1.9F;
		float scale = Math.min((floor - 24) * 0.88F / tallness, (this.width - left) * 0.62F);
		Quaternionf upright = new Quaternionf().rotateZ(Mth.PI);
		Quaternionf tilt = new Quaternionf().rotateX(-4.0F * Mth.DEG_TO_RAD);
		upright.mul(tilt);
		int y1 = floor;
		int y0 = y1 - Math.round(tallness * scale) - 8;
		g.entity(state, scale, new Vector3f(0.0F, tallness / 2.0F, 0.0F), upright, tilt, left, y0, this.width, y1);
	}

	/** Turns the hunter's back to the page while it is on a place worn there, and round again after: 0 to 1. */
	private float behind() {
		long now = System.nanoTime();
		float step = (now - this.looked) / 0.4E9F;
		this.looked = now;
		boolean back = this.slot() == DuelLoadout.Slot.BACKPACK || this.slot() == DuelLoadout.Slot.BELT;
		this.round = Mth.clamp(this.round + (back ? step : -step), 0.0F, 1.0F);
		return this.round;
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
