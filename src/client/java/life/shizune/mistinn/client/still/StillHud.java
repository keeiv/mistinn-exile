package life.shizune.mistinn.client.still;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.client.body.BodyFigure;
import life.shizune.mistinn.client.body.BodyHud;
import life.shizune.mistinn.skytow.Skytow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

/**
 * The hunter's own interface, gathered into one figure: the body slides to the middle of the bottom edge and grows, stood
 * on what it has eaten, its armour an arc over its head, its breath a ring at its left hand and its bugs a square at its
 * right. From then on it goes by the scene and not by the hunter, whose real body is not touched: what is torn off here
 * is only torn off here.
 */
final class StillHud {
	private static final Identifier SLOTS = Identifier.withDefaultNamespace("hud/hotbar");
	private static final Identifier CHOSEN = Identifier.withDefaultNamespace("hud/hotbar_selection");
	private static final Identifier FOOD = Identifier.withDefaultNamespace("hud/food_full");
	private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
	private static final Identifier FOOD_NONE = Identifier.withDefaultNamespace("hud/food_empty");
	private static final Identifier ARMOUR = Identifier.withDefaultNamespace("hud/armor_full");
	private static final Identifier ARMOUR_HALF = Identifier.withDefaultNamespace("hud/armor_half");
	private static final Identifier ARMOUR_NONE = Identifier.withDefaultNamespace("hud/armor_empty");
	private static final Identifier BUG = Mistinn.id("hud/skytow_bug_full");
	private static final Identifier BUG_NONE = Mistinn.id("hud/skytow_bug_empty");
	/** The head coming round, six drawings beside one another, each laid over the figure's own from this column on. */
	private static final Identifier HEADS = Mistinn.id("textures/gui/still/head_turn.png");
	static final int HEAD_FRAMES = 6;
	private static final int HEAD_X = 18;
	private static final int HEAD_WIDTH = 36;
	private static final int HEAD_HEIGHT = 20;
	private static final int ICONS = 10;
	private static final int ICON = 9;
	private static final int DOTS = 54;
	private static final int BAR = 81;

	/** Something broken off, on its way down. */
	private static final class Shard {
		private final Identifier picture;
		private float x;
		private float y;
		private float vx;
		private float vy;
		private float turn;

		private Shard(final Identifier picture, final float x, final float y, final int seed) {
			this.picture = picture;
			this.x = x;
			this.y = y;
			this.vx = (Track.chance(seed) - 0.5F) * 6.0F;
			this.vy = -2.0F - Track.chance(seed + 31) * 3.0F;
		}
	}

	private static final float[] HEALTH = new float[BodyPart.values().length];
	private static final float[] PULLED_X = new float[HEALTH.length];
	private static final float[] PULLED_Y = new float[HEALTH.length];
	private static final List<Shard> SHARDS = new ArrayList<>();
	private static int lost;
	private static int broken;
	static int armour;
	static int food;
	static float breath;
	static int bugs;
	static int bugsHome;
	/** How far it has been gathered, 0 to 1; how far it has come up to fill the picture; how much of it is seen. */
	static float gathered;
	static float near;
	static float seen = 1.0F;
	/** Which of the head's drawings is shown, 0 for its own. */
	static int head;
	/** How far the ring has come apart. */
	static float snapped;
	private static float shake;
	/** Struck, a part gives and swings back: how far it is out of its place, how fast it goes, and where it was a tick ago. */
	private static final float[][] GIVES = new float[HEALTH.length][6];
	/** What changes by the tick is shown between two of them: these as they were, and as they are this frame. */
	private static float gatheredWas;
	private static float nearWas;
	private static float snappedWas;
	private static float breathing;
	private static float breathingWas;
	private static float gatheredNow;
	private static float nearNow;
	private static float snappedNow;
	private static float breathNow;

	private StillHud() {
	}

	/** Takes the hunter's own as they are now. */
	static void take(final LocalPlayer player) {
		float most = BodyService.max(player);
		boolean body = BodyHud.active(player);
		for (BodyPart part : BodyPart.values()) {
			HEALTH[part.ordinal()] = body ? BodyService.get(player).get(part) / most : 1.0F;
		}
		lost = body ? LostLimbs.missing(player) : 0;
		broken = 0;
		armour = player.getArmorValue();
		food = player.getFoodData().getFoodLevel();
		breath = StaminaService.applies(player) ? Mth.clamp(StaminaService.get(player) / StaminaService.max(player), 0.0F, 1.0F) : 1.0F;
		Skytow line = Skytow.of(player);
		bugs = line.held();
		bugsHome = line.ready();
		Arrays.fill(PULLED_X, 0.0F);
		Arrays.fill(PULLED_Y, 0.0F);
		SHARDS.clear();
		head = 0;
		snapped = 0.0F;
		seen = 1.0F;
		near = 0.0F;
		shake = 0.0F;
		breathing = breath;
		breathingWas = breath;
		for (float[] each : GIVES) {
			Arrays.fill(each, 0.0F);
		}
	}

	static void clear() {
		gathered = 0.0F;
		near = 0.0F;
		seen = 1.0F;
		SHARDS.clear();
	}

	/** Before the part has its tick: what it finds here is what was. */
	static void tick() {
		shake *= 0.86F;
		gatheredWas = gathered;
		nearWas = near;
		snappedWas = snapped;
		breathingWas = breathing;
		breathing += (breath - breathing) * 0.3F;
		for (float[] each : GIVES) {
			for (int way = 0; way < 2; way++) {
				each[way + 4] = each[way];
				each[way + 2] += -0.5F * each[way] - 0.32F * each[way + 2];
				each[way] += each[way + 2];
			}
		}
		for (Shard shard : SHARDS) {
			shard.x += shard.vx;
			shard.y += shard.vy;
			shard.vy += 0.7F;
			shard.turn += shard.vx * 0.09F;
		}
		SHARDS.removeIf(shard -> shard.y > 2000.0F);
	}

	static void hurt(final BodyPart part, final float share) {
		knock(part, 3.0F + 5.0F * Math.max(0.0F, HEALTH[part.ordinal()] - share));
		HEALTH[part.ordinal()] = share;
	}

	/** Sets a part swinging, away from the middle of the body and down. */
	static void knock(final BodyPart part, final float hard) {
		float side = part == BodyPart.RIGHT_ARM || part == BodyPart.RIGHT_LEG ? -1.0F : part == BodyPart.LEFT_ARM || part == BodyPart.LEFT_LEG ? 1.0F : Track.chance((int) (hard * 97.0F)) - 0.5F;
		GIVES[part.ordinal()][2] += side * hard;
		GIVES[part.ordinal()][3] += hard * 0.5F;
	}

	static void snap(final BodyPart part) {
		broken |= 1 << part.ordinal();
	}

	static void lose(final BodyPart part) {
		lost |= 1 << part.ordinal();
		pull(part, 0.0F, 0.0F);
		// what it was on feels it go
		knock(BodyPart.TORSO, 3.0F);
	}

	static boolean lost(final BodyPart part) {
		return (lost & 1 << part.ordinal()) != 0;
	}

	/** A part drawn this far out of its place. */
	static void pull(final BodyPart part, final float x, final float y) {
		PULLED_X[part.ordinal()] = x;
		PULLED_Y[part.ordinal()] = y;
	}

	/** How far out of its place a part is drawn. */
	static float[] pulled(final BodyPart part) {
		return new float[] {PULLED_X[part.ordinal()], PULLED_Y[part.ordinal()]};
	}

	static void shake(final float hard) {
		shake = Math.max(shake, hard);
	}

	/** Armour down to so many points: each icon that goes falls. */
	static void crack(final int points) {
		int[] size = size();
		for (int i = points / 2 + points % 2; i < (armour + 1) / 2; i++) {
			float[] at = armourAt(i, size[0], size[1]);
			SHARDS.add(new Shard(ARMOUR, at[0], at[1], i * 5 + armour));
		}
		armour = points;
	}

	/** Food down to so many points, the same way. */
	static void drop(final int points) {
		int[] size = size();
		for (int i = points / 2 + points % 2; i < (food + 1) / 2; i++) {
			float[] at = foodAt(i, size[0], size[1]);
			SHARDS.add(new Shard(FOOD, at[0], at[1], i * 7 + food));
		}
		food = points;
	}

	private static int[] size() {
		Minecraft mc = Minecraft.getInstance();
		return new int[] {mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()};
	}

	private static float between(final float was, final float now, final float partial) {
		// more than so much in a tick is not a move: it was put there
		return Math.abs(now - was) > 0.3F ? now : Mth.lerp(partial, was, now);
	}

	/** How far one of its pieces has come of its way, when each sets off a little after the last. */
	private static float way(final float after) {
		return Track.ease((gatheredNow * 1.6F - after) / (1.6F - 0.6F));
	}

	/** The gathered figure's own size, and where its feet stand. */
	private static float scale(final int height) {
		float still = StillHands.crisp(Mth.clamp(height / 450.0F, 0.6F, 1.0F));
		return Mth.lerp(Track.ease(nearNow), still, StillHands.crisp(height / 200.0F));
	}

	private static float feet(final int height) {
		return Mth.lerp(Track.ease(nearNow), height - 13.0F, height * 0.5F + BodyFigure.LARGE.height * scale(height) * 0.5F);
	}

	/** Where a place on the gathered figure, in its own dots, is on the screen. */
	static float[] on(final int x, final int y) {
		int[] size = size();
		float scale = scale(size[1]);
		return new float[] {size[0] / 2.0F + (x - BodyFigure.LARGE.width / 2.0F) * scale, feet(size[1]) + (y - BodyFigure.LARGE.height) * scale};
	}

	static void draw(final GuiGraphicsExtractor g, final float partial) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || seen <= 0.0F) {
			return;
		}
		int w = g.guiWidth();
		int h = g.guiHeight();
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		if (shake > 0.05F) {
			int beat = (int) (System.nanoTime() / 25_000_000L);
			pose.translate((Track.chance(beat) - 0.5F) * shake, (Track.chance(beat + 500) - 0.5F) * shake);
		}
		gatheredNow = between(gatheredWas, gathered, partial);
		nearNow = between(nearWas, near, partial);
		snappedNow = between(snappedWas, snapped, partial);
		breathNow = Mth.lerp(partial, breathingWas, breathing);
		slots(g, player, w, h);
		int clear = ARGB.white(seen);
		for (int i = 0; i < ICONS; i++) {
			float[] at = foodAt(i, w, h);
			icon(g, food >= i * 2 + 2 ? FOOD : food == i * 2 + 1 ? FOOD_HALF : FOOD_NONE, at, 1.0F, clear);
			float[] over = armourAt(i, w, h);
			if (armour > 0 || gatheredNow > 0.3F) {
				icon(g, armour >= i * 2 + 2 ? ARMOUR : armour == i * 2 + 1 ? ARMOUR_HALF : ARMOUR_NONE, over, 1.0F, clear);
			}
		}
		ring(g, w, h);
		bugs(g, w, h, clear);
		figure(g, player.getMainArm(), w, h, partial);
		for (Shard shard : SHARDS) {
			pose.pushMatrix();
			pose.translate(shard.x + shard.vx * partial, shard.y + shard.vy * partial + 0.35F * partial * partial);
			pose.rotate(shard.turn + shard.vx * 0.09F * partial);
			g.blitSprite(RenderPipelines.GUI_TEXTURED, shard.picture, -ICON / 2, -ICON / 2, ICON, ICON, clear);
			pose.popMatrix();
		}
		pose.popMatrix();
	}

	private static void icon(final GuiGraphicsExtractor g, final Identifier picture, final float[] at, final float size, final int colour) {
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(at[0], at[1]);
		pose.scale(size, size);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, picture, 0, 0, ICON, ICON, colour);
		pose.popMatrix();
	}

	/** The slots go straight down, and whatever is in them. */
	private static void slots(final GuiGraphicsExtractor g, final LocalPlayer player, final int w, final int h) {
		int sunk = Math.round(Track.ease(gatheredNow * 2.2F) * 40.0F);
		if (sunk >= 40) {
			return;
		}
		int x = w / 2 - 91;
		int y = h - 22 + sunk;
		g.blitSprite(RenderPipelines.GUI_TEXTURED, SLOTS, x, y, 182, 22);
		g.blitSprite(RenderPipelines.GUI_TEXTURED, CHOSEN, x - 1 + player.getInventory().getSelectedSlot() * 20, y - 1, 24, 23);
		for (int i = 0; i < 9; i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (!stack.isEmpty()) {
				g.item(player, stack, x + 3 + i * 20, y + 3, i);
				g.itemDecorations(Minecraft.getInstance().font, stack, x + 3 + i * 20, y + 3);
			}
		}
	}

	private static float[] foodAt(final int i, final int w, final int h) {
		float far = way(0.15F);
		return new float[] {Mth.lerp(far, w / 2.0F + 91 - i * 8 - ICON, w / 2.0F + 31.5F - i * 8), Mth.lerp(far, h - 39, feet(h) + 2.0F)};
	}

	private static float[] armourAt(final int i, final int w, final int h) {
		float far = way(0.3F);
		float along = (i - 4.5F) / 4.5F;
		float top = feet(h) - BodyFigure.LARGE.height * scale(h);
		return new float[] {Mth.lerp(far, w / 2.0F - 91 + i * 8, w / 2.0F + along * 40.0F - 4.5F), Mth.lerp(far, h - 49, top - 15.0F + along * along * 13.0F)};
	}

	/** The bar bends round into a ring, and empties the way a clock runs. */
	private static void ring(final GuiGraphicsExtractor g, final int w, final int h) {
		if (snappedNow >= 1.0F) {
			return;
		}
		float far = way(0.45F);
		float size = scale(h);
		float cx = w / 2.0F - 36.0F * size - 30.0F;
		float cy = feet(h) - 52.0F * size;
		float left = seen * (1.0F - snappedNow * snappedNow);
		int colour = ARGB.multiply(breathNow <= 0.01F ? 0xFFB03A2E : breathNow < 0.3F ? 0xFFD08A3A : 0xFFD8C060, ARGB.white(left));
		int spent = ARGB.multiply(0xC0101010, ARGB.white(left));
		for (int pass = 0; pass < 2; pass++) {
			for (int i = 0; i < DOTS; i++) {
				float u = i / (float) DOTS;
				if (pass == 1 && u >= breathNow) {
					break;
				}
				double turn = u * Math.PI * 2.0 - Math.PI / 2.0;
				float out = 15.0F + snappedNow * (6.0F + 26.0F * Track.chance(i));
				float x = Mth.lerp(far, w / 2.0F - 91 + u * BAR, cx + (float) Math.cos(turn) * out);
				float y = Mth.lerp(far, h - 37.0F, cy + (float) Math.sin(turn) * out + snappedNow * snappedNow * (60.0F + 70.0F * Track.chance(i + 60)));
				float half = pass == 0 ? 2.5F : 1.5F;
				Matrix3x2fStack pose = g.pose();
				pose.pushMatrix();
				pose.translate(x - half, y - half);
				pose.scale(half * 2.0F, half * 2.0F);
				g.fill(0, 0, 1, 1, pass == 0 ? spent : colour);
				pose.popMatrix();
			}
		}
	}

	/** The bugs, or where they would be: always enough places for a square. */
	private static void bugs(final GuiGraphicsExtractor g, final int w, final int h, final int clear) {
		int side = Math.max(2, Mth.ceil(Math.sqrt(bugs)));
		float far = way(0.6F);
		float size = scale(h);
		float grown = 1.0F + far;
		float step = ICON * 2.0F + 3.0F;
		float left = w / 2.0F + 36.0F * size + 30.0F - (side * step - 3.0F) / 2.0F;
		float top = feet(h) - 52.0F * size - (side * step - 3.0F) / 2.0F;
		for (int i = 0; i < side * side; i++) {
			if (i >= bugs && far < 0.4F) {
				continue;
			}
			float[] at = {Mth.lerp(far, w / 2.0F - 102 - i * 11, left + i % side * step), Mth.lerp(far, h - 41, top + i / side * step)};
			icon(g, i < bugsHome ? BUG : BUG_NONE, at, grown, clear);
		}
	}

	private static void figure(final GuiGraphicsExtractor g, final HumanoidArm arm, final int w, final int h, final float partial) {
		float far = way(0.0F);
		BodyFigure figure = BodyFigure.LARGE;
		float size = Mth.lerp(far, 1.0F / 3.0F, scale(h));
		float x = Mth.lerp(far, BodyHud.left(w, arm), w / 2.0F - figure.width * scale(h) / 2.0F);
		float y = Mth.lerp(far, BodyHud.top(h), feet(h) - figure.height * scale(h));
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(size, size);
		for (BodyPart part : BodyPart.values()) {
			int i = part.ordinal();
			float gaveX = Mth.lerp(partial, GIVES[i][4], GIVES[i][0]);
			float gaveY = Mth.lerp(partial, GIVES[i][5], GIVES[i][1]);
			pose.pushMatrix();
			pose.translate(PULLED_X[i] + gaveX, PULLED_Y[i] + gaveY);
			if (part == BodyPart.HEAD && head > 0) {
				g.blit(RenderPipelines.GUI_TEXTURED, HEADS, HEAD_X, 0, (float) head * HEAD_WIDTH, 0.0F, HEAD_WIDTH, HEAD_HEIGHT, HEAD_WIDTH * HEAD_FRAMES, HEAD_HEIGHT,
					ARGB.white(seen));
				pose.popMatrix();
				continue;
			}
			figure.show(g, part, HEALTH[i], (broken & 1 << i) != 0, lost(part), 0, 0, seen);
			pose.popMatrix();
		}
		pose.popMatrix();
	}
}
