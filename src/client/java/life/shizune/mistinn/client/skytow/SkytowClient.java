package life.shizune.mistinn.client.skytow;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.move.EarlyPress;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowRescue;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.skytow.SkytowSnares;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.team.RescueService;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The client half of 曳空: reads the key, lets the bug go and moves the hunter along its line (movement is the client's),
 * catches a hunter knocked into the air, runs them up a wall a pull has carried them into, and keeps every visible
 * pull for the line, the bug and the body drawn after it.
 */
public final class SkytowClient {
	/** Ticks the line pulls the hunter with both hands on it, and how fast. */
	public static final int PULL_TICKS = SkytowService.PULL_TICKS;
	public static final double SPEED = 1.15;
	/** How far ahead the bug bites into the air, if no block is nearer. */
	public static final double REACH = 9.0;
	/** Ticks the line and the bug are drawn after the pull ends: the line goes slack and the bug comes home. */
	public static final int SLACK_TICKS = 8;
	/** Ticks a catch holds the hunter up in the air, and how long it is drawn. */
	public static final int CATCH_TICKS = 8;
	public static final int CATCH_DRAWN = 14;
	/** Ticks a snapped line is drawn whipping away. */
	public static final int SNAP_DRAWN = 10;
	/** On the ground a pull always leaves at least this much upward, so it lifts the hunter off their feet. */
	private static final double GROUND_LIFT = 0.42;

	/**
	 * A pull or a catch being drawn: what it is, when it began, where the bug bit into the air, the ticks the line holds
	 * taut before it goes slack (a pull held in one hand is shorter), and the body the bug bit into when it hauls one in
	 * (or -1).
	 */
	public record Tow(SkytowService.Kind kind, long start, Vec3 anchor, int pulled, int target) {
		/** Where the line's far end is now: on the body being hauled in, or where the bug bit. */
		public Vec3 at() {
			Minecraft mc = Minecraft.getInstance();
			if (this.target >= 0 && mc.level != null && mc.level.getEntity(this.target) instanceof net.minecraft.world.entity.Entity body) {
				return body.position().add(0.0, 0.35, 0.0);
			}
			return this.anchor;
		}

		/** Ticks since it began, by the clock, so it is drawn smoothly between ticks. */
		public float ticks() {
			return preview >= 0.0F ? preview : (System.nanoTime() - this.start) / 50_000_000.0F;
		}

		/** Ticks it is drawn for. */
		public int length() {
			return switch (this.kind) {
				case PULL, RESCUE -> this.pulled + SLACK_TICKS;
				case CATCH -> CATCH_DRAWN;
				case SNAP -> SNAP_DRAWN;
			};
		}
	}

	/** For the look test only: when 0 or more, every line is drawn frozen this many ticks in. */
	public static float preview = -1.0F;

	private static final Map<Integer, Tow> TOWS = new HashMap<>();
	/** A line strung low between two bugs: its ends, and when it stops being drawn if nothing cuts it first. */
	public record Snare(Vec3 a, Vec3 b, long until) {
	}

	private static final Map<Integer, Snare> SNARES = new HashMap<>();
	private static final EarlyPress WANTED = new EarlyPress();
	private static @Nullable LocalPlayer hunter;
	private static SkytowSnares.@Nullable Span sight;
	private static @Nullable Vec3 pull;
	private static int pullLeft;
	private static int catchLeft;
	/** Ticks the hunter has been running up a wall; below zero when not. */
	private static int wall = -1;
	private static long lastTow;
	/** Ticks since the server last told the hunter a blow landed ({@link SkytowService.StruckPayload}). */
	private static int sinceHurt = Integer.MAX_VALUE / 2;

	private SkytowClient() {
	}

	public static void register(final KeyMapping.Category category) {
		KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mistinn.skytow", InputConstants.KEY_C, category));
		SilkClient.register();
		ClientTickEvents.END_CLIENT_TICK.register(mc -> tick(mc, key));
		ClientPlayNetworking.registerGlobalReceiver(SkytowService.TowAnimPayload.TYPE, (payload, context) -> received(payload, context.client()));
		ClientPlayNetworking.registerGlobalReceiver(SkytowService.StruckPayload.TYPE, (payload, context) -> {
			follow(context.client().player);
			sinceHurt = 0;
		});
		ClientPlayNetworking.registerGlobalReceiver(SkytowSnares.SnarePayload.TYPE, (payload, context) -> {
			Minecraft mc = context.client();
			follow(mc.player);
			if (payload.ticks() <= 0) {
				SNARES.remove(payload.id());
			} else if (mc.level != null) {
				SNARES.put(payload.id(), new Snare(payload.a(), payload.b(), mc.level.getGameTime() + payload.ticks()));
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(SkytowRescue.HaulPayload.TYPE, (payload, context) -> hauled(payload, context.client()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> follow(null));
		HudElementRegistry.attachElementAfter(VanillaHudElements.HEALTH_BAR, Mistinn.id("skytow"), new SkytowHud());
		LevelExtractionEvents.END_EXTRACTION.register(SkytowLine::extract);
		LevelRenderEvents.COLLECT_SUBMITS.register(SkytowLine::submit);
	}

	/** The pull or catch being drawn for this entity, or null; a spent one is cleared by {@link #all()}, never here. */
	public static @Nullable Tow sample(final int entityId) {
		Tow tow = TOWS.get(entityId);
		return tow != null && tow.ticks() < tow.length() ? tow : null;
	}

	/** Every pull being drawn, by entity. */
	static Map<Integer, Tow> all() {
		if (!TOWS.isEmpty()) {
			TOWS.values().removeIf(tow -> tow.ticks() >= tow.length());
		}
		return TOWS;
	}

	/** Lines strung low, by id. */
	static Map<Integer, Snare> snares() {
		return SNARES;
	}

	/** The line the crouching hunter could string now, kept apart from lines already strung. */
	static SkytowSnares.@Nullable Span sight() {
		return sight;
	}

	/** Someone hauls a downed teammate in: the line runs from their hand to the body, and follows it. */
	private static void hauled(final SkytowRescue.HaulPayload payload, final Minecraft mc) {
		follow(mc.player);
		if (payload.ticks() <= 0) {
			// the hunter may already have let a different bug go
			Tow tow = TOWS.get(payload.rescuer());
			if (tow != null && tow.kind() == SkytowService.Kind.RESCUE && tow.target() == payload.casualty()) {
				TOWS.remove(payload.rescuer());
			}
			return;
		}
		if (mc.level == null || mc.level.getEntity(payload.casualty()) == null) {
			return;
		}
		Vec3 body = mc.level.getEntity(payload.casualty()).position();
		TOWS.put(payload.rescuer(), new Tow(SkytowService.Kind.RESCUE, System.nanoTime(), body, payload.ticks(), payload.casualty()));
		mc.level.playLocalSound(body.x, body.y, body.z, life.shizune.mistinn.registry.MistinnSounds.SKYTOW_WINGS, SoundSource.PLAYERS, 0.6F, 1.0F, false);
	}

	/** The local hunter is being towed, or is on a wall. */
	public static boolean busy() {
		return pullLeft > 0 || wall >= 0;
	}

	/** A line that takes a body straight up: drawn taut for {@code ticks}, and then the bug comes home. */
	public static void lifted(final int entity, final Vec3 anchor, final int ticks) {
		Minecraft mc = Minecraft.getInstance();
		follow(mc.player);
		TOWS.put(entity, new Tow(SkytowService.Kind.PULL, System.nanoTime(), anchor, ticks, -1));
		if (mc.level != null) {
			mc.level.playLocalSound(anchor.x, anchor.y, anchor.z, life.shizune.mistinn.registry.MistinnSounds.SKYTOW_WINGS, SoundSource.PLAYERS, 0.6F, 1.0F, false);
		}
	}

	/** Another hunter let a bug go (or the server echoes the hunter's own), or a line snapped. */
	private static void received(final SkytowService.TowAnimPayload payload, final Minecraft mc) {
		follow(mc.player);
		if (payload.kind() < 0 || payload.kind() >= SkytowService.Kind.values().length) {
			return;
		}
		SkytowService.Kind kind = SkytowService.Kind.values()[payload.kind()];
		boolean own = mc.player != null && payload.entity() == mc.player.getId();
		if (own && kind == SkytowService.Kind.SNAP) {
			// struck while towed: the line goes, and with it the pull and the speed it gave; a run up a wall begun on it ends
			pullLeft = 0;
			pull = null;
			lastTow = 0L;
			Vec3 motion = mc.player.getDeltaMovement();
			mc.player.setDeltaMovement(motion.x * 0.3, Math.min(motion.y, 0.1), motion.z * 0.3);
			if (wall >= 0) {
				wall = -1;
				ClientPlayNetworking.send(new SkytowService.WallPayload(false));
			}
		} else if (own) {
			// the hunter's own, already drawn from the moment the key went down
			return;
		}
		Vec3 anchor = new Vec3(payload.x(), payload.y(), payload.z());
		int pulled = mc.level != null && mc.level.getEntity(payload.entity()) instanceof net.minecraft.world.entity.player.Player towed
			? SkytowService.pullTicks(towed) : PULL_TICKS;
		TOWS.put(payload.entity(), new Tow(kind, System.nanoTime(), anchor, kind == SkytowService.Kind.CATCH ? CATCH_TICKS + 2 : pulled, -1));
		if (kind == SkytowService.Kind.PULL && mc.level != null) {
			mc.level.playLocalSound(anchor.x, anchor.y, anchor.z, life.shizune.mistinn.registry.MistinnSounds.SKYTOW_WINGS, SoundSource.PLAYERS, 0.6F, 1.0F, false);
		}
	}

	private static void tick(final Minecraft mc, final KeyMapping key) {
		follow(mc.player);
		while (key.consumeClick()) {
			WANTED.press();
		}
		LocalPlayer player = mc.player;
		if (player == null) {
			WANTED.forget();
			return;
		}
		sinceHurt = Math.min(sinceHurt + 1, Integer.MAX_VALUE / 2);
		SilkClient.tick(player);
		if (!SNARES.isEmpty()) {
			long now = player.level().getGameTime();
			SNARES.values().removeIf(snare -> snare.until() <= now);
		}
		WANTED.tick(() -> tryTow(mc, player));
		sight = aim(mc, player);
		if (life.shizune.mistinn.path.Floored.bound(player)) {
			// knocked down or seized on the line: it carries them no further
			pullLeft = 0;
			catchLeft = 0;
		}
		if (pullLeft > 0) {
			pulling(mc, player);
		} else if (wall >= 0) {
			climbing(mc, player);
		}
		if (catchLeft > 0) {
			catchLeft--;
			Vec3 motion = player.getDeltaMovement();
			// held up on the line: the fall is slowed until the bug lets go
			player.setDeltaMovement(motion.x * 0.6, Math.max(motion.y, -0.06), motion.z * 0.6);
			player.resetFallDistance();
		}
	}

	private static EarlyPress.Answer tryTow(final Minecraft mc, final LocalPlayer player) {
		if (!SkytowService.free(player)) {
			if (player.isCreative() || player.isSpectator()) {
				player.sendOverlayMessage(Component.translatable("message.mistinn.skytow.mode"));
			}
			return EarlyPress.Answer.SPENT;
		}
		Skytow bugs = Skytow.of(player);
		if (bugs.held() <= 0) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.skytow.no_case"));
			return EarlyPress.Answer.SPENT;
		}
		if (!SkytowService.handFree(player)) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.skytow.no_hand"));
			return EarlyPress.Answer.SPENT;
		}
		Tow current = sample(player.getId());
		boolean cutting = life.shizune.mistinn.client.flow.FlowClient.holds();
		if (cutting || busy() || catchLeft > 0 || current != null && current.kind() == SkytowService.Kind.RESCUE || System.nanoTime() - lastTow < SkytowService.COOLDOWN * 50_000_000L) {
			return EarlyPress.Answer.LATER;
		}
		if (life.shizune.mistinn.client.flow.FlowInput.tow(player, bugs) || SilkClient.cast(player, bugs)
			|| life.shizune.mistinn.client.bow.BowLeapClient.leap(player, bugs)) {
			lastTow = System.nanoTime();
			return EarlyPress.Answer.SPENT;
		}
		if (bugs.ready() <= 0) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.skytow.away"));
			return EarlyPress.Answer.SPENT;
		}
		if (!player.onGround() && sinceHurt <= SkytowService.CATCH_WINDOW) {
			catchSelf(player);
			return EarlyPress.Answer.SPENT;
		}
		if (player.isShiftKeyDown() && player.onGround()) {
			return crouched(player, bugs);
		}
		if (!StaminaService.has(player, SkytowService.COST)) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.no_stamina"));
			return EarlyPress.Answer.SPENT;
		}
		Vec3 look = player.getViewVector(1.0F);
		Vec3 dir = new Vec3(look.x, player.onGround() ? Math.max(look.y, GROUND_LIFT) : Math.max(look.y, -0.6), look.z);
		dir = dir.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : dir.normalize();
		// the bug bites into the air ahead, or into the first thing in the way
		Vec3 eye = player.getEyePosition();
		Vec3 far = eye.add(dir.scale(REACH));
		BlockHitResult hit = player.level().clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 anchor = hit.getType() == HitResult.Type.MISS ? far : hit.getLocation();
		pull = dir.scale(SPEED);
		pullLeft = SkytowService.pullTicks(player);
		sinceHurt = Integer.MAX_VALUE / 2;
		lastTow = System.nanoTime();
		player.setDeltaMovement(pull);
		player.setSprinting(false);
		player.resetFallDistance();
		life.shizune.mistinn.weapon.HeavyService.breakCharge(player);
		TOWS.put(player.getId(), new Tow(SkytowService.Kind.PULL, System.nanoTime(), anchor, pullLeft, -1));
		mc.level.playLocalSound(anchor.x, anchor.y, anchor.z, life.shizune.mistinn.registry.MistinnSounds.SKYTOW_WINGS, SoundSource.PLAYERS, 0.6F, 1.0F, false);
		ClientPlayNetworking.send(new SkytowService.TowPayload(SkytowService.Kind.PULL.ordinal(), anchor.x, anchor.y, anchor.z));
		return EarlyPress.Answer.SPENT;
	}

	/**
	 * Crouched on the ground: a bug sent to haul in a downed teammate the hunter looks at, or else two strung low from
	 * the hunter's knees toward the point on the ground they look at.
	 */
	private static EarlyPress.Answer crouched(final LocalPlayer player, final Skytow bugs) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1.0F);
		net.minecraft.world.entity.player.Player downed = downedAhead(player, eye, look);
		if (downed != null) {
			if (!SkytowRescue.inReach(player, downed)) {
				DownService.Down down = DownService.get(downed);
				String why = down != null && down.rescuer() >= 0 ? "helped" : player.distanceTo(downed) <= RescueService.REACH ? "near" : "blocked";
				player.sendOverlayMessage(Component.translatable("message.mistinn.skytow." + why));
				return EarlyPress.Answer.SPENT;
			}
			if (!StaminaService.has(player, SkytowRescue.COST)) {
				player.sendOverlayMessage(Component.translatable("message.mistinn.no_stamina"));
				return EarlyPress.Answer.SPENT;
			}
			lastTow = System.nanoTime();
			ClientPlayNetworking.send(new SkytowRescue.AskPayload(downed.getId()));
			return EarlyPress.Answer.SPENT;
		}
		if (bugs.ready() < SkytowSnares.BUGS) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.skytow.snare_two"));
			return EarlyPress.Answer.SPENT;
		}
		SkytowSnares.Span span = lineAhead(player, eye, look);
		if (span == null) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.skytow.snare_where"));
			return EarlyPress.Answer.SPENT;
		}
		lastTow = System.nanoTime();
		ClientPlayNetworking.send(new SkytowSnares.StringPayload(span.b()));
		return EarlyPress.Answer.SPENT;
	}

	/** Aim once a tick, only while two bugs could go out. A downed teammate takes precedence. */
	private static SkytowSnares.@Nullable Span aim(final Minecraft mc, final LocalPlayer player) {
		if (!player.isShiftKeyDown() || !player.onGround() || mc.gui.hud.isHidden() || mc.gui.screen() != null || busy() || catchLeft > 0
			|| Skytow.of(player).ready() < SkytowSnares.BUGS || !SkytowService.free(player) || !SkytowService.handFree(player)
			|| System.nanoTime() - lastTow < SkytowService.COOLDOWN * 50_000_000L) {
			return null;
		}
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1.0F);
		return downedAhead(player, eye, look) == null ? lineAhead(player, eye, look) : null;
	}

	private static SkytowSnares.@Nullable Span lineAhead(final LocalPlayer player, final Vec3 eye, final Vec3 look) {
		BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(look.scale(REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		return hit.getType() == HitResult.Type.MISS ? null : SkytowSnares.span(player, hit.getLocation());
	}

	/** The nearest downed teammate along the hunter's look, within a bug's reach and with no wall between, or null. */
	private static net.minecraft.world.entity.player.@Nullable Player downedAhead(final LocalPlayer player, final Vec3 eye, final Vec3 look) {
		// a wall in the way is what the hunter is looking at, not the body behind it
		Vec3 far = player.level().clip(new ClipContext(eye, eye.add(look.scale(REACH + 3.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		net.minecraft.world.entity.player.Player best = null;
		double nearest = Double.MAX_VALUE;
		for (net.minecraft.world.entity.player.Player other : player.level().players()) {
			if (other == player || !DownService.isDown(other)) {
				continue;
			}
			// a body on the ground is a small thing to aim at: half a block of give all round
			java.util.Optional<Vec3> on = other.getBoundingBox().inflate(0.5).clip(eye, far);
			if (on.isPresent() && eye.distanceToSqr(on.get()) < nearest) {
				nearest = eye.distanceToSqr(on.get());
				best = other;
			}
		}
		return best;
	}

	/** Knocked into the air: the bug goes up, the line takes the hunter's weight and the tumble stops. */
	private static void catchSelf(final LocalPlayer player) {
		Vec3 anchor = player.position().add(0.0, player.getBbHeight() + 2.2, 0.0);
		Vec3 motion = player.getDeltaMovement();
		player.setDeltaMovement(motion.x * 0.2, 0.22, motion.z * 0.2);
		player.resetFallDistance();
		catchLeft = CATCH_TICKS;
		lastTow = System.nanoTime();
		sinceHurt = Integer.MAX_VALUE / 2;
		TOWS.put(player.getId(), new Tow(SkytowService.Kind.CATCH, System.nanoTime(), anchor, CATCH_TICKS + 2, -1));
		ClientPlayNetworking.send(new SkytowService.TowPayload(SkytowService.Kind.CATCH.ordinal(), anchor.x, anchor.y, anchor.z));
	}

	/** Along the line, against gravity, until the pull is spent, the bug is reached, or a wall takes the feet. */
	private static void pulling(final Minecraft mc, final LocalPlayer player) {
		Tow tow = TOWS.get(player.getId());
		if (pull == null || tow == null || !SkytowService.free(player)) {
			pullLeft = 0;
			return;
		}
		if (player.horizontalCollision && mc.options.keyUp.isDown() && StaminaService.has(player, SkytowService.WALL_COST)) {
			pullLeft = 0;
			wall = 0;
			ClientPlayNetworking.send(new SkytowService.WallPayload(true));
			climbing(mc, player);
			return;
		}
		pullLeft--;
		if (player.getEyePosition().distanceToSqr(tow.anchor()) < 1.5) {
			pullLeft = 0;
		}
		// the last tick lets go: what speed is left carries on as a leap
		player.setDeltaMovement(pullLeft > 0 ? pull : pull.scale(0.7));
		player.resetFallDistance();
	}

	/** Up the wall on stamina; off the top onto the ledge, or a kick back off it when the legs give out. */
	private static void climbing(final Minecraft mc, final LocalPlayer player) {
		float yaw = player.getYRot() * Mth.DEG_TO_RAD;
		Vec3 facing = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
		boolean held = mc.options.keyUp.isDown() && SkytowService.free(player) && StaminaService.has(player, SkytowService.WALL_COST) && wall < SkytowService.WALL_TICKS;
		if (held && player.horizontalCollision) {
			player.setDeltaMovement(facing.x * 0.08, 0.32, facing.z * 0.08);
			player.resetFallDistance();
			wall++;
			return;
		}
		if (held) {
			// over the top: a step forward onto what was climbed
			player.setDeltaMovement(facing.x * 0.28, 0.3, facing.z * 0.28);
		} else {
			// the legs give out, or the hunter lets go: a kick back off the wall, turning in the air
			player.setDeltaMovement(-facing.x * 0.38, 0.42, -facing.z * 0.38);
		}
		wall = -1;
		ClientPlayNetworking.send(new SkytowService.WallPayload(false));
	}

	/** Ticks the hunter has run up the wall so far, or -1. */
	public static int wallTicks() {
		return wall;
	}

	/** A new body cannot bring an old line, injury or climb with it. Packets may precede the first tick. */
	static void follow(final @Nullable LocalPlayer player) {
		if (hunter == player) {
			return;
		}
		hunter = player;
		sight = null;
		SilkClient.flights().clear();
		TOWS.clear();
		SNARES.clear();
		WANTED.forget();
		pull = null;
		pullLeft = 0;
		catchLeft = 0;
		wall = -1;
		lastTow = 0L;
		sinceHurt = Integer.MAX_VALUE / 2;
	}

	/** For the look test only: a line out from this entity to {@code anchor}, drawn as {@link #preview} says. */
	public static void show(final int entityId, final SkytowService.Kind kind, final Vec3 anchor) {
		int pulled = switch (kind) {
			case CATCH -> CATCH_TICKS + 2;
			case RESCUE -> SkytowRescue.HAUL_TICKS;
			default -> PULL_TICKS;
		};
		TOWS.put(entityId, new Tow(kind, System.nanoTime(), anchor, pulled, -1));
	}

	/** For the look test only: lines strung now, as the hunter sees them. */
	public static int snareCount() {
		return snares().size();
	}
}
