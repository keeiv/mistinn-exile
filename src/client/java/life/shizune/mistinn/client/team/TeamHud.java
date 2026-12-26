package life.shizune.mistinn.client.team;

import java.util.List;
import life.shizune.mistinn.client.map.MinimapHud;
import life.shizune.mistinn.client.map.MinimapTexture;
import life.shizune.mistinn.team.TeamPayload;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * The other hunters at a glance, under the minimap: each one's colour and name, how much health they have left, and which
 * way and how far they are from where this hunter is looking. One who is down shows it in red, with the seconds they have
 * left before they bleed out, so the nearest can go to them; one in another world says so. Beside the bar, what is wrong
 * with them: a drop for an open wound, a snapped bone, a cross for a part that is gone.
 */
public final class TeamHud implements HudElement {
	private static final int MARGIN = 6;
	private static final int WIDTH = 124;
	private static final int ROW = 16;
	private static final int BAR = 52;
	/** Under the minimap and the two lines below it (salt, and the residue's way when there is one). */
	private static final int BELOW_MAP = 34;
	private static final int BACK = 0x900D0F12;
	private static final int NAME = 0xFFE9E6EA;
	private static final int DIM = 0xFF9A948A;
	private static final int DOWN = 0xFFE0503A;
	private static final int HEALTH = 0xFFD8483C;
	private static final int HEALTH_LOW = 0xFFFF6A3C;
	private static final int BAR_BACK = 0xFF2A2024;
	private static final int EDGE = 0xFF120E10;
	/** In the order of the payload's marks: an open wound, a broken bone, a part that is gone. */
	private static final String[][] SIGNS = {
		{"  #  ", " ### ", "#####", "#####", " ### "},
		{"##   ", "# #  ", "  #  ", "  # #", "   ##"},
		{"#   #", " # # ", "  #  ", " # # ", "#   #"},
	};
	private static final int[] SIGN_COLOURS = {0xFFE0343A, 0xFFE8DFC8, 0xFF9A948A};
	/** The eight ways another hunter can lie, turning with this hunter's view: ahead, ahead right, right, ... */
	private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

	/** Where the column on the right ends, with the minimap, the lines under it and the list of teammates, for what goes below. */
	public static int bottom(final Minecraft mc) {
		return top(mc) + TeamClient.members().size() * ROW;
	}

	/** How much of the right side the list of teammates takes, margin included; 0 with no teammates. */
	public static int reserved() {
		return TeamClient.members().isEmpty() ? 0 : WIDTH + MARGIN + 3;
	}

	private static int top(final Minecraft mc) {
		return MinimapHud.showing(mc) ? MARGIN + MinimapTexture.SIZE + BELOW_MAP : MARGIN;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		// read off the screen, so gone while flash-blind
		if (!life.shizune.mistinn.client.gear.FlashBlindClient.sees()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		List<TeamPayload.Member> members = TeamClient.members();
		if (player == null || members.isEmpty() || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		Font font = mc.font;
		int x = g.guiWidth() - WIDTH - MARGIN;
		int y = top(mc);
		g.fill(x - 3, y - 3, x + WIDTH + 3, y + members.size() * ROW, BACK);
		for (TeamPayload.Member member : members) {
			row(g, font, player, member, x, y);
			y += ROW;
		}
	}

	/** A name as it goes beside where they are, that taking {@code beside} pixels: whole if it fits, else cut short with an ellipsis. */
	public static String name(final Font font, final String name, final int beside) {
		int room = WIDTH - 9 - beside - 4;
		return font.width(name) <= room ? name : font.plainSubstrByWidth(name, Math.max(0, room - font.width("…"))).stripTrailing() + "…";
	}

	private static void row(final GuiGraphicsExtractor g, final Font font, final LocalPlayer player, final TeamPayload.Member member, final int x,
		final int y) {
		boolean blink = (player.tickCount / 8) % 2 == 0;
		int colour = 0xFF000000 | member.colour();
		g.fill(x, y + 1, x + 6, y + 7, 0xFF101010);
		g.fill(x + 1, y + 2, x + 5, y + 6, colour);
		// where they are, from here
		Component where;
		if (!member.dimension().equals(player.level().dimension().identifier())) {
			where = Component.translatable("hud.mistinn.team.elsewhere");
		} else {
			double dx = member.x() - player.getX();
			double dz = member.z() - player.getZ();
			int distance = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
			float bearing = (float) Math.toDegrees(Math.atan2(-dx, dz));
			int way = Math.floorMod(Math.round(Mth.wrapDegrees(bearing - player.getYRot()) / 45.0F), 8);
			where = Component.translatable("hud.mistinn.team.way", ARROWS[way], distance);
		}
		g.text(font, where, x + WIDTH - font.width(where), y, DIM, true);
		g.text(font, name(font, member.name(), font.width(where)), x + 9, y, member.downed() ? (blink ? DOWN : NAME) : NAME, true);
		// how they are
		int barY = y + 10;
		if (member.downed()) {
			Component down = Component.translatable("hud.mistinn.team.down", member.bleed());
			g.text(font, down, x + 9, barY - 2, DOWN, true);
			return;
		}
		float health = Mth.clamp(member.health(), 0.0F, 1.0F);
		g.fill(x + 9, barY, x + 9 + BAR, barY + 3, BAR_BACK);
		g.fill(x + 9, barY, x + 9 + Math.round(BAR * health), barY + 3, health < 0.3F && blink ? HEALTH_LOW : HEALTH);
		int at = x + 9 + BAR + 5;
		for (int i = 0; i < SIGNS.length; i++) {
			if ((member.hurt() & 1 << i) != 0) {
				sign(g, SIGNS[i], at, barY - 2, SIGN_COLOURS[i]);
				at += 10;
			}
		}
	}

	/** One of the little signs, its dark edge first so that it reads on anything. */
	private static void sign(final GuiGraphicsExtractor g, final String[] rows, final int x, final int y, final int colour) {
		for (int pass = 0; pass < 2; pass++) {
			for (int row = 0; row < rows.length; row++) {
				for (int column = 0; column < rows[row].length(); column++) {
					if (rows[row].charAt(column) == '#') {
						int grow = pass == 0 ? 1 : 0;
						g.fill(x + column - grow, y + row - grow, x + column + 1 + grow, y + row + 1 + grow, pass == 0 ? EDGE : colour);
					}
				}
			}
		}
	}
}
