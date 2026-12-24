package life.shizune.mistinn.client.guide;

import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.skill.Stat;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** The guide's stats page: the four stats and what each does at its value, what the hunter carries, and the title they go by. */
final class GuideStatsPage {
	private GuideStatsPage() {
	}

	static void draw(final GuiGraphicsExtractor g, final Font font, final LocalPlayer player, final int x, final int y, final int mouseX, final int mouseY) {
		GuideTitles.draw(g, font, player, x, y, mouseX, mouseY);
		int px = x + 20;
		int py = y + 18;
		g.text(font, Component.translatable("gui.mistinn.guide.stats"), px, py, HunterGuideScreen.INK, false);
		py += 16;
		int rx = x + 172;
		int ry = y + 18;
		for (Stat stat : Stat.values()) {
			// three on the left page, the last at the top of the right one
			if (stat == Stat.INTELLECT) {
				px = rx;
				py = ry;
			}
			int value = SkillService.stat(player, stat);
			HunterGuideScreen.icon(g, 1 + stat.ordinal(), px, py);
			g.text(font, Component.translatable(stat.key()), px + 20, py + 4, HunterGuideScreen.INK, false);
			String number = value + " / " + Stat.CAP;
			// the anchor's blessing shows in its own rust-gold, past the cap if need be
			int ink = life.shizune.mistinn.achievement.ApostleService.blessing(player) > 0 ? HunterGuideScreen.BLESSED : HunterGuideScreen.INK;
			g.text(font, number, px + 128 - font.width(number), py + 4, ink, false);
			py += 18;
			for (FormattedCharSequence row : font.split(effect(stat, value), 124)) {
				g.text(font, row, px + 4, py, HunterGuideScreen.FADED, false);
				py += 10;
			}
			py += 4;
		}
		ry = py + 8;
		g.text(font, Component.translatable("gui.mistinn.guide.carried"), rx, ry, HunterGuideScreen.INK, false);
		ry += 16;
		HunterGuideScreen.icon(g, 5, rx, ry);
		g.text(font, Component.translatable("gui.mistinn.guide.salt", player.getAttachedOrElse(MistinnAttachments.SALT, 0)), rx + 20, ry + 4, HunterGuideScreen.INK, false);
		ry += 20;
		HunterGuideScreen.icon(g, 6, rx, ry);
		g.text(font, Component.translatable("gui.mistinn.guide.rust_salt", rustSalt(player)), rx + 20, ry + 4, HunterGuideScreen.INK, false);
		ry += 28;
		Skills skills = SkillService.get(player);
		int total = (int) SkillTree.NODES.stream().filter(node -> node.kind() == SkillTree.Kind.MINOR).count();
		g.text(font, Component.translatable("gui.mistinn.guide.minor_count", skills.minorCount(), total), rx, ry, HunterGuideScreen.INK, false);
		ry += 12;
		if (skills.minorCount() < total) {
			g.text(font, Component.translatable("gui.mistinn.guide.next_price", SkillService.MINOR_PRICE + SkillService.MINOR_STEP * skills.minorCount()), rx, ry, HunterGuideScreen.FADED, false);
		}
	}

	/** What a stat does for the hunter at this value, as one line. */
	public static Component effect(final Stat stat, final int value) {
		return switch (stat) {
			case STRENGTH -> Component.translatable("gui.mistinn.guide.effect.strength", percent(SkillService.damageScale(value) - 1.0));
			case SPEED -> Component.translatable("gui.mistinn.guide.effect.speed", percent(SkillService.moveScale(value) - 1.0),
				percent(SkillService.swingScale(value) - 1.0), percent(SkillService.rollScale(value) - 1.0), SkillService.dodgeBonus(value));
			case CONSTITUTION -> Component.translatable("gui.mistinn.guide.effect.constitution", (int) SkillService.partCeiling(value),
				(int) SkillService.staminaCeiling(value), percent(1.0 - SkillService.woundScale(value)));
			case INTELLECT -> Component.translatable("gui.mistinn.guide.effect.intellect", percent(1.0 - SkillService.treatmentScale(value)),
				percent(SkillService.healScale(value) - 1.0));
		};
	}

	private static String percent(final double share) {
		double p = Math.round(share * 1000.0) / 10.0;
		return p == Math.rint(p) ? String.valueOf((int) p) : String.valueOf(p);
	}

	private static int rustSalt(final LocalPlayer player) {
		int count = player.getInventory().countItem(MistinnItems.RUST_GOD_SALT);
		GridInventory grid = player.getAttachedOrElse(MistinnAttachments.GRID, GridInventory.EMPTY);
		for (Area area : Area.values()) {
			for (Placed placed : grid.items(area)) {
				if (placed.stack().is(MistinnItems.RUST_GOD_SALT)) {
					count += placed.stack().getCount();
				}
			}
		}
		return count;
	}
}
