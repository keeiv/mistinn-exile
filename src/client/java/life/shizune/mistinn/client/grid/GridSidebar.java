package life.shizune.mistinn.client.grid;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.client.grid.GridPanel.Arrange;
import life.shizune.mistinn.client.grid.GridPanel.Box;
import life.shizune.mistinn.client.grid.GridPanel.Layout;
import life.shizune.mistinn.client.grid.GridPanel.Socket;
import life.shizune.mistinn.client.grid.GridPanel.SocketBox;
import life.shizune.mistinn.client.tier.TierText;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridActionPayload;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridStow;
import life.shizune.mistinn.tier.Tiers;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import static life.shizune.mistinn.client.grid.GridPanel.CELL;
import static life.shizune.mistinn.client.grid.GridPanel.GAP;
import static life.shizune.mistinn.client.grid.GridPanel.LABEL;
import static life.shizune.mistinn.client.grid.GridPanel.LABEL_DIM;
import static life.shizune.mistinn.client.grid.GridPanel.PANEL;
import static life.shizune.mistinn.client.grid.GridPanel.PANEL_LINE;

/** The two inventory panels beside an open container. */
record GridSidebar(Layout layout, int packTitleY) {
	/** Names are never made smaller than this; one that is still too long is cut short. */
	private static final float SMALLEST = 0.7F;
	/** The empty edge of a panel round its cells. */
	private static final int RIM = 4;

	/** The layout beside a container screen: pockets, sockets and safe box left, rig and backpack right. */
	static GridSidebar beside(final GridInventory inv, final int leftPos, final int topPos, final int imageWidth, final int guiWidth, final int guiHeight,
		final boolean book, final Font font) {
		List<Box> boxes = new ArrayList<>();
		List<SocketBox> sockets = new ArrayList<>();
		int colWidth = 4 * CELL + 3 * GAP;
		// an open recipe book lies where the left panel does: the panel is put away until it is shut
		int lx = book ? -1000 : Math.max(4, leftPos - colWidth - 10);
		int ly = topPos + 12;
		for (int i = 0; i < 4; i++) {
			boxes.add(new Box(Area.POCKETS, i, lx + i * (CELL + GAP), ly, 1, 1));
		}
		int socketY = ly + CELL + 22;
		sockets.add(new SocketBox(Socket.BACKPACK, lx, socketY, CELL));
		sockets.add(new SocketBox(Socket.RIG, lx + CELL + 2 * GAP + 20, socketY, CELL));
		int safeY = socketY + 18 + 22;
		sockets.add(new SocketBox(Socket.BELT, lx + colWidth - CELL, safeY, CELL));
		sockets.add(new SocketBox(Socket.SCABBARD, lx + colWidth - CELL, safeY + CELL + GAP, CELL));
		sockets.add(new SocketBox(Socket.NECKLACE, lx + colWidth - CELL, safeY + 2 * (CELL + GAP), CELL));
		int safe = inv.safeSize();
		boxes.add(new Box(Area.SAFE, 0, lx, safeY, safe, safe));
		int leftBottom = safeY + Math.max(safe * CELL, 3 * CELL + 2 * GAP) + 6;

		int rx = leftPos + imageWidth + 10;
		int maxWidth = Math.max(4 * CELL, guiWidth - 6 - rx);
		// the first arrangement the window has the height for, else the shortest; one still too tall starts higher up
		Arrange chosen = Arrange.SMALL_ABOVE;
		int tall = Integer.MAX_VALUE;
		for (Arrange arrange : new Arrange[] {Arrange.SMALL_ABOVE, Arrange.SMALL_BESIDE, Arrange.FLOW}) {
			List<Box> tried = new ArrayList<>();
			int needs = packs(tried, inv, rx, topPos, maxWidth, arrange)[1] + 6 - topPos;
			if (tall < Integer.MAX_VALUE && tried.stream().anyMatch(box -> box.x() + box.width() * CELL > rx + maxWidth)) {
				// the small ones beside the large would stand past the window's edge
				continue;
			}
			if (needs < tall) {
				chosen = arrange;
				tall = needs;
			}
			if (topPos + needs <= guiHeight - 4) {
				break;
			}
		}
		int top = Math.min(topPos, Math.max(2, guiHeight - 4 - tall));
		int[] placed = packs(boxes, inv, rx, top, maxWidth, chosen);
		int packTitle = placed[0];
		int bottom = placed[1];
		int right = rx + 4 * CELL;
		for (Box box : boxes) {
			if (box.area() == Area.RIG || box.area() == Area.BACKPACK) {
				right = Math.max(right, box.x() + box.width() * CELL);
			}
		}
		// as wide as the names above the cells need, where the window has the room
		right = Math.max(right, Math.min(guiWidth - 6, rx + Math.max(titleWidth(font, inv.rig()), titleWidth(font, inv.backpack()))));
		return new GridSidebar(new Layout(List.copyOf(boxes), List.copyOf(sockets), List.of(
			new int[] {lx - 4, topPos, lx + colWidth + 4, leftBottom},
			new int[] {rx - 4, top, right + 4, Math.max(bottom, top + 30) + 6}
		), true), packTitle);
	}

	/** Whether all of it is on the screen and clear of the container's window, but for the panels' own rims. */
	boolean fits(final int leftPos, final int guiWidth, final int guiHeight) {
		int[] left = this.layout.panels().get(0);
		int[] right = this.layout.panels().get(1);
		return (left[2] < 0 || left[2] <= leftPos + RIM && left[3] <= guiHeight + RIM)
			&& right[1] >= 0 && right[2] <= guiWidth + RIM && right[3] <= guiHeight + RIM;
	}

	/** The rig's cells and the backpack's under them, from {@code top} down: where the backpack's name goes, and the foot of it all. */
	private static int[] packs(final List<Box> boxes, final GridInventory inv, final int x, final int top, final int maxWidth, final Arrange arrange) {
		int y = top + 12;
		if (!inv.shape(Area.RIG).sections().isEmpty()) {
			y = GridPanel.placeSections(boxes, Area.RIG, inv.shape(Area.RIG), x, y, maxWidth, arrange)[1] + 12;
		}
		return new int[] {y - 10, GridPanel.placeSections(boxes, Area.BACKPACK, inv.shape(Area.BACKPACK), x, y, maxWidth, arrange)[1]};
	}

	/** Whether a recipe book lies open beside the window. */
	static boolean book(final net.minecraft.client.Minecraft mc) {
		return mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen<?> screen
			&& ((life.shizune.mistinn.client.mixin.RecipeBookScreenAccessor) screen).mistinn$book().isVisible();
	}

	/** The room a worn pack's name and the button beside it take. */
	private static int titleWidth(final Font font, final ItemStack worn) {
		return worn.isEmpty() ? 0 : font.width(TierText.name(worn)) + sortWidth(font);
	}

	private static int sortWidth(final Font font) {
		return font.width(Component.translatable("gui.mistinn.sort")) + 9;
	}

	void render(final GuiGraphicsExtractor g, final Font font, final GridInventory inv, final AbstractContainerMenu menu,
			final int leftPos, final int topPos, final int mouseX, final int mouseY) {
		Layout l = this.layout;
		for (int[] p : l.panels()) {
			g.fill(p[0], p[1], p[2], p[3], PANEL);
			g.outline(p[0], p[1], p[2] - p[0], p[3] - p[1], PANEL_LINE);
		}
		int[] left = l.panels().get(0);
		int[] right = l.panels().get(1);
		g.text(font, Component.translatable("gui.mistinn.pockets"), left[0] + 4, left[1] + 3, LABEL, false);
		SocketBox pack = l.sockets().get(0);
		SocketBox rig = l.sockets().get(1);
		SocketBox belt = l.sockets().get(2);
		caption(g, font, Component.translatable("gui.mistinn.belt"), belt.x() - 2, belt.y() - 10, 20, LABEL);
		caption(g, font, Component.translatable("gui.mistinn.backpack_slot"), pack.x(), pack.y() - 10, rig.x() - pack.x() - 3, LABEL);
		caption(g, font, Component.translatable("gui.mistinn.rig_slot"), rig.x(), rig.y() - 10, left[2] - rig.x() - 2, LABEL);
		g.text(font, Component.translatable("gui.mistinn.safe"), left[0] + 4, pack.y() + 18 + 12, LABEL, false);
		int titleY = right[1] + 3;
		int titleWidth = right[2] - right[0] - 8;
		int sortWidth = sortWidth(font);
		if (!inv.rig().isEmpty()) {
			int room = inv.items(Area.RIG).isEmpty() ? titleWidth : titleWidth - sortWidth;
			title(g, font, TierText.name(inv.rig()), right[0] + 4, titleY, room, Tiers.of(inv.rig()).color);
			titleY = this.packTitleY;
		}
		ItemStack worn = inv.backpack();
		Component packTitle = worn.isEmpty() ? Component.translatable("gui.mistinn.no_backpack") : TierText.name(worn);
		int packRoom = inv.items(Area.BACKPACK).isEmpty() ? titleWidth : titleWidth - sortWidth;
		title(g, font, packTitle, right[0] + 4, titleY, packRoom, worn.isEmpty() ? LABEL_DIM : Tiers.of(worn).color);
		GridPanel.draw(g, menu, l, leftPos, topPos, mouseX, mouseY);
		int rigTitle = right[1] + 3;
		List<GridButtons.Row> rows = new ArrayList<>(List.of(new GridButtons.Row(GridActionPayload.SORT, Area.RIG, right[2] - 3, rigTitle),
			new GridButtons.Row(GridActionPayload.SORT, Area.BACKPACK, right[2] - 3, this.packTitleY)));
		if (GridStow.storage(menu) && menu.getCarried().isEmpty()) {
			// under the backpack it empties, and on the screen however tall that is
			rows.add(new GridButtons.Row(GridActionPayload.STOW, Area.BACKPACK, right[2], Math.min(right[3] + 5, g.guiHeight() - 11)));
		}
		GridButtons.draw(g, inv, mouseX, mouseY, rows);
		if (!menu.getCarried().isEmpty()) {
			g.text(font, Component.translatable("gui.mistinn.rotate_hint"), right[0] + 4, right[3] + 3, LABEL_DIM, true);
		}
	}

	/** A worn pack's name, kept inside the room it has: a little smaller, and past that cut short. */
	private static void title(final GuiGraphicsExtractor g, final Font font, final Component text, final int x, final int y, final int width, final int colour) {
		int room = (int) (width / SMALLEST);
		if (font.width(text) <= room) {
			caption(g, font, text, x, y, width, colour);
			return;
		}
		FormattedText cut = FormattedText.composite(font.substrByWidth(text, Math.max(0, room - font.width("…"))), FormattedText.of("…"));
		written(g, font, Language.getInstance().getVisualOrder(cut), x, y, SMALLEST, colour);
	}

	/** Keep longer translations inside the space between adjacent sockets. */
	static void caption(final GuiGraphicsExtractor g, final Font font, final Component text, final int x, final int y, final int width, final int colour) {
		written(g, font, text.getVisualOrderText(), x, y, Math.min(1.0F, (float) Math.max(1, width) / Math.max(1, font.width(text))), colour);
	}

	private static void written(final GuiGraphicsExtractor g, final Font font, final FormattedCharSequence text, final int x, final int y, final float scale, final int colour) {
		g.pose().pushMatrix();
		g.pose().translate(x, y + (1.0F - scale) * 4.0F);
		g.pose().scale(scale, scale);
		g.text(font, text, 0, 0, colour, false);
		g.pose().popMatrix();
	}
}
