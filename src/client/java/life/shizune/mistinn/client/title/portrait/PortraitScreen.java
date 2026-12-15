package life.shizune.mistinn.client.title.portrait;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.client.title.TerminalBackdrop;
import life.shizune.mistinn.edition.Edition;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * 主選單立繪: the hunter standing on the title screen, set by the player over the title scene itself, so what is seen
 * here is what the title screen shows. A transparent PNG dropped on the window is brought in; the picture is dragged to
 * where it should stand and the wheel makes it larger or smaller, and the panel on the right holds the rest: which
 * picture, its size and place, the scene's light on it, facing, how much the scene moves, breathing, taking turns, its
 * line, and the way back to the station's own hunter.
 */
public final class PortraitScreen extends Screen {
	private static final int ROW = 20;
	private static final int GAP = 3;
	private static final float SCROLL_STEP = 0.04F;
	private static final float NOTICE_SECONDS = 7.0F;
	/** How often the folder is looked at for pictures put in or taken out by hand, in ticks. */
	private static final int FOLDER_TICKS = 20;

	private final Screen parent;
	private final TerminalBackdrop backdrop = new TerminalBackdrop();
	private final long opened = System.nanoTime();
	private Portrait portrait = Portraits.chosen();
	private final List<PortraitSlider> placeSliders = new ArrayList<>();
	private List<String> listed = List.of();
	private int ticks;
	private int panelX;
	private int panelW;
	private float pointerX;
	private float pointerY;
	private long last = System.nanoTime();
	private boolean dragging;
	private double grabX;
	private double grabY;
	private @Nullable Component notice;
	private boolean noticeBad;
	private long noticeAt;

	public PortraitScreen(final Screen parent) {
		super(Component.translatable("portrait.mistinn.title"));
		this.parent = parent;
	}

	/** The picture being set (for tests). */
	public Portrait portrait() {
		return this.portrait;
	}

	/** The pictures the panel offers (for tests). */
	public List<String> listed() {
		return this.listed;
	}

	@Override
	protected void init() {
		this.placeSliders.clear();
		this.panelW = Mth.clamp(this.width * 2 / 5, 180, 220);
		this.panelX = this.width - this.panelW - 8;
		int x = this.panelX + 6;
		int w = this.panelW - 12;
		int half = (w - GAP) / 2;
		int third = (w - 2 * GAP) / 3;
		int y = Math.max(22, this.height / 2 - 112);
		boolean movable = !this.portrait.isStation();

		// which picture
		this.listed = Portraits.files();
		List<String> choices = new ArrayList<>();
		choices.add("");
		choices.addAll(this.listed);
		String current = this.portrait.file() == null ? "" : this.portrait.file();
		this.addRenderableWidget(CycleButton.builder(PortraitScreen::label, choices.contains(current) ? current : "")
			.withValues(choices)
			.create(x, y, w, ROW, Component.translatable("portrait.mistinn.picture"), (button, file) -> this.pick(file.isEmpty() ? null : file)));
		y += ROW + GAP;

		// the folder, and what can be done to the picture itself
		this.addRenderableWidget(Button.builder(Component.translatable("portrait.mistinn.folder"), b -> Blaze3D.openPath(Portraits.folder()))
			.tooltip(Tooltip.create(Component.translatable("portrait.mistinn.folder.tooltip"))).bounds(x, y, third, ROW).build());
		Button reset = this.addRenderableWidget(Button.builder(Component.translatable("portrait.mistinn.reset"), b -> {
			this.portrait.resetLayout();
			this.rebuildWidgets();
		}).bounds(x + third + GAP, y, third, ROW).build());
		reset.active = movable;
		Button remove = this.addRenderableWidget(Button.builder(Component.translatable("portrait.mistinn.remove"), b -> this.askRemove())
			.bounds(x + 2 * (third + GAP), y, w - 2 * (third + GAP), ROW).build());
		remove.active = movable;
		y += ROW + GAP;

		// size and place
		this.placeSliders.add(this.addRenderableWidget(new PortraitSlider(x, y, w, "portrait.mistinn.size", Portrait.MIN_HEIGHT, Portrait.MAX_HEIGHT,
			this.portrait::height, v -> this.portrait.setHeight((float) v))));
		y += ROW + GAP;
		this.placeSliders.add(this.addRenderableWidget(new PortraitSlider(x, y, half, "portrait.mistinn.across", 0.0, 1.0, this.portrait::x,
			v -> this.portrait.moveTo((float) v, this.portrait.y()))));
		this.placeSliders.add(this.addRenderableWidget(new PortraitSlider(x + half + GAP, y, w - half - GAP, "portrait.mistinn.up", 0.0, 1.2,
			this.portrait::y, v -> this.portrait.moveTo(this.portrait.x(), (float) v))));
		for (PortraitSlider slider : this.placeSliders) {
			slider.active = movable;
		}
		y += ROW + GAP;

		// light and facing
		this.addRenderableWidget(CycleButton.onOffBuilder(Portraits.light())
			.withTooltip(on -> Tooltip.create(Component.translatable("portrait.mistinn.light.tooltip")))
			.create(x, y, half, ROW, Component.translatable("portrait.mistinn.light"), (b, on) -> Portraits.setLight(on)));
		CycleButton<Boolean> flip = this.addRenderableWidget(CycleButton.onOffBuilder(this.portrait.flip())
			.create(x + half + GAP, y, w - half - GAP, ROW, Component.translatable("portrait.mistinn.flip"), (b, on) -> this.portrait.setFlip(on)));
		flip.active = movable;
		y += ROW + GAP;

		// the scene's movement, and breathing
		PortraitSlider parallax = this.addRenderableWidget(new PortraitSlider(x, y, half, "portrait.mistinn.parallax", 0.0, Portraits.MAX_PARALLAX,
			Portraits::parallax, v -> Portraits.setParallax((float) v)));
		parallax.setTooltip(Tooltip.create(Component.translatable("portrait.mistinn.parallax.tooltip")));
		this.addRenderableWidget(CycleButton.onOffBuilder(Portraits.breathe())
			.withTooltip(on -> Tooltip.create(Component.translatable("portrait.mistinn.breathe.tooltip")))
			.create(x + half + GAP, y, w - half - GAP, ROW, Component.translatable("portrait.mistinn.breathe"), (b, on) -> Portraits.setBreathe(on)));
		y += ROW + GAP;

		// taking turns
		this.addRenderableWidget(CycleButton.builder((Portraits.Rotation r) -> Component.translatable(r.key()), Portraits.rotation())
			.withValues(Portraits.Rotation.values())
			.withTooltip(r -> Tooltip.create(Component.translatable("portrait.mistinn.rotate.tooltip")))
			.create(x, y, w, ROW, Component.translatable("portrait.mistinn.rotate"), (b, r) -> Portraits.setRotation(r)));
		y += ROW + GAP;

		// the line
		EditBox line = new EditBox(this.font, x, y, w, ROW, Component.translatable("portrait.mistinn.line"));
		line.setMaxLength(Portrait.MAX_LINE);
		line.setHint(Component.translatable("portrait.mistinn.line.hint"));
		line.setValue(this.portrait.line());
		line.setResponder(this.portrait::setLine);
		this.addRenderableWidget(line);
		y += ROW + GAP;

		// back to the station's hunter, and done
		this.addRenderableWidget(Button.builder(Component.translatable("portrait.mistinn.restore"), b -> {
			this.portrait.save();
			Portraits.restoreStation();
			this.portrait = Portrait.station();
			this.rebuildWidgets();
		}).tooltip(Tooltip.create(Component.translatable("portrait.mistinn.restore.tooltip"))).bounds(x, y, half, ROW).build());
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).bounds(x + half + GAP, y, w - half - GAP, ROW).build());
	}

	private static Component label(final String file) {
		return file.isEmpty() ? Component.translatable("portrait.mistinn.station")
			: Component.literal(file.length() > 4 ? file.substring(0, file.length() - 4) : file);
	}

	/** Stands another picture there, keeping what was set on the last one. */
	private void pick(final @Nullable String file) {
		this.portrait.save();
		Portraits.choose(file);
		this.portrait = file == null ? Portrait.station() : Portrait.of(file);
		this.rebuildWidgets();
	}

	private void askRemove() {
		String file = this.portrait.file();
		if (file == null) {
			return;
		}
		this.minecraft.gui.setScreen(new ConfirmScreen(yes -> {
			if (yes) {
				Portraits.remove(file);
				this.portrait = Portraits.chosen();
			}
			this.minecraft.gui.setScreen(this);
		}, Component.translatable("portrait.mistinn.remove.question", label(file)), Component.translatable("portrait.mistinn.remove.warning")));
	}

	// ── Bringing pictures in ───────────────────────────────────────

	@Override
	public void tick() {
		super.tick();
		if (++this.ticks % FOLDER_TICKS != 0 || this.dragging) {
			return;
		}
		List<String> now = Portraits.files();
		if (!now.equals(this.listed)) {
			// pictures put in or taken out of the folder by hand
			if (this.portrait.file() != null && !now.contains(this.portrait.file())) {
				this.portrait = Portraits.chosen();
			}
			this.rebuildWidgets();
		}
	}

	@Override
	public void onFilesDrop(final List<Path> paths) {
		String lastIn = null;
		Component trouble = null;
		Component fine = null;
		int in = 0;
		for (Path path : paths) {
			Portraits.Result result = Portraits.bring(path);
			Component said = Component.translatable(result.brought().key(), path.getFileName().toString());
			if (result.brought().in()) {
				in++;
				lastIn = result.name();
			}
			// the first trouble is the one told; with none, the last picture's word, or how many came in
			if (result.brought() == Portraits.Brought.OK) {
				fine = said;
			} else if (trouble == null) {
				trouble = said;
			}
		}
		if (lastIn != null) {
			this.pick(lastIn);
		}
		if (trouble != null) {
			this.tell(trouble, true);
		} else {
			this.tell(in > 1 ? Component.translatable("portrait.mistinn.brought.many", in) : fine, false);
		}
	}

	private void tell(final @Nullable Component said, final boolean bad) {
		this.notice = said;
		this.noticeBad = bad;
		this.noticeAt = System.nanoTime();
	}

	// ── Moving the picture by hand ─────────────────────────────────

	private PortraitLayer.@Nullable Placed placed() {
		float k = Portraits.parallax() * TerminalBackdrop.HUNTER_DEPTH;
		return PortraitLayer.place(this.portrait, this.width, this.height, -this.pointerX * k, -this.pointerY * k * 0.5F);
	}

	private boolean overScene(final double x) {
		return x < this.panelX;
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		PortraitLayer.Placed placed = this.placed();
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && placed != null && overScene(event.x()) && placed.contains(event.x(), event.y())) {
			this.dragging = true;
			this.grabX = event.x() - this.portrait.x() * this.width;
			this.grabY = event.y() - this.portrait.y() * this.height;
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(final MouseButtonEvent event, final double dx, final double dy) {
		if (this.dragging) {
			this.portrait.moveTo((float) ((event.x() - this.grabX) / this.width), (float) ((event.y() - this.grabY) / this.height));
			this.placeSliders.forEach(PortraitSlider::sync);
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(final MouseButtonEvent event) {
		if (this.dragging) {
			this.dragging = false;
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
		if (!this.portrait.isStation() && overScene(x) && scrollY != 0) {
			this.portrait.setHeight(this.portrait.height() + (float) Math.signum(scrollY) * SCROLL_STEP);
			this.placeSliders.forEach(PortraitSlider::sync);
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	// ── Drawing ────────────────────────────────────────────────────

	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - this.last) / 1.0E9F);
		this.last = now;
		if (!this.dragging) {
			// the scene follows the pointer as the title screen's does, and holds still while the picture is carried
			float tx = Mth.clamp((mouseX - this.width / 2.0F) / (this.width / 2.0F), -1.0F, 1.0F);
			float ty = Mth.clamp((mouseY - this.height / 2.0F) / (this.height / 2.0F), -1.0F, 1.0F);
			this.pointerX += (tx - this.pointerX) * Math.min(1.0F, dt * 4.0F);
			this.pointerY += (ty - this.pointerY) * Math.min(1.0F, dt * 4.0F);
		}
		this.backdrop.draw(g, this.width, this.height, this.pointerX, this.pointerY, (now - this.opened) / 1.0E9F, Edition.build() == Edition.SILVER,
			this.portrait);
		g.fillGradient(0, 0, this.width, 40, 0xA0080A0E, 0x00080A0E);
		g.fillGradient(0, this.height - 40, this.width, this.height, 0x00080A0E, 0xA0080A0E);
		PortraitLayer.Placed placed = this.placed();
		if (placed != null && (this.dragging || placed.contains(mouseX, mouseY) && overScene(mouseX))) {
			// a thin frame round the picture while it can be taken hold of
			g.outline(placed.x(), placed.y(), placed.w(), placed.h(), this.dragging ? 0xC0E0A848 : 0x80C8C4BA);
		}
		g.fill(this.panelX, 0, this.panelX + this.panelW, this.height, 0xC00E1014);
		g.fill(this.panelX, 0, this.panelX + 1, this.height, 0x40C8C4BA);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractRenderState(g, mouseX, mouseY, a);
		int x = this.panelX + 6;
		g.text(this.font, this.title, x, Math.max(22, this.height / 2 - 112) - 13, 0xFFE4DED0, true);
		// how to use the scene, along the bottom left
		int left = 10;
		int bottom = this.height - 12;
		int room = this.panelX - left - 10;
		Component how = this.portrait.isStation() ? Component.translatable("portrait.mistinn.fixed_place") : Component.translatable("portrait.mistinn.move");
		int y = this.lines(g, how, left, bottom, room, 0xFFA8A49A);
		y = this.lines(g, Component.translatable("portrait.mistinn.drop"), left, y, room, 0xFFC8C4BA);
		this.voice(g, left, y + 4);
		this.notice(g);
	}

	/** Text wrapped to the room left of the panel, its last line resting on the given row; returns the row above it. */
	private int lines(final GuiGraphicsExtractor g, final Component text, final int x, final int bottom, final int room, final int colour) {
		List<FormattedCharSequence> lines = this.font.split(text, Math.max(60, room));
		int top = bottom - (lines.size() - 1) * 10;
		int y = top;
		for (FormattedCharSequence line : lines) {
			g.text(this.font, line, x, y, colour, true);
			y += 10;
		}
		return top - 11;
	}

	/** The voice box as the title screen shows it, with this picture's line or the word that the day's line is used. */
	private void voice(final GuiGraphicsExtractor g, final int x, final int bottom) {
		int boxW = Math.max(120, Math.min(230, this.panelX - x - 20));
		Component said = this.portrait.line().isBlank() ? Component.translatable("portrait.mistinn.daily") : Component.literal(this.portrait.line());
		List<FormattedCharSequence> lines = this.font.split(said, boxW - 16);
		int boxH = 14 + lines.size() * 10;
		int top = bottom - boxH;
		int accent = Edition.build() == Edition.SILVER ? 0xFF6FC3E8 : 0xFFE8A93A;
		g.fill(x, top, x + boxW, bottom, 0x90080A0E);
		g.fill(x, top, x + 34, top + 1, accent);
		g.text(this.font, "VOICE", x + 2, top - 10, accent, true);
		int ly = top + 7;
		for (FormattedCharSequence line : lines) {
			g.text(this.font, line, x + 8, ly, this.portrait.line().isBlank() ? 0xFF8A8678 : 0xFFF0E8D8, false);
			ly += 10;
		}
	}

	/** What happened to the last pictures dropped, for a few seconds, along the top. */
	private void notice(final GuiGraphicsExtractor g) {
		if (this.notice == null || (System.nanoTime() - this.noticeAt) / 1.0E9F > NOTICE_SECONDS) {
			return;
		}
		int w = Math.min(this.panelX - 20, this.font.width(this.notice) + 16);
		List<FormattedCharSequence> lines = this.font.split(this.notice, w - 16);
		int h = 8 + lines.size() * 10;
		g.fill(10, 10, 10 + w, 10 + h, 0xE00E1014);
		g.fill(10, 10, 12, 10 + h, this.noticeBad ? 0xFFA0532C : 0xFF6FA08A);
		int ly = 14;
		for (FormattedCharSequence line : lines) {
			g.text(this.font, line, 18, ly, 0xFFE4E2DA, false);
			ly += 10;
		}
	}

	@Override
	public void removed() {
		this.portrait.save();
		super.removed();
	}

	@Override
	public void onClose() {
		this.portrait.save();
		this.minecraft.gui.setScreen(this.parent);
	}
}
