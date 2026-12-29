package life.shizune.mistinn.skytow;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.UsableBody;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * 曳空: the hunter lets a bug go, it bites into the air ahead, the silk goes taut and the hunter is towed after it.
 * Each pull spends a bug, which comes back on its own after a while, and a little stamina; a hunter knocked off their
 * feet can spend one to catch themself in the air ({@link Kind#CATCH}); a pull that meets a wall runs up it on stamina
 * ({@link #wallRun}). The line is held in a hand, so a hunter with no arm left to hold it lets no bug go.
 * Movement is the client's, as with a roll: the client moves the hunter and asks; the server counts the bugs, charges,
 * forgives the fall and shows the pull to everyone watching.
 */
public final class SkytowService {
	/** Bugs a case holds. */
	public static final int BUGS = 2;
	/** Ticks until a bug let go is back in the case: eight seconds. */
	public static final int BACK_TICKS = 160;
	/** Stamina a pull costs; the bug does the pulling, the hunter only holds on. */
	public static final float COST = 6.0F;
	/** Ticks between two pulls, so one press is never taken twice. */
	public static final int COOLDOWN = 6;
	/** Ticks after a blow in which a hunter still in the air can catch themself. */
	public static final int CATCH_WINDOW = 20;
	/** Stamina each tick of running up a wall costs, and the most ticks a run lasts. */
	public static final float WALL_COST = 1.2F;
	public static final int WALL_TICKS = 40;
	/** Ticks after a pull in which it can still turn into a run up a wall. */
	public static final int WALL_AFTER = 24;
	/** Ticks the line pulls the hunter with both hands on it, and with one. */
	public static final int PULL_TICKS = 7;
	public static final int ONE_HAND_TICKS = 5;
	/** What a pull takes out of the one arm left to hold the line, of its 80. */
	public static final float ONE_HAND_STRAIN = 4.0F;
	/** How long a wild bug caught at a firefly bush stays in the case: three minutes. */
	public static final int WILD_TICKS = 3 * 60 * 20;
	/** How much faster the bugs come home while the fog tide is up, and how much slower in the Nether's heat. */
	public static final float FOG_RATE = 1.5F;
	public static final float NETHER_RATE = 0.5F;
	/** The furthest a bug can be from the hunter when it bites, squared: its reach and a little for lag. */
	static final double REACH_SQR = 13.0 * 13.0;
	/** How often the case is looked for and the bugs' clocks are written down. */
	private static final int STEP = 4;

	/** What the hunter did with the bug. */
	public enum Kind {
		/** Towed along the line. */
		PULL,
		/** Caught in the air after a blow. */
		CATCH,
		/** Struck while towed: the silk snapped and the bug went off with it (from the server only). */
		SNAP,
		/** Hauling a downed teammate in along the ground (drawn from {@link SkytowRescue.HaulPayload} only). */
		RESCUE
	}

	/** Ticks after a pull or a catch in which the line still answers for the fall. */
	private static final int LIFT_TICKS = 60;

	/**
	 * Where a pull or a catch began, how long the line still answers for the fall back to it, and whether the hunter has
	 * left the ground yet (a pull begins with their feet still on it).
	 */
	private record Lift(double fromY, int left, boolean aloft) {
	}

	/** The last pull: when, and where its bug bit, so a blow while it lasts can snap the line. */
	private record Pulled(int at, Vec3 anchor) {
	}

	private static final Map<UUID, Integer> LAST = new HashMap<>();
	private static final Map<UUID, Pulled> PULLED = new HashMap<>();
	/** Hunters the line lifted: falling back to where they were towed from costs nothing. */
	private static final Map<UUID, Lift> LIFT = new HashMap<>();
	private static final Map<UUID, Integer> HURT = new HashMap<>();
	/** Hunters running up a wall: ticks of the run left. */
	private static final Map<UUID, Integer> WALL = new HashMap<>();

	private SkytowService() {
	}

	// ── Rules shared with the client ─────────────────────────────

	/** Whether a hand can hold the line. */
	public static boolean handFree(final Player player) {
		return hands(player) > 0;
	}

	/** Arms that can hold the line: there, and neither dead nor broken without a splint, or not felt to be. */
	public static int hands(final Player player) {
		return (holds(player, BodyPart.LEFT_ARM) ? 1 : 0) + (holds(player, BodyPart.RIGHT_ARM) ? 1 : 0);
	}

	private static boolean holds(final Player player, final BodyPart arm) {
		return !UsableBody.of(player).destroyed(arm);
	}

	/** Whether the line is in the right hand: the hand the hunter favours, unless only the other can hold it. */
	public static boolean rightHand(final Player player) {
		boolean right = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT;
		return holds(player, right ? BodyPart.RIGHT_ARM : BodyPart.LEFT_ARM) == right;
	}

	/** Ticks a pull lasts for this hunter: shorter when one hand holds the whole of it. */
	public static int pullTicks(final Player player) {
		return hands(player) >= 2 ? PULL_TICKS : ONE_HAND_TICKS;
	}

	/** How fast the bugs come home about this hunter: faster in the fog tide they were bred in, slower in the heat below. */
	public static float rate(final Player player) {
		if (player.level().dimension() == net.minecraft.world.level.Level.NETHER) {
			return NETHER_RATE;
		}
		return player.getAttachedOrElse(life.shizune.mistinn.tide.TideService.FOG, false) ? FOG_RATE : 1.0F;
	}

	/** Whether the hunter is in a state to let a bug go at all, bugs aside. */
	public static boolean free(final Player player) {
		return StaminaService.applies(player) && !player.isDeadOrDying() && !player.isPassenger() && !player.isFallFlying()
			&& !player.isInWater() && !life.shizune.mistinn.path.Floored.bound(player)
			&& !life.shizune.mistinn.board.BoardService.playing(player) && life.shizune.mistinn.team.RescueHands.helping(player) == null;
	}

	// ── Server ────────────────────────────────────────────────────

	/** A hand on a rescue line cannot cast another bug until the line goes slack. */
	static boolean canCast(final ServerPlayer player) {
		return free(player) && handFree(player) && !SkytowRescue.hauling(player) && !wallRun(player) && carriesCase(player);
	}

	/** A case put down between two counts no longer answers, even while the last count is still on screen. */
	static boolean carriesCase(final ServerPlayer player) {
		return home(player) > 0;
	}

	/** How many bugs have a home about this hunter: a tail's four, else a case's two, worn or carried. More than one home holds no more. */
	static int home(final ServerPlayer player) {
		ItemStack belt = GridService.get(player).belt();
		if (FoxTail.is(belt) || Carried.count(player, MistinnItems.FOX_TAIL) > 0) {
			return FoxTail.BUGS;
		}
		return belt.is(MistinnItems.SKYTOW_CASE) || Carried.count(player, MistinnItems.SKYTOW_CASE) > 0 ? BUGS : 0;
	}

	private static boolean handle(final ServerPlayer player, final TowPayload payload) {
		Kind kind = payload.kind() >= 0 && payload.kind() < Kind.values().length ? Kind.values()[payload.kind()] : null;
		// only a pull or a catch is asked for; a snap and a haul come from the server's side
		if (kind == null || kind != Kind.PULL && kind != Kind.CATCH || !canCast(player)
			|| !Double.isFinite(payload.x()) || !Double.isFinite(payload.y()) || !Double.isFinite(payload.z())) {
			return false;
		}
		int now = player.level().getServer().getTickCount();
		if (now - LAST.getOrDefault(player.getUUID(), -COOLDOWN) < COOLDOWN - RollService.SLACK) {
			return false;
		}
		Skytow bugs = Skytow.of(player);
		// where the bug bit is only drawn, but never further than it can fly
		if (bugs.ready() <= 0 || player.getEyePosition().distanceToSqr(payload.x(), payload.y(), payload.z()) > REACH_SQR) {
			return false;
		}
		if (kind == Kind.CATCH && now - HURT.getOrDefault(player.getUUID(), -1000) > CATCH_WINDOW + RollService.SLACK) {
			return false;
		}
		if (kind == Kind.PULL && !StaminaService.has(player, COST)) {
			return false;
		}
		player.setAttached(Skytow.BUGS, bugs.spend(life.shizune.mistinn.comrade.ComradeSongs.rests(player, BACK_TICKS)));
		if (kind == Kind.PULL) {
			StaminaService.spend(player, COST);
			Vec3 anchor = new Vec3(payload.x(), payload.y(), payload.z());
			PULLED.put(player.getUUID(), new Pulled(now, anchor));
			life.shizune.mistinn.training.TrainingService.pulled(player, anchor);
			if (hands(player) == 1) {
				// one hand holds the whole weight, and that arm feels it
				BodyPart arm = holds(player, BodyPart.LEFT_ARM) ? BodyPart.LEFT_ARM : BodyPart.RIGHT_ARM;
				BodyService.set(player, BodyService.damage(BodyService.get(player), arm, ONE_HAND_STRAIN));
			}
		} else {
			PULLED.remove(player.getUUID());
		}
		// a single blow leaves a single chance to catch, spent also if the hunter chose to pull away
		HURT.remove(player.getUUID());
		LAST.put(player.getUUID(), now);
		// the line takes the weight off the fall: whatever height was gathered before is forgiven, and what it lifts
		// the hunter by is not fallen either, down to where the pull began; below that a fall is a fall
		player.resetFallDistance();
		LIFT.put(player.getUUID(), new Lift(player.getY(), LIFT_TICKS, !player.onGround()));
		life.shizune.mistinn.body.Hands.moved(player);
		life.shizune.mistinn.enemy.NoiseService.emit(player, life.shizune.mistinn.enemy.NoiseService.Noise.ROLL);
		player.level().playSound(null, player.blockPosition(), kind == Kind.PULL ? MistinnSounds.SKYTOW_CAST : MistinnSounds.SKYTOW_CATCH, SoundSource.PLAYERS,
			0.8F, 0.95F + player.getRandom().nextFloat() * 0.1F);
		TowAnimPayload anim = new TowAnimPayload(player.getId(), kind.ordinal(), payload.x(), payload.y(), payload.z());
		for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
			ServerPlayNetworking.send(watcher, anim);
		}
		ServerPlayNetworking.send(player, anim);
		return true;
	}

	/** The client began running up a wall after a pull, or stopped. */
	private static void handle(final ServerPlayer player, final WallPayload payload) {
		if (!payload.running()) {
			WALL.remove(player.getUUID());
			return;
		}
		int now = player.level().getServer().getTickCount();
		Pulled pulled = PULLED.get(player.getUUID());
		if (pulled == null || now - pulled.at() > WALL_AFTER + RollService.SLACK || !free(player) || !StaminaService.has(player, WALL_COST)) {
			return;
		}
		PULLED.remove(player.getUUID());
		WALL.put(player.getUUID(), WALL_TICKS + RollService.SLACK);
	}

	/** Whether the hunter is running up a wall. */
	public static boolean wallRun(final Player player) {
		return WALL.containsKey(player.getUUID());
	}

	public static void tick(final MinecraftServer server) {
		boolean step = server.getTickCount() % STEP == 0;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Integer run = WALL.get(player.getUUID());
			if (run != null) {
				if (run <= 0 || !free(player) || !StaminaService.has(player, WALL_COST)) {
					WALL.remove(player.getUUID());
				} else {
					StaminaService.spend(player, WALL_COST);
					// feet on the wall: what is climbed is not fallen
					player.resetFallDistance();
					WALL.put(player.getUUID(), run - 1);
				}
			}
			Lift lift = LIFT.get(player.getUUID());
			if (lift != null) {
				if (lift.left() <= 0 || lift.aloft() && player.onGround() || player.isInWater()) {
					LIFT.remove(player.getUUID());
				} else {
					if (player.getY() >= lift.fromY() - 1.0) {
						player.resetFallDistance();
					}
					LIFT.put(player.getUUID(), new Lift(lift.fromY(), lift.left() - 1, lift.aloft() || !player.onGround()));
				}
			}
			if (step) {
				keep(player);
				GridService.showCase(player, GridService.get(player));
			}
		}
	}

	/** Looks for the case and brings the bugs' clocks on by a step. */
	private static void keep(final ServerPlayer player) {
		Skytow bugs = Skytow.of(player);
		int wild = Math.max(0, bugs.wild() - STEP);
		int home = home(player);
		int held = home > 0 ? home + (wild > 0 ? 1 : 0) : 0;
		if (held == bugs.held() && bugs.away().isEmpty() && wild == bugs.wild()) {
			return;
		}
		int step = Math.max(1, Math.round(STEP * rate(player)));
		List<Integer> away = new ArrayList<>();
		boolean back = false;
		for (int ticks : bugs.away()) {
			if (ticks > step) {
				away.add(ticks - step);
			} else {
				back = true;
			}
		}
		// a wild bug whose time is up does not come home: the one furthest out goes its own way
		if (held > 0 && bugs.wild() > 0 && wild == 0 && away.size() + bugs.strung() > held) {
			away.sort(null);
			away.removeLast();
		}
		Skytow now = new Skytow(held, away, wild, bugs.strung());
		if (!now.equals(bugs)) {
			player.setAttached(Skytow.BUGS, now);
		}
		if (back && held > 0) {
			// heard only by the one whose case it is
			player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
				net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(MistinnSounds.SKYTOW_BACK), SoundSource.PLAYERS,
				player.getX(), player.getY(), player.getZ(), 0.5F, 1.4F + player.getRandom().nextFloat() * 0.2F, player.getRandom().nextLong()));
		}
	}

	/**
	 * A blow landed on a hunter still being towed: the silk snaps. The pull ends where it is, and the bug, torn off with
	 * the line, takes as long again to find its way home. Once the feet are on a wall the line has done its work, and a
	 * blow there snaps nothing. What the line lifted the hunter by is still forgiven on the way down.
	 */
	private static void snap(final ServerPlayer player) {
		Pulled pulled = PULLED.get(player.getUUID());
		int now = player.level().getServer().getTickCount();
		if (pulled == null || now - pulled.at() > pullTicks(player) + RollService.SLACK || WALL.containsKey(player.getUUID())) {
			return;
		}
		PULLED.remove(player.getUUID());
		// the free hand can catch at once
		LAST.remove(player.getUUID());
		player.setAttached(Skytow.BUGS, Skytow.of(player).snapped(BACK_TICKS));
		player.level().playSound(null, player.blockPosition(), MistinnSounds.SKYTOW_SNAP, SoundSource.PLAYERS, 0.9F, 0.9F + player.getRandom().nextFloat() * 0.2F);
		TowAnimPayload anim = new TowAnimPayload(player.getId(), Kind.SNAP.ordinal(), pulled.anchor().x, pulled.anchor().y, pulled.anchor().z);
		for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
			ServerPlayNetworking.send(watcher, anim);
		}
		ServerPlayNetworking.send(player, anim);
	}

	/** Whether the hunter is on the line this tick, going where its bug bit. */
	public static boolean towed(final ServerPlayer player) {
		Pulled pulled = PULLED.get(player.getUUID());
		return pulled != null && player.level().getServer().getTickCount() - pulled.at() <= pullTicks(player);
	}

	/** Where the bug of the line the hunter is on bit; null while they are on none. */
	public static @org.jspecify.annotations.Nullable Vec3 bit(final ServerPlayer player) {
		return towed(player) ? PULLED.get(player.getUUID()).anchor() : null;
	}

	/** Every bug of the hunter's home and every line of theirs down, as if none had been let go. */
	public static void rest(final ServerPlayer player) {
		forget(player);
		SkytowSnares.leave(player);
		player.setAttached(Skytow.BUGS, new Skytow(home(player), List.of(), 0));
		GridService.showCase(player, GridService.get(player));
	}

	/** Test hook: performs a pull or a catch as if the client had sent it, towards {@code at}. */
	public static boolean request(final ServerPlayer player, final Kind kind, final Vec3 at) {
		LAST.remove(player.getUUID());
		return handle(player, new TowPayload(kind.ordinal(), at.x, at.y, at.z));
	}

	/** Test hook: the client began running up a wall, or stopped. */
	public static void wallNow(final ServerPlayer player, final boolean running) {
		handle(player, new WallPayload(running));
	}

	/** Test hook: the case looked for and the clocks brought on now, as the server does every few ticks. */
	public static void keepNow(final ServerPlayer player) {
		keep(player);
	}

	public static void register() {
		ServerPlayerEvents.JOIN.register(SkytowService::forget);
		ServerPlayerEvents.LEAVE.register(SkytowService::forget);
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> forget(player));
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> forget(player));
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			// only a blow knocks a hunter off their feet: something struck them, or a blast; a bleed, a burn or poison does not
			if (entity instanceof ServerPlayer player && !blocked && taken > 0.0F && (source.getEntity() != null || source.is(DamageTypeTags.IS_EXPLOSION))) {
				HURT.put(player.getUUID(), player.level().getServer().getTickCount());
				ServerPlayNetworking.send(player, StruckPayload.INSTANCE);
				snap(player);
			}
		});
		PayloadTypeRegistry.serverboundPlay().register(TowPayload.TYPE, TowPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(WallPayload.TYPE, WallPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(TowAnimPayload.TYPE, TowAnimPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(StruckPayload.TYPE, StruckPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(TowPayload.TYPE, (payload, context) -> handle(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(WallPayload.TYPE, (payload, context) -> handle(context.player(), payload));
	}

	private static void forget(final ServerPlayer player) {
		UUID id = player.getUUID();
		LAST.remove(id);
		HURT.remove(id);
		WALL.remove(id);
		LIFT.remove(id);
		PULLED.remove(id);
	}

	// ── Payloads ──────────────────────────────────────────────────

	/** The client let a bug go: towed towards {@code x, y, z}, or caught in the air ({@link Kind}'s ordinal). */
	public record TowPayload(int kind, double x, double y, double z) implements CustomPacketPayload {
		public static final Type<TowPayload> TYPE = new Type<>(Mistinn.id("skytow"));
		public static final StreamCodec<ByteBuf, TowPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, TowPayload::kind,
			ByteBufCodecs.DOUBLE, TowPayload::x,
			ByteBufCodecs.DOUBLE, TowPayload::y,
			ByteBufCodecs.DOUBLE, TowPayload::z,
			TowPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** The client's feet went onto a wall after a pull, or came off it. */
	public record WallPayload(boolean running) implements CustomPacketPayload {
		public static final Type<WallPayload> TYPE = new Type<>(Mistinn.id("skytow_wall"));
		public static final StreamCodec<ByteBuf, WallPayload> CODEC = ByteBufCodecs.BOOL.map(WallPayload::new, WallPayload::running);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Tells a hunter a blow has just landed on them: for a moment, a bug can catch them in the air. */
	public record StruckPayload() implements CustomPacketPayload {
		public static final StruckPayload INSTANCE = new StruckPayload();
		public static final Type<StruckPayload> TYPE = new Type<>(Mistinn.id("skytow_struck"));
		public static final StreamCodec<ByteBuf, StruckPayload> CODEC = StreamCodec.unit(INSTANCE);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Shows a pull (the bug flying to {@code x, y, z}, the line behind it) or a catch to everyone watching. */
	public record TowAnimPayload(int entity, int kind, double x, double y, double z) implements CustomPacketPayload {
		public static final Type<TowAnimPayload> TYPE = new Type<>(Mistinn.id("skytow_anim"));
		public static final StreamCodec<ByteBuf, TowAnimPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, TowAnimPayload::entity,
			ByteBufCodecs.VAR_INT, TowAnimPayload::kind,
			ByteBufCodecs.DOUBLE, TowAnimPayload::x,
			ByteBufCodecs.DOUBLE, TowAnimPayload::y,
			ByteBufCodecs.DOUBLE, TowAnimPayload::z,
			TowAnimPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
