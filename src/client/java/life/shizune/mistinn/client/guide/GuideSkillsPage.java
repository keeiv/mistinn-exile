package life.shizune.mistinn.client.guide;

import java.util.List;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.skill.Stat;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** The guide's skills page: the tree, where a node is bought with a second click, and the way to the chart. */
final class GuideSkillsPage {
	private static final int MAJOR = 32;
	private static final int MINOR = 24;
	private static final int AMBER = 0xFFB8822E;

	private static final Identifier NODE_MAJOR = HunterGuideScreen.tex("node_major");
	private static final Identifier NODE_MINOR = HunterGuideScreen.tex("node_minor");
	private static final Identifier ICONS = HunterGuideScreen.tex("icons");
	private static final Identifier GLOW = HunterGuideScreen.tex("glow");

	/** The answer the server last gave to an unlock request, for the line under the tree. */
	private static @Nullable Component notice;
	private static long noticeAt;
	private static @Nullable String glowNode;
	private static long glowAt;

	/** The node clicked once: a second click buys it. */
	private @Nullable String armed;

	/** The next click on the node begins again. */
	void disarm() {
		this.armed = null;
	}

	// ── Where things are ──────────────────────────────────────────

	/** Top-left of a node's frame on the skills page, relative to the spread. */
	private static int[] nodeAt(final SkillTree.Node node) {
		if (node.major()) {
			return node.stat() == null ? new int[] {20, 84} : reservedAt(node.stat().ordinal());
		}
		int row = node.stat().ordinal();
		int col = Integer.parseInt(node.id().substring(node.id().lastIndexOf('_') + 1)) - 1;
		int x = col < 3 ? 66 + col * 30 : 176 + (col - 3) * 30;
		return new int[] {x, 22 + row * 42 + (MAJOR - MINOR) / 2};
	}

	/** The major node closing a stat's row, or null while that place is still kept for a later one. */
	private static SkillTree.@Nullable Node closing(final Stat stat) {
		for (SkillTree.Node node : SkillTree.LEGACY) {
			if (node.major() && node.stat() == stat) {
				return node;
			}
		}
		return null;
	}

	/** Top-left of the locked major node that closes each row (a later keeper's skill). */
	private static int[] reservedAt(final int row) {
		return new int[] {250, 22 + row * 42};
	}

	/** Centre of a node, in GUI pixels. */
	static double[] nodeCentre(final int left, final int top, final String id) {
		SkillTree.Node node = SkillTree.node(id);
		int[] at = nodeAt(node);
		int size = node.major() ? MAJOR : MINOR;
		return new double[] {left + at[0] + size / 2.0, top + at[1] + size / 2.0};
	}

	/** Centre of the way to the chart, in GUI pixels. */
	static double[] linkCentre(final Font font, final int left, final int top) {
		return new double[] {left + 20 + font.width(Component.translatable("gui.mistinn.guide.open_chart")) / 2.0, top + 186};
	}

	/** Whether the pointer is on the way to the chart. */
	private static boolean overLink(final Font font, final int left, final int top, final double mx, final double my) {
		return HunterGuideScreen.inside(mx, my, left + 20, top + 180, font.width(Component.translatable("gui.mistinn.guide.open_chart")), 12);
	}

	private static SkillTree.@Nullable Node nodeUnder(final int left, final int top, final double mx, final double my) {
		for (SkillTree.Node node : SkillTree.LEGACY) {
			int[] at = nodeAt(node);
			int size = node.major() ? MAJOR : MINOR;
			if (HunterGuideScreen.inside(mx, my, left + at[0], top + at[1], size, size)) {
				return node;
			}
		}
		return null;
	}

	// ── Input ─────────────────────────────────────────────────────

	/** A click on the page: to the chart, or on a node, which is bought with the second. */
	boolean clicked(final Minecraft mc, final int left, final int top, final double mx, final double my) {
		if (overLink(mc.font, left, top, mx, my)) {
			HunterGuideScreen.sound(SoundEvents.BOOK_PAGE_TURN);
			mc.gui.setScreen(new SkillChartScreen());
			return true;
		}
		SkillTree.Node node = nodeUnder(left, top, mx, my);
		if (node == null) {
			this.armed = null;
			return false;
		}
		if (SkillService.get(mc.player).has(node.id())) {
			this.armed = null;
		} else if (node.id().equals(this.armed)) {
			// the second click buys it
			ClientPlayNetworking.send(new SkillService.UnlockPayload(node.id()));
			this.armed = null;
		} else {
			this.armed = node.id();
			HunterGuideScreen.sound(SoundEvents.UI_BUTTON_CLICK.value());
		}
		return true;
	}

	/** The server answered an unlock request. */
	static void answered(final SkillService.UnlockResultPayload payload) {
		SkillService.Result result = SkillService.Result.byId(payload.result());
		noticeAt = System.currentTimeMillis();
		if (result == SkillService.Result.UNLOCKED) {
			glowNode = payload.id();
			glowAt = noticeAt;
			notice = Component.translatable("gui.mistinn.guide.unlocked", Component.translatable(SkillText.nodeKey(payload.id())));
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(MistinnSounds.SKILL_UNLOCK, 1.0F, 0.9F));
		} else {
			notice = Component.translatable("gui.mistinn.guide.result." + result.name().toLowerCase(java.util.Locale.ROOT));
		}
	}

	// ── Drawing ───────────────────────────────────────────────────

	void draw(final Font font, final GuiGraphicsExtractor g, final Player player, final int x, final int y, final int mouseX, final int mouseY) {
		Skills skills = SkillService.get(player);
		long now = System.currentTimeMillis();
		// the lines first, under the nodes: root to each row, along each row, on to the locked major
		int[] root = nodeAt(SkillTree.node(SkillTree.ROOT));
		int rootCy = y + root[1] + MAJOR / 2;
		for (Stat stat : Stat.values()) {
			int rowCy = y + 22 + stat.ordinal() * 42 + MAJOR / 2;
			int spine = x + root[0] + MAJOR + 6;
			int lit = skills.has(SkillTree.ROOT) ? AMBER : HunterGuideScreen.LINE_DARK;
			hLine(g, x + root[0] + MAJOR, spine, rootCy, lit);
			vLine(g, spine, Math.min(rootCy, rowCy), Math.max(rootCy, rowCy), lit);
			for (int i = 1; i <= SkillTree.BRANCH; i++) {
				int[] at = nodeAt(SkillTree.node(stat.id + "_" + i));
				int from = i == 1 ? spine : x + nodeAt(SkillTree.node(stat.id + "_" + (i - 1)))[0] + MINOR;
				boolean on = skills.has(stat.id + "_" + i);
				hLine(g, from, x + at[0], rowCy, on ? AMBER : HunterGuideScreen.LINE_DARK);
			}
			int[] last = nodeAt(SkillTree.node(stat.id + "_" + SkillTree.BRANCH));
			SkillTree.Node closing = closing(stat);
			hLine(g, x + last[0] + MINOR, x + reservedAt(stat.ordinal())[0], rowCy, closing != null && skills.has(closing.id()) ? AMBER : HunterGuideScreen.LINE_DARK);
		}
		SkillTree.Node hovered = null;
		for (SkillTree.Node node : SkillTree.LEGACY) {
			int[] at = nodeAt(node);
			int size = node.major() ? MAJOR : MINOR;
			int nx = x + at[0];
			int ny = y + at[1];
			boolean has = skills.has(node.id());
			boolean open = SkillTree.open(skills, node);
			int state = has ? 2 : open ? 1 : 0;
			if (node.id().equals(this.armed) && (now / 250) % 2 == 0) {
				state = 2;
			}
			g.blit(RenderPipelines.GUI_TEXTURED, node.major() ? NODE_MAJOR : NODE_MINOR, nx, ny, (float) (state * size), 0.0F, size, size, size * 3, size);
			int icon = node.stat() == null ? 0 : 1 + node.stat().ordinal();
			icon(g, icon, nx + (size - 16) / 2, ny + (size - 16) / 2, has || open ? 0xFFFFFFFF : 0xFF707070);
			if (node.id().equals(glowNode) && now - glowAt < 700) {
				float k = 1.0F - (now - glowAt) / 700.0F;
				int alpha = (int) (255 * k);
				g.blit(RenderPipelines.GUI_TEXTURED, GLOW, nx + size / 2 - 24, ny + size / 2 - 24, 0.0F, 0.0F, 48, 48, 48, 48, alpha << 24 | 0xFFFFFF);
			}
			if (HunterGuideScreen.inside(mouseX, mouseY, nx, ny, size, size)) {
				hovered = node;
			}
		}
		for (int row = 0; row < Stat.values().length; row++) {
			if (closing(Stat.values()[row]) != null) {
				continue;
			}
			int[] at = reservedAt(row);
			g.blit(RenderPipelines.GUI_TEXTURED, NODE_MAJOR, x + at[0], y + at[1], 0.0F, 0.0F, MAJOR, MAJOR, MAJOR * 3, MAJOR);
			icon(g, 7, x + at[0] + 8, y + at[1] + 8, 0xFF909090);
			if (HunterGuideScreen.inside(mouseX, mouseY, x + at[0], y + at[1], MAJOR, MAJOR)) {
				g.setTooltipForNextFrame(font, List.of(Component.translatable("gui.mistinn.guide.reserved"),
					Component.translatable("gui.mistinn.guide.reserved.hint").withColor(0xFFA0A0A0)), java.util.Optional.empty(), mouseX, mouseY);
			}
		}
		if (notice != null && now - noticeAt < 4000) {
			g.text(font, notice, x + 172, y + 182, HunterGuideScreen.INK, false);
		}
		boolean link = overLink(font, x, y, mouseX, mouseY);
		g.text(font, Component.translatable("gui.mistinn.guide.open_chart").withStyle(style -> style.withUnderlined(link)), x + 20, y + 182,
			link ? AMBER : HunterGuideScreen.INK, false);
		if (hovered != null) {
			g.setTooltipForNextFrame(font, SkillText.describe(hovered, skills, hovered.id().equals(this.armed), false, false), java.util.Optional.empty(), mouseX, mouseY);
		}
	}

	static void icon(final GuiGraphicsExtractor g, final int index, final int x, final int y) {
		icon(g, index, x, y, 0xFFFFFFFF);
	}

	private static void icon(final GuiGraphicsExtractor g, final int index, final int x, final int y, final int tint) {
		g.blit(RenderPipelines.GUI_TEXTURED, ICONS, x, y, index * 16.0F, 0.0F, 16, 16, 16, 16, 128, 16, tint);
	}

	private static void hLine(final GuiGraphicsExtractor g, final int x0, final int x1, final int y, final int colour) {
		g.fill(Math.min(x0, x1), y - 1, Math.max(x0, x1), y + 1, colour);
	}

	private static void vLine(final GuiGraphicsExtractor g, final int x, final int y0, final int y1, final int colour) {
		g.fill(x - 1, y0, x + 1, y1 + 1, colour);
	}
}
