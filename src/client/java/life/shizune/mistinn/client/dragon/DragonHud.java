package life.shizune.mistinn.client.dragon;

import java.util.Locale;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.gear.FlashBlindClient;
import life.shizune.mistinn.dragon.DragonFalls;
import life.shizune.mistinn.dragon.DragonHunt;
import life.shizune.mistinn.dragon.DragonLamp;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.registry.DragonSounds;

/**
 * What a hunter has before their eyes in the fight with the white dragon: what is left of it, in a frame of its own with a
 * lamp hung from it for every lamp it has; how often they may still get up; how long they lie there when they are down; and a
 * light at the edge of the picture on the side a lamp is about to come from that they cannot see.
 */
public final class DragonHud implements HudElement {
	private static final Identifier FRAME = at("bar_frame");
	private static final Identifier BROKEN = at("bar_frame_broken");
	private static final Identifier EMPTY = at("bar_empty");
	private static final Identifier FULL = at("bar_full");
	private static final Identifier LAST = at("bar_last");
	private static final Identifier HURT = at("bar_hurt");
	private static final Identifier LAMPS = at("lamps");
	private static final Identifier HOOK = at("down_hook");
	private static final Identifier HOOK_BROKEN = at("down_hook_broken");
	private static final int WIDE = 236;
	private static final int HIGH = 40;
	private static final int LONG = 206;
	private static final int THICK = 7;
	private static final int BAR_X = 15;
	private static final int BAR_Y = 12;
	private static final int TOP = 2;
	/** Where the first lamp hangs from its frame, and how far it is from one to the next. */
	private static final int HANGS = 28;
	private static final int APART = 20;
	private static final int HANGS_Y = 21;
	private static final int LAMP_WIDE = 12;
	private static final int LAMP_HIGH = 14;
	/** Which lamp hangs on which hook: as they are about it to somebody it faces. */
	private static final DragonLamp[] ON = {DragonLamp.WRIST_RIGHT, DragonLamp.SHOULDER_RIGHT, DragonLamp.HORN_RIGHT, DragonLamp.NECK_RIGHT, DragonLamp.BREAST,
		DragonLamp.ROOT, DragonLamp.NECK_LEFT, DragonLamp.HORN_LEFT, DragonLamp.SHOULDER_LEFT, DragonLamp.WRIST_LEFT};
	private static final int BLUE = 0x238FFF;
	private static final int PALE = 0xE0FAFF;
	private static final int PAPER = 0xE6DDC7;
	/** How long the frame takes to come up, and how long after that the bar takes to fill, in ticks. */
	private static final float COMES = 12.0F;
	private static final float FILLS = 26.0F;

	private static float shown;
	private static float shownWas;
	private static float hurt;
	private static float hurtWas;
	private static int still;
	private static int up;
	private static final int[] OUT = new int[ON.length];
	/** What was last heard of: how the frame looked, how often they had been down, and how long the hum has gone on. */
	private static boolean cracked;
	private static int falls;
	private static int hums;
	private static final int HUMS = 118;

	private static Identifier at(final String name) {
		return Mistinn.id("textures/gui/dragon/" + name + ".png");
	}

	// ── Each tick ──────────────────────────────────────────────────

	static void tick(final Minecraft mc) {
		WhiteDragon dragon = DragonClient.dragon();
		DuelService.State state = state(mc);
		boolean fight = dragon != null && (state == null || state.phase() == DuelService.FIGHT || state.phase() == DuelService.END && state.outcome() == DuelService.WON);
		if (!fight) {
			up = 0;
			return;
		}
		if (up++ == 0) {
			shown = 0.0F;
			hurt = 0.0F;
			cracked = false;
			falls = 0;
			said(mc, DragonSounds.BAR_IN);
		}
		heard(mc, dragon);
		shownWas = shown;
		hurtWas = hurt;
		float share = Math.clamp(dragon.getHealth() / dragon.getMaxHealth(), 0.0F, 1.0F);
		if (up < COMES + FILLS) {
			shown = share * Mth.smoothstep(Math.clamp((up - COMES) / FILLS, 0.0F, 1.0F));
			hurt = shown;
		} else {
			still = share < shown - 1.0E-4F ? 0 : still + 1;
			shown = share;
			if (still > 14) {
				hurt = Math.max(shown, hurt - 0.012F);
			}
		}
		for (int i = 0; i < ON.length; i++) {
			OUT[i] = dragon.lampState(ON[i]) == 0 ? Math.min(OUT[i] + 1, 100) : 0;
			if (OUT[i] == 1 && up > COMES + FILLS) {
				said(mc, DragonSounds.BAR_LAMP_OUT);
			}
		}
	}

	/** The frame cracks as its lamps go dark; a hook is cut as they go down, and there is a hum for as long as they lie there. */
	private static void heard(final Minecraft mc, final WhiteDragon dragon) {
		boolean cracks = dragon.phase().ordinal() >= DragonPhase.DARK.ordinal();
		if (cracks && !cracked) {
			said(mc, DragonSounds.BAR_BREAK);
		}
		cracked = cracks;
		DragonFalls.Tally tally = DragonFalls.of(mc.player);
		if (tally.falls() > falls && tally.falls() <= DragonFalls.MAY) {
			said(mc, tally.falls() == DragonFalls.MAY ? DragonSounds.HOOK_LAST : DragonSounds.HOOK_CUT);
		}
		falls = tally.falls();
		if (!tally.down()) {
			hums = 0;
		} else if (hums++ % HUMS == 0) {
			said(mc, DragonSounds.DOWN_HUM);
		}
	}

	private static void said(final Minecraft mc, final SoundEvent what) {
		mc.getSoundManager().play(SimpleSoundInstance.forUI(what, 1.0F, 1.0F));
	}

	/** How the head-on fight stands, or null out of the ground it is fought on. */
	static DuelService.@Nullable State state(final Minecraft mc) {
		DuelService.State state = mc.player == null ? null : mc.player.getAttached(DuelService.STATE);
		return state != null && Duel.byIndex(state.duel()) == Duel.WHITE_DRAGON ? state : null;
	}

	// ── Drawn ──────────────────────────────────────────────────────

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		WhiteDragon dragon = DragonClient.dragon();
		if (up <= 0 && (state(mc) == null || state(mc).phase() != DuelService.END) || dragon == null || mc.player == null || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		float partial = delta.getGameTimeDeltaPartialTick(true);
		DuelService.State state = state(mc);
		DragonFalls.Tally tally = DragonFalls.of(mc.player);
		if (state != null && state.phase() == DuelService.END) {
			// everything goes; what comes after is seen from outside. A last blow landed is looked at a little longer, and goes faster
			boolean won = state.outcome() == DuelService.WON;
			float past = mc.level.getGameTime() - state.start() + partial;
			float gone = Math.clamp(won ? (past - DragonHunt.SEEN + 16.0F) / 8.0F : (past - 6.0F) / (DragonHunt.DIMS - 12.0F), 0.0F, 1.0F);
			if (won && FlashBlindClient.sees()) {
				this.bar(g, dragon, Math.min(1.0F, (up + partial) / COMES), partial);
			}
			g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (gone * 255.0F) << 24);
			return;
		}
		if (state == null || state.phase() == DuelService.FIGHT) {
			if (tally.down()) {
				down(g, mc, tally, partial);
			}
			hooks(g, tally);
		}
		if (FlashBlindClient.sees()) {
			this.bar(g, dragon, Math.min(1.0F, (up + partial) / COMES), partial);
			sides(g, mc, partial);
		}
	}

	private void bar(final GuiGraphicsExtractor g, final WhiteDragon dragon, final float alpha, final float partial) {
		if (alpha <= 0.02F) {
			return;
		}
		int x = (g.guiWidth() - WIDE) / 2;
		int y = TOP - Math.round((1.0F - alpha) * 6.0F);
		int white = (int) (alpha * 255.0F) << 24 | 0xFFFFFF;
		DragonPhase phase = dragon.phase();
		picture(g, EMPTY, x + BAR_X, y + BAR_Y, LONG, THICK, LONG, THICK, 0, white);
		int lost = Math.round(LONG * Mth.lerp(partial, hurtWas, hurt));
		int left = Math.round(LONG * Mth.lerp(partial, shownWas, shown));
		if (lost > left) {
			picture(g, HURT, x + BAR_X, y + BAR_Y, lost, THICK, LONG, THICK, 0, white);
		}
		if (left > 0) {
			picture(g, phase == DragonPhase.LAST ? LAST : FULL, x + BAR_X, y + BAR_Y, left, THICK, LONG, THICK, 0, white);
		}
		picture(g, phase.ordinal() >= DragonPhase.DARK.ordinal() ? BROKEN : FRAME, x, y, WIDE, HIGH, WIDE, HIGH, 0, white);
		for (int i = 0; i < ON.length; i++) {
			// they are lit one after another as the bar fills
			if (up > COMES + i * 2.4F) {
				this.lamp(g, dragon, i, x + HANGS + i * APART, y + HANGS_Y, alpha, partial);
			}
		}
	}

	private void lamp(final GuiGraphicsExtractor g, final WhiteDragon dragon, final int which, final int x, final int y, final float alpha, final float partial) {
		int doing = dragon.lampState(ON[which]);
		float time = dragon.tickCount + partial;
		int frame = (int) (time * 0.16F + which * 0.7F) % 3;
		float strong = 1.0F;
		float sways = Mth.sin(time * 0.07F + which) * 0.6F;
		switch (doing) {
			case 0 -> frame = OUT[which] < 7 ? 3 : 4;
			case 2 -> {
				// about to be let go: it shakes on its hook
				frame = (int) (time * 0.6F) % 3;
				sways = Mth.sin(time * 2.4F) * 1.4F;
			}
			case 3, 5 -> strong = 0.55F;
			case 4 -> strong = 0.45F + 0.2F * Mth.sin(time * 0.3F);
			default -> {
			}
		}
		g.pose().pushMatrix();
		g.pose().translate(x - LAMP_WIDE / 2.0F + sways, y);
		picture(g, LAMPS, 0, 0, LAMP_WIDE, LAMP_HIGH, LAMP_WIDE * 5, LAMP_HIGH, frame * LAMP_WIDE, (int) (alpha * strong * 255.0F) << 24 | 0xFFFFFF);
		g.pose().popMatrix();
	}

	private static void picture(final GuiGraphicsExtractor g, final Identifier what, final int x, final int y, final int wide, final int high, final int ofWide, final int ofHigh, final int u,
		final int colour) {
		g.blit(RenderPipelines.GUI_TEXTURED, what, x, y, u, 0.0F, wide, high, ofWide, ofHigh, colour);
	}

	/** One hook for every time they may still get up. */
	private static void hooks(final GuiGraphicsExtractor g, final DragonFalls.Tally tally) {
		int x = g.guiWidth() / 2 + 98;
		int y = g.guiHeight() - 15;
		for (int i = 0; i < DragonFalls.MAY; i++) {
			picture(g, i < DragonFalls.MAY - tally.falls() ? HOOK : HOOK_BROKEN, x + i * 9, y, 7, 9, 7, 9, 0, -1);
		}
	}

	/** On the ground: the edges of the picture go cold, and it says how long. */
	private static void down(final GuiGraphicsExtractor g, final Minecraft mc, final DragonFalls.Tally tally, final float partial) {
		Font font = mc.font;
		int w = g.guiWidth();
		int h = g.guiHeight();
		float lain = mc.level.getGameTime() - tally.since() + partial;
		int band = Math.max(10, h / 7);
		int edge = (int) (Math.clamp(lain / 8.0F, 0.0F, 1.0F) * 170.0F) << 24 | 0x0A1420;
		g.fillGradient(0, 0, w, band, edge, 0x000A1420);
		g.fillGradient(0, h - band, w, h, 0x000A1420, edge);
		if (tally.falls() > DragonFalls.MAY) {
			return;
		}
		float share = tally.helper() >= 0 ? (tally.helped() + partial) / DragonFalls.HELPED : lain / Math.max(1, tally.lasts());
		Component says = tally.helper() >= 0 ? Component.translatable("dragon.mistinn.down.helped")
			: Component.translatable("dragon.mistinn.down.alone", String.format(Locale.ROOT, "%.0f", Math.ceil(Math.max(0.0F, tally.lasts() - lain) / 20.0F)));
		int y = h * 2 / 3;
		int half = 52;
		g.fill(w / 2 - half, y, w / 2 + half, y + 3, 0xB0080A0E);
		g.fill(w / 2 - half, y, w / 2 - half + Math.round(half * 2 * Math.clamp(share, 0.0F, 1.0F)), y + 3, 0xFF000000 | (tally.helper() >= 0 ? BLUE : PAPER));
		g.text(font, says, (w - font.width(says)) / 2, y + 8, 0xFF000000 | PAPER, true);
	}

	/** A light at the edge on the side a lamp is swelling that is meant for the one who looks and that they cannot see. */
	private static void sides(final GuiGraphicsExtractor g, final Minecraft mc, final float partial) {
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		Vec3 looks = mc.player.getViewVector(partial);
		double way = Math.atan2(-looks.x, looks.z);
		for (GhostFire fire : DragonClient.fires()) {
			if (fire.state() != GhostFire.State.READY && fire.state() != GhostFire.State.SENT || !fire.meantForHunter()) {
				continue;
			}
			Vec3 to = fire.middle().subtract(eye);
			double round = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-to.x, to.z) - way));
			if (Math.abs(round) < 42.0) {
				continue;
			}
			float strong = fire.state() == GhostFire.State.READY ? Math.min(1.0F, (fire.age(partial) + 2.0F) / 10.0F) : 1.0F;
			glow(g, round > 0.0, Math.clamp((Math.abs(round) - 42.0) / 100.0, 0.0, 1.0), strong * (0.82F + 0.18F * Mth.sin((fire.tickCount + partial) * 0.9F)));
		}
	}

	/** Behind them it is low at the edge, beside them level with the eye. */
	private static void glow(final GuiGraphicsExtractor g, final boolean right, final double behind, final float strong) {
		int h = g.guiHeight();
		int wide = Math.max(14, g.guiWidth() / 22);
		int middle = (int) (h * (0.5 + 0.22 * behind));
		int half = h / 5;
		int steps = 14;
		for (int i = 0; i < steps; i++) {
			double at = (i + 0.5) / steps * 2.0 - 1.0;
			float bright = (float) ((1.0 - at * at) * strong);
			int top = middle - half + i * half * 2 / steps;
			int foot = middle - half + (i + 1) * half * 2 / steps;
			int deep = (int) Math.round(wide * (0.45 + 0.55 * (1.0 - at * at)));
			for (int k = 0; k < 4; k++) {
				int a = (int) (bright * (4 - k) * 34.0F) << 24;
				int from = deep * k / 4;
				int to = deep * (k + 1) / 4;
				int colour = a | (k == 0 ? PALE : BLUE);
				g.fill(right ? g.guiWidth() - to : from, top, right ? g.guiWidth() - from : to, foot, colour);
			}
		}
	}
}
