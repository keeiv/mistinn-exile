package life.shizune.mistinn.client.grid;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridActionPayload;
import life.shizune.mistinn.grid.GridInventory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** The small buttons by the grid panels: sort a compartment, or put away what the open chest holds the like of. */
public final class GridButtons {
	/** A button: what it asks for, of which compartment, and where it is on screen. */
	public record Button(int action, Area area, int x, int y, int width, int height) {
		boolean contains(final double mx, final double my) {
			return mx >= this.x && my >= this.y && mx < this.x + this.width && my < this.y + this.height;
		}
	}

	/** One to draw: what it asks for, of which compartment, its right edge and its row. */
	record Row(int action, Area area, int right, int y) {
	}

	/** The buttons drawn this frame, set by whoever draws the panel. */
	private static List<Button> shown = List.of();

	private GridButtons() {
	}

	/** The buttons drawn this frame. */
	public static List<Button> shown() {
		return shown;
	}

	/** Draws a button for each row whose compartment holds anything, and remembers them for clicks. */
	static void draw(final GuiGraphicsExtractor g, final GridInventory inv, final int mouseX, final int mouseY, final List<Row> rows) {
		Font font = Minecraft.getInstance().font;
		List<Button> buttons = new ArrayList<>();
		for (Row row : rows) {
			if (inv.items(row.area()).isEmpty()) {
				continue;
			}
			String key = row.action() == GridActionPayload.STOW ? "gui.mistinn.stow" : "gui.mistinn.sort";
			Component label = Component.translatable(key);
			int w = font.width(label) + 6;
			Button button = new Button(row.action(), row.area(), row.right() - w, row.y() - 2, w, 11);
			boolean hover = button.contains(mouseX, mouseY);
			g.fill(button.x(), button.y(), button.x() + w, button.y() + button.height(), hover ? 0xC06B5B3A : 0x80302820);
			g.outline(button.x(), button.y(), w, button.height(), hover ? 0xFFE9C46A : GridPanel.PANEL_LINE);
			g.text(font, label, button.x() + 3, button.y() + 2, hover ? 0xFFE9C46A : GridPanel.LABEL_DIM, false);
			if (hover) {
				g.setTooltipForNextFrame(font, Component.translatable(key + ".hint"), mouseX, mouseY);
			}
			buttons.add(button);
		}
		shown = List.copyOf(buttons);
	}

	/** The button under the mouse, or null. */
	static @org.jspecify.annotations.Nullable Button at(final double mx, final double my) {
		for (Button button : shown) {
			if (button.contains(mx, my)) {
				return button;
			}
		}
		return null;
	}

	static void clear() {
		shown = List.of();
	}
}
