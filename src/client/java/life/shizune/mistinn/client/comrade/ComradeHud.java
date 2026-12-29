package life.shizune.mistinn.client.comrade;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.gear.FlashBlindClient;
import life.shizune.mistinn.client.team.TeamHud;
import life.shizune.mistinn.comrade.Comrade;
import life.shizune.mistinn.comrade.ComradeMove;
import life.shizune.mistinn.comrade.ComradeSong;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Those who have come along, a card for each at the side of the picture, as another hunter would have one: their face and
 * name, how much is left of them, what they have in hand, and what they are at when it is something to know. One who is down
 * has a grey card, and the seconds until they are up again.
 */
public final class ComradeHud implements HudElement {
	private static final Identifier CARD = at("ally_card");
	private static final Identifier DOWN = at("ally_card_down");
	private static final Identifier STRENGTH = at("ally_strength");
	private static final int WIDE = 70;
	private static final int HIGH = 24;
	private static final int APART = 2;
	private static final int MARGIN = 6;
	private static final int LONG = 44;
	private static final int SIGN = 9;
	private static final int NOTE = 12;
	/** For how long the name of a new song stands beside it, and when it is nearly over, in seconds. */
	private static final int NEW = 4;
	private static final int OVER = 8;
	private static final int PAPER = 0xFFE6DDC7;
	private static final int DIM = 0xFF9A948A;
	private static final int SPEAKS = 0xFFF3BD62;
	private static final int LOST = 0xFFB4442E;
	private static final float LOW = 0.3F;
	/** What was last seen to be left of each, a little behind what is. */
	private static final float[] SHOWN = new float[4];

	private static Identifier at(final String name) {
		return Mistinn.id("textures/gui/dragon/" + name + ".png");
	}

	/** All of them that are there to be seen, in the order they are always named in. */
	public static List<Comrade> all(final Minecraft mc) {
		List<Comrade> found = new ArrayList<>();
		if (mc.level != null) {
			for (Entity each : mc.level.entitiesForRendering()) {
				if (each instanceof Comrade one) {
					found.add(one);
				}
			}
		}
		found.sort(Comparator.comparing(Comrade::who));
		return found;
	}

	/** How much of the picture their cards take up at its right. */
	static int side(final Minecraft mc) {
		return all(mc).isEmpty() ? 0 : WIDE + MARGIN;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.getDebugOverlay().showDebugScreen() || !FlashBlindClient.sees()) {
			return;
		}
		ComradeChord.draw(g, delta.getGameTimeDeltaPartialTick(false));
		List<Comrade> all = all(mc);
		int x = g.guiWidth() - WIDE - MARGIN;
		int y = TeamHud.bottom(mc) + 2;
		for (Comrade each : all) {
			card(g, mc.font, each, x, y);
			y += HIGH + APART;
		}
	}

	private static void card(final GuiGraphicsExtractor g, final Font font, final Comrade one, final int x, final int y) {
		boolean down = one.fallen();
		int tint = down ? 0xFF8A8A8A : -1;
		picture(g, down ? DOWN : CARD, x, y, 0, WIDE, HIGH, WIDE, HIGH, -1);
		Identifier skin = ComradeRenderer.skin(one.who()).body().texturePath();
		// the face, and the hair over it
		g.blit(RenderPipelines.GUI_TEXTURED, skin, x + 3, y + 3, 8.0F, 8.0F, 16, 16, 8, 8, 64, 64, tint);
		g.blit(RenderPipelines.GUI_TEXTURED, skin, x + 3, y + 3, 40.0F, 8.0F, 16, 16, 8, 8, 64, 64, tint);
		Component name = Component.translatable("comrade.mistinn." + one.who().id);
		g.text(font, name, x + 22, y + 4, down ? DIM : ComradeWords.speaks() == one.who() ? SPEAKS : PAPER, true);
		int who = one.who().ordinal();
		float share = Mth.clamp(one.getHealth() / one.getMaxHealth(), 0.0F, 1.0F);
		SHOWN[who] = share > SHOWN[who] ? share : Math.max(share, SHOWN[who] - 0.004F);
		if (down) {
			Component left = Component.translatable("hud.mistinn.team.down", (one.rises() + 19) / 20);
			g.text(font, left, x + 22, y + 13, LOST, true);
			sign(g, at("state_down"), x, y);
			songs(g, font, one, x, y);
			return;
		}
		int lost = Math.round(LONG * SHOWN[who]);
		int has = Math.max(1, Math.round(LONG * share));
		g.fill(x + 22, y + 14, x + 22 + lost, y + 18, 0xFF7A2A20);
		boolean blink = share < LOW && one.tickCount / 8 % 2 == 0;
		picture(g, STRENGTH, x + 22, y + 14, 0, has, 4, LONG, 4, blink ? 0xFFFFA890 : -1);
		arm(g, one, x + 54, y + 3);
		songs(g, font, one, x, y);
		Identifier sign = sign(one);
		if (sign != null) {
			sign(g, sign, x, y);
		}
	}

	private static void sign(final GuiGraphicsExtractor g, final Identifier what, final int x, final int y) {
		g.blit(RenderPipelines.GUI_TEXTURED, what, x - SIGN - 2, y + 1, 0.0F, 0.0F, SIGN, SIGN, SIGN, SIGN, -1);
	}

	/** What they have blown that still holds, with the name of it for as long as it is new, and winking when it is nearly over. */
	private static void songs(final GuiGraphicsExtractor g, final Font font, final Comrade one, final int x, final int y) {
		int at = x - 2;
		Component name = null;
		for (int slot = 0; slot < 2; slot++) {
			ComradeSong song = ComradeSong.read(one.songs(), slot);
			int left = song == null ? 0 : ComradeSong.left(one.songs(), slot, one.level().getGameTime());
			if (left <= 0) {
				continue;
			}
			at -= NOTE + 1;
			if (left > OVER || one.tickCount / 6 % 2 == 0) {
				g.blit(RenderPipelines.GUI_TEXTURED, at("song_" + song.id), at, y + HIGH - NOTE, 0.0F, 0.0F, NOTE, NOTE, NOTE, NOTE, -1);
			}
			if (left > ComradeSong.LASTS / 20 - NEW) {
				name = Component.translatable("song.mistinn." + song.id);
			}
		}
		if (name != null) {
			g.text(font, name, at - 3 - font.width(name), y + HIGH - NOTE + 2, PAPER, true);
		}
	}

	/** What they have in hand, small. */
	private static void arm(final GuiGraphicsExtractor g, final Comrade one, final int x, final int y) {
		ItemStack item = one.getMainHandItem();
		if (!item.isEmpty()) {
			g.pose().pushMatrix();
			g.pose().translate(x + 1.0F, y);
			g.pose().scale(10.0F / 16.0F);
			g.item(item, 0, 0);
			g.pose().popMatrix();
		}
	}

	private static @Nullable Identifier sign(final Comrade one) {
		ComradeMove move = one.move();
		if (move == null) {
			return null;
		}
		return switch (move.kind) {
			case TEND -> at(move == ComradeMove.WHET ? "state_whet" : "state_mend");
			case HELP, SAVE -> at("state_help");
			case PLAY -> at("state_play");
			default -> null;
		};
	}

	private static void picture(final GuiGraphicsExtractor g, final Identifier what, final int x, final int y, final int u, final int wide, final int high, final int ofWide,
		final int ofHigh, final int colour) {
		g.blit(RenderPipelines.GUI_TEXTURED, what, x, y, u, 0.0F, wide, high, ofWide, ofHigh, colour);
	}
}
