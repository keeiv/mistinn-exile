package life.shizune.mistinn.client.path;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.client.ClientSettings;
import life.shizune.mistinn.path.ApostleChoice;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.ApostleThoughts;
import life.shizune.mistinn.path.Thought;
import life.shizune.mistinn.path.ThoughtPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * Developer mode: what 3412．鏽錨使徒 is thinking, on the screen as it is thought. Either as the code being run
 * ({@link ThoughtCode}) or, with plain words on, as they would put it themselves. Off unless switched on, in the settings or by its
 * key, which goes round off, code and plain words.
 */
public final class ThoughtClient implements HudElement {
	/** Something decided: when, what, and the move that came of it. */
	record Said(long time, Thought thought, @Nullable ApostleMove move) {
	}

	/** Ticks without word of them before the panel goes. */
	private static final int STALE = 30;
	/** Ticks a line stands before one that only goes on from tick to tick may take its place. */
	private static final int STANDS = 12;
	private static final int KEPT = 4;
	private static final int PLAIN_WIDTH = 168;
	private static final int TOP = 24;
	private static final int EDGE = 0xFFB5602C;
	private static final int BACK = 0xC80B0E12;

	private static @Nullable ThoughtPayload last;
	private static Thought held = Thought.APPROACH;
	private static @Nullable ApostleMove heldMove;
	private static int heldFor;
	private static int quiet;
	private static final List<Said> LOG = new ArrayList<>();

	public static void register(final KeyMapping.Category category) {
		KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mistinn.thoughts", InputConstants.KEY_F7, category));
		ClientPlayNetworking.registerGlobalReceiver(ThoughtPayload.TYPE, (payload, context) -> hear(payload));
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> tell());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> forget());
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			quiet++;
			while (key.consumeClick()) {
				turn(mc);
			}
		});
		HudElementRegistry.addLast(Mistinn.id("apostle_mind"), new ThoughtClient());
	}

	public static boolean on() {
		return "true".equals(ClientSettings.get(ClientSettings.DEVELOPER));
	}

	public static boolean plain() {
		return "true".equals(ClientSettings.get(ClientSettings.PLAIN_WORDS));
	}

	/** Switches developer mode, and lets the server know. */
	public static void set(final boolean on) {
		ClientSettings.set(ClientSettings.DEVELOPER, on);
		forget();
		tell();
	}

	/** The last tick of their mind heard, or null. */
	public static @Nullable ThoughtPayload last() {
		return last;
	}

	private static void turn(final Minecraft mc) {
		if (!on()) {
			ClientSettings.set(ClientSettings.PLAIN_WORDS, false);
			set(true);
		} else if (!plain()) {
			ClientSettings.set(ClientSettings.PLAIN_WORDS, true);
		} else {
			set(false);
		}
		if (mc.player != null) {
			mc.player.sendOverlayMessage(Component.translatable("thought.mistinn.mode." + (!on() ? "off" : plain() ? "plain" : "code")));
		}
	}

	private static void tell() {
		if (ClientPlayNetworking.canSend(ApostleThoughts.ReadPayload.TYPE)) {
			ClientPlayNetworking.send(new ApostleThoughts.ReadPayload(on()));
		}
	}

	private static void forget() {
		last = null;
		held = Thought.APPROACH;
		heldMove = null;
		LOG.clear();
	}

	private static void hear(final ThoughtPayload payload) {
		if (!on() || last != null && last.entity() != payload.entity() && quiet < STALE) {
			// one mind at a time, and none that was still on its way when it was switched off
			return;
		}
		quiet = 0;
		last = payload;
		heldFor++;
		Thought thought = payload.thought();
		if (thought == Thought.MOVING || thought == held && !thought.once || !thought.once && heldFor < STANDS) {
			return;
		}
		if (held != Thought.APPROACH) {
			LOG.addFirst(new Said(payload.time(), held, heldMove));
			if (LOG.size() > KEPT) {
				LOG.removeLast();
			}
		}
		held = thought;
		heldMove = payload.made();
		heldFor = 0;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		ThoughtPayload now = last;
		if (now == null || quiet > STALE || !on() || mc.player == null || mc.gui.screen() != null || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		if (plain()) {
			plain(g, mc.font, now);
		} else {
			code(g, mc.font, now);
		}
	}

	// ── As code ───────────────────────────────────────────────────

	private static void code(final GuiGraphicsExtractor g, final Font font, final ThoughtPayload now) {
		// a choice is marked as it is made, and then what is being carried out
		List<ThoughtCode.Line> lines = ThoughtCode.lines(now, now.move() != null && heldFor > STANDS ? Thought.MOVING : held, LOG);
		int column = 0;
		for (ThoughtCode.Line line : lines) {
			column = line.value() == null ? column : Math.max(column, 8 + font.width(line.text()) + 8);
		}
		int width = 0;
		for (ThoughtCode.Line line : lines) {
			width = Math.max(width, line.value() == null ? 14 + font.width(line.text()) : column + font.width(line.value()) + (line.bar() >= 0.0F ? 54 : 6));
		}
		// kept from twitching as the numbers change
		width = (width + 23) / 24 * 24;
		int height = lines.size() * 9 + 8;
		open(g, width, height);
		int y = 5;
		for (ThoughtCode.Line line : lines) {
			if (line.runs()) {
				g.fill(2, y - 1, width, y + 8, 0x70B5602C);
			}
			g.text(font, line.text(), 8, y, 0xFFFFFFFF, false);
			if (line.value() != null) {
				g.text(font, line.value(), column, y, 0xFFFFFFFF, false);
			}
			if (line.bar() >= 0.0F) {
				g.fill(width - 46, y + 2, width - 6, y + 6, 0x40FFFFFF);
				g.fill(width - 46, y + 2, width - 46 + Math.round(40 * line.bar()), y + 6, EDGE);
			}
			y += 9;
		}
		g.pose().popMatrix();
	}

	// ── In plain words ────────────────────────────────────────────

	private static void plain(final GuiGraphicsExtractor g, final Font font, final ThoughtPayload now) {
		ApostleChoice.Situation s = now.seen();
		List<FormattedCharSequence> says = font.split(words(held, heldMove), PLAIN_WIDTH - 16);
		List<FormattedCharSequence> sees = s == null ? List.of() : font.split(Component.translatable("thought.mistinn.see." + sees(s)), PLAIN_WIDTH - 16);
		int blows = Math.min(3, now.blows().size());
		int height = 20 + says.size() * 10 + sees.size() * 10 + 14 + (blows > 0 ? 14 + blows * 10 : 0) + LOG.size() * 10 + 6;
		open(g, PLAIN_WIDTH, height);
		g.text(font, Component.translatable("thought.mistinn.title"), 8, 5, EDGE, false);
		int y = 18;
		for (FormattedCharSequence line : says) {
			g.text(font, line, 8, y, 0xFFF2EBDD, true);
			y += 10;
		}
		for (FormattedCharSequence line : sees) {
			g.text(font, line, 8, y, 0xFFA9B4BA, false);
			y += 10;
		}
		y += 3;
		row(g, font, Component.translatable("thought.mistinn.threat"), s == null ? 0.0F : (float) ApostleChoice.threat(s), y);
		y += 12;
		if (blows > 0) {
			g.text(font, Component.translatable("thought.mistinn.blows"), 8, y, EDGE, false);
			y += 11;
			for (ThoughtPayload.Option option : now.blows().subList(0, blows)) {
				row(g, font, name(ApostleMove.valueOf(option.name())), option.odds(), y);
				y += 10;
			}
			y += 3;
		}
		int fade = 0xE0;
		for (Said said : LOG) {
			Component line = words(said.thought(), said.move());
			g.text(font, font.split(line, PLAIN_WIDTH - 16).getFirst(), 8, y, fade << 24 | 0x8C969C, false);
			fade -= 0x28;
			y += 10;
		}
		g.pose().popMatrix();
	}

	private static void row(final GuiGraphicsExtractor g, final Font font, final Component label, final float share, final int y) {
		g.fill(6, y - 1, PLAIN_WIDTH - 6, y + 8, 0x18FFFFFF);
		g.fill(6, y - 1, 6 + Math.round((PLAIN_WIDTH - 12) * Math.clamp(share, 0.0F, 1.0F)), y + 8, 0x80B5602C);
		g.text(font, label, 8, y, 0xFFE4DED0, false);
		String percent = Math.round(share * 100.0F) + "%";
		g.text(font, percent, PLAIN_WIDTH - 8 - font.width(percent), y, 0xFFE4DED0, false);
	}

	/** What they would say of it. */
	private static Component words(final Thought thought, final @Nullable ApostleMove move) {
		return move == null ? Component.translatable(thought.key()) : Component.translatable(thought.key(), name(move));
	}

	/** A move in plain words; left and right are the same thing. */
	private static Component name(final ApostleMove move) {
		return Component.translatable("thought.mistinn.move." + move.name().toLowerCase(Locale.ROOT).replace("_left", "").replace("_right", ""));
	}

	/** What stands out about the other most, as they see them. */
	private static String sees(final ApostleChoice.Situation s) {
		if (s.action() == PlayerAction.TREAT) {
			return "busy";
		}
		if (s.action() == PlayerAction.ROLL) {
			return "rolling";
		}
		if (s.stamina() < ApostleChoice.WINDED) {
			return "winded";
		}
		if (s.open()) {
			return "open";
		}
		if (!s.facing()) {
			return "away";
		}
		if (s.ready()) {
			return "ready";
		}
		return s.closing() > 0.05 ? "closing" : s.closing() < -0.05 ? "leaving" : s.distance() > 10.0 ? "far" : "still";
	}

	/** The panel's ground, under the boss bar and clear of the words spoken below; what is drawn after it is in its scale until the pose is popped. */
	private static void open(final GuiGraphicsExtractor g, final int width, final int height) {
		// whole pixels of the screen to each of the font's, or the letters smear
		int whole = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
		int pixels = whole;
		while (pixels > 1 && (width * pixels > g.guiWidth() * 0.45F * whole || TOP * whole + height * pixels > g.guiHeight() * 0.66F * whole)) {
			pixels--;
		}
		float scale = (float) pixels / whole;
		g.pose().pushMatrix();
		g.pose().translate(4.0F, TOP);
		g.pose().scale(scale, scale);
		g.fill(0, 0, width, height, BACK);
		g.fill(0, 0, 2, height, EDGE);
	}
}
