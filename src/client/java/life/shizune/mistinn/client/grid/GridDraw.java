package life.shizune.mistinn.client.grid;

import static life.shizune.mistinn.client.grid.GridPanel.CELL;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.client.edge.EdgeBars;
import life.shizune.mistinn.client.tier.TierPaint;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridLogic;
import life.shizune.mistinn.grid.ItemSizes;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.tier.Tier;
import life.shizune.mistinn.tier.Tiers;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

/** How the grid is painted: a bare cell, an item on its tier colour, and where the one being carried would land. */
public final class GridDraw {
	private GridDraw() {
	}

	public static void drawCellBack(final GuiGraphicsExtractor g, final int x, final int y, final int size, final @Nullable Tier tier) {
		TierPaint.cell(g, x, y, size, size, tier, 0x90);
	}

	/**
	 * The item on its tier colour, drawn as large as its footprint allows, turned if rotated.
	 * Backpacks, rigs and the medical column items with a grid sprite fill their whole footprint with
	 * it; every other item keeps its square icon so it is never stretched (a pouch upright, a sword
	 * corner to corner).
	 */
	public static void drawPlaced(final GuiGraphicsExtractor g, final Font font, final Placed placed, final int x, final int y) {
		int w = placed.width();
		int h = placed.height();
		Tier tier = Tiers.of(placed.stack());
		TierPaint.cell(g, x, y, w * CELL, h * CELL, tier, 0x88);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(x + w * CELL / 2.0F, y + h * CELL / 2.0F);
		int[] upright = ItemSizes.of(placed.stack());
		Identifier sprite = GridSprites.of(placed.stack().getItem());
		if (sprite != null) {
			// drawn upright, then turned with the footprint when the item lies on its side
			if (placed.rotated()) {
				pose.rotate((float) (Math.PI / 2));
			}
			int sw = upright[0] * CELL;
			int sh = upright[1] * CELL;
			int density = GridSprites.texelsPerCell(placed.stack().getItem());
			int tw = upright[0] * density;
			int th = upright[1] * density;
			g.blit(RenderPipelines.GUI_TEXTURED, sprite, -sw / 2, -sh / 2, 0.0F, 0.0F, sw, sh, tw, th, tw, th);
		} else if (GridSprites.uprightIcon(placed.stack().getItem())) {
			// a pouch or a bottle without column art: upright, as large as the short side allows,
			// centred, never past the footprint (whichever way the footprint lies)
			float scale = Math.max(1, Math.min(w, h));
			pose.scale(scale, scale);
			g.item(placed.stack(), -8, -8);
		} else if (upright[1] >= 2 * upright[0]) {
			// long things (swords, sticks) are drawn corner to corner in vanilla: stand them up
			// along the footprint's long side, as large as it allows
			float scale = Math.min(upright[1] * 0.68F, upright[0] * 1.6F);
			pose.rotate((float) (placed.rotated() ? Math.PI / 4 : -Math.PI / 4));
			pose.scale(scale, scale);
			g.item(placed.stack(), -8, -8);
		} else {
			float scale = Math.max(1, Math.min(w, h));
			if (placed.rotated()) {
				pose.rotate((float) (Math.PI / 2));
			}
			pose.scale(scale, scale);
			g.item(placed.stack(), -8, -8);
		}
		pose.popMatrix();
		EdgeBars.placed(g, placed.stack(), x, y, w * CELL, h * CELL);
		if (placed.stack().getCount() > 1) {
			String count = Integer.toString(placed.stack().getCount());
			g.text(font, count, x + w * CELL - font.width(count) - 1, y + h * CELL - 9, 0xFFFFFFFF, true);
		}
	}

	/** Where the carried item would land: green if it fits (or stacks), red if not. */
	static void drawGhost(final GuiGraphicsExtractor g, final GridInventory inv, final ItemStack carried, final boolean rotated,
		final GridPanel.Hover h, final GridPanel.Layout l) {
		GridPanel.Box box = GridPanel.boxFor(l, h.area(), h.section());
		if (box == null) {
			return;
		}
		int[] size = ItemSizes.of(carried);
		int w = rotated ? size[1] : size[0];
		int hh = rotated ? size[0] : size[1];
		boolean ok;
		int x = box.x() + h.cx() * CELL;
		int y = box.y() + h.cy() * CELL;
		if (h.index() >= 0) {
			Placed lying = inv.items(h.area()).get(h.index());
			ItemStack there = lying.stack();
			if (ItemStack.isSameItemSameComponents(there, carried)) {
				ok = there.getCount() < there.getMaxStackSize();
			} else {
				// a different item: the two trade places, if the carried one fits where that one lay
				List<Placed> without = new ArrayList<>(inv.items(h.area()));
				without.remove(h.index());
				Placed swapped = GridLogic.spotFor(inv.shape(h.area()), without, carried, rotated,
					new int[] {lying.section(), lying.x(), lying.y()}, new int[] {h.section(), h.cx(), h.cy()});
				ok = swapped != null && (swapped.section() == lying.section() && swapped.x() == lying.x() && swapped.y() == lying.y()
					|| swapped.section() == h.section() && swapped.x() == h.cx() && swapped.y() == h.cy());
				if (ok) {
					GridPanel.Box at = GridPanel.boxFor(l, h.area(), swapped.section());
					if (at != null) {
						x = at.x() + swapped.x() * CELL;
						y = at.y() + swapped.y() * CELL;
						w = swapped.width();
						hh = swapped.height();
					}
				}
			}
		} else {
			ok = GridLogic.canStore(carried) && GridLogic.fits(inv.shape(h.area()), inv.items(h.area()), h.section(), h.cx(), h.cy(), w, hh, -1);
		}
		g.fill(x, y, x + w * CELL, y + hh * CELL, ok ? 0x6040C060 : 0x60D04040);
	}
}
