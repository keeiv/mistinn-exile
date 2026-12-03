package life.shizune.mistinn.client.epic;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.worldmap.ExploredMapScreen;
import life.shizune.mistinn.epic.EpicGoals;
import life.shizune.mistinn.epic.EpicState;
import life.shizune.mistinn.epic.EpicStep;
import life.shizune.mistinn.epic.EpicTravel;
import life.shizune.mistinn.udasru.UdasruPlaces;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.Nullable;

/**
 * Udasru on the hunter's map. Under what they have seen lies the land's own parchment map, shown only round the bell
 * towers they have rung (as a tower's bell is heard, its country is drawn); over it the towers (gold once rung, a click
 * carries the hunter to one), the four great bells, and in yellow the places the objective names. Once the epic is written the parchment is the one with
 * 「禁區」 struck out.
 */
public final class EpicMap {
	private static final Identifier PARCHMENT = Mistinn.id("textures/gui/udasru/udasru_map.png");
	private static final Identifier PARCHMENT_AFTER = Mistinn.id("textures/gui/udasru/udasru_map_after.png");
	/** The parchment covers the drawn land: this many blocks across, from this corner. */
	private static final int SPAN = 4096;
	private static final int CORNER = -2048;
	/** The parchment is shown in cells this many blocks across. */
	private static final int CELL = 64;
	private static final int PICK = 7;
	/** How far in from the screen's sides, and from its top and bottom, a far place's dot is pinned. */
	private static final int EDGE_SIDE = 14;
	private static final int EDGE_TOP = ExploredMapScreen.TOP + 12;

	private EpicMap() {
	}

	private static @Nullable EpicState state() {
		return EpicClient.state(Minecraft.getInstance());
	}

	/** The land's parchment, round every rung tower. */
	public static void base(final GuiGraphicsExtractor g, final ExploredMapScreen map) {
		EpicState state = state();
		if (state == null) {
			return;
		}
		Identifier texture = state.at() == EpicStep.ENDED ? PARCHMENT_AFTER : PARCHMENT;
		for (int cx = 0; cx < SPAN / CELL; cx++) {
			for (int cz = 0; cz < SPAN / CELL; cz++) {
				int x0 = CORNER + cx * CELL;
				int z0 = CORNER + cz * CELL;
				if (!shown(state, x0 + CELL / 2, z0 + CELL / 2)) {
					continue;
				}
				double[] from = map.toScreen(x0, z0);
				double[] to = map.toScreen(x0 + CELL, z0 + CELL);
				if (to[0] < 0 || to[1] < 0 || from[0] > map.width || from[1] > map.height) {
					continue;
				}
				float u0 = (float) cx * CELL / SPAN;
				float v0 = (float) cz * CELL / SPAN;
				g.blit(texture, (int) Math.floor(from[0]), (int) Math.floor(from[1]), (int) Math.ceil(to[0]), (int) Math.ceil(to[1]),
					u0, u0 + (float) CELL / SPAN, v0, v0 + (float) CELL / SPAN);
			}
		}
	}

	/** Whether the parchment shows at a place: near a tower that has rung. */
	private static boolean shown(final EpicState state, final int x, final int z) {
		for (UdasruPlaces.Tower tower : UdasruPlaces.Tower.values()) {
			if (state.rungTower(tower.bit()) && Math.hypot(x - tower.x, z - tower.z) < UdasruPlaces.Tower.SHOWS) {
				return true;
			}
		}
		return false;
	}

	/** The towers and the great bells. */
	public static void icons(final GuiGraphicsExtractor g, final ExploredMapScreen map) {
		EpicState state = state();
		if (state == null) {
			return;
		}
		for (UdasruPlaces.GreatBell bell : UdasruPlaces.GreatBell.values()) {
			if (!shown(state, bell.x, bell.z)) {
				continue;
			}
			double[] at = map.toScreen(bell.x + 0.5, bell.z + 0.5);
			boolean rung = (state.bells() & bell.bit()) != 0;
			drawBell(g, (int) at[0], (int) at[1], rung ? 0xFFE8C060 : (state.beasts() & bell.bit()) != 0 ? 0xFFB07A3C : 0xFFC0503A, 3);
		}
		for (UdasruPlaces.Tower tower : UdasruPlaces.Tower.values()) {
			double[] at = map.toScreen(tower.x + 0.5, tower.z + 0.5);
			boolean rung = state.rungTower(tower.bit());
			if (rung || shown(state, tower.x, tower.z) || life.shizune.mistinn.client.worldmap.ExploredMap.seen(tower.x, tower.z)) {
				drawBell(g, (int) at[0], (int) at[1], rung ? 0xFFF2D080 : 0xFF7A7468, 2);
			}
		}
		// over everything, the places the objective names: yellow dots with a slow ring, so the way is plain at a glance
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		// by the clock, not the game's ticks: the map may pause the game
		float beat = (System.currentTimeMillis() % 1500L) / 1500.0F;
		for (BlockPos goal : EpicGoals.of(state, mc.player.getX(), mc.player.getZ())) {
			int[] at = goalAt(map, goal);
			int x = at[0];
			int y = at[1];
			int ring = 4 + Math.round(beat * 5);
			int alpha = Math.round((1.0F - beat) * 200) << 24;
			g.fill(x - ring, y - ring, x + ring + 1, y - ring + 1, alpha | 0xF2D24A);
			g.fill(x - ring, y + ring, x + ring + 1, y + ring + 1, alpha | 0xF2D24A);
			g.fill(x - ring, y - ring, x - ring + 1, y + ring + 1, alpha | 0xF2D24A);
			g.fill(x + ring, y - ring, x + ring + 1, y + ring + 1, alpha | 0xF2D24A);
			life.shizune.mistinn.client.map.MinimapHud.drawWay(g, x, y);
		}
	}

	/**
	 * Where a place the objective names is drawn: where it lies, or, when that is off the screen, at the screen's edge on
	 * the line to it (clear of the title above and the line below), so the way is shown however the map is zoomed.
	 */
	private static int[] goalAt(final ExploredMapScreen map, final BlockPos goal) {
		double[] at = map.toScreen(goal.getX() + 0.5, goal.getZ() + 0.5);
		double cx = map.width / 2.0;
		double cy = map.height / 2.0;
		double halfW = map.width / 2.0 - EDGE_SIDE;
		double halfH = map.height / 2.0 - EDGE_TOP;
		double dx = at[0] - cx;
		double dy = at[1] - cy;
		double k = Math.max(Math.abs(dx) / halfW, Math.abs(dy) / halfH);
		if (k > 1.0) {
			dx /= k;
			dy /= k;
		}
		return new int[] {(int) Math.round(cx + dx), (int) Math.round(cy + dy)};
	}

	/** The place the objective names under the pointer, if any. */
	private static @Nullable BlockPos goalUnder(final ExploredMapScreen map, final double mx, final double my) {
		EpicState state = state();
		Minecraft mc = Minecraft.getInstance();
		if (state == null || mc.player == null) {
			return null;
		}
		for (BlockPos goal : EpicGoals.of(state, mc.player.getX(), mc.player.getZ())) {
			int[] at = goalAt(map, goal);
			if (Math.abs(mx - at[0]) <= PICK && Math.abs(my - at[1]) <= PICK) {
				return goal;
			}
		}
		return null;
	}

	private static void drawBell(final GuiGraphicsExtractor g, final int x, final int y, final int colour, final int size) {
		g.fill(x - size - 1, y - size, x + size + 2, y + size + 2, 0xFF1A140C);
		g.fill(x - size, y - size + 1, x + size + 1, y + size + 1, colour);
		g.fill(x - size - 1, y + size, x + size + 2, y + size + 1, colour);
		g.fill(x, y - size - 1, x + 1, y - size + 1, 0xFF1A140C);
	}

	/** The tower under the pointer, if any has been rung or seen. */
	private static UdasruPlaces.@Nullable Tower towerUnder(final ExploredMapScreen map, final double mx, final double my) {
		EpicState state = state();
		if (state == null) {
			return null;
		}
		for (UdasruPlaces.Tower tower : UdasruPlaces.Tower.values()) {
			double[] at = map.toScreen(tower.x + 0.5, tower.z + 0.5);
			if (Math.abs(mx - at[0]) <= PICK && Math.abs(my - at[1]) <= PICK && state.rungTower(tower.bit())) {
				return tower;
			}
		}
		return null;
	}

	/** A click on a rung tower: the bell carries the hunter there. True if the click was the map's. */
	public static boolean click(final ExploredMapScreen map, final double mx, final double my) {
		UdasruPlaces.Tower tower = towerUnder(map, mx, my);
		if (tower == null) {
			return false;
		}
		ClientPlayNetworking.send(new EpicTravel.TowerPayload(tower.ordinal()));
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BELL_BLOCK, 1.0F, 1.2F));
		map.onClose();
		return true;
	}

	/** What a tower under the pointer says, or null. */
	public static @Nullable List<Component> tooltip(final ExploredMapScreen map, final double mx, final double my) {
		BlockPos goal = goalUnder(map, mx, my);
		EpicState state = state();
		Minecraft mc = Minecraft.getInstance();
		if (goal != null && state != null && mc.player != null) {
			List<Component> lines = new ArrayList<>();
			lines.add(Component.translatable("epic.mistinn.map.goal", Component.translatable(state.at().key())).withStyle(s -> s.withColor(EpicHud.WAY)));
			lines.add(Component.translatable("epic.mistinn.hud.way", Component.translatable("epic.mistinn.hunt.dir."
				+ EpicGoals.direction(goal, mc.player.getX(), mc.player.getZ())), (int) Math.round(EpicGoals.distance(goal, mc.player.getX(), mc.player.getZ()))));
			return lines;
		}
		UdasruPlaces.Tower tower = towerUnder(map, mx, my);
		if (tower == null) {
			return null;
		}
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("epic.mistinn.map.tower", Component.translatable("epic.mistinn.tower." + tower.id)));
		lines.add(Component.translatable("epic.mistinn.map.travel"));
		return lines;
	}
}
