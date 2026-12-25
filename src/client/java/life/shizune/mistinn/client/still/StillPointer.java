package life.shizune.mistinn.client.still;

import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

/**
 * The hunter's pointer while nothing on the screen answers to it. It moves as they move it, until it has moved too
 * much: then a hand comes in, closes on it and crushes it. What is left lies where it fell, and draws together again the
 * more the mouse is shaken; it is never gone for good, and nothing of the system's own is touched.
 */
final class StillPointer {
	private static final String[] ARROW = {
		"X..........",
		"XX.........",
		"XoX........",
		"XooX.......",
		"XoooX......",
		"XooooX.....",
		"XoooooX....",
		"XooooooX...",
		"XoooooooX..",
		"XooooooooX.",
		"XoooooXXXXX",
		"XooXooX....",
		"XoXXooX....",
		"XX..XooX...",
		"X...XooX...",
		".....XooX..",
		".....XXX...",
	};
	/** How far the mouse goes, in the window's dots, before the hand comes; and how far it is shaken to mend what it left. */
	private static final double TOO_MUCH = 420.0;
	private static final double MENDS = 2600.0;
	private static final int REACHES = 11;
	private static final int HOLDS = 16;
	private static final int DRAWS_BACK = 14;
	private static final int PIECES = 7;

	private enum Phase {
		FREE, REACHED_FOR, HELD, LET_GO, BROKEN
	}

	private Phase phase = Phase.FREE;
	private int ticks;
	private float x;
	private float y;
	private float xWas;
	private float yWas;
	private double gone;
	private double mended;
	private double mendedWas;
	private final float[] px = new float[PIECES];
	private final float[] py = new float[PIECES];
	private final float[] pxWas = new float[PIECES];
	private final float[] pyWas = new float[PIECES];
	private final float[] vx = new float[PIECES];
	private final float[] vy = new float[PIECES];
	private float floor;

	StillPointer(final float x, final float y) {
		this.x = x;
		this.y = y;
		this.xWas = x;
		this.yWas = y;
	}

	void tick(final boolean mayCome) {
		Minecraft mc = Minecraft.getInstance();
		double[] moved = StillInput.taken();
		double far = Math.hypot(moved[0], moved[1]);
		float dots = mc.getWindow().getGuiScale();
		int width = mc.getWindow().getGuiScaledWidth();
		int height = mc.getWindow().getGuiScaledHeight();
		this.floor = height - 4.0F;
		this.ticks++;
		this.xWas = this.x;
		this.yWas = this.y;
		this.mendedWas = this.mended;
		System.arraycopy(this.px, 0, this.pxWas, 0, PIECES);
		System.arraycopy(this.py, 0, this.pyWas, 0, PIECES);
		switch (this.phase) {
			case FREE -> {
				this.x = Mth.clamp(this.x + (float) moved[0] / dots, 0.0F, width - 4.0F);
				this.y = Mth.clamp(this.y + (float) moved[1] / dots, 0.0F, height - 6.0F);
				this.gone += far;
				if (mayCome && this.gone > TOO_MUCH) {
					this.turn(Phase.REACHED_FOR);
					StillClient.sound(MistinnSounds.STILL_REACH, 0.7F, 1.0F);
				}
			}
			case REACHED_FOR -> {
				// it can still be moved, a little, and is followed
				this.x = Mth.clamp(this.x + (float) moved[0] / dots * 0.25F, 0.0F, width - 4.0F);
				this.y = Mth.clamp(this.y + (float) moved[1] / dots * 0.25F, 0.0F, height - 6.0F);
				if (this.ticks >= REACHES) {
					this.turn(Phase.HELD);
					StillClient.sound(MistinnSounds.STILL_CRUSH, 1.0F, 1.0F);
				}
			}
			case HELD -> {
				if (this.ticks >= HOLDS) {
					this.turn(Phase.LET_GO);
					for (int i = 0; i < PIECES; i++) {
						this.px[i] = this.x + (Track.chance(i) - 0.5F) * 14.0F;
						this.py[i] = this.y;
						this.pxWas[i] = this.px[i];
						this.pyWas[i] = this.py[i];
						this.vx[i] = (Track.chance(i + 40) - 0.5F) * 5.0F;
						this.vy[i] = -1.0F - Track.chance(i + 80) * 2.0F;
					}
				}
			}
			case LET_GO -> {
				this.fall();
				if (this.ticks >= DRAWS_BACK) {
					this.turn(Phase.BROKEN);
					this.mended = 0.0;
					this.mendedWas = 0.0;
				}
			}
			case BROKEN -> {
				this.fall();
				this.mended += far;
				if (this.mended >= MENDS) {
					this.turn(Phase.FREE);
					this.gone = 0.0;
				}
			}
		}
	}

	private void turn(final Phase to) {
		this.phase = to;
		this.ticks = 0;
	}

	private void fall() {
		for (int i = 0; i < PIECES; i++) {
			this.px[i] += this.vx[i];
			this.py[i] += this.vy[i];
			this.vy[i] += 0.9F;
			if (this.py[i] > this.floor) {
				this.py[i] = this.floor;
				this.vy[i] *= -0.25F;
				this.vx[i] *= 0.4F;
			}
		}
	}

	/** Whether the hand is at it now. */
	boolean taken() {
		return this.phase == Phase.REACHED_FOR || this.phase == Phase.HELD || this.phase == Phase.LET_GO;
	}

	void draw(final GuiGraphicsExtractor g, final float partial) {
		float t = this.ticks + partial;
		// between where it was a tick ago and where it is, like all else that moves
		float x = Mth.lerp(partial, this.xWas, this.x);
		float y = Mth.lerp(partial, this.yWas, this.y);
		if (this.phase == Phase.FREE || this.phase == Phase.REACHED_FOR) {
			piece(g, -1, x, y);
		} else if (this.phase == Phase.LET_GO || this.phase == Phase.BROKEN) {
			float together = this.phase == Phase.BROKEN ? Track.ease((float) (Mth.lerp(partial, this.mendedWas, this.mended) / MENDS)) : 0.0F;
			for (int i = 0; i < PIECES; i++) {
				float shaking = together > 0.0F && together < 1.0F ? (Track.chance(this.ticks * 7 + i) - 0.5F) * 2.0F : 0.0F;
				piece(g, i, Mth.lerp(together, Mth.lerp(partial, this.pxWas[i], this.px[i]), x) + shaking, Mth.lerp(together, Mth.lerp(partial, this.pyWas[i], this.py[i]), y));
			}
		}
		float scale = Math.max(1.0F, g.guiHeight() / 260.0F);
		float off = g.guiWidth() - x + 80.0F * scale;
		if (this.phase == Phase.REACHED_FOR) {
			// it opens on the way, and is all but shut when it gets there
			float left = 1.0F - Track.part(t, 0.0F, REACHES);
			float which = t < REACHES - 4 ? Mth.clamp(2.9F - t * 0.7F, 0.0F, 2.0F) : 1.0F + (t - REACHES + 4) * 1.2F;
			StillHands.GRAB.draw(g, which, x + 3.0F + off * left * left * left, y + 4.0F - 26.0F * left * left, scale);
		} else if (this.phase == Phase.HELD) {
			// it bears down three times, and trembles with how hard
			float bears = t < 2.0F ? t * 0.5F : 2.0F + 1.4F * Mth.sin((t - 2.0F) * 1.35F);
			float shake = (0.4F + 0.6F * Track.part(bears, 1.5F, 3.0F)) * (1.0F - 0.6F * t / HOLDS) * 2.4F;
			StillHands.FIST.draw(g, bears, x + 3.0F + (Track.chance((int) (t * 2.0F)) - 0.5F) * shake, y + 4.0F + (Track.chance((int) (t * 2.0F) + 99) - 0.5F) * shake, scale);
		} else if (this.phase == Phase.LET_GO) {
			// the fingers come off it one after another, and then it goes
			float back = Track.part(t, 4.0F, DRAWS_BACK);
			float to = x + 3.0F + off * back * back;
			if (t < 1.6F) {
				StillHands.FIST.draw(g, 1.6F - t, to, y + 4.0F, scale);
			} else {
				StillHands.GRAB.draw(g, 5.9F - (t - 1.6F) * 1.3F, to, y + 4.0F - 12.0F * back, scale);
			}
		}
	}

	/** One piece of the arrow, or (-1) all of it. */
	private static void piece(final GuiGraphicsExtractor g, final int piece, final float x, final float y) {
		int gui = Minecraft.getInstance().getWindow().getGuiScale();
		float dot = Math.max(1, Math.round(gui / 2.0F)) / (float) gui;
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(dot, dot);
		for (int row = 0; row < ARROW.length; row++) {
			for (int column = 0; column < ARROW[row].length(); column++) {
				char ink = ARROW[row].charAt(column);
				if (ink != '.' && (piece < 0 || (row / 4 * 3 + column / 4 + row * column % 2) % PIECES == piece)) {
					g.fill(column, row, column + 1, row + 1, ink == 'X' ? 0xFF000000 : 0xFFFFFFFF);
				}
			}
		}
		pose.popMatrix();
	}
}
