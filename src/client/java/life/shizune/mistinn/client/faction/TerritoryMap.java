package life.shizune.mistinn.client.faction;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.client.worldmap.ExploredMap;
import life.shizune.mistinn.client.worldmap.ExploredMapScreen;
import life.shizune.mistinn.faction.Camp;
import life.shizune.mistinn.faction.Camps;
import life.shizune.mistinn.faction.Faction;
import life.shizune.mistinn.faction.Hold;
import life.shizune.mistinn.faction.Territory;
import life.shizune.mistinn.faction.Village;
import life.shizune.mistinn.faction.Villages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** The factions' ground on the hunter's map: each square that has been seen, washed in its holder's colour, with a line where it meets another's. */
public final class TerritoryMap {
	private static final int WASH = 0x38000000;
	private static final int LINE = 0xC0000000;
	private static final int EMPTIED = 0xFF8A8A8A;

	private TerritoryMap() {
	}

	public static void draw(final GuiGraphicsExtractor g, final ExploredMapScreen map) {
		Minecraft mc = Minecraft.getInstance();
		List<Hold> view = mc.level == null || mc.level.dimension() != Level.OVERWORLD ? null : mc.level.getAttached(Territory.VIEW);
		if (view == null) {
			return;
		}
		Map<Long, Faction> held = new HashMap<>();
		for (Hold hold : view) {
			if (hold.owner().isPresent() && seen(hold)) {
				held.put(hold.key(), hold.owner().get());
			}
		}
		Font font = mc.font;
		for (Hold hold : view) {
			Faction whose = held.get(hold.key());
			if (whose == null) {
				continue;
			}
			double[] from = map.toScreen(hold.x() * (double) Hold.SIDE, hold.z() * (double) Hold.SIDE);
			double[] to = map.toScreen((hold.x() + 1.0) * Hold.SIDE, (hold.z() + 1.0) * Hold.SIDE);
			int x0 = (int) Math.floor(from[0]);
			int y0 = (int) Math.floor(from[1]);
			int x1 = (int) Math.floor(to[0]);
			int y1 = (int) Math.floor(to[1]);
			g.fill(x0, y0, x1, y1, WASH | whose.colour);
			int line = LINE | whose.colour;
			boolean west = held.get(Hold.key(hold.x() - 1, hold.z())) != whose;
			if (west) {
				g.fill(x0, y0, x0 + 1, y1, line);
			}
			if (held.get(Hold.key(hold.x() + 1, hold.z())) != whose) {
				g.fill(x1 - 1, y0, x1, y1, line);
			}
			if (held.get(Hold.key(hold.x(), hold.z() - 1)) != whose) {
				g.fill(x0, y0, x1, y0 + 1, line);
			}
			if (held.get(Hold.key(hold.x(), hold.z() + 1)) != whose) {
				g.fill(x0, y1 - 1, x1, y1, line);
			}
			// named once along a run of squares, and only with room for it
			Component name = whose.title();
			if (west && font.width(name) + 6 < x1 - x0) {
				g.text(font, name, x0 + 4, y0 + 4, 0xFFFFFFFF, true);
			}
		}
		villages(g, map, mc.level.getAttached(Villages.VIEW));
		camps(g, map, mc.level.getAttached(Camps.VIEW));
	}

	/** The villages as they lie, whichever squares they are on: a line round each in the villagers' colour, or grey round one with nobody left in it. */
	private static void villages(final GuiGraphicsExtractor g, final ExploredMapScreen map, final @Nullable List<Village> view) {
		if (view == null) {
			return;
		}
		for (Village village : view) {
			if (!ExploredMap.seen(village.middleX(), village.middleZ())) {
				continue;
			}
			double[] from = map.toScreen(village.west(), village.north());
			double[] to = map.toScreen(village.east() + 1.0, village.south() + 1.0);
			g.outline((int) Math.floor(from[0]), (int) Math.floor(from[1]), (int) Math.ceil(to[0] - from[0]), (int) Math.ceil(to[1] - from[1]),
				village.lived() ? 0xFF000000 | Faction.VILLAGE.colour : EMPTIED);
		}
	}

	/** The camps come upon: a fire in the colour of those who keep it, grey once it is out. */
	private static void camps(final GuiGraphicsExtractor g, final ExploredMapScreen map, final @Nullable List<Camp> view) {
		if (view == null) {
			return;
		}
		for (Camp camp : view) {
			if (ExploredMap.seen(camp.fire().getX(), camp.fire().getZ())) {
				double[] at = map.toScreen(camp.fire().getX() + 0.5, camp.fire().getZ() + 0.5);
				camp(g, (int) Math.floor(at[0]), (int) Math.floor(at[1]), camp.kept() ? 0xFF000000 | camp.whose().colour : EMPTIED);
			}
		}
	}

	/** A camp's mark: a tent, dark round the edge. */
	public static void camp(final GuiGraphicsExtractor g, final int x, final int y, final int colour) {
		for (int row = 0; row <= 4; row++) {
			g.fill(x - row - 1, y - 3 + row, x + row + 2, y - 2 + row, 0xFF14100C);
		}
		g.fill(x - 5, y + 2, x + 6, y + 3, 0xFF14100C);
		for (int row = 1; row <= 4; row++) {
			g.fill(x - row + 1, y - 3 + row, x + row, y - 2 + row, colour);
		}
		g.fill(x, y, x + 1, y + 2, 0xFF14100C);
	}

	/** Whether some of the square has been seen: its middle, or halfway out to a corner. */
	private static boolean seen(final Hold hold) {
		int out = Hold.SIDE / 4;
		return ExploredMap.seen(hold.middleX(), hold.middleZ()) || ExploredMap.seen(hold.middleX() - out, hold.middleZ() - out)
			|| ExploredMap.seen(hold.middleX() + out, hold.middleZ() - out) || ExploredMap.seen(hold.middleX() - out, hold.middleZ() + out)
			|| ExploredMap.seen(hold.middleX() + out, hold.middleZ() + out);
	}
}
