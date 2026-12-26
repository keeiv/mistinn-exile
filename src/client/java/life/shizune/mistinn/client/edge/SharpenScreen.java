package life.shizune.mistinn.client.edge;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import life.shizune.mistinn.client.gear.FlashBlindClient;
import life.shizune.mistinn.client.grid.GridPanel;
import life.shizune.mistinn.client.grid.HunterScreen;
import life.shizune.mistinn.edge.Sharpening;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 選一把來磨: the hunter's own pack, as it opens for a whetstone. Everything in it lies in shadow but the weapons that have lost some
 * of their edge, which are lit; a left click on one of those puts the pack away and sits the hunter down with it. Nothing can
 * be moved, thrown or put on here.
 */
public final class SharpenScreen extends HunterScreen {
	private static final int SHADOW = 0xB0100E0C;
	private static final int GOLD = 0xFFE14A;
	private static final int PLATE = 0xE0181410;

	/** One weapon that can be sharpened, and the rectangle it lies in, in the window's own units. */
	private record Lit(Sharpening.Where where, ItemStack stack, int x, int y, int width, int height) {
		boolean holds(final double mx, final double my) {
			return mx >= this.x && my >= this.y && mx < this.x + this.width && my < this.y + this.height;
		}
	}

	private final Sharpening.Where stone;
	private List<Lit> lit = List.of();

	public SharpenScreen(final Player player, final Sharpening.Where stone) {
		super(player);
		this.stone = stone;
	}

	/** A stone was used: the pack opens to choose from, unless there is nothing to sharpen or nowhere to sit; then it says which. */
	public static void open(final Sharpening.Where stone) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || !GridPanel.active() || life.shizune.mistinn.client.medical.TreatmentClient.busy()) {
			return;
		}
		String refusal = Sharpening.refusal(player);
		if (refusal == null && Sharpening.worn(player).isEmpty()) {
			refusal = "message.mistinn.sharpen.none";
		}
		if (refusal != null) {
			player.sendOverlayMessage(Component.translatable(refusal));
			return;
		}
		mc.getSoundManager().play(SimpleSoundInstance.forUI(MistinnSounds.REPAIR_OPEN, 1.0F, 0.5F));
		mc.gui.setScreen(new SharpenScreen(player, stone));
	}

	@Override
	public void extractContents(final GuiGraphicsExtractor g, final int mouseX, final int mouseY, final float a) {
		super.extractContents(g, mouseX, mouseY, a);
		LocalPlayer player = this.minecraft == null ? null : this.minecraft.player;
		if (player == null) {
			return;
		}
		this.lit = this.shade(g, player);
		// a slow breath of light, so the eye goes to them at once
		float breath = 0.5F + 0.5F * Mth.sin((System.nanoTime() % 1_600_000_000L) / 1.6E9F * Mth.TWO_PI);
		for (Lit each : this.lit) {
			boolean over = each.holds(mouseX, mouseY);
			int frame = (over ? 0xFF : 0x90 + Math.round(0x60 * breath)) << 24 | GOLD;
			g.fill(each.x(), each.y(), each.x() + each.width(), each.y() + each.height(), (over ? 0x48 : 0x14 + Math.round(0x18 * breath)) << 24 | GOLD);
			g.outline(each.x() - 1, each.y() - 1, each.width() + 2, each.height() + 2, frame);
			if (over) {
				g.outline(each.x() - 2, each.y() - 2, each.width() + 4, each.height() + 4, 0x70000000 | GOLD);
			}
		}
		Component title = Component.translatable("gui.mistinn.sharpen.choose");
		int width = this.font.width(title) + 12;
		int x = (this.width - width) / 2;
		int y = Math.max(1, this.topPos - 15);
		g.fill(x, y, x + width, y + 13, PLATE);
		g.outline(x, y, width, 13, 0xFF000000 | GOLD);
		g.text(this.font, title, x + 6, y + 3, 0xFFF4E8C0, false);
	}

	/** Lays the shadow over everything that lies about, and returns what is left out of it. */
	private List<Lit> shade(final GuiGraphicsExtractor g, final LocalPlayer player) {
		List<Lit> found = new java.util.ArrayList<>();
		List<Sharpening.Where> worn = Sharpening.worn(player);
		for (int i = 0; i < this.menu.slots.size(); i++) {
			Slot slot = this.menu.slots.get(i);
			if (!slot.isActive() || slot.x < 0) {
				continue;
			}
			int x = this.leftPos + slot.x;
			int y = this.topPos + slot.y;
			Sharpening.Where where = Sharpening.Where.slot(inventorySlot(i));
			if (worn.contains(where) && FlashBlindClient.told(slot.getItem())) {
				found.add(new Lit(where, slot.getItem(), x, y, 16, 16));
			} else {
				g.fill(x, y, x + 16, y + 16, SHADOW);
			}
		}
		GridInventory grid = GridPanel.inventory(player);
		GridPanel.Layout laid = this.laidOut();
		for (GridPanel.SocketBox socket : laid.sockets()) {
			g.fill(socket.x(), socket.y(), socket.x() + socket.size(), socket.y() + socket.size(), SHADOW);
		}
		for (Area area : Area.values()) {
			for (Placed placed : grid.items(area)) {
				for (GridPanel.Box box : laid.boxes()) {
					if (box.area() != area || box.section() != placed.section()) {
						continue;
					}
					int x = box.x() + placed.x() * GridPanel.CELL;
					int y = box.y() + placed.y() * GridPanel.CELL;
					int w = placed.width() * GridPanel.CELL;
					int h = placed.height() * GridPanel.CELL;
					Sharpening.Where where = Sharpening.Where.spot(QuickUse.Spot.of(area, placed));
					if (worn.contains(where) && FlashBlindClient.told(placed.stack())) {
						found.add(new Lit(where, placed.stack(), x, y, w, h));
					} else {
						g.fill(x, y, x + w, y + h, SHADOW);
					}
				}
			}
		}
		return found;
	}

	/** Which of the hunter's slots a slot of the menu shows, or -1 for one that holds no weapon to sharpen. */
	private static int inventorySlot(final int menuSlot) {
		if (menuSlot >= InventoryMenu.USE_ROW_SLOT_START && menuSlot < InventoryMenu.USE_ROW_SLOT_END) {
			return menuSlot - InventoryMenu.USE_ROW_SLOT_START;
		}
		return menuSlot == InventoryMenu.SHIELD_SLOT ? Inventory.SLOT_OFFHAND : -1;
	}

	private @Nullable Lit at(final double mx, final double my) {
		for (Lit each : this.lit) {
			if (each.holds(mx, my)) {
				return each;
			}
		}
		return null;
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		Lit chosen = event.button() == InputConstants.MOUSE_BUTTON_LEFT ? this.at(event.x(), event.y()) : null;
		if (chosen != null) {
			ClientPlayNetworking.send(new Sharpening.ChosenPayload(this.stone, chosen.where()));
			this.onClose();
		}
		// whatever else was clicked stays as it lies
		return true;
	}

	@Override
	public boolean mouseReleased(final MouseButtonEvent event) {
		return true;
	}

	@Override
	public boolean mouseDragged(final MouseButtonEvent event, final double dx, final double dy) {
		return true;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (event.isEscape() || this.minecraft.options.keyInventory.matches(event)) {
			this.onClose();
		}
		return true;
	}

	/** For the client game test: the middle of the first lit weapon, or null. */
	public double @Nullable [] firstLit() {
		return this.lit.isEmpty() ? null : new double[] {this.lit.getFirst().x() + this.lit.getFirst().width() / 2.0, this.lit.getFirst().y() + this.lit.getFirst().height() / 2.0};
	}

	/** For the client game test: how many weapons are lit. */
	public int litCount() {
		return this.lit.size();
	}
}
