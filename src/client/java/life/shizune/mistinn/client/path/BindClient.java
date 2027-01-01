package life.shizune.mistinn.client.path;

import life.shizune.mistinn.path.BladeBind;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 鎖刃 on the hunter's own screen. While their blade is held the three keys that would strike, guard and roll do none
 * of those things: each is an answer, sent as it is pressed, and the server says what it came to. What is asked is
 * shown as the key that is bound to it now, with the time it has left; and the two of them are seen from the side,
 * the whole of both bodies, until it is over. Everything here is read each frame from what the server keeps, so when
 * that is gone (answered, lost, the other fallen, the world left) so is all of this.
 */
public final class BindClient implements HudElement {
	/** How far to the side the eye stands, how high, and the ticks it takes to get there and back. */
	private static final double SIDE = 2.9;
	private static final double HEIGHT = 1.45;
	private static final float TRAVEL = 5.0F;
	private static final int WIDTH = 92;
	private static final int ASKED = 0xFFF2E6C8;
	private static final int WAITING = 0x80F2E6C8;
	private static final int LEFT = 0xFFE04A3A;
	private static final int BACK = 0x90000000;

	private static final KeyMapping[] KEYS = new KeyMapping[BladeBind.KEYS];
	private static @Nullable CameraType cameraBefore;
	private static long seenSince = -1L;
	/** Whether another scene has taken the eye over for the rest of this holding, and when the last holding ended. */
	private static boolean given;
	private static long endedAt = -100L;
	/** How many answers have been sent (for tests). */
	public static int sent;

	/** The local hunter's holding, null when their blade is free. */
	public static BladeBind.@Nullable State state() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player == null ? null : BladeBind.get(player);
	}

	/** Called at the start of every client tick, before the game reads its own keys. */
	public static void tick(final Minecraft mc, final KeyMapping guard, final KeyMapping roll) {
		KEYS[BladeBind.PUSH] = mc.options.keyAttack;
		KEYS[BladeBind.TURN] = guard;
		KEYS[BladeBind.SLIP] = roll;
		BladeBind.State state = state();
		if (state == null) {
			if (seenSince >= 0L && mc.player != null) {
				endedAt = mc.player.level().getGameTime();
			}
			seenSince = -1L;
			given = false;
			if (cameraBefore != null) {
				// the eye goes back where the hunter had it
				mc.options.setCameraType(cameraBefore);
				cameraBefore = null;
			}
			return;
		}
		if (seenSince < 0L) {
			seenSince = mc.player.level().getGameTime();
		}
		if (cameraBefore == null && !given) {
			cameraBefore = mc.options.getCameraType();
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		}
		for (int key = 0; key < KEYS.length; key++) {
			boolean pressed = false;
			while (KEYS[key].consumeClick()) {
				pressed = true;
			}
			if (pressed && state.outcome() == BladeBind.HELD && mc.gui.screen() == null) {
				sent++;
				ClientPlayNetworking.send(new BladeBind.AnswerPayload(state.serial(), state.index(), key));
			}
		}
	}

	/**
	 * Hands the eye over to a scene that begins while the blade is held (a death, an execution, a fight's opening):
	 * the setting the hunter had before, which that scene now owns and gives back; null when this holds nothing.
	 */
	public static @Nullable CameraType takeCamera() {
		CameraType camera = cameraBefore;
		cameraBefore = null;
		given = camera != null || given;
		return camera;
	}

	/** Whether this holds the hunter's eye now. */
	public static boolean holdsCamera() {
		return cameraBefore != null;
	}

	/**
	 * Whether the lens is kept as the hunter set it: while the blade is held, and for the few ticks after in which the
	 * game's own lens is still coming back from how it narrows for one who cannot move.
	 */
	public static boolean lensKept() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && (BladeBind.is(player) || player.level().getGameTime() - endedAt < 8L);
	}

	/** Leaving the world: nothing is left turned round. */
	public static void forget() {
		Minecraft mc = Minecraft.getInstance();
		if (cameraBefore != null) {
			mc.options.setCameraType(cameraBefore);
			cameraBefore = null;
		}
		seenSince = -1L;
		given = false;
		endedAt = -100L;
	}

	/** Where the eye stands and what it looks at while the blade is held, null when it is free. */
	public static Vec3 @Nullable [] shot(final Minecraft mc, final float partial) {
		LocalPlayer player = mc.player;
		BladeBind.State state = state();
		if (player == null || state == null || mc.level == null || cameraBefore == null) {
			return null;
		}
		Vec3 own = player.getPosition(partial);
		Vec3 other = mc.level.getEntity(state.by()) == null ? own : mc.level.getEntity(state.by()).getPosition(partial);
		Vec3 between = own.add(other).scale(0.5).add(0.0, 1.1, 0.0);
		float angle = state.yaw() * Mth.DEG_TO_RAD;
		// from the hunter's right, a little behind their shoulder, so that their own blade is the near one
		Vec3 right = new Vec3(-Mth.cos(angle), 0.0, -Mth.sin(angle));
		Vec3 back = new Vec3(Mth.sin(angle), 0.0, -Mth.cos(angle));
		Vec3 stand = between.add(right.scale(SIDE)).add(back.scale(0.9)).add(0.0, HEIGHT - 1.1, 0.0);
		HitResult wall = mc.level.clip(new ClipContext(between, stand, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 eye = wall.getType() == HitResult.Type.MISS ? stand : wall.getLocation().lerp(between, 0.15);
		// out from behind their own eyes as it begins, and back to them as it ends
		long now = player.level().getGameTime();
		float in = Mth.clamp((now - seenSince + partial) / TRAVEL, 0.0F, 1.0F);
		float out = state.outcome() == BladeBind.HELD ? 1.0F : Mth.clamp((BladeBind.AFTER - (now - state.since() + partial)) / TRAVEL, 0.0F, 1.0F);
		float there = Math.min(in, out);
		there = there * there * (3.0F - 2.0F * there);
		Vec3 from = player.getEyePosition(partial);
		Vec3 ahead = from.add(Vec3.directionFromRotation(player.getViewXRot(partial), player.getViewYRot(partial)).scale(4.0));
		return new Vec3[] {from.lerp(eye, there), ahead.lerp(between, there)};
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		BladeBind.State state = state();
		if (state == null || state.outcome() != BladeBind.HELD || mc.player == null || mc.gui.hud.isHidden() || KEYS[0] == null) {
			return;
		}
		float waited = mc.player.level().getGameTime() - state.asked() + deltaTracker.getGameTimeDeltaPartialTick(false);
		boolean open = waited >= BladeBind.OPEN;
		Font font = mc.font;
		int middle = g.guiWidth() / 2;
		int y = g.guiHeight() * 2 / 3;
		Component key = KEYS[state.wanted()].getTranslatedKeyMessage();
		Component what = Component.translatable("bind.mistinn." + BoundPose.ASKED[state.wanted()]);
		int keyWidth = font.width(key) + 8;
		int whole = keyWidth + 6 + font.width(what);
		int x = middle - whole / 2;
		g.fill(x - 4, y - 5, x + whole + 4, y + 14, BACK);
		g.fill(x, y - 2, x + keyWidth, y + 11, open ? ASKED : WAITING);
		g.text(font, key, x + 4, y + 1, 0xFF14110D, false);
		g.text(font, what, x + keyWidth + 6, y + 1, open ? ASKED : WAITING, true);
		// what is left of the time, running in from both ends
		int left = Math.round(WIDTH / 2.0F * Mth.clamp(1.0F - waited / state.window(), 0.0F, 1.0F));
		g.fill(middle - WIDTH / 2, y + 18, middle + WIDTH / 2, y + 20, BACK);
		g.fill(middle - left, y + 18, middle + left, y + 20, waited > state.window() * 0.6F ? LEFT : ASKED);
		// how many are answered, and how many are still to come
		for (int i = 0; i < state.asks(); i++) {
			int px = middle - state.asks() * 5 + i * 10 + 2;
			g.fill(px, y + 24, px + 6, y + 26, i < state.index() ? ASKED : i == state.index() ? LEFT : WAITING);
		}
	}
}
