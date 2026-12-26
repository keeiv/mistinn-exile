package life.shizune.mistinn.client.grid;

import life.shizune.mistinn.client.edge.EdgeBars;
import life.shizune.mistinn.gear.Gear;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.tier.Tiers;
import life.shizune.mistinn.weapon.WeaponMaterial;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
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
		GridDraw.drawCellBack(g, x, y, size, worn.isEmpty() ? null : Tiers.of(worn));
		if (!worn.isEmpty()) {
			g.item(worn, x + inset, y + inset);
			EdgeBars.placed(g, worn, x + inset, y + inset, GridPanel.CELL, GridPanel.CELL);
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

	/** What an empty place says of itself, or null for one that says nothing. */
	private static @Nullable String hint(final GridPanel.Socket socket) {
		return switch (socket) {
			case BELT -> "gui.mistinn.belt_hint";
			case SCABBARD -> "gui.mistinn.scabbard_hint";
			case NECKLACE -> "gui.mistinn.necklace_hint";
			default -> null;
		};
	}

	/** The grid with what is told of by itself put back into it: the belt, the scabbard and the necklace. */
	static GridInventory dressed(final LocalPlayer player, final GridInventory grid) {
		ItemStack belt = player.getAttachedOrElse(MistinnAttachments.BELT, ItemStack.EMPTY);
		ItemStack scabbard = player.getAttachedOrElse(MistinnAttachments.SCABBARD, ItemStack.EMPTY);
		ItemStack necklace = player.getAttachedOrElse(MistinnAttachments.NECKLACE, ItemStack.EMPTY);
		GridInventory belted = belt.isEmpty() ? grid : grid.withBelt(belt);
		GridInventory girt = scabbard.isEmpty() ? belted : belted.withScabbard(scabbard);
		return necklace.isEmpty() ? girt : girt.withNecklace(necklace);
	}

	/** The words beside the pointer: the worn thing's own, or how to put one there. */
	static void tell(final GuiGraphicsExtractor g, final Font font, final GridPanel.Socket socket, final GridInventory inv, final int mouseX, final int mouseY) {
		ItemStack worn = socket.worn(inv);
		if (!worn.isEmpty()) {
			g.setTooltipForNextFrame(font, worn, mouseX, mouseY);
		} else if (hint(socket) instanceof String said) {
			g.setTooltipForNextFrame(font, Component.translatable(said), mouseX, mouseY);
		}
	}
}
