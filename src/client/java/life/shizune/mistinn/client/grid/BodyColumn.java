package life.shizune.mistinn.client.grid;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.IronLimbs;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.body.Wounds;
import life.shizune.mistinn.client.body.BodyFigure;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * The pack's right column: the hunter's body, and a line for each part with small pictures of what is wrong with it. The
 * words for those, and how long a tourniquet or a splint has left, come up when a line or the part itself is pointed at.
 */
public final class BodyColumn {
	private static final int FIGURE_Y = 18;
	private static final int LINES_Y = FIGURE_Y + 112 + 7;
	private static final int LINE = 11;
	private static final int EDGE = 8;
	private static final int ICON = 9;
	private static final int POINTED = 0x18FFFFFF;
	private static final int IRON = 0xFFA8AEB6;
	/** How wide a line is, and how much of it two pictures take with the gap before them. */
	public static final int ROOM = 100;
	public static final int PICTURES = 4 + (ICON + 1) * 2;

	private BodyColumn() {
	}

	/** How far down the column the line of this part is. */
	static int lineY(final BodyPart part) {
		return LINES_Y + part.ordinal() * LINE;
	}

	/** Draws the column of this width with its corner at (x, y). */
	static void draw(final GuiGraphicsExtractor g, final Font font, final Player player, final int x, final int y, final int width, final int mouseX, final int mouseY) {
		g.text(font, Component.translatable("gui.mistinn.body"), x + 6, y + 5, GridPanel.LABEL, false);
		int figureX = x + (width - BodyFigure.LARGE.width) / 2;
		BodyFigure.LARGE.draw(g, player, figureX, y + FIGURE_Y);
		Wounds wounds = WoundService.get(player);
		Body body = BodyService.get(player);
		long now = player.level().getGameTime();
		BodyPart pointed = BodyFigure.LARGE.at(mouseX - figureX, mouseY - y - FIGURE_Y);
		for (BodyPart part : BodyPart.values()) {
			int ly = y + lineY(part);
			if (mouseX >= x + EDGE - 3 && mouseX < x + width - EDGE + 3 && mouseY >= ly - 2 && mouseY < ly - 2 + LINE) {
				pointed = part;
			}
		}
		for (BodyPart part : BodyPart.values()) {
			int ly = y + lineY(part);
			if (part == pointed) {
				g.fill(x + EDGE - 3, ly - 2, x + width - EDGE + 3, ly - 2 + LINE, POINTED);
			}
			line(g, font, player, part, body, wounds.get(part), now, x + EDGE, ly, width - EDGE * 2);
		}
		if (pointed != null) {
			g.setComponentTooltipForNextFrame(font, told(player, pointed, body, wounds.get(pointed), now), mouseX, mouseY);
		}
	}

	private static void line(final GuiGraphicsExtractor g, final Font font, final Player player, final BodyPart part, final Body body, final Wounds.Wound wound, final long now, final int x,
		final int y, final int width) {
		Component name = Component.translatable("gui.mistinn.part." + part.id);
		g.text(font, name, x, y, GridPanel.LABEL, false);
		int at = x + font.width(name) + 4;
		if (!gone(player, part, body)) {
			for (Icon icon : icons(wound, now)) {
				g.blit(RenderPipelines.GUI_TEXTURED, icon.texture, at, y - 1, 0.0F, 0.0F, ICON, ICON, ICON, ICON, icon == Icon.TIE ? BodyFigure.tag(wound, now) : -1);
				at += ICON + 1;
			}
		}
		Component value = value(player, part, body, true);
		// beside two pictures a long number leaves out what the part would hold whole
		if (font.width(value) > x + width - at) {
			value = value(player, part, body, false);
		}
		int colour = IronLimbs.fitted(player, part) ? IRON : BodyFigure.colour(body.get(part) / BodyService.max(player));
		g.text(font, value, x + width - font.width(value), y, colour, false);
	}

	private static Component value(final Player player, final BodyPart part, final Body body, final boolean whole) {
		if (IronLimbs.fitted(player, part)) {
			return Component.translatable("gui.mistinn.part.iron");
		}
		if (LostLimbs.lost(player, part)) {
			return Component.translatable("gui.mistinn.part.lost");
		}
		int left = Mth.ceil(body.get(part));
		return Component.literal(left <= 0 ? "×" : whole ? left + "/" + (int) BodyService.max(player) : String.valueOf(left));
	}

	/** Whether there is nothing of this part that a wound could be on. */
	private static boolean gone(final Player player, final BodyPart part, final Body body) {
		return body.destroyed(part) || LostLimbs.lost(player, part);
	}

	/** What is said of a part that is pointed at: its health, and each thing on it in words. */
	private static List<Component> told(final Player player, final BodyPart part, final Body body, final Wounds.Wound wound, final long now) {
		List<Component> told = new ArrayList<>();
		told.add(Component.translatable("gui.mistinn.part." + part.id).append(" ").append(value(player, part, body, true)));
		if (gone(player, part, body)) {
			return told;
		}
		if (wound.bleeding() && !wound.tied()) {
			told.add(Component.translatable("gui.mistinn.wound.bleeding").withColor(0xE0503C));
		}
		if (wound.tied()) {
			long left = WoundService.TOURNIQUET_SAFE - (now - wound.tourniquet());
			told.add(left <= 0 ? Component.translatable("gui.mistinn.wound.necrosis").withColor(0xE0503C)
				: WoundService.clotted(wound, now) ? Component.translatable("gui.mistinn.wound.clotted", time(left)).withColor(0x9CC48A)
				: Component.translatable("gui.mistinn.wound.tourniquet", time(left)).withColor(0xE0A050));
		}
		if (wound.fractured()) {
			told.add(wound.splinted(now) ? Component.translatable("gui.mistinn.wound.splint", time(wound.splint() - now)).withColor(0xD4A86A)
				: Component.translatable("gui.mistinn.wound.fracture").withColor(0xF2EEE4));
		}
		return told;
	}

	/** Ticks as minutes and seconds. */
	private static String time(final long ticks) {
		long seconds = Math.max(0L, ticks) / 20L;
		return String.format("%d:%02d", seconds / 60L, seconds % 60L);
	}

	private static List<Icon> icons(final Wounds.Wound wound, final long now) {
		List<Icon> icons = new ArrayList<>();
		Icon blood = wound.tied() ? Icon.TIE : wound.bleeding() ? Icon.BLEED : null;
		Icon bone = wound.splinted(now) ? Icon.SPLINT : wound.fractured() ? Icon.BROKEN : null;
		add(icons, blood);
		add(icons, bone);
		return icons;
	}

	private static void add(final List<Icon> icons, final @Nullable Icon icon) {
		if (icon != null) {
			icons.add(icon);
		}
	}

	private enum Icon {
		BLEED("bleed"), BROKEN("broken"), SPLINT("splint"), TIE("tie");

		private final Identifier texture;

		Icon(final String name) {
			this.texture = Mistinn.id("textures/gui/body/" + name + ".png");
		}
	}
}
