package life.shizune.mistinn.client.body;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.IronLimbs;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.body.Wounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 身體的樣子: a hunter seen from behind, drawn part by part as each one is. The two sizes are two drawings, neither of them
 * scaled. Each is one sheet: a column for every {@link BodyPart}, a row for every {@link Layer}, and each cell as large as
 * the whole figure, so that whatever is laid over a part lands where it belongs.
 */
public enum BodyFigure {
	/** Beside the hotbar. */
	SMALL("figure_small", "shell_small", 24, 36, 1),
	/** In the pack. */
	LARGE("figure", "shell", 72, 112, 2);

	/** What may be laid over a part, in the order of the sheet's rows. */
	private enum Layer {
		BASE, WORN, HURT, DEAD, LOST, IRON, BLEED, BROKEN, SPLINT, TIE, TAG
	}

	/** Below these shares of its health a part looks worn, and badly hurt. */
	private static final float WORN = 0.75F;
	private static final float HURT = 0.4F;
	/** The colours of health: bone when whole, through ochre, to rust. */
	private static final int WHOLE = 0xFFE2D8C0;
	private static final int HALF = 0xFFCF9850;
	private static final int LOW = 0xFFB4452F;
	private static final int DEAD = 0xFF9C5A50;
	/** Life lent for a while. */
	private static final int LENT = 0xFFFFC83C;
	/** The tag on a tourniquet: just tied, ready to come off, and on too long. */
	private static final int TAG = 0xFF8C8478;
	private static final int TAG_READY = 0xFF7FB069;
	private static final int TAG_LATE = 0xFFE8A040;
	/** How long blood takes to well up and fade once, in milliseconds, and how faint it gets. */
	private static final float WELLS = 1400.0F;
	/** How much of a part's colour the cloth over a broken bone takes on; the bone and the bruise in it keep the rest. */
	private static final float CLOTH = 0.45F;
	private static final float FAINT = 0.7F;

	/** Where the parts of the figure meet, as shares of its height, and of its width for the arms. */
	private static final double NECK = 0.18;
	private static final double HIPS = 0.52;
	private static final double HANDS = 0.6;
	private static final double SIDE = 0.27;

	public final int width;
	public final int height;
	private final Identifier sheet;
	/** The outline of each part, this many pixels out from it on every side. */
	private final Identifier shell;
	private final int thick;

	BodyFigure(final String sheet, final String shell, final int width, final int height, final int thick) {
		this.sheet = Mistinn.id("textures/gui/body/" + sheet + ".png");
		this.shell = Mistinn.id("textures/gui/body/" + shell + ".png");
		this.width = width;
		this.height = height;
		this.thick = thick;
	}

	/** Draws the player's body at (x, y), with everything that is wrong with it. */
	public void draw(final GuiGraphicsExtractor g, final Player player, final int x, final int y) {
		Body body = BodyService.get(player);
		Wounds wounds = WoundService.get(player);
		long now = player.level().getGameTime();
		int lost = LostLimbs.missing(player);
		int iron = IronLimbs.mask(player);
		float max = BodyService.max(player);
		this.shell(g, player, lost, x, y);
		for (BodyPart part : BodyPart.values()) {
			if (LostLimbs.lost(lost, part)) {
				this.lay(g, part, Layer.LOST, x, y, -1);
			} else if (LostLimbs.lost(iron, part)) {
				this.lay(g, part, Layer.IRON, x, y, -1);
			} else if (body.destroyed(part)) {
				this.lay(g, part, Layer.DEAD, x, y, -1);
			} else {
				this.living(g, part, body.get(part) / max, wounds.get(part), now, x, y);
			}
		}
	}

	/**
	 * Life lent for a while (a golden apple's, a liberated armour's) takes the blows before the body does: a shell of gold
	 * about the figure, as high up it as there is of it left.
	 */
	private void shell(final GuiGraphicsExtractor g, final Player player, final int lost, final int x, final int y) {
		float held = player.getAbsorptionAmount();
		if (held <= 0.0F) {
			return;
		}
		int wide = this.width + 2 * this.thick;
		int high = this.height + 2 * this.thick;
		float share = held / Math.max(held, player.getMaxAbsorption());
		// from the feet up, and never so little that it cannot be seen
		int gone = high - Math.max(3, Math.round(share * high));
		for (BodyPart part : BodyPart.values()) {
			if (!LostLimbs.lost(lost, part)) {
				g.blit(RenderPipelines.GUI_TEXTURED, this.shell, x - this.thick, y - this.thick + gone, part.ordinal() * wide, gone, wide, high - gone,
					wide * BodyPart.values().length, high, LENT);
			}
		}
	}

	/** One part as it is told to be, whatever the player's own is: how much of its health is left, whether it is broken, whether it is gone. */
	public void show(final GuiGraphicsExtractor g, final BodyPart part, final float share, final boolean broken, final boolean lost, final int x, final int y, final float alpha) {
		int clear = ARGB.white(alpha);
		if (lost) {
			this.lay(g, part, Layer.LOST, x, y, clear);
			return;
		}
		if (share <= 0.0F) {
			this.lay(g, part, Layer.DEAD, x, y, clear);
			return;
		}
		int colour = ARGB.multiply(colour(share), clear);
		this.lay(g, part, Layer.BASE, x, y, colour);
		if (share < WORN) {
			this.lay(g, part, Layer.WORN, x, y, clear);
		}
		if (share < HURT) {
			this.lay(g, part, Layer.HURT, x, y, clear);
		}
		if (broken) {
			this.lay(g, part, Layer.BROKEN, x, y, clear);
		}
	}

	private void living(final GuiGraphicsExtractor g, final BodyPart part, final float share, final Wounds.Wound wound, final long now, final int x, final int y) {
		this.lay(g, part, Layer.BASE, x, y, colour(share));
		if (share < WORN) {
			this.lay(g, part, Layer.WORN, x, y, -1);
		}
		if (share < HURT) {
			this.lay(g, part, Layer.HURT, x, y, -1);
		}
		boolean splinted = wound.splinted(now);
		if (wound.fractured() && !splinted) {
			// the crooked stretch of the limb is drawn anew, so some of the health's colour goes over it as well
			this.lay(g, part, Layer.BROKEN, x, y, ARGB.srgbLerp(CLOTH, -1, colour(share)));
		}
		if (splinted) {
			this.lay(g, part, Layer.SPLINT, x, y, -1);
		}
		if (wound.tied()) {
			this.lay(g, part, Layer.TIE, x, y, -1);
			this.lay(g, part, Layer.TAG, x, y, tag(wound, now));
		} else if (wound.bleeding()) {
			float swell = 0.5F + 0.5F * Mth.sin((float) (Util.getMillis() % (long) WELLS) / WELLS * Mth.TWO_PI);
			this.lay(g, part, Layer.BLEED, x, y, ARGB.white(Mth.lerp(swell, FAINT, 1.0F)));
		}
	}

	private void lay(final GuiGraphicsExtractor g, final BodyPart part, final Layer layer, final int x, final int y, final int colour) {
		g.blit(RenderPipelines.GUI_TEXTURED, this.sheet, x, y, part.ordinal() * this.width, layer.ordinal() * this.height, this.width, this.height,
			this.width * BodyPart.values().length, this.height * Layer.values().length, colour);
	}

	/** Which part is at this place in the figure, counted from its corner; null outside it. */
	public @Nullable BodyPart at(final double x, final double y) {
		double across = x / this.width;
		double down = y / this.height;
		if (across < 0.0 || across >= 1.0 || down < 0.0 || down >= 1.0) {
			return null;
		}
		if (down < NECK) {
			return BodyPart.HEAD;
		}
		if (down < HANDS && (across < SIDE || across >= 1.0 - SIDE)) {
			return across < 0.5 ? BodyPart.LEFT_ARM : BodyPart.RIGHT_ARM;
		}
		return down < HIPS ? BodyPart.TORSO : across < 0.5 ? BodyPart.LEFT_LEG : BodyPart.RIGHT_LEG;
	}

	/** The colour of a part with this share of its health left. */
	public static int colour(final float share) {
		if (share <= 0.0F) {
			return DEAD;
		}
		float held = Math.min(share, 1.0F) * 2.0F;
		return held > 1.0F ? ARGB.srgbLerp(held - 1.0F, HALF, WHOLE) : ARGB.srgbLerp(held, LOW, HALF);
	}

	/** The colour of a tourniquet's tag: whether it may come off, or has been on too long. */
	public static int tag(final Wounds.Wound wound, final long now) {
		return now - wound.tourniquet() > WoundService.TOURNIQUET_SAFE ? TAG_LATE : WoundService.clotted(wound, now) ? TAG_READY : TAG;
	}
}
