package life.shizune.mistinn.client.skytow;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.body.BodyHud;
import life.shizune.mistinn.skytow.SilkArt;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.stamina.StaminaService;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;

/**
 * The case's bugs, just left of the stamina bar, the pair on a line first: a bug at home is drawn whole, one still out is
 * drawn as its empty place filling up from the bottom as it comes back. A wild bug, while it stays, is the furthest and
 * glows warm. More than three stand in pairs, one above another, and none of them ever stands on the body beside them.
 */
public final class SkytowHud implements HudElement {
	private static final Identifier FULL = Mistinn.id("hud/skytow_bug_full");
	private static final Identifier EMPTY = Mistinn.id("hud/skytow_bug_empty");
	/** The wild bug, glowing the warm gold of the firefly bush it came out of. */
	private static final Identifier WILD = Mistinn.id("hud/skytow_bug_wild_full");
	private static final int SIZE = 9;
	private static final int GAP = 2;
	/** From one row to the next, with room between for the thread of a line or the wild bug's bar. */
	private static final int ROW = 13;
	/** The most that stand in one row: with a fourth they go in pairs. */
	private static final int ABREAST = 3;
	private static final int SHADOW = 0xDF16191E;
	/** Only a snapped line can keep a bug away longer than the slowest art. */
	private static final int LONGEST_ART = java.util.Arrays.stream(SilkArt.values()).mapToInt(SilkArt::seconds).max().orElseThrow() * 20;
	private List<Integer> last = List.of();
	private List<Integer> ordered = List.of();

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || !StaminaService.applies(player) || mc.gui.hud.isHidden()) {
			return;
		}
		Skytow bugs = Skytow.of(player);
		if (bugs.held() <= 0) {
			return;
		}
		// the ones still out, the nearest home first, after those already in the case
		if (this.last != bugs.away()) {
			this.last = bugs.away();
			this.ordered = this.last;
			if (this.last.size() > 1) {
				this.ordered = new ArrayList<>(this.last);
				this.ordered.sort(null);
			}
		}
		int right = g.guiWidth() / 2 - 91 - GAP;
		int base = base(g.guiHeight(), player.getMainArm());
		int strung = Math.min(bugs.held(), bugs.strung());
		if (SkytowClient.sight() != null) {
			thread(g, right, base - 2, 0xFF96E7DF);
		} else if (strung == 2) {
			thread(g, right, base - 2, 0xFFF5E5C3);
		}
		for (int i = 0; i < bugs.held(); i++) {
			int x = right - SIZE - column(i, bugs.held()) * (SIZE + GAP);
			int y = base - row(i, bugs.held()) * ROW;
			int out = i - strung - bugs.ready();
			// the wild bug, while it stays, is the furthest out and glows warm, as it did in its bush
			boolean wild = bugs.wild() > 0 && i == bugs.held() - 1;
			Identifier full = wild ? WILD : FULL;
			if (wild) {
				int length = Math.clamp((int) Math.ceil(SIZE * (double) bugs.wild() / SkytowService.WILD_TICKS), 1, SIZE);
				g.fill(x, y + SIZE, x + SIZE, y + SIZE + 2, SHADOW);
				g.fill(x, y + SIZE, x + length, y + SIZE + 1, bugs.wild() <= 20 * 15 ? 0xFFFF9C4A : 0xFFFFCF6B);
			}
			if (i >= strung && out < 0) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, full, x, y, SIZE, SIZE);
				continue;
			}
			g.blitSprite(RenderPipelines.GUI_TEXTURED, EMPTY, x, y, SIZE, SIZE);
			if (i < strung || out >= this.ordered.size()) {
				continue;
			}
			int left = this.ordered.get(out);
			if (left > LONGEST_ART) {
				// the two ends of a snapped line, closing up as the bug finds its way back
				int end = Math.clamp(4 - 3 * (left - LONGEST_ART) / (2 * SkytowService.BACK_TICKS - LONGEST_ART), 1, 4);
				g.fill(x, y + 4, x + SIZE, y + 6, SHADOW);
				g.fill(x, y + 4, x + end, y + 5, 0xFFF38668);
				g.fill(x + SIZE - end, y + 4, x + SIZE, y + 5, 0xFFF38668);
				continue;
			}
			if (left > SkytowService.BACK_TICKS) {
				// the blue thread runs out before the usual eight-second fill begins
				int span = Math.max(1, Math.round(SIZE * (left - SkytowService.BACK_TICKS) / (float) (LONGEST_ART - SkytowService.BACK_TICKS)));
				g.fill(x, y + 4, x + SIZE, y + 6, SHADOW);
				g.fill(x, y + 4, x + span, y + 5, 0xFF8ACDE8);
				continue;
			}
			int filled = Math.round(SIZE * (1.0F - left / (float) SkytowService.BACK_TICKS));
			if (filled > 0) {
				g.blitSprite(RenderPipelines.GUI_TEXTURED, full, SIZE, SIZE, 0, SIZE - filled, x, y + SIZE - filled, SIZE, filled);
			}
		}
	}

	/** The top of the lowest row: beside the stamina bar, or above the body where that stands right against the hotbar. */
	private static int base(final int guiHeight, final HumanoidArm arm) {
		return arm == HumanoidArm.RIGHT ? guiHeight - 41 : BodyHud.top(guiHeight) - SIZE - GAP - 1;
	}

	private static int column(final int bug, final int held) {
		return held <= ABREAST ? bug : bug % 2;
	}

	private static int row(final int bug, final int held) {
		return held <= ABREAST ? 0 : bug / 2;
	}

	/** Where a bug is drawn, its bar and all: left, top, right and bottom. */
	public static int[] place(final int guiWidth, final int guiHeight, final HumanoidArm arm, final int bug, final int held) {
		int x = guiWidth / 2 - 91 - GAP - SIZE - column(bug, held) * (SIZE + GAP);
		int y = base(guiHeight, arm) - row(bug, held) * ROW;
		return new int[] {x, y, x + SIZE, y + SIZE + 2};
	}

	/** Two pins and the fine silk between them, above the pair going out or already holding the line. */
	private static void thread(final GuiGraphicsExtractor g, final int right, final int y, final int colour) {
		int b = right - 1 - SIZE / 2;
		int a = b - SIZE - GAP;
		g.fill(a - 1, y - 1, b + 2, y + 2, SHADOW);
		g.fill(a, y, b + 1, y + 1, colour);
		g.fill(a, y - 1, a + 1, y + 2, colour);
		g.fill(b, y - 1, b + 1, y + 2, colour);
	}
}
