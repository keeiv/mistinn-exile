package life.shizune.mistinn.client.comrade;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import life.shizune.mistinn.client.gear.FlashBlindClient;
import life.shizune.mistinn.comrade.ComradeSaid.Said;
import life.shizune.mistinn.comrade.ComradeSaid;
import life.shizune.mistinn.comrade.ComradeWho;
import life.shizune.mistinn.dragon.DragonFalls;
import life.shizune.mistinn.duel.DuelService;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * What those who come along say, low in the picture and out of the way of what is being looked at: their face, their name,
 * and all of it at once, for there is no time to watch it being written. What is said when it is over goes on to its end
 * wherever the hunter is by then.
 */
public final class ComradeWords implements HudElement {
	/** How wide a line may be before it goes on in a second, and how far up from the foot of the picture it all stands: lower with the word for how it went over it. */
	public static final int WIDE = 292;
	private static final int FOOT = 78;
	private static final int UNDER = 58;
	private static final int ROW = 10;
	private static final int FACE = 16;
	private static final int ROOM = 6;
	/** How long it is quiet between two lines, and how long one takes to come and to go, in ticks. */
	private static final int GAP = 8;
	private static final float COMES = 3.0F;
	private static final float GOES = 6.0F;
	private static final int PAPER = 0xEDE6D8;
	private static final int GROUND = 0x080A0E;
	/** The colour each of them goes by: worn iron, the yellow of a festival, the green of old ink. */
	private static final int[] NAMES = {0xC9A07A, 0xF0C15E, 0x9CC6A8};
	private static final Deque<Said> NEXT = new ArrayDeque<>();
	private static @Nullable Said now;
	private static int since;

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(ComradeSaid.TYPE, (payload, context) -> hears(payload.lines()));
	}

	private static void hears(final List<Said> lines) {
		NEXT.clear();
		if (lines.isEmpty()) {
			// what was being said is let go of as if it were done
			since = now == null ? 0 : Math.max(since, now.ticks() - (int) GOES);
			return;
		}
		NEXT.addAll(lines);
		now = NEXT.poll();
		since = 0;
	}

	private static int phase(final Minecraft mc) {
		return mc.player == null ? DuelService.SELECT : mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase();
	}

	public static void tick(final Minecraft mc) {
		int phase = phase(mc);
		if (mc.level == null || phase == DuelService.DEPART || phase == DuelService.ARRIVE || phase == DuelService.INTRO) {
			// they are off to something else
			NEXT.clear();
			now = null;
			return;
		}
		if (now != null && ++since >= now.ticks() + (NEXT.isEmpty() ? 0 : GAP)) {
			now = NEXT.poll();
			since = 0;
		}
	}

	/** Whoever is speaking, or null when nobody is. */
	public static @Nullable ComradeWho speaks() {
		return now == null || since >= now.ticks() ? null : ComradeWho.values()[now.who()];
	}

	/** What a line reads as, with what it has of its own put into it. */
	public static Component words(final Said said) {
		return Component.translatable(said.key(), said.with().stream().map(Component::translatable).toArray());
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (now == null || mc.player == null || mc.getDebugOverlay().showDebugScreen() || !FlashBlindClient.sees()) {
			return;
		}
		float at = since + delta.getGameTimeDeltaPartialTick(false);
		float in = Math.min(Mth.clamp(at / COMES, 0.0F, 1.0F), Mth.clamp((now.ticks() - at) / GOES, 0.0F, 1.0F));
		if (in <= 0.02F) {
			return;
		}
		int up = phase(mc) == DuelService.RESULT ? UNDER : DragonFalls.of(mc.player).down() ? g.guiHeight() / 3 + 8 : FOOT;
		draw(g, mc.font, now, g.guiHeight() - up, ComradeHud.side(mc), in);
	}

	private static void draw(final GuiGraphicsExtractor g, final Font font, final Said said, final int foot, final int side, final float in) {
		ComradeWho who = ComradeWho.values()[said.who()];
		List<FormattedCharSequence> rows = even(font, words(said), Math.min(WIDE, g.guiWidth() - 4 * ROOM - FACE));
		Component name = Component.translatable("comrade.mistinn." + who.id);
		int wide = Math.max(font.width(name), rows.stream().mapToInt(font::width).max().orElse(0));
		int all = FACE + ROOM + wide;
		// in the middle, or as near to it as the cards at the side leave room for
		int left = Math.min((g.guiWidth() - all) / 2, g.guiWidth() - side - 2 * ROOM - all);
		int top = foot - (rows.size() + 1) * ROW;
		int ground = Math.round(in * 176.0F) << 24 | GROUND;
		g.fill(left - ROOM, top - 4, left + all + ROOM, foot + 2, ground);
		g.fill(left - ROOM, top - 4, left - ROOM + 1, foot + 2, alpha(in) | NAMES[who.ordinal()]);
		Identifier skin = ComradeRenderer.skin(who).body().texturePath();
		int tint = alpha(in) | 0xFFFFFF;
		g.blit(RenderPipelines.GUI_TEXTURED, skin, left, top, 8.0F, 8.0F, FACE, FACE, 8, 8, 64, 64, tint);
		g.blit(RenderPipelines.GUI_TEXTURED, skin, left, top, 40.0F, 8.0F, FACE, FACE, 8, 8, 64, 64, tint);
		int x = left + FACE + ROOM;
		g.text(font, name, x, top - 1, alpha(in) | NAMES[who.ordinal()], true);
		int y = top + ROW;
		for (FormattedCharSequence row : rows) {
			g.text(font, row, x, y, alpha(in) | PAPER, true);
			y += ROW;
		}
	}

	/** Broken into as few rows as it goes into, and those as nearly as long as each other as may be: no word is left alone under the rest. */
	private static List<FormattedCharSequence> even(final Font font, final Component words, final int most) {
		List<FormattedCharSequence> rows = font.split(words, most);
		if (rows.size() < 2) {
			return rows;
		}
		int least = font.width(words) / rows.size();
		for (int wide = least; wide < most; wide += 4) {
			List<FormattedCharSequence> tried = font.split(words, wide);
			if (tried.size() == rows.size()) {
				return tried;
			}
		}
		return rows;
	}

	private static int alpha(final float a) {
		return Mth.clamp(Math.round(a * 255.0F), 5, 255) << 24;
	}
}
