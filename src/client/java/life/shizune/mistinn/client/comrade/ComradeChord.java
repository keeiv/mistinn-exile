package life.shizune.mistinn.client.comrade;

import life.shizune.mistinn.comrade.Comrade;
import life.shizune.mistinn.comrade.ComradeGreat;
import life.shizune.mistinn.comrade.ComradeMove;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * What a hunter sees and hears of the three playing together: a corner of a ring lit for every note, and the fourth left dark
 * until they strike it; and the music of the fight drawn back for that, and for anything else that is blown.
 */
public final class ComradeChord {
	private static final int RADIUS = 30;
	private static final int EDGE = 9;
	private static final int STEPS = 26;
	private static final int FADES = 24;
	private static final int PALE = 0xF3E3BC;
	private static final int BLUE = 0xE0FAFF;
	/** What is left of the music under a song, and under all three. */
	private static final float SONG = 0.631F;
	private static final float CHORD = 0.562F;
	private static final float STEP = 0.06F;
	/** From when to when into it a song is heard, in ticks. */
	private static final int FROM = 9;
	private static final int TO = 72;
	/** Which corner each of the four has: across, and down. */
	private static final int[][] CORNERS = {{0, 1}, {0, 0}, {1, 0}, {1, 1}};
	private static ComradeGreat.Told told = ComradeGreat.Told.OVER;
	private static int since = FADES;
	private static int lit;
	private static float hush = 1.0F;

	private ComradeChord() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(ComradeGreat.Payload.TYPE, (payload, context) -> hears(payload.what()));
	}

	private static void hears(final ComradeGreat.Told what) {
		if (what == ComradeGreat.Told.OVER && told != ComradeGreat.Told.BEGUN) {
			return;
		}
		lit = Math.min(3, told == ComradeGreat.Told.BEGUN ? 1 + since / ComradeGreat.APART : lit);
		told = what;
		since = 0;
	}

	public static void tick(final Minecraft mc) {
		since = mc.level == null ? FADES : since + 1;
		if (mc.level == null || told == ComradeGreat.Told.BEGUN && since > 3 * ComradeGreat.APART + ComradeGreat.LASTS + FADES) {
			told = ComradeGreat.Told.OVER;
		}
		float wanted = told == ComradeGreat.Told.BEGUN ? CHORD : blown(mc) ? SONG : 1.0F;
		hush = Mth.approach(hush, wanted, STEP);
	}

	private static boolean blown(final Minecraft mc) {
		if (mc.level != null) {
			for (Entity each : mc.level.entitiesForRendering()) {
				if (each instanceof Comrade one && one.move() != null && one.move().kind == ComradeMove.Kind.PLAY) {
					long into = mc.level.getGameTime() - one.moveStart();
					if (into > FROM && into < TO) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/** What is left of the music, for as long as something else is to be heard. */
	public static float hush() {
		return hush;
	}

	static void draw(final GuiGraphicsExtractor g, final float partial) {
		float at = since + partial;
		boolean on = told == ComradeGreat.Told.BEGUN;
		if (!on && at >= FADES) {
			return;
		}
		for (int i = 0; i < CORNERS.length; i++) {
			float strong;
			int colour = PALE;
			if (told == ComradeGreat.Told.ANSWERED) {
				strong = 1.0F - at / FADES;
				colour = i == 3 ? BLUE : PALE;
			} else if (!on) {
				strong = i < lit ? 0.5F * (1.0F - at / FADES) : 0.0F;
			} else if (i < 3) {
				strong = Math.clamp((at - i * ComradeGreat.APART) / 3.0F, 0.0F, 1.0F) * 0.62F;
			} else {
				// the one that is wanting: no more than the place for it, coming and going
				strong = at < 2 * ComradeGreat.APART ? 0.0F : 0.16F + 0.12F * Mth.sin((at - 2 * ComradeGreat.APART) * 0.42F);
				colour = BLUE;
			}
			if (strong > 0.02F) {
				corner(g, CORNERS[i][0] == 1, CORNERS[i][1] == 1, strong, colour);
			}
		}
	}

	/** A quarter of a ring in one corner of the picture. */
	private static void corner(final GuiGraphicsExtractor g, final boolean right, final boolean low, final float strong, final int colour) {
		for (int k = 0; k < STEPS; k++) {
			double turn = (k + 0.5) / STEPS * Math.PI / 2.0;
			for (int ring = 0; ring < 3; ring++) {
				int x = (int) Math.round(EDGE + RADIUS - Math.cos(turn) * (RADIUS - ring));
				int y = (int) Math.round(EDGE + RADIUS - Math.sin(turn) * (RADIUS - ring));
				int a = (int) (strong * (ring == 1 ? 235 : 96)) << 24;
				int left = right ? g.guiWidth() - x - 2 : x;
				int top = low ? g.guiHeight() - y - 2 : y;
				g.fill(left, top, left + 2, top + 2, a | colour);
			}
		}
	}
}
