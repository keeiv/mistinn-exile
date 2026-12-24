package life.shizune.mistinn.client.guide;

import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.bestiary.Bestiary;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntLog;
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

	/** One line of the leaf: its name, and what is written across from it. */
	public record Row(String key, String value, boolean crowned) {
		public Component name() {
			return Component.translatable("gui.mistinn.bestiary.log." + this.key);
		}
	}

	private GuideHuntLeaf() {
	}

	/** The lines of a kind's leaf, whose ordinary one is {@code length} blocks long. */
	public static List<Row> rows(final HuntLog.Line line, final double length) {
		return List.of(
			new Row("largest", size(line.largest(), length), line.crownedLarge()),
			new Row("smallest", size(line.smallest(), length), line.crownedSmall()),
			new Row("quickest", time(line.quickest()), false),
			new Row("alone", time(line.alone()), false),
			new Row("untouched", line.unhurt() == 0 ? "—" : "×" + line.unhurt(), false),
			new Row("frenzy", line.frenzy() == 0 ? "—" : line.frenzy() + " · " + time(line.frenzied()), false));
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
			g.text(font, row.value(), left, at, row.crowned() ? HunterGuideScreen.RED : HunterGuideScreen.INK, false);
			if (row.crowned()) {
				Component crown = Component.translatable("gui.mistinn.bestiary.log.crown");
				g.text(font, crown, left - font.width(crown) - 4, at, HunterGuideScreen.RED, false);
			}
			at += ROW;
		}
		Component crowns = Component.translatable("gui.mistinn.bestiary.log.crowns", log.crowns(), HuntLog.crownsInAll());
		g.text(font, crowns, px, at + 6, HunterGuideScreen.FADED, false);
	}
}
