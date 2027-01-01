package life.shizune.mistinn.client.gear;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.gear.FlashBlind;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridActionPayload;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridLogic;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.tier.Tier;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

/**
 * Flash-blind, in the hunter's own view ({@link FlashBlind}). The sparks are seen a moment; then a white flash, fading
 * into black, and a ringing in the ears. From then on the view is black but for the edges of the still world near the
 * hunter, drawn in white lines that dim with distance: the corners and ridges of blocks, the seams of the ground. An edge
 * hidden behind a wall is not drawn; whether it is is looked at a little at a time, so when the hunter turns the lines
 * come back a beat late, as an afterimage would. Nothing that lives or moves is drawn (the black covers the world whole,
 * so a shader pack draws no differently), and what of the screen "sees" the world (the minimap, the other hunters'
 * panel, markers and pings, a boss's bar) is gone with it. Over the last stretch sight comes back.
 *
 * <p>In the pack nothing shows either: each thing has to be felt for, one at a time while the pack is open, as long as a
 * search in a cache takes; a thing felt is known (and every other of its kind), or cannot be told by feel and shows as a
 * dark question mark on the plainest tier's colour. What has not been told cannot be taken, moved or thrown.
 */
public final class FlashBlindClient implements HudElement {
	/** Ticks the sparks are seen before the flash; the flash's rise; its fade into the dark. */
	private static final int SPARKS = 6;
	private static final int FLASH_UP = 4;
	private static final int FLASH_DOWN = 30;
	/** How far round the hunter edges show, across and up and down; how often the ground is read; how many at most. */
	private static final double REACH = 12.0;
	private static final int REACH_UP = 7;
	private static final int RESCAN = 10;
	private static final int MOST = 6000;
	/** How many edges are looked at each tick for whether they are in sight. */
	private static final int CHECKS = 700;
	/** The covered cells in the pack, as a cache's unsearched things are drawn. */
	private static final int UNKNOWN = 0xFF34322F;
	private static final int UNKNOWN_LINE = 0xFF5A5650;
	private static final int SEARCHING = 0xFF6B675F;
	private static final int MARK = 0xFF8E887E;

	private static final double[] COORDS = new double[MOST * 6];
	private static final long[] KEYS = new long[MOST];
	private static final boolean[] SEEN = new boolean[MOST];
	private static int count;
	private static int cursor;
	private static final Map<Long, Boolean> SEEN_BEFORE = new HashMap<>();
	private static @Nullable BlockPos readAt;
	private static long readTick;
	/** When this blindness began (game time), and what of it has been played out. */
	private static long began = Long.MIN_VALUE;
	private static boolean rung;
	private static boolean easing;

	private static final Set<Item> KNOWN = new HashSet<>();
	private static final Set<Item> UNTOLD = new HashSet<>();
	private static @Nullable Item feeling;
	private static int felt;
	private static int needed;
	private static long packShown = Long.MIN_VALUE / 2;

	// ── How dark ──────────────────────────────────────────────────

	private static @Nullable Long until(final Minecraft mc) {
		return mc.player == null || mc.level == null ? null : mc.player.getAttached(FlashBlind.UNTIL);
	}

	/** How black the view is: 0 sighted, 1 blind; the last stretch lightening. */
	public static float dark(final float partial) {
		Minecraft mc = Minecraft.getInstance();
		Long until = until(mc);
		if (until == null) {
			return 0.0F;
		}
		double now = mc.level.getGameTime() + (double) partial;
		double since = now - (until - FlashBlind.DURATION);
		double left = until - now;
		if (left <= 0.0 || since < SPARKS + FLASH_UP) {
			return 0.0F;
		}
		return left < FlashBlind.RECOVER ? (float) (left / FlashBlind.RECOVER) : 1.0F;
	}

	/** How white the flash is. */
	private static float white(final float partial) {
		Minecraft mc = Minecraft.getInstance();
		Long until = until(mc);
		if (until == null) {
			return 0.0F;
		}
		double since = mc.level.getGameTime() + (double) partial - (until - FlashBlind.DURATION);
		if (since < SPARKS || since >= SPARKS + FLASH_UP + FLASH_DOWN) {
			return 0.0F;
		}
		return since < SPARKS + FLASH_UP ? (float) ((since - SPARKS) / FLASH_UP) : (float) (1.0 - (since - SPARKS - FLASH_UP) / FLASH_DOWN);
	}

	/** How strong the lines are: up as the flash fades, down as sight comes back. */
	private static float lines(final float partial) {
		Minecraft mc = Minecraft.getInstance();
		Long until = until(mc);
		if (until == null) {
			return 0.0F;
		}
		double since = mc.level.getGameTime() + (double) partial - (until - FlashBlind.DURATION);
		return dark(partial) * (float) Math.clamp((since - SPARKS - FLASH_UP) / FLASH_DOWN, 0.0, 1.0);
	}

	/** Whether the hunter can see (more than half): the minimap, markers and the pack go by it. */
	public static boolean sees() {
		return dark(0.0F) < 0.5F;
	}

	// ── Each tick ─────────────────────────────────────────────────

	public static void tick(final Minecraft mc) {
		Long until = until(mc);
		if (until == null || mc.level.getGameTime() >= until) {
			if (began != Long.MIN_VALUE) {
				forget();
			}
			return;
		}
		long now = mc.level.getGameTime();
		long start = until - FlashBlind.DURATION;
		if (start != began) {
			// a burst (or another while still blind): the pack is unknown again
			forget();
			began = start;
		}
		if (!rung && now >= start + SPARKS + FLASH_UP) {
			rung = true;
			mc.getSoundManager().play(SimpleSoundInstance.forUI(MistinnSounds.FLASH_RINGING, 1.0F, 0.7F));
		}
		if (!easing && until - now < FlashBlind.RECOVER) {
			easing = true;
			mc.player.sendOverlayMessage(Component.translatable("message.mistinn.flash_blind.clear"));
		}
		BlockPos at = mc.player.blockPosition();
		if (readAt == null || now - readTick >= RESCAN || readAt.distManhattan(at) > 2) {
			read(mc, at, now);
		}
		look(mc);
		feel(mc, now);
	}

	/** The world is left: the next one counts its time afresh, so an old one's would hold the pack open in it. */
	public static void forgetAll() {
		forget();
		packShown = Long.MIN_VALUE / 2;
	}

	private static void forget() {
		began = Long.MIN_VALUE;
		rung = false;
		easing = false;
		count = 0;
		cursor = 0;
		SEEN_BEFORE.clear();
		readAt = null;
		KNOWN.clear();
		UNTOLD.clear();
		feeling = null;
		felt = 0;
	}

	// ── The edges ─────────────────────────────────────────────────

	/** Reads the still world round the hunter into edges: every exposed face's four, and the outline of a partial block. */
	private static void read(final Minecraft mc, final BlockPos centre, final long now) {
		for (int i = 0; i < count; i++) {
			SEEN_BEFORE.put(KEYS[i], SEEN[i]);
		}
		count = 0;
		cursor = 0;
		readAt = centre;
		readTick = now;
		Set<Long> added = new HashSet<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
		int r = (int) Math.ceil(REACH);
		for (int dy = -REACH_UP; dy <= REACH_UP; dy++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (dx * dx + dz * dz + dy * dy > (REACH + 1) * (REACH + 1)) {
						continue;
					}
					pos.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz);
					BlockState state = mc.level.getBlockState(pos);
					if (state.isAir()) {
						continue;
					}
					net.minecraft.world.phys.shapes.VoxelShape shape = state.getCollisionShape(mc.level, pos);
					if (shape.isEmpty()) {
						continue;
					}
					if (state.isCollisionShapeFullBlock(mc.level, pos)) {
						for (Direction side : Direction.values()) {
							next.setWithOffset(pos, side);
							BlockState there = mc.level.getBlockState(next);
							if (!there.isAir() && there.isCollisionShapeFullBlock(mc.level, next)) {
								continue;
							}
							face(pos, side, added);
						}
					} else {
						int boxes = 0;
						for (AABB box : shape.toAabbs()) {
							if (boxes++ >= 3) {
								break;
							}
							box(box.move(pos), added);
						}
					}
					if (count >= MOST) {
						return;
					}
				}
			}
		}
		SEEN_BEFORE.clear();
	}

	/** An exposed face's four edges. */
	private static void face(final BlockPos pos, final Direction side, final Set<Long> added) {
		double x = pos.getX();
		double y = pos.getY();
		double z = pos.getZ();
		switch (side.getAxis()) {
			case X -> {
				double px = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? x + 1 : x;
				edge(px, y, z, px, y + 1, z, added);
				edge(px, y, z + 1, px, y + 1, z + 1, added);
				edge(px, y, z, px, y, z + 1, added);
				edge(px, y + 1, z, px, y + 1, z + 1, added);
			}
			case Y -> {
				double py = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? y + 1 : y;
				edge(x, py, z, x + 1, py, z, added);
				edge(x, py, z + 1, x + 1, py, z + 1, added);
				edge(x, py, z, x, py, z + 1, added);
				edge(x + 1, py, z, x + 1, py, z + 1, added);
			}
			case Z -> {
				double pz = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? z + 1 : z;
				edge(x, y, pz, x + 1, y, pz, added);
				edge(x, y + 1, pz, x + 1, y + 1, pz, added);
				edge(x, y, pz, x, y + 1, pz, added);
				edge(x + 1, y, pz, x + 1, y + 1, pz, added);
			}
		}
	}

	/** A box's twelve edges. */
	private static void box(final AABB b, final Set<Long> added) {
		double[] xs = {b.minX, b.maxX};
		double[] ys = {b.minY, b.maxY};
		double[] zs = {b.minZ, b.maxZ};
		for (double y : ys) {
			for (double z : zs) {
				edge(b.minX, y, z, b.maxX, y, z, added);
			}
		}
		for (double x : xs) {
			for (double z : zs) {
				edge(x, b.minY, z, x, b.maxY, z, added);
			}
		}
		for (double x : xs) {
			for (double y : ys) {
				edge(x, y, b.minZ, x, y, b.maxZ, added);
			}
		}
	}

	/** One edge, once, however many faces share it. */
	private static void edge(final double x1, final double y1, final double z1, final double x2, final double y2, final double z2, final Set<Long> added) {
		if (count >= MOST) {
			return;
		}
		long key = Math.round(x1 * 16) & 0xFFFFFL | (Math.round(y1 * 16) & 0x3FFFL) << 20 | (Math.round(z1 * 16) & 0xFFFFFL) << 34
			| (Math.round(x2 * 16 + y2 * 7 + z2 * 3) & 0x3FFL) << 54;
		if (!added.add(key)) {
			return;
		}
		int at = count * 6;
		COORDS[at] = x1;
		COORDS[at + 1] = y1;
		COORDS[at + 2] = z1;
		COORDS[at + 3] = x2;
		COORDS[at + 4] = y2;
		COORDS[at + 5] = z2;
		KEYS[count] = key;
		Boolean before = SEEN_BEFORE.get(key);
		SEEN[count] = before != null && before;
		count++;
	}

	/** Looks at a few more edges: whether the eye reaches each without a block in the way. */
	private static void look(final Minecraft mc) {
		if (count == 0) {
			return;
		}
		Vec3 eye = mc.player.getEyePosition();
		for (int k = 0; k < Math.min(CHECKS, count); k++) {
			int i = cursor++ % count;
			int at = i * 6;
			Vec3 mid = new Vec3((COORDS[at] + COORDS[at + 3]) / 2.0, (COORDS[at + 1] + COORDS[at + 4]) / 2.0, (COORDS[at + 2] + COORDS[at + 5]) / 2.0);
			if (mid.distanceToSqr(eye) > REACH * REACH) {
				SEEN[i] = false;
				continue;
			}
			Vec3 target = mid.add(eye.subtract(mid).normalize().scale(0.04));
			HitResult hit = mc.level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
			SEEN[i] = hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(eye) >= target.distanceToSqr(eye) - 0.05;
		}
	}

	/** How many edges are in sight now (for tests). */
	public static int edges() {
		int n = 0;
		for (int i = 0; i < count; i++) {
			if (SEEN[i]) {
				n++;
			}
		}
		return n;
	}

	// ── The view ──────────────────────────────────────────────────

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
		float dark = dark(partial);
		float white = FlashbangClient.shown(Minecraft.getInstance(), white(partial));
		if (dark <= 0.0F && white <= 0.0F) {
			return;
		}
		int w = g.guiWidth();
		int h = g.guiHeight();
		if (dark > 0.0F) {
			g.fill(0, 0, w, h, Math.round(255 * dark) << 24);
			float strength = lines(partial);
			if (strength > 0.02F) {
				drawEdges(mc, g, strength, partial);
			}
		}
		if (white > 0.0F) {
			g.fill(0, 0, w, h, Math.round(255 * white) << 24 | 0xFFFFFF);
		}
	}

	/**
	 * The edges in sight, white fading to black with distance, a faint slow shimmer through them; as sight comes back
	 * they thin away (by their own alpha, so no dark lines are left over the returning world).
	 */
	private static void drawEdges(final Minecraft mc, final GuiGraphicsExtractor g, final float strength, final float partial) {
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		Vec3 look = new Vec3(mc.gameRenderer.mainCamera().forwardVector());
		double shimmer = 0.9 + 0.1 * Math.sin((mc.level.getGameTime() + (double) partial) * 0.12);
		int w = g.guiWidth();
		int h = g.guiHeight();
		for (int i = 0; i < count; i++) {
			if (!SEEN[i]) {
				continue;
			}
			int at = i * 6;
			Vec3 a = new Vec3(COORDS[at], COORDS[at + 1], COORDS[at + 2]);
			Vec3 b = new Vec3(COORDS[at + 3], COORDS[at + 4], COORDS[at + 5]);
			double d = a.add(b).scale(0.5).distanceTo(eye);
			if (d > REACH) {
				continue;
			}
			float f = (float) (Math.pow(1.0 - d / REACH, 1.3) * shimmer);
			int v = Math.min(255, Math.round(255 * f));
			int alpha = Math.min(255, Math.round(255 * strength));
			if (v < 6 || alpha < 4) {
				continue;
			}
			// cut the part behind the eye off, so the ground at the hunter's feet still runs out of the view
			double da = a.subtract(eye).dot(look);
			double db = b.subtract(eye).dot(look);
			double near = 0.12;
			if (da < near && db < near) {
				continue;
			}
			if (da < near) {
				a = a.add(b.subtract(a).scale((near - da) / (db - da)));
			} else if (db < near) {
				b = b.add(a.subtract(b).scale((near - db) / (da - db)));
			}
			Vec3 sa = mc.gameRenderer.projectPointToScreen(a);
			Vec3 sb = mc.gameRenderer.projectPointToScreen(b);
			float x1 = (float) ((sa.x + 1.0) / 2.0 * w);
			float y1 = (float) ((1.0 - sa.y) / 2.0 * h);
			float x2 = (float) ((sb.x + 1.0) / 2.0 * w);
			float y2 = (float) ((1.0 - sb.y) / 2.0 * h);
			if (Math.max(x1, x2) < 0 || Math.min(x1, x2) > w || Math.max(y1, y2) < 0 || Math.min(y1, y2) > h) {
				continue;
			}
			line(g, x1, y1, x2, y2, alpha << 24 | v << 16 | v << 8 | v);
		}
	}

	/** A line a pixel wide from one point to the other. */
	private static void line(final GuiGraphicsExtractor g, final float x1, final float y1, final float x2, final float y2, final int argb) {
		float dx = x2 - x1;
		float dy = y2 - y1;
		int length = Math.round((float) Math.sqrt(dx * dx + dy * dy));
		if (length < 1) {
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(x1, y1);
		g.pose().rotate((float) Math.atan2(dy, dx));
		g.fill(0, 0, length, 1, argb);
		g.pose().popMatrix();
	}

	// ── The pack, by feel ─────────────────────────────────────────

	/** Whether the pack has to be felt now. */
	public static boolean feeling() {
		return !sees();
	}

	/** Whether this thing is told (always, when the hunter sees). */
	public static boolean told(final ItemStack stack) {
		return !feeling() || stack.isEmpty() || KNOWN.contains(stack.getItem());
	}

	/** The pack was on the screen this frame: the hands may feel through it. */
	public static void packShown() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) {
			packShown = mc.level.getGameTime();
		}
	}

	/** Whether the pack was on the screen just now: only then do the hands feel through it. */
	public static boolean packOpen(final long now) {
		return now - packShown <= 2;
	}

	/** The hunter handled this (took it from the hotbar, put it down): they know it. */
	public static void handled(final ItemStack stack) {
		if (feeling() && !stack.isEmpty()) {
			KNOWN.add(stack.getItem());
			UNTOLD.remove(stack.getItem());
		}
	}

	/** While the pack is open, the next thing not yet felt is felt for, as long as a search in a cache takes. */
	private static void feel(final Minecraft mc, final long now) {
		if (!feeling() || !packOpen(now)) {
			return;
		}
		GridInventory inv = life.shizune.mistinn.client.grid.GridPanel.inventory(mc.player);
		Placed next = null;
		for (Area area : new Area[] {Area.POCKETS, Area.RIG, Area.BACKPACK, Area.SAFE}) {
			for (Placed placed : inv.items(area)) {
				Item item = placed.stack().getItem();
				if (!KNOWN.contains(item) && !UNTOLD.contains(item)) {
					next = placed;
					break;
				}
			}
			if (next != null) {
				break;
			}
		}
		if (next == null) {
			feeling = null;
			return;
		}
		Item item = next.stack().getItem();
		if (item != feeling) {
			feeling = item;
			felt = 0;
			needed = life.shizune.mistinn.expedition.Cache.ticks(next.stack(), next.width() * next.height());
		}
		if (++felt >= needed) {
			(FlashBlind.unfelt(item) ? UNTOLD : KNOWN).add(item);
			feeling = null;
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BUNDLE_REMOVE_ONE, 0.9F + mc.level.getRandom().nextFloat() * 0.2F, 0.6F));
		}
	}

	/**
	 * Draws a thing in the pack as the hands know it, unless it is told: covered (and, while it is felt for, filling
	 * from the bottom), or a dark question mark on the plainest tier's colour when it cannot be told. Returns whether it
	 * drew it.
	 */
	public static boolean drawFelt(final GuiGraphicsExtractor g, final Font font, final Placed placed, final int x, final int y) {
		if (told(placed.stack())) {
			return false;
		}
		int cell = life.shizune.mistinn.client.grid.GridPanel.CELL;
		int w = placed.width() * cell;
		int h = placed.height() * cell;
		Item item = placed.stack().getItem();
		if (UNTOLD.contains(item)) {
			g.fill(x + 1, y + 1, x + w - 1, y + h - 1, Tier.N.withAlpha(0x88));
			g.outline(x, y, w, h, Tier.N.color);
			Matrix3x2fStack pose = g.pose();
			pose.pushMatrix();
			pose.translate(x + w / 2.0F, y + h / 2.0F);
			float scale = Math.max(1.0F, Math.min(w, h) / (float) cell) * 1.5F;
			pose.scale(scale, scale);
			g.text(font, "?", -font.width("?") / 2, -4, 0xFF000000, false);
			pose.popMatrix();
			return true;
		}
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, UNKNOWN);
		g.outline(x, y, w, h, UNKNOWN_LINE);
		if (item == feeling && needed > 0) {
			int filled = (int) Math.round((h - 2) * Math.min(1.0, felt / (double) needed));
			g.fill(x + 1, y + h - 1 - filled, x + w - 1, y + h - 1, SEARCHING);
			long tick = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0L;
			String dots = ".".repeat(1 + (int) (tick / 6 % 3));
			g.text(font, dots, x + (w - font.width("...")) / 2, y + h / 2 - 4, 0xFFE9E6EA, false);
		} else {
			g.text(font, "?", x + (w - font.width("?")) / 2 + 1, y + h / 2 - 4, MARK, false);
		}
		return true;
	}

	/** What a thing in the pack is called while it cannot be seen; null when it is told. */
	public static @Nullable Component tooltip(final ItemStack stack) {
		if (told(stack)) {
			return null;
		}
		Item item = stack.getItem();
		if (UNTOLD.contains(item)) {
			return Component.translatable("gui.mistinn.felt.unknown");
		}
		return Component.translatable(item == feeling ? "gui.mistinn.felt.feeling" : "gui.mistinn.felt.unsearched");
	}

	/** Whether an action in the pack would lay hands on a thing not yet told: it is not done. */
	public static boolean blocks(final int action, final Area area, final int a, final int b, final int c) {
		Minecraft mc = Minecraft.getInstance();
		if (!feeling() || mc.player == null) {
			return false;
		}
		java.util.List<Placed> items = life.shizune.mistinn.client.grid.GridPanel.inventory(mc.player).items(area);
		if (action == GridActionPayload.SORT || action == GridActionPayload.STOW || action == GridActionPayload.COLLECT) {
			// these lay hands on everything there at once
			return items.stream().anyMatch(placed -> !told(placed.stack()));
		}
		int index = switch (action) {
			case GridActionPayload.PICK, GridActionPayload.QUICK, GridActionPayload.HALF, GridActionPayload.DROP -> a;
			case GridActionPayload.SWAP, GridActionPayload.PLACE, GridActionPayload.ONE -> GridLogic.itemAt(items, a, b, c);
			default -> -1;
		};
		return index >= 0 && index < items.size() && !told(items.get(index).stack());
	}

	/** How many things in the pack have been felt and told, and felt but not told (for tests). */
	public static int[] known() {
		return new int[] {KNOWN.size(), UNTOLD.size()};
	}
}
