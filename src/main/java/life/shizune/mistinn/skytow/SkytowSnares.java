package life.shizune.mistinn.skytow;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.BeastTrips;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 絆絲: two bugs strung low, a silk line at knee height from where the hunter stands to a point on the ground they look
 * at. A great beast that runs through it goes down: a hunted beast staggers dazed, as if it had run into a wall; the
 * other great beasts stagger the same way. One walking or chasing steps over it: only a charge is thrown. The line holds
 * for ten seconds or until it trips something, and the two bugs hold it all that while; when it comes down they let go
 * and are home in half the usual time, being near. A beast that has gone down over a line watches its feet for half a
 * minute after, so lines strung one after another cannot keep it down.
 */
public final class SkytowSnares {
	/** Bugs a line takes, one at each end. */
	public static final int BUGS = 2;
	/** Ticks a line holds if nothing runs into it. */
	public static final int SNARE_TICKS = 200;
	/** Ticks the two bugs take to come home once the line comes down: half the usual, for they are near. */
	public static final int HOME_TICKS = SkytowService.BACK_TICKS / 2;
	/** Ticks a beast that went down over a line will not be caught by another. */
	public static final int GRACE_TICKS = 30 * 20;
	/** How high above the ground the line runs. */
	public static final double KNEE = 0.5;
	/** The shortest line worth stringing, and the longest a pair of bugs can hold. */
	public static final double SHORTEST = 2.0;
	public static final double LONGEST = 12.0;
	/**
	 * How far a beast must move in a tick to be thrown by the line rather than step over it. Every charge and roll runs at
	 * 0.6 or more (the slowest rush of the smallest beast); the fastest chase on foot comes to about a quarter.
	 */
	public static final double TRIP_SPEED = 0.45;
	/** How far away a line is still shown. */
	private static final double SHOWN = 96.0;

	/** The two ends after any stone in the line's way has stopped it. */
	public record Span(Vec3 a, Vec3 b) {
	}

	/** Only the watchers change while a line is up. */
	private record Snare(int id, UUID owner, ResourceKey<Level> level, Span span, AABB bounds, Vec3 middle, int until, Set<UUID> watchers) {
	}

	private static final List<Snare> SNARES = new ArrayList<>();
	/** Beasts that went down over a line, and the server tick they did. */
	private static final Map<UUID, Integer> TRIPPED = new HashMap<>();
	private static int next;

	private SkytowSnares() {
	}

	/** How far the line can run at knee height. Both the hunter looking and the server stringing it ask here. */
	public static @Nullable Span span(final Player player, final Vec3 to) {
		if (!Double.isFinite(to.x) || !Double.isFinite(to.y) || !Double.isFinite(to.z) || player.getEyePosition().distanceToSqr(to) > SkytowService.REACH_SQR) {
			return null;
		}
		double knee = player.getY() + KNEE;
		Vec3 a = new Vec3(player.getX(), knee, player.getZ());
		Vec3 b = new Vec3(to.x, knee, to.z);
		// the line stops at the first thing in its way
		BlockHitResult hit = player.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (hit.getType() != HitResult.Type.MISS) {
			b = hit.getLocation();
		}
		double length = b.distanceToSqr(a);
		return length < SHORTEST * SHORTEST || length > LONGEST * LONGEST ? null : new Span(a, b);
	}

	/** Strings a line from the hunter's knees toward {@code to}; false when it may not be. */
	public static boolean string(final ServerPlayer player, final Vec3 to) {
		if (Skytow.of(player).ready() < BUGS || !SkytowService.canCast(player)) {
			return false;
		}
		Span span = span(player, to);
		if (span == null) {
			return false;
		}
		life.shizune.mistinn.body.Hands.take(player);
		player.setAttached(Skytow.BUGS, Skytow.of(player).string(BUGS));
		life.shizune.mistinn.enemy.NoiseService.emit(player, life.shizune.mistinn.enemy.NoiseService.Noise.ROLL);
		player.level().playSound(null, player.blockPosition(), MistinnSounds.SKYTOW_CAST, SoundSource.PLAYERS, 0.7F, 0.8F);
		Snare snare = new Snare(next++, player.getUUID(), player.level().dimension(), span, new AABB(span.a(), span.b()).inflate(0.5),
			span.a().lerp(span.b(), 0.5), player.level().getServer().getTickCount() + SNARE_TICKS, new HashSet<>());
		SNARES.add(snare);
		show(player.level(), snare, SNARE_TICKS);
		life.shizune.mistinn.training.TrainingService.snared(player, span.b());
		return true;
	}

	/** Whether this beast went down over a line a short while ago, and is watching its feet. */
	public static boolean wary(final GreatBeast beast) {
		Integer at = TRIPPED.get(beast.getUUID());
		return at != null && beast.level() instanceof ServerLevel level && level.getServer().getTickCount() - at <= GRACE_TICKS;
	}

	/** Lines still strung, for the tests. */
	public static int count() {
		return SNARES.size();
	}

	public static void tick(final MinecraftServer server) {
		int now = server.getTickCount();
		if (!TRIPPED.isEmpty() && now % 20 == 0) {
			TRIPPED.values().removeIf(at -> now - at > GRACE_TICKS);
		}
		if (SNARES.isEmpty()) {
			return;
		}
		SNARES.removeIf(snare -> {
			ServerLevel level = server.getLevel(snare.level());
			int left = snare.until() - now;
			if (level == null || left <= 0) {
				down(server, level, snare);
				return true;
			}
			GreatBeast caught = caught(level, snare);
			if (caught != null) {
				BeastTrips.trip(caught, level);
				TRIPPED.put(caught.getUUID(), now);
				level.playSound(null, caught.blockPosition(), MistinnSounds.SKYTOW_SNAP, SoundSource.PLAYERS, 1.0F, 0.7F);
				down(server, level, snare);
				return true;
			}
			if (now % 5 == 0) {
				show(level, snare, left);
			}
			return false;
		});
	}

	/** The line comes down: everyone near stops seeing it, and its two bugs let go and start home. */
	private static void down(final MinecraftServer server, final @Nullable ServerLevel level, final Snare snare) {
		if (level != null) {
			show(level, snare, 0);
		}
		ServerPlayer owner = server.getPlayerList().getPlayer(snare.owner());
		if (owner != null) {
			owner.setAttached(Skytow.BUGS, Skytow.of(owner).unstring(BUGS, HOME_TICKS));
		}
	}

	/** A great beast running through the line this tick, or null. */
	private static @Nullable GreatBeast caught(final ServerLevel level, final Snare snare) {
		Span span = snare.span();
		for (GreatBeast beast : level.getEntitiesOfClass(GreatBeast.class, snare.bounds())) {
			double x = beast.getX() - beast.xo;
			double z = beast.getZ() - beast.zo;
			AABB body = beast.getBoundingBox();
			if (beast.isAlive() && x * x + z * z > TRIP_SPEED * TRIP_SPEED && !BeastTrips.tripped(beast) && !wary(beast)
				&& (body.clip(span.a(), span.b()).isPresent() || body.contains(span.a()) || body.contains(span.b()))) {
				return beast;
			}
		}
		return null;
	}

	/** A hunter coming within sight is told just the time left, once, until either they or the line are gone. */
	private static void show(final ServerLevel level, final Snare snare, final int ticks) {
		for (ServerPlayer player : level.players()) {
			boolean near = ticks > 0 && player.distanceToSqr(snare.middle()) < SHOWN * SHOWN;
			if (near ? snare.watchers().add(player.getUUID()) : snare.watchers().remove(player.getUUID())) {
				ServerPlayNetworking.send(player, new SnarePayload(snare.id(), snare.span().a(), snare.span().b(), near ? ticks : 0));
			}
		}
	}

	/** Whether a body going from one place to another would run into a line strung low. */
	public static boolean across(final ServerLevel level, final AABB body, final Vec3 by) {
		for (Snare snare : SNARES) {
			if (snare.level() == level.dimension() && meets(snare.span(), body, by)) {
				return true;
			}
		}
		return false;
	}

	/** Brings down the first line a body going this way runs into; whether there was one. */
	public static boolean run(final ServerLevel level, final AABB body, final Vec3 by) {
		return SNARES.removeIf(snare -> {
			if (snare.level() != level.dimension() || !meets(snare.span(), body, by)) {
				return false;
			}
			level.playSound(null, snare.middle().x, snare.middle().y, snare.middle().z, MistinnSounds.SKYTOW_SNAP, SoundSource.PLAYERS, 1.0F, 0.7F);
			down(level.getServer(), level, snare);
			return true;
		});
	}

	private static boolean meets(final Span span, final AABB body, final Vec3 by) {
		int steps = Math.max(1, (int) Math.ceil(by.length() / 0.4));
		for (int i = 1; i <= steps; i++) {
			AABB there = body.move(by.scale((double) i / steps));
			if (there.contains(span.a()) || there.contains(span.b()) || there.clip(span.a(), span.b()).isPresent()) {
				return true;
			}
		}
		return false;
	}

	/** The hunter's own lines come down, and they see no one else's. */
	static void leave(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		SNARES.removeIf(snare -> {
			snare.watchers().remove(player.getUUID());
			if (snare.owner().equals(player.getUUID())) {
				down(server, server.getLevel(snare.level()), snare);
				return true;
			}
			return false;
		});
	}

	public static void register() {
		ServerPlayerEvents.LEAVE.register(SkytowSnares::leave);
		ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> leave(player));
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> leave(player));
		PayloadTypeRegistry.serverboundPlay().register(StringPayload.TYPE, StringPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SnarePayload.TYPE, SnarePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(StringPayload.TYPE, (payload, context) -> string(context.player(), payload.to()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			SNARES.clear();
			TRIPPED.clear();
		});
	}

	/** The client asks for a line from the hunter's knees toward {@code to}. */
	public record StringPayload(Vec3 to) implements CustomPacketPayload {
		public static final Type<StringPayload> TYPE = new Type<>(Mistinn.id("skytow_string"));
		public static final StreamCodec<ByteBuf, StringPayload> CODEC = StreamCodec.composite(Vec3.STREAM_CODEC, StringPayload::to, StringPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A line strung from {@code a} to {@code b} for {@code ticks} more, or gone when {@code ticks} is 0. */
	public record SnarePayload(int id, Vec3 a, Vec3 b, int ticks) implements CustomPacketPayload {
		public static final Type<SnarePayload> TYPE = new Type<>(Mistinn.id("skytow_snare"));
		public static final StreamCodec<ByteBuf, SnarePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SnarePayload::id,
			Vec3.STREAM_CODEC, SnarePayload::a,
			Vec3.STREAM_CODEC, SnarePayload::b,
			ByteBufCodecs.VAR_INT, SnarePayload::ticks,
			SnarePayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
