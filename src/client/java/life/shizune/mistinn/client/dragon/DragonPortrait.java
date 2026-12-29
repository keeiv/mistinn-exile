package life.shizune.mistinn.client.dragon;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.dragon.DragonLamp;
import life.shizune.mistinn.dragon.DragonMove;
import life.shizune.mistinn.dragon.WhiteDragon;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The white dragon on the list's right: it stands there and breathes with its fires about it, and now and then it lifts its
 * head or shakes itself, and they swing after it on their threads as they do in the fight.
 */
public final class DragonPortrait {
	/** Ticks from its being chosen to the first thing it does, and from each to the next. */
	private static final int FIRST = 30;
	private static final int EVERY = 220;
	private static final DragonMove[] DOES = {DragonMove.CRY, DragonMove.SHAKE};
	/** Ticks into its cry the fires are at their largest, and for how long about that they swell. */
	private static final int LOUDEST = 22;
	private static final int SWELLS = 16;
	private static final Identifier FIRE = Mistinn.id("textures/entity/ghost_fire/kept.png");
	/** Pixels of a fire's picture to a block. */
	private static final float FINE = 11.0F;
	/** Its heart is a smaller picture of as many pixels. */
	private static final float HEART = 0.63F;
	/** How far down the page looks at whatever stands on it, and how far off the floor its feet are drawn. */
	private static final float TILT = 4.0F * Mth.DEG_TO_RAD;
	private static final float FEET = 4.0F;
	private static final int THREAD = 0x82E5FF;

	private static final Vec3[] AT = new Vec3[DragonLamp.COUNT];
	private static final Vec3[] WAS = new Vec3[DragonLamp.COUNT];
	private static @Nullable WhiteDragon stands;
	private static int stood;

	private DragonPortrait() {
	}

	/** Stands it on the page, turned this far. */
	public static void sets(final LivingEntity made, final float yaw) {
		if (made instanceof WhiteDragon dragon) {
			dragon.settle(Vec3.ZERO, yaw);
			stands = dragon;
			stood = 0;
			for (DragonLamp lamp : DragonLamp.values()) {
				AT[lamp.ordinal()] = dragon.lines().home(lamp, 0);
				WAS[lamp.ordinal()] = AT[lamp.ordinal()];
			}
		}
	}

	/** One tick of whatever stands on the page: nothing, when that is not the dragon. */
	public static void tick(final @Nullable LivingEntity body) {
		if (stands == null || body != stands) {
			stands = null;
			return;
		}
		if (stood >= FIRST && (stood - FIRST) % EVERY == 0) {
			stands.body().play(DOES[(stood - FIRST) / EVERY % DOES.length].clip, 0.0F);
		}
		stood++;
		stands.poses();
		for (DragonLamp lamp : DragonLamp.values()) {
			int i = lamp.ordinal();
			Vec3 at = AT[i];
			Vec3 off = stands.lines().home(lamp, stood).subtract(at);
			AT[i] = at.add(at.subtract(WAS[i]).scale(0.72)).add(off.scale(0.14));
			WAS[i] = at;
		}
	}

	/** Its fires and their threads, those on the far side of it or on the near, about feet that stand here and at this many pixels to a block. */
	public static void fires(final GuiGraphicsExtractor g, final LivingEntity body, final float x, final float floor, final float scale, final float partial,
		final float shown, final boolean near) {
		if (body != stands) {
			return;
		}
		for (DragonLamp lamp : DragonLamp.values()) {
			Vec3 tied = stands.lampTied(lamp);
			Vec3 at = WAS[lamp.ordinal()].lerp(AT[lamp.ordinal()], partial);
			if (at.z <= tied.z != near) {
				continue;
			}
			thread(g, x, floor, scale, at, tied, shown);
			fire(g, x + across(at, scale), floor - up(at, scale), scale, lamp.ordinal(), stood + partial, shown);
		}
	}

	private static float across(final Vec3 at, final float scale) {
		return (float) -at.x * scale;
	}

	private static float up(final Vec3 at, final float scale) {
		return FEET + (float) (at.y * Mth.cos(TILT) + at.z * Mth.sin(TILT)) * scale;
	}

	private static void thread(final GuiGraphicsExtractor g, final float x, final float floor, final float scale, final Vec3 at, final Vec3 tied, final float shown) {
		double sag = at.distanceTo(tied) * 0.64;
		int steps = Math.max(2, Math.round((float) at.distanceTo(tied) * scale));
		int colour = Math.round(Math.clamp(shown, 0.0F, 1.0F) * 150.0F) << 24 | THREAD;
		int lastX = Integer.MIN_VALUE;
		int lastY = 0;
		for (int i = 0; i <= steps; i++) {
			double share = (double) i / steps;
			Vec3 spot = at.lerp(tied, share).subtract(0.0, sag * share * (1.0 - share), 0.0);
			int px = Math.round(x + across(spot, scale));
			int py = Math.round(floor - up(spot, scale));
			if (px != lastX || py != lastY) {
				g.fill(px, py, px + 1, py + 1, colour);
			}
			lastX = px;
			lastY = py;
		}
	}

	/** One fire: its flame, the cold heart in it, and the near side of the flame thin over that. */
	private static void fire(final GuiGraphicsExtractor g, final float x, final float y, final float scale, final int number, final float time, final float shown) {
		float cry = (time - FIRST) % (EVERY * DOES.length) - LOUDEST;
		float size = scale / FINE * (1.0F + 0.5F * Math.max(0.0F, 1.0F - Math.abs(cry) / SWELLS));
		int frame = (int) (time * 0.55F) + number & 3;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(size, size);
		part(g, -8, -17, frame * 16, 16, 24, shown);
		g.pose().pushMatrix();
		g.pose().scale(HEART, HEART);
		part(g, -4, -4, 8, 8, 8, shown);
		g.pose().popMatrix();
		part(g, -8, -16, (frame + 2 & 3) * 16, 16, 24, shown * 0.5F);
		g.pose().popMatrix();
	}

	private static void part(final GuiGraphicsExtractor g, final int x, final int y, final int u, final int wide, final int high, final float shown) {
		int alpha = Math.round(Math.clamp(shown, 0.0F, 1.0F) * 255.0F);
		if (alpha > 3) {
			g.blit(RenderPipelines.GUI_TEXTURED, FIRE, x, y, u, high == 24 ? 16.0F : 8.0F, wide, high, 64, 48, alpha << 24 | 0xFFFFFF);
		}
	}
}
