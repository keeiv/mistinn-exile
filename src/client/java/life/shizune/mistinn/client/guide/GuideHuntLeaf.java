package life.shizune.mistinn.client.guide;

import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.bestiary.Bestiary;
import life.shizune.mistinn.client.hunt.HuntMarks;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntMark;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/** The last leaf of a great beast's page in the guide: the best the hunter has done against it, and their crowns in all. */
public final class GuideHuntLeaf {
	/** How wide a line's name and what stands across from it may run together. */
	public static final int WIDTH = 128;
	private static final int ROW = 16;

	/** One line of the leaf: its name, what is written across from it, and the mark that has been earned for it, if one has. */
	public record Row(String key, String value, @Nullable HuntMark mark) {
		public Component name() {
			return Component.translatable("gui.mistinn.bestiary.log." + this.key);
		}
	}

	private GuideHuntLeaf() {
	}

	/** The lines of a kind's leaf, whose ordinary one is {@code length} blocks long. */
	public static List<Row> rows(final HuntLog.Line line, final double length) {
		return List.of(
			new Row("largest", size(line.largest(), length), earned(line, HuntMark.CROWN_LARGE)),
			new Row("smallest", size(line.smallest(), length), earned(line, HuntMark.CROWN_SMALL)),
			new Row("quickest", time(line.quickest()), null),
			new Row("alone", time(line.alone()), earned(line, HuntMark.SWIFT)),
			new Row("untouched", line.unhurt() == 0 ? "—" : "×" + line.unhurt(), earned(line, HuntMark.UNTOUCHED)),
			new Row("frenzy", line.frenzy() == 0 ? "—" : line.frenzy() + " · " + time(line.frenzied()), null));
	}

	private static @Nullable HuntMark earned(final HuntLog.Line line, final HuntMark mark) {
		return mark.on(line) ? mark : null;
	}

	private static String size(final float size, final double length) {
		return size <= 0.0F ? "—" : String.format(Locale.ROOT, "%.1f m", size * length);
	}

	private static String time(final int ticks) {
		return ticks <= 0 ? "—" : HuntLog.time(ticks);
	}

	static void draw(final Font font, final GuiGraphicsExtractor g, final int px, final int y, final Bestiary.Entry entry, final HuntLog.Log log,
		final @Nullable LivingEntity model) {
		g.text(font, Component.translatable("gui.mistinn.bestiary.log"), px, y, HunterGuideScreen.FADED, false);
		int at = y + ROW;
		double length = model instanceof GreatBeast beast ? beast.measured() / beast.size() : 0.0;
		for (Row row : rows(log.line(entry.key()), length)) {
			g.text(font, row.name(), px, at, HunterGuideScreen.INK, false);
			int left = px + WIDTH - font.width(row.value());
			g.text(font, row.value(), left, at, row.mark() != null ? HunterGuideScreen.RED : HunterGuideScreen.INK, false);
			if (row.mark() != null) {
				HuntMarks.draw(g, row.mark(), true, left - HuntMarks.SIZE - 4, at - 1);
			}
			at += ROW;
		}
		Component crowns = Component.translatable("gui.mistinn.bestiary.log.crowns", log.crowns(), HuntLog.crownsInAll());
		g.text(font, crowns, px, at + 6, HunterGuideScreen.FADED, false);
	}
}
