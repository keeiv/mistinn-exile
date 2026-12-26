package life.shizune.mistinn.client.team;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import life.shizune.mistinn.team.PingService;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 標記: press the key and what is under the crosshair, however far, is marked for the whole team in
 * this hunter's colour: a place, a creature (the mark rides on it) or a thing on the ground. Each
 * mark shows where it is and how far, with who made it, for twelve seconds; one off screen is
 * pointed at from round the crosshair. The minimap shows them too. Pressed twice, it is a warning instead.
 */
public final class PingClient implements HudElement {
	/** How long a mark stays, and how long it takes to fade. */
	public static final int LIFE = 240;
	private static final int FADE = 40;
	/** How many marks one hunter keeps up at once: the oldest goes. */
	private static final int EACH = 3;
	/** A marked thing this near that is not to be seen any more is gone, not merely too far off to know of. */
	private static final double NEAR = 24.0;
	/** Where the pointers to marks off screen sit, round the crosshair. */
	private static final int RING = 64;

	/** A mark: who made it, in what colour, where, what it rides on (-1 for none), what kind, what that is called, and when. */
	public record Ping(UUID from, String name, int colour, Vec3 at, int entity, int kind, Component what, long born) {
	}

	private static final List<Ping> PINGS = new ArrayList<>();
	/** Pressed twice within this many ticks, the key warns. */
	private static final int AGAIN = 10;
	private static @Nullable KeyMapping key;
	/** When the key was last pressed, in game time. */
	private static long pressed = Long.MIN_VALUE / 2;

	public static void register(final KeyMapping.Category category) {
		key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mistinn.ping", InputConstants.KEY_G, category));
		ClientPlayNetworking.registerGlobalReceiver(PingService.ShowPayload.TYPE, (payload, context) -> received(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			PINGS.clear();
			pressed = Long.MIN_VALUE / 2;
		});
		// through a portal: the places marked are in the land left behind
		ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((mc, level) -> PINGS.clear());
	}

	/** The marks up now, oldest first. */
	public static List<Ping> pings() {
		return List.copyOf(PINGS);
	}

	public static void tick(final Minecraft mc) {
		if (key == null) {
			return;
		}
		while (key.consumeClick()) {
			if (mc.gui.screen() == null && mc.player != null && mc.level != null && mc.player.isAlive()) {
				// pressed again at once, it is to warn the others off
				long at = mc.level.getGameTime();
				boolean again = at - pressed <= AGAIN;
				mark(mc, again);
				pressed = again ? Long.MIN_VALUE / 2 : at;
			}
		}
		long now = mc.level == null ? 0L : mc.level.getGameTime();
		PINGS.removeIf(ping -> now - ping.born() > LIFE || gone(mc, ping));
	}

	/** Whether what a mark rides on is dead or taken: a mark left where it once stood would only mislead. */
	private static boolean gone(final Minecraft mc, final Ping ping) {
		if (ping.entity() < 0 || mc.level == null || mc.player == null) {
			return false;
		}
		Entity entity = mc.level.getEntity(ping.entity());
		return entity == null ? mc.player.position().closerThan(ping.at(), NEAR) : !entity.isAlive();
	}

	/** Marks what is under the crosshair: the first creature or thing on the line, else the block it meets. */
	public static void mark(final Minecraft mc, final boolean danger) {
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		Vec3 look = mc.player.getViewVector(1.0F);
		Vec3 end = eye.add(look.scale(PingService.REACH));
		BlockHitResult block = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
		Vec3 stop = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
		EntityHitResult entity = ProjectileUtil.getEntityHitResult(mc.player, eye, stop, new AABB(eye, stop).inflate(1.0),
			e -> e != mc.player && !e.isSpectator() && (e.isPickable() || e instanceof ItemEntity), eye.distanceToSqr(stop));
		if (entity != null) {
			ClientPlayNetworking.send(new PingService.PingPayload(entity.getLocation(), entity.getEntity().getId(), danger));
		} else if (block.getType() != HitResult.Type.MISS) {
			ClientPlayNetworking.send(new PingService.PingPayload(block.getLocation(), -1, danger));
		}
	}

	private static void received(final PingService.ShowPayload payload) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			return;
		}
		List<Ping> mine = PINGS.stream().filter(p -> p.from().equals(payload.from())).toList();
		boolean warns = payload.kind() == PingService.DANGER && !mine.isEmpty() && mc.level.getGameTime() - mine.getLast().born() <= AGAIN + 4;
		if (warns) {
			// the first press made a plain mark: the warning takes its place
			PINGS.remove(mine.getLast());
		} else if (mine.size() >= EACH) {
			PINGS.remove(mine.getFirst());
		}
		PINGS.add(new Ping(payload.from(), payload.name(), payload.colour(), payload.at(), payload.entity(), payload.kind(),
			what(mc.level.getEntity(payload.entity()), payload.kind()), mc.level.getGameTime()));
		if (payload.kind() == PingService.DANGER) {
			mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT.value(), 0.7F, 0.9F));
			return;
		}
		boolean enemy = payload.kind() == PingService.ENEMY;
		mc.getSoundManager().play(SimpleSoundInstance.forUI(enemy ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.NOTE_BLOCK_PLING.value(),
			enemy ? 0.9F : 1.6F, 0.7F));
	}

	/** What the thing marked is called: its own name, and how many of a thing on the ground; only its kind when it is too far off to tell. */
	private static Component what(final @Nullable Entity entity, final int kind) {
		if (entity instanceof ItemEntity item && !item.getItem().isEmpty()) {
			Component name = item.getItem().getHoverName();
			int count = item.getItem().getCount();
			return count > 1 ? Component.translatable("hud.mistinn.ping.count", name, count) : name;
		}
		if (entity != null) {
			return entity.getDisplayName();
		}
		return Component.translatable(switch (kind) {
			case PingService.ENEMY -> "hud.mistinn.ping.enemy";
			case PingService.ITEM -> "hud.mistinn.ping.item";
			case PingService.DANGER -> "hud.mistinn.ping.danger";
			default -> "hud.mistinn.ping.place";
		});
	}

	/** Where a mark is now: over the creature it rides on while it is in sight, else where it was made. */
	public static Vec3 where(final Minecraft mc, final Ping ping, final float partial) {
		if (ping.entity() >= 0 && mc.level != null) {
			Entity entity = mc.level.getEntity(ping.entity());
			if (entity != null && entity.isAlive()) {
				return entity.getPosition(partial).add(0.0, entity.getBbHeight() + 0.5, 0.0);
			}
		}
		return ping.at();
	}

	/** How much of a mark still shows, 0 to 1: it fades over its last two seconds. */
	public static float shown(final Ping ping, final long now) {
		return Mth.clamp((LIFE - (now - ping.born())) / (float) FADE, 0.0F, 1.0F);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker) {
		// read off the screen, so gone while flash-blind
		if (!life.shizune.mistinn.client.gear.FlashBlindClient.sees()) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.gui.screen() != null || mc.getDebugOverlay().showDebugScreen() || PINGS.isEmpty()) {
			return;
		}
		float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		Vec3 look = mc.player.getViewVector(partial);
		Font font = mc.font;
		long now = mc.level.getGameTime();
		int cx = g.guiWidth() / 2;
		int cy = g.guiHeight() / 2;
		for (Ping ping : PINGS) {
			float alpha = shown(ping, now);
			int a = Math.max(8, Math.round(alpha * 255.0F)) << 24;
			int colour = a | ping.colour() & 0xFFFFFF;
			Vec3 at = where(mc, ping, partial);
			Vec3 to = at.subtract(eye);
			double distance = to.length();
			Vec3 screen = mc.gameRenderer.projectPointToScreen(at);
			int x = (int) Math.round((screen.x + 1.0) / 2.0 * g.guiWidth());
			int y = (int) Math.round((1.0 - screen.y) / 2.0 * g.guiHeight());
			boolean ahead = to.dot(look) > 0.0;
			if (!ahead || x < 8 || x > g.guiWidth() - 8 || y < 8 || y > g.guiHeight() - 8) {
				// off screen: a pointer round the crosshair, the way to turn
				double yawTo = Math.atan2(to.z, to.x) - Math.atan2(look.z, look.x);
				double px = Math.sin(yawTo);
				double py = -Math.cos(yawTo);
				int ax = cx + (int) Math.round(px * RING);
				int ay = cy + (int) Math.round(py * RING);
				sign(g, ax, ay, ping.kind(), colour);
				continue;
			}
			sign(g, x, y, ping.kind(), colour);
			String wording = ping.kind() == PingService.DANGER && ping.entity() >= 0 ? "hud.mistinn.ping.line.danger" : "hud.mistinn.ping.line";
			Component line = Component.translatable(wording, ping.what(), String.format(Locale.ROOT, "%d", Math.round(distance)));
			// above the sign, clear of the creature it rides on
			g.text(font, line, x - font.width(line) / 2, y - 26, colour, true);
			g.text(font, ping.name(), x - font.width(ping.name()) / 2, y - 16, a | 0xB8B2A8, true);
		}
	}

	/** A mark's sign: a diamond for a place, a ring with a bar for a creature, a small square for a thing, a red triangle for a danger. */
	public static void sign(final GuiGraphicsExtractor g, final int x, final int y, final int kind, final int argb) {
		int rim = argb & 0xFF000000 | 0x14100A;
		if (kind == PingService.ENEMY) {
			g.fill(x - 5, y - 5, x + 6, y + 6, rim);
			g.fill(x - 4, y - 4, x + 5, y + 5, argb);
			g.fill(x - 2, y - 2, x + 3, y + 3, rim);
			g.fill(x, y - 4, x + 1, y + 1, rim);
			return;
		}
		if (kind == PingService.DANGER) {
			// red whoever made it: their name is written under it
			int red = argb & 0xFF000000 | 0xE0402C;
			for (int row = 0; row < 11; row++) {
				int half = row / 2;
				g.fill(x - half - 1, y - 6 + row, x + half + 2, y - 5 + row, rim);
				g.fill(x - half, y - 6 + row, x + half + 1, y - 5 + row, red);
			}
			g.fill(x - 6, y + 5, x + 7, y + 6, rim);
			g.fill(x, y - 2, x + 1, y + 2, 0xFFFFFF | argb & 0xFF000000);
			g.fill(x, y + 3, x + 1, y + 4, 0xFFFFFF | argb & 0xFF000000);
			return;
		}
		if (kind == PingService.ITEM) {
			g.fill(x - 3, y - 3, x + 4, y + 4, rim);
			g.fill(x - 2, y - 2, x + 3, y + 3, argb);
			return;
		}
		MarkerClient.diamond(g, x, y, argb);
	}
}
