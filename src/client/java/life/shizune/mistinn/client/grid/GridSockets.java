package life.shizune.mistinn.client.grid;

import life.shizune.mistinn.gear.Gear;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.tier.Tiers;
import life.shizune.mistinn.weapon.WeaponMaterial;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The places for what is worn: what lies in each, and what an empty one is for. */
final class GridSockets {
	private GridSockets() {
	}

	static void draw(final GuiGraphicsExtractor g, final GridPanel.SocketBox socket, final GridInventory inv) {
		ItemStack worn = socket.socket().worn(inv);
		int x = socket.x();
		int y = socket.y();
		int size = socket.size();
		int inset = (size - GridPanel.CELL) / 2;
		Item meant = meant(socket.socket());
		GridPanel.drawCellBack(g, x, y, size, worn.isEmpty() ? null : Tiers.of(worn));
		if (!worn.isEmpty()) {
			g.item(worn, x + inset, y + inset);
		} else if (meant != null) {
			g.item(meant.getDefaultInstance(), x, y);
			g.fill(x, y, x + GridPanel.CELL, y + GridPanel.CELL, 0xA02E2A26);
		} else if (socket.socket() == GridPanel.Socket.MOUTH && GridInventory.faceOf(inv.mask()) == Gear.Face.FULL) {
			// a whole-face mask covers the lower face too: shown there, dimmed
			g.item(inv.mask(), x + inset, y + inset);
			g.fill(x, y, x + size, y + size, 0xA0201C18);
		}
	}

	/** What an empty place shows faintly, or null for one that shows nothing. */
	private static @Nullable Item meant(final GridPanel.Socket socket) {
		return switch (socket) {
			case BELT -> MistinnItems.SKYTOW_CASE;
			case SCABBARD -> MistinnItems.SCABBARDS.get(WeaponMaterial.WOOD);
			default -> null;
		};
	}

	/** The words beside the pointer: the worn thing's own, or how to put one there. */
	static void tell(final GuiGraphicsExtractor g, final Font font, final GridPanel.Socket socket, final GridInventory inv, final int mouseX, final int mouseY) {
		ItemStack worn = socket.worn(inv);
		if (!worn.isEmpty()) {
			g.setTooltipForNextFrame(font, worn, mouseX, mouseY);
		} else if (meant(socket) != null) {
			g.setTooltipForNextFrame(font, Component.translatable(socket == GridPanel.Socket.BELT ? "gui.mistinn.belt_hint" : "gui.mistinn.scabbard_hint"), mouseX, mouseY);
		}
	}
}
