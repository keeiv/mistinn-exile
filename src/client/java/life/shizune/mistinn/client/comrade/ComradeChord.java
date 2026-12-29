package life.shizune.mistinn.client.comrade;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.comrade.Comrade;
import life.shizune.mistinn.comrade.ComradeGreat;
import life.shizune.mistinn.comrade.ComradeMove;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * What a hunter sees and hears of the three playing together: a quarter of a ring about where they look, lit for every note, and
 * the fourth coming and going until they strike it; and the music of the fight drawn back for that, and for anything else that is blown.
 */
public final class ComradeChord {
	/** How far out the ring lies and how wide it is, and how far each quarter stops short of the next, in degrees. */
	private static final int RADIUS = 60;
	private static final double WIDE = 2.0;
	private static final double SHORT = 7.0;
	private static final List<Run> QUARTER = quarter();
	private static final int FADES = 24;
	private static final int PALE = 0xF3E3BC;
	private static final int BLUE = 0x9FE6FF;
	/** What it is lined with, to be seen against the salt. */
	private static final int DARK = 0x0C1420;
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
				// the one that is wanting: the place for it, coming and going
				strong = at < 2 * ComradeGreat.APART ? 0.0F : 0.55F + 0.35F * Mth.sin((at - 2 * ComradeGreat.APART) * 0.42F);
				colour = BLUE;
			}
			if (strong > 0.02F) {
				corner(g, CORNERS[i][0] == 1, CORNERS[i][1] == 1, strong, colour);
			}
		}
	}

	/** A quarter of the ring. */
	private static void corner(final GuiGraphicsExtractor g, final boolean right, final boolean low, final float strong, final int colour) {
		int x = g.guiWidth() / 2;
		int y = g.guiHeight() / 2;
		int bright = (int) (strong * 235) << 24 | colour;
		int edge = (int) (strong * 120) << 24 | DARK;
		for (Run run : QUARTER) {
			int from = right ? x + run.from : x - run.to;
			int top = low ? y + run.down : y - 1 - run.down;
			g.fill(from, top, from + run.to - run.from, top + 1, run.edge ? edge : bright);
		}
	}

	/** What one quarter is made of, row by row, out from the middle. */
	private static List<Run> quarter() {
		List<Run> all = new ArrayList<>();
		for (int down = 0; down <= RADIUS + 1; down++) {
			int kind = 0;
			int from = 0;
			for (int out = 0; out <= RADIUS + 2; out++) {
				double turn = Math.toDegrees(Math.atan2(down + 0.5, out + 0.5));
				double off = Math.hypot(down + 0.5, out + 0.5) - RADIUS;
				int here = turn < SHORT || turn > 90.0 - SHORT || off >= 1.0 || off < -WIDE - 1.0 ? 0 : off >= 0.0 || off < -WIDE ? 1 : 2;
				if (here != kind) {
					if (kind != 0) {
						all.add(new Run(down, from, out, kind == 1));
					}
					kind = here;
					from = out;
				}
			}
		}
		return List.copyOf(all);
	}

	/** So many in a row, this far down: {@code from} the one, up to and without the other; {@code edge} for its lining. */
	private record Run(int down, int from, int to, boolean edge) {
	}
}
