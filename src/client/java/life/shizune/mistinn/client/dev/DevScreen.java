package life.shizune.mistinn.client.dev;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import life.shizune.mistinn.dev.DevRow;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The developer panel: docked to the left, with the world going on beside it. Pages down the side, their tools in a list, and a
 * search over all of them. A left click uses a tool; a right click copies its command.
 */
public final class DevScreen extends Screen {
	private static final int FRAME = 0xE0101418;
	static final int EDGE = 0xFF6B5B3A;
	private static final int GOLD = 0xFFE0A050;
	static final int TEXT = 0xFFEDE6D8;
	private static final int DIM = 0xFF9A948A;
	private static final int FRESH = 0xFF7FD6D0;
	private static final int TABS = 62;
	private static final int ROW = 18;
	private static final int TOP = 44;
	/** Pages the client makes up itself: what was used last, and what is new since the world was last opened. */
	private static final String RECENT = "recent";
	private static final String NEW = "new";
	private static final int[] COUNTS = {1, 4, 16, 64};

	private static String page = "places";
	private static String search = "";
	private static int counts;
	private static final Map<String, Double> SCROLLED = new HashMap<>();

	private EditBox box;
	private List<DevRow> shown = List.of();
	private int right;

	public DevScreen() {
		super(Component.translatable("dev.mistinn.panel"));
	}

	/** Opens the panel at this page next time, or turns to it now. */
	public static void turnTo(final String wanted) {
		page = wanted;
		search = "";
	}

	@Override
	protected void init() {
		this.right = Math.min(this.width * 3 / 5, 300);
		this.box = new EditBox(this.font, TABS + 8, 22, this.right - TABS - 60, 16, Component.translatable("dev.mistinn.search"));
		this.box.setHint(Component.translatable("dev.mistinn.search").withStyle(ChatFormatting.DARK_GRAY));
		this.box.setValue(search);
		this.box.setResponder(text -> {
			search = text;
			this.list();
		});
		this.addRenderableWidget(this.box);
		this.list();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Nothing is drawn over the world: it is what one is looking at. */
	@Override
	public void extractBackground(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
	}

	/** The pages there are, in the order the server sent them. */
	private static List<String> pages() {
		List<String> pages = new ArrayList<>();
		if (DevClient.rows().stream().anyMatch(DevRow::fresh)) {
			pages.add(NEW);
		}
		DevClient.rows().stream().map(DevRow::page).distinct().forEach(pages::add);
		pages.add(RECENT);
		return pages;
	}

	private void list() {
		String wanted = search.strip().toLowerCase(Locale.ROOT);
		if (!wanted.isEmpty()) {
			this.shown = DevClient.rows().stream().filter(row -> row.title().getString().toLowerCase(Locale.ROOT).contains(wanted)
				|| row.id().toString().contains(wanted)).toList();
		} else if (page.equals(RECENT)) {
			this.shown = DevClient.recent();
		} else if (page.equals(NEW)) {
			this.shown = DevClient.rows().stream().filter(DevRow::fresh).toList();
		} else {
			this.shown = DevClient.rows().stream().filter(row -> row.page().equals(page)).toList();
		}
	}

	private String place() {
		return search.isBlank() ? page : "";
	}

	private double scroll() {
		return Mth.clamp(SCROLLED.getOrDefault(this.place(), 0.0), 0.0, Math.max(0.0, this.shown.size() * ROW - (this.height - TOP - 8)));
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		g.fill(0, 0, this.right, this.height, FRAME);
		g.fill(this.right, 0, this.right + 1, this.height, EDGE);
		g.fill(TABS, 0, TABS + 1, this.height, EDGE);
		super.extractRenderState(g, mouseX, mouseY, a);
		g.text(this.font, this.title, TABS + 8, 8, GOLD, true);
		g.outline(this.right - 46, 22, 38, 16, EDGE);
		g.centeredText(this.font, "×" + COUNTS[counts], this.right - 27, 26, TEXT);
		int y = 8;
		for (String tab : pages()) {
			boolean here = tab.equals(page) && search.isBlank();
			if (here) {
				g.fill(0, y - 4, TABS, y + 12, 0x60B5602C);
			}
			int colour = here ? GOLD : tab.equals(NEW) ? FRESH : inside(mouseX, mouseY, 0, y - 4, TABS, 16) ? TEXT : DIM;
			g.text(this.font, Component.translatableWithFallback("dev.mistinn.page." + tab, tab), 6, y, colour, false);
			y += 16;
		}
		this.rows(g, mouseX, mouseY);
	}

	private void rows(final GuiGraphicsExtractor g, final int mouseX, final int mouseY) {
		if (this.shown.isEmpty()) {
			g.text(this.font, Component.translatable("dev.mistinn.nothing"), TABS + 10, TOP + 6, DIM, false);
			return;
		}
		int bottom = this.height - 8;
		double scroll = this.scroll();
		DevRow under = this.at(mouseX, mouseY);
		g.enableScissor(TABS + 1, TOP, this.right, bottom);
		for (int i = (int) (scroll / ROW); i < this.shown.size(); i++) {
			int y = TOP + i * ROW - (int) scroll;
			if (y > bottom) {
				break;
			}
			DevRow row = this.shown.get(i);
			boolean on = DevClient.on(row);
			if (row == under) {
				g.fill(TABS + 4, y, this.right - 6, y + ROW - 1, 0x30FFFFFF);
			}
			int x = TABS + 10;
			ItemStack icon = icon(row);
			if (!icon.isEmpty()) {
				g.fakeItem(icon, x - 3, y);
				x += 18;
			} else if (row.turns()) {
				g.outline(x, y + 4, 9, 9, on ? GOLD : DIM);
				if (on) {
					g.fill(x + 2, y + 6, x + 7, y + 11, GOLD);
				}
				x += 15;
			}
			g.text(this.font, this.font.plainSubstrByWidth(row.title().getString(), this.right - 12 - x), x, y + 5, on ? GOLD : row.fresh() ? FRESH : TEXT, false);
		}
		g.disableScissor();
		int all = this.shown.size() * ROW;
		int view = bottom - TOP;
		if (all > view) {
			int bar = Math.max(12, view * view / all);
			int at = TOP + (int) ((view - bar) * scroll / (all - view));
			g.fill(this.right - 4, at, this.right - 2, at + bar, EDGE);
		}
		if (under != null) {
			List<Component> tip = new ArrayList<>();
			tip.add(under.title());
			if (!under.note().getString().isEmpty()) {
				this.font.getSplitter().splitLines(under.note(), 220, net.minecraft.network.chat.Style.EMPTY)
					.forEach(line -> tip.add(Component.literal(line.getString()).withStyle(ChatFormatting.GRAY)));
			}
			tip.add(Component.literal("/" + DevClient.command(under, COUNTS[counts])).withStyle(ChatFormatting.DARK_GRAY));
			g.setComponentTooltipForNextFrame(this.font, tip, mouseX, mouseY);
		}
	}

	private static ItemStack icon(final DevRow row) {
		Identifier id = row.icon().isEmpty() ? null : Identifier.tryParse(row.icon());
		return id == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.getOptional(id).map(ItemStack::new).orElse(ItemStack.EMPTY);
	}

	private @Nullable DevRow at(final double x, final double y) {
		if (x <= TABS || x >= this.right - 5 || y < TOP || y >= this.height - 8) {
			return null;
		}
		int i = (int) ((y - TOP + this.scroll()) / ROW);
		return i >= 0 && i < this.shown.size() ? this.shown.get(i) : null;
	}

	private static boolean inside(final double mouseX, final double mouseY, final int x, final int y, final int w, final int h) {
		return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubled) {
		if (event.x() < TABS) {
			List<String> pages = pages();
			int i = ((int) event.y() - 4) / 16;
			if (event.y() >= 4 && i < pages.size()) {
				page = pages.get(i);
				this.box.setValue("");
				this.list();
			}
			return true;
		}
		if (inside(event.x(), event.y(), this.right - 46, 22, 38, 16)) {
			counts = Math.floorMod(counts + (event.button() == InputConstants.MOUSE_BUTTON_RIGHT ? -1 : 1), COUNTS.length);
			return true;
		}
		DevRow row = this.at(event.x(), event.y());
		if (row != null) {
			if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
				this.minecraft.keyboardHandler.setClipboard("/" + DevClient.command(row, COUNTS[counts]));
				this.minecraft.player.sendOverlayMessage(Component.translatable("dev.mistinn.copied"));
			} else {
				DevClient.use(row, COUNTS[counts]);
			}
			// typing goes on where it was only when the box itself is clicked
			this.setFocused(null);
			return true;
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		if (mouseX > this.right) {
			return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		}
		SCROLLED.put(this.place(), this.scroll() - scrollY * ROW * 2.0);
		SCROLLED.put(this.place(), this.scroll());
		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (DevClient.key().matches(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}
}
