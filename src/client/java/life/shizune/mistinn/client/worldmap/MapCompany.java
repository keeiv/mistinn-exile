package life.shizune.mistinn.client.worldmap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.bell.Rest;
import life.shizune.mistinn.client.map.MinimapHud;
import life.shizune.mistinn.client.team.MarkerClient;
import life.shizune.mistinn.client.team.TeamClient;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.story.StoryDeep;
import life.shizune.mistinn.story.StoryProgress;
import life.shizune.mistinn.story.StoryService;
import life.shizune.mistinn.team.MarkerService;
import life.shizune.mistinn.team.TeamPayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * What a hunter looks for on their map besides the land: where they rest, where the story goes next, the team's beacons and
 * the team. Each is held at the map's edge when it lies off it, as on the minimap, and says its name and how far it is
 * under the pointer.
 */
public final class MapCompany {
	/** How near the pointer has to be to a mark. */
	private static final int PICK = 6;
	/** How far inside the map's edge a mark lying off it is held. */
	private static final int INSET = 8;

	/** One mark: how it is drawn, what it is called, what the legend calls its kind, and the world column it stands on. */
	public record Spot(MapChrome.Mark mark, Component name, Component kind, double x, double z) {
	}

	private MapCompany() {
	}

	/** Every such mark for the hunter now, the ones drawn on top last. */
	public static List<Spot> spots(final LocalPlayer player) {
		List<Spot> spots = new ArrayList<>();
		for (MarkerService.Marker marker : MarkerClient.markers()) {
			if (marker.dimension().equals(Level.OVERWORLD.identifier())) {
				Component kind = Component.translatable("block.mistinn.marker_beacon");
				Component name = marker.name().isEmpty() ? kind : Component.literal(marker.name());
				spots.add(at((g, x, y) -> MarkerClient.diamond(g, x, y, 0xFF000000 | marker.colour()), name, kind, marker.pos()));
			}
		}
		GlobalPos bell = player.getAttached(MistinnAttachments.BELL);
		if (bell != null && bell.dimension() == Level.OVERWORLD) {
			Component kind = Component.translatable("gui.mistinn.map.legend.bell");
			spots.add(at(MinimapHud::drawBell, kind, kind, bell.pos()));
		}
		Rest rest = player.getAttached(MistinnAttachments.REST);
		if (rest != null) {
			Component kind = Component.translatable("gui.mistinn.map.legend.bed");
			rest.bed().filter(pos -> pos.dimension() == Level.OVERWORLD).ifPresent(pos -> spots.add(at(MinimapHud::drawBed, kind, kind, pos.pos())));
		}
		StoryProgress story = player.getAttached(StoryService.PROGRESS);
		if (story != null && StoryDeep.dimension(story.step()) == Level.OVERWORLD) {
			Component kind = Component.translatable("gui.mistinn.map.legend.goal");
			story.target().ifPresent(goal -> spots.add(at(MinimapHud::drawGoal, kind, kind, goal)));
		}
		for (TeamPayload.Member member : TeamClient.members()) {
			if (member.dimension().equals(Level.OVERWORLD.identifier())) {
				boolean blink = member.downed() && (player.tickCount / 6) % 2 == 0;
				spots.add(new Spot((g, x, y) -> MinimapHud.drawTeammate(g, x, y, member.colour(), blink), Component.literal(member.name()),
					Component.translatable("gui.mistinn.map.legend.team"), member.x(), member.z()));
			}
		}
		return spots;
	}

	private static Spot at(final MapChrome.Mark mark, final Component name, final Component kind, final BlockPos pos) {
		return new Spot(mark, name, kind, pos.getX() + 0.5, pos.getZ() + 0.5);
	}

	/** Where a mark is drawn: over its place, or at the edge on the way to it. */
	public static int[] place(final ExploredMapScreen map, final Spot spot) {
		double[] at = map.toScreen(spot.x(), spot.z());
		double cx = map.width / 2.0;
		double cy = map.height / 2.0;
		double k = Math.min(1.0, Math.min(reach(at[0] - cx, cx - INSET),
			reach(at[1] - cy, at[1] < cy ? cy - ExploredMapScreen.TOP - INSET : cy - ExploredMapScreen.BOTTOM - INSET)));
		return new int[] {Mth.floor(cx + (at[0] - cx) * k), Mth.floor(cy + (at[1] - cy) * k)};
	}

	private static double reach(final double offset, final double most) {
		return Math.abs(offset) <= most ? 1.0 : most / Math.abs(offset);
	}

	static void draw(final GuiGraphicsExtractor g, final ExploredMapScreen map, final LocalPlayer player) {
		for (Spot spot : spots(player)) {
			int[] at = place(map, spot);
			spot.mark().draw(g, at[0], at[1]);
		}
	}

	/** What the mark under the pointer is and how far, or null when none is. */
	static @Nullable List<Component> tooltip(final ExploredMapScreen map, final LocalPlayer player, final int mouseX, final int mouseY) {
		for (Spot spot : spots(player).reversed()) {
			int[] at = place(map, spot);
			if (Math.abs(mouseX - at[0]) <= PICK && Math.abs(mouseY - at[1]) <= PICK) {
				long distance = Math.round(Math.hypot(player.getX() - spot.x(), player.getZ() - spot.z()));
				return List.of(spot.name(), Component.translatable("gui.mistinn.map.distance", distance));
			}
		}
		return null;
	}

	/** The legend's lines for these marks: one for each kind there is now. */
	static List<MapChrome.Entry> legend(final LocalPlayer player) {
		Map<Component, MapChrome.Entry> lines = new LinkedHashMap<>();
		for (Spot spot : spots(player).reversed()) {
			lines.putIfAbsent(spot.kind(), new MapChrome.Entry(spot.mark(), spot.kind()));
		}
		return List.copyOf(lines.values());
	}
}
