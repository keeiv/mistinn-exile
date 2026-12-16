package life.shizune.mistinn.client.gear;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.SplittableRandom;
import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;

/**
 * What the goggles do for the hunter while they are switched on, besides dimming the world and whitening what moves in
 * it.
 *
 * <ul>
 * <li>鏡片測距: the lens reads how far off the creature under the crosshair is, in small ice-blue figures low in the
 * right corner ({@code DIST 012.3 m}).</li>
 * <li>動態捕捉: a creature on the move is still drawn white, and ringed in crimson, so a moving one stands out from a
 * still one. Only one in plain sight is ringed: the ring is never drawn through a wall.</li>
 * <li>光學聚焦: standing still, the hunter lets the tube settle: after half a second it begins to draw in the distance,
 * and over a second and a half creatures show white and the range finder reads out to {@link #FOCUS_RANGE} blocks, and
 * the fog thins before them.</li>
 * <li>鏡筒受損: a worn tube shows it ({@link NightVision.Wear}): faint snow now and then; then scan lines that break and a
 * view that flickers; then a range finder that only reads {@code null.null}; at the last a picture that will not hold,
 * with pieces of it dropping out, and a small crackle in the tube.</li>
 * </ul>
 *
 * <p>While they are on, a small readout sits low in the right corner (the tube's state, its focus and the range) and
 * four marks frame the crosshair, red while it rests on a creature.
 */
public final class NightVisionLens {
	/** Ice blue, for the goggles' figures; crimson, for a creature on the move. */
	public static final int ICE = 0x9FD8FF;
	public static final int CRIMSON = 0xD01830;
	/** How far the range finder reads, and creatures show white, at full focus (and unfocused: the tube's own reach). */
	public static final double FOCUS_RANGE = 160.0;
	public static final double RANGE = 96.0;
	/** Ticks of standing still before the tube begins to settle, and ticks it takes to settle all the way. */
	public static final int SETTLE = 10;
	private static final float FOCUS_UP = 30.0F;
	private static final float FOCUS_DOWN = 4.0F;
	/** How much further the fog is pushed back at full focus. */
	private static final float FOG_PUSH = 1.4F;
	/** A creature counts as moving for this many ticks after it last shifted. */
	private static final int MOVING_HOLD = 8;
	/** How far a creature must shift in a tick to be moving (squared, blocks). */
	private static final double SHIFT = 0.02 * 0.02;

	private static int still;
	private static float focus;
	private static float focusBefore;
	/** How far off the creature under the crosshair is, or -1 for none. */
	private static double distance = -1.0;
	private static final Map<Integer, Long> MOVED = new HashMap<>();
	private static final Map<Integer, Boolean> SEEN = new HashMap<>();
	private static long seenTick = Long.MIN_VALUE;

	private NightVisionLens() {
	}

	// ── Each tick ────────────────────────────────────────────────

	/** The tube settles or not, the range finder reads, and a failing tube crackles. */
	public static void tick(final Minecraft mc, final boolean up) {
		LocalPlayer player = mc.player;
		focusBefore = focus;
		if (!up || player == null || mc.level == null) {
			still = 0;
			focus = Math.max(0.0F, focus - 1.0F / FOCUS_DOWN);
			distance = -1.0;
			MOVED.clear();
			return;
		}
		double shifted = (player.getX() - player.xo) * (player.getX() - player.xo) + (player.getZ() - player.zo) * (player.getZ() - player.zo)
			+ (player.getY() - player.yo) * (player.getY() - player.yo);
		still = shifted < 1.0E-6 && player.onGround() ? still + 1 : 0;
		focus = still >= SETTLE ? Math.min(1.0F, focus + 1.0F / FOCUS_UP) : Math.max(0.0F, focus - 1.0F / FOCUS_DOWN);
		distance = range(mc, player);
		long now = mc.level.getGameTime();
		if (now % 100L == 0L) {
			MOVED.values().removeIf(at -> now - at > 40L);
		}
		NightVision.Wear wear = wear(mc);
		if (wear == NightVision.Wear.FAILING && hash(now, 91) % 70 == 0) {
			mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(), MistinnSounds.NIGHT_VISION_CRACKLE, SoundSource.PLAYERS,
				0.25F + (hash(now, 92) % 10) / 100.0F, 0.9F + (hash(now, 93) % 20) / 100.0F, false);
		}
	}

	/** How far off the creature under the crosshair is (nothing in the way), or -1. */
	private static double range(final Minecraft mc, final LocalPlayer player) {
		double reach = reach();
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(reach));
		HitResult block = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
		if (block.getType() != HitResult.Type.MISS) {
			end = block.getLocation();
		}
		AABB round = new AABB(eye, end).inflate(1.0);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, round,
			e -> e instanceof Enemy && e instanceof LivingEntity living && living.isAlive() && !e.isInvisible(), eye.distanceToSqr(end));
		return hit == null ? -1.0 : eye.distanceTo(hit.getLocation());
	}

	// ── What the others ask ──────────────────────────────────────

	/** How far the tube reaches now: its own reach, drawn out by focus. */
	public static double reach() {
		return Mth.lerp(focus, RANGE, FOCUS_RANGE);
	}

	/** How settled the tube is: 0 unfocused, 1 fully drawn in, eased. */
	public static float focus(final float partial) {
		float f = Mth.clamp(Mth.lerp(partial, focusBefore, focus), 0.0F, 1.0F);
		return f * f * (3.0F - 2.0F * f);
	}

	/** How far off the creature under the crosshair is, or -1 (for tests too). */
	public static double distance() {
		return distance;
	}

	/** What the range finder shows now: the distance, {@code null.null} on a tube that has lost it, or nothing. */
	public static String readout(final Minecraft mc) {
		if (wear(mc).atLeast(NightVision.Wear.NO_RANGE)) {
			return "DIST null.null m";
		}
		return distance < 0.0 ? null : String.format(Locale.ROOT, "DIST %05.1f m", distance);
	}

	/** The worn goggles' wear (sound when none are worn). */
	public static NightVision.Wear wear(final Minecraft mc) {
		if (mc.player == null) {
			return NightVision.Wear.SOUND;
		}
		ItemStack tube = NightVision.tube(life.shizune.mistinn.client.grid.GridPanel.inventory(mc.player).mask(), mc.player);
		return tube.isEmpty() ? NightVision.Wear.SOUND : NightVision.wear(tube);
	}

	/**
	 * Whether a creature drawn white is ringed in crimson: it has shifted within the last few ticks, and the hunter has it
	 * in plain sight (looked up once a tick: the ring is drawn without regard to walls, so the creature must be in view).
	 */
	public static boolean ringed(final LivingEntity entity) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) {
			return false;
		}
		long now = mc.level.getGameTime();
		double dx = entity.getX() - entity.xo;
		double dy = entity.getY() - entity.yo;
		double dz = entity.getZ() - entity.zo;
		if (dx * dx + dy * dy + dz * dz > SHIFT) {
			MOVED.put(entity.getId(), now);
		}
		Long moved = MOVED.get(entity.getId());
		if (moved == null || now - moved > MOVING_HOLD) {
			return false;
		}
		if (seenTick != now) {
			SEEN.clear();
			seenTick = now;
		}
		return SEEN.computeIfAbsent(entity.getId(), id -> mc.player.hasLineOfSight(entity));
	}

	/** Whether a creature further off than it is normally drawn is drawn anyway: the tube has it, in reach. */
	public static boolean reaches(final Entity entity) {
		Minecraft mc = Minecraft.getInstance();
		return entity instanceof Enemy && entity instanceof LivingEntity && mc.player != null && NightVisionClient.level(1.0F) >= 0.5F
			&& entity.distanceToSqr(mc.player) < reach() * reach();
	}

	/** At focus the fog stands further off (only its distances; its colour is the tube's). */
	public static void fog(final net.minecraft.client.renderer.fog.FogData fog, final float tube, final float partial) {
		float k = 1.0F + FOG_PUSH * focus(partial) * tube;
		if (k > 1.0F) {
			fog.environmentalStart *= k;
			fog.environmentalEnd *= k;
		}
	}

	// ── The view ─────────────────────────────────────────────────

	/** A worn tube's faults, over the whole view; {@code p} is how far the tube is up. */
	public static void faults(final GuiGraphicsExtractor g, final Minecraft mc, final float p) {
		NightVision.Wear wear = wear(mc);
		if (wear == NightVision.Wear.SOUND || mc.level == null) {
			return;
		}
		long now = mc.level.getGameTime();
		int w = g.guiWidth();
		int h = g.guiHeight();
		boolean failing = wear == NightVision.Wear.FAILING;
		// snow: now and then on a fair tube, always a little on a failing one
		if (event(now, failing ? 40 : wear.atLeast(NightVision.Wear.SCANLINES) ? 60 : 90, failing ? 14 : 7, 0.7F, 1)) {
			snow(g, now, w, h, failing ? w * h / 500 : w * h / 900, p);
		} else if (failing) {
			snow(g, now, w, h, w * h / 2500, p);
		}
		if (wear.atLeast(NightVision.Wear.SCANLINES)) {
			// a band of broken lines rolling slowly down the view, and a torn line or two
			int band = (int) (now * 2L % (h + 40)) - 20;
			for (int y = band; y < band + 14; y += 2) {
				g.fill(0, y, w, y + 1, alpha(0x22, p) | 0xFFFFFF);
				g.fill(0, y + 1, w, y + 2, alpha(0x30, p));
			}
			SplittableRandom tear = new SplittableRandom(now * 31L + 7L);
			if (tear.nextInt(100) < (failing ? 60 : 30)) {
				int y = tear.nextInt(h);
				g.fill(0, y, w, y + 1, alpha(0x50, p) | 0xFFFFFF);
			}
			// a flicker: the picture dips for a moment, never more than about once in two seconds
			if (event(now, failing ? 45 : 110, failing ? 3 : 2, failing ? 0.7F : 0.5F, 2)) {
				g.fill(0, 0, w, h, alpha(failing ? 0x90 : 0x60, p));
			}
		}
		if (failing) {
			// the picture will not hold: pieces of it drop out for a moment
			for (int i = 0; i < 3; i++) {
				long slot = now / 5L + i * 1000L;
				SplittableRandom drop = new SplittableRandom(slot * 977L + i);
				if (drop.nextInt(100) < 45) {
					int dw = w / 8 + drop.nextInt(w / 4);
					int dh = 4 + drop.nextInt(18);
					int dx = drop.nextInt(Math.max(1, w - dw));
					int dy = drop.nextInt(Math.max(1, h - dh));
					g.fill(dx, dy, dx + dw, dy + dh, alpha(0xE8, p) | 0x020406);
					g.fill(dx, dy + dh, dx + dw, dy + dh + 1, alpha(0x40, p) | ICE);
				}
			}
		}
	}

	/** The readout low in the right corner and the marks round the crosshair, while the goggles are on. */
	public static void readout(final GuiGraphicsExtractor g, final Minecraft mc, final float partial, final float p) {
		if (mc.level == null) {
			return;
		}
		long now = mc.level.getGameTime();
		NightVision.Wear wear = wear(mc);
		int jitter = wear == NightVision.Wear.FAILING && hash(now, 5) % 3 == 0 ? (int) (hash(now, 6) % 3) - 1 : 0;
		int colour = alpha(0xE0, p) | ICE;
		int dim = alpha(0x90, p) | ICE;
		int w = g.guiWidth();
		int h = g.guiHeight();
		float f = focus(partial);

		// the marks round the crosshair: four short ticks, crimson while they rest on a creature, closing in with focus
		int cx = crosshair(w);
		int cy = crosshair(h);
		int mark = distance >= 0.0 ? alpha(0xE0, p) | CRIMSON : dim;
		int r = Math.round(Mth.lerp(f, 9.0F, 6.0F));
		g.fill(cx - r - 3, cy, cx - r, cy + 1, mark);
		g.fill(cx + r + 1, cy, cx + r + 4, cy + 1, mark);
		g.fill(cx, cy - r - 3, cx + 1, cy - r, mark);
		g.fill(cx, cy + r + 1, cx + 1, cy + r + 4, mark);

		// the readout, in small figures
		java.util.List<String> lines = new java.util.ArrayList<>();
		lines.add("NV-6  " + (NightVisionClient.stalking(mc) ? "STALK" : "ON"));
		lines.add(String.format(Locale.ROOT, "TUBE %3d%%", tube(mc)));
		if (f > 0.05F) {
			lines.add(String.format(Locale.ROOT, "FOCUS %3d%%", Math.round(f * 100.0F)));
		}
		String dist = readout(mc);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		float scale = 0.75F;
		pose.scale(scale, scale);
		int right = Math.round((w - 8) / scale);
		int y = Math.round((h - 10) / scale);
		if (dist != null) {
			boolean broken = wear.atLeast(NightVision.Wear.NO_RANGE);
			int tint = broken && hash(now, 11) % 4 == 0 ? dim : colour;
			g.text(mc.font, dist, right - mc.font.width(dist) + jitter, y - mc.font.lineHeight, tint, true);
		}
		y -= mc.font.lineHeight + 2;
		for (int i = lines.size() - 1; i >= 0; i--) {
			String line = lines.get(i);
			g.text(mc.font, line, right - mc.font.width(line) + jitter, y - mc.font.lineHeight, dim, true);
			y -= mc.font.lineHeight + 1;
		}
		pose.popMatrix();
	}

	/**
	 * The middle pixel of the game's crosshair along a side {@code size} GUI pixels long: the 15-pixel sprite is set at
	 * {@code (size - 15) / 2}, so on an even side its middle is one pixel short of {@code size / 2}.
	 */
	static int crosshair(final int size) {
		return (size - 15) / 2 + 7;
	}

	/** What is left of the worn goggles' wear, as a percentage. */
	private static int tube(final Minecraft mc) {
		ItemStack mask = NightVision.tube(life.shizune.mistinn.client.grid.GridPanel.inventory(mc.player).mask(), mc.player);
		int max = mask.getMaxDamage();
		return max <= 0 ? 100 : Math.round(100.0F * (max - mask.getDamageValue()) / max);
	}

	/** Specks of snow over the view, the same through a tick. */
	private static void snow(final GuiGraphicsExtractor g, final long now, final int w, final int h, final int count, final float p) {
		SplittableRandom rnd = new SplittableRandom(now * 0x9E3779B97F4A7C15L);
		for (int i = 0; i < count; i++) {
			int x = rnd.nextInt(w);
			int y = rnd.nextInt(h);
			int a = 0x30 + rnd.nextInt(0x60);
			g.fill(x, y, x + 1, y + 1, alpha(a, p) | (rnd.nextBoolean() ? 0xFFFFFF : 0xB8C4CC));
		}
	}

	/**
	 * Whether a fault is showing at this tick: time is cut into spans of {@code period} ticks, and in each span the fault
	 * shows once, for {@code length} ticks at a place picked by the span, with the given chance.
	 */
	private static boolean event(final long now, final int period, final int length, final float chance, final int salt) {
		long span = now / period;
		SplittableRandom rnd = new SplittableRandom(span * 1_000_003L + salt);
		if (rnd.nextFloat() >= chance) {
			return false;
		}
		long start = rnd.nextInt(Math.max(1, period - length));
		long at = now % period;
		return at >= start && at < start + length;
	}

	private static long hash(final long now, final int salt) {
		return Math.floorMod(Mth.murmurHash3Mixer((int) now * 31 + salt), 1_000_000);
	}

	/** An alpha byte scaled by how far the tube is up, in place. */
	private static int alpha(final int a, final float p) {
		return Math.round(a * p) << 24;
	}
}
