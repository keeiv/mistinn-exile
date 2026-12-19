package life.shizune.mistinn.skytow;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.BeastTrips;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.registry.MistinnSounds;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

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

	private record Snare(int id, java.util.UUID owner, ResourceKey<Level> level, Vec3 a, Vec3 b, int left) {
	}

	private static final List<Snare> SNARES = new ArrayList<>();
	/** Beasts that went down over a line, and the game time they did. */
	private static final java.util.Map<java.util.UUID, Long> TRIPPED = new java.util.HashMap<>();
	private static int next;

	private SkytowSnares() {
	}

	/** Strings a line from the hunter's knees toward {@code to}; false when it may not be. */
	public static boolean string(final ServerPlayer player, final Vec3 to) {
		if (!Double.isFinite(to.x) || !Double.isFinite(to.y) || !Double.isFinite(to.z) || !SkytowService.free(player) || !SkytowService.handFree(player)
			|| Skytow.of(player).ready() < BUGS || player.getEyePosition().distanceToSqr(to) > SkytowService.REACH_SQR) {
			return false;
		}
		double knee = player.getY() + KNEE;
		Vec3 a = new Vec3(player.getX(), knee, player.getZ());
		Vec3 b = new Vec3(to.x, knee, to.z);
		// the line stops at the first thing in its way
		BlockHitResult hit = player.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (hit.getType() != HitResult.Type.MISS) {
			b = hit.getLocation();
		}
		double length = b.subtract(a).horizontalDistance();
		if (length < SHORTEST || length > LONGEST) {
			return false;
		}
		player.setAttached(Skytow.BUGS, Skytow.of(player).string(BUGS));
		life.shizune.mistinn.enemy.NoiseService.emit(player, life.shizune.mistinn.enemy.NoiseService.Noise.ROLL);
		player.level().playSound(null, player.blockPosition(), MistinnSounds.SKYTOW_CAST, SoundSource.PLAYERS, 0.7F, 0.8F);
		Snare snare = new Snare(next++, player.getUUID(), player.level().dimension(), a, b, SNARE_TICKS);
		SNARES.add(snare);
		show(player.level(), snare, SNARE_TICKS);
		return true;
	}

	/** Whether this beast went down over a line a short while ago, and is watching its feet. */
	public static boolean wary(final GreatBeast beast) {
		Long at = TRIPPED.get(beast.getUUID());
		return at != null && beast.level().getGameTime() - at <= GRACE_TICKS;
	}

	/** Lines still strung, for the tests. */
	public static int count() {
		return SNARES.size();
	}

	public static void tick(final MinecraftServer server) {
		if (SNARES.isEmpty()) {
			return;
		}
		List<Snare> kept = new ArrayList<>();
		for (Snare snare : SNARES) {
			ServerLevel level = server.getLevel(snare.level());
			if (level == null || snare.left() <= 0) {
				down(server, level, snare);
				continue;
			}
			GreatBeast caught = caught(level, snare);
			if (caught != null) {
				BeastTrips.trip(caught, level);
				TRIPPED.put(caught.getUUID(), level.getGameTime());
				level.playSound(null, caught.blockPosition(), MistinnSounds.SKYTOW_SNAP, SoundSource.PLAYERS, 1.0F, 0.7F);
				down(server, level, snare);
				continue;
			}
			kept.add(new Snare(snare.id(), snare.owner(), snare.level(), snare.a(), snare.b(), snare.left() - 1));
		}
		SNARES.clear();
		SNARES.addAll(kept);
	}

	/** The line comes down: everyone near stops seeing it, and its two bugs let go and start home. */
	private static void down(final MinecraftServer server, final @org.jspecify.annotations.Nullable ServerLevel level, final Snare snare) {
		if (level != null) {
			show(level, snare, 0);
		}
		ServerPlayer owner = server.getPlayerList().getPlayer(snare.owner());
		if (owner != null) {
			owner.setAttached(Skytow.BUGS, Skytow.of(owner).unstring(BUGS, HOME_TICKS));
		}
	}

	/** A great beast running through the line this tick, or null. */
	private static GreatBeast caught(final ServerLevel level, final Snare snare) {
		long now = level.getGameTime();
		TRIPPED.values().removeIf(at -> now - at > GRACE_TICKS);
		for (GreatBeast beast : level.getEntitiesOfClass(GreatBeast.class, new AABB(snare.a(), snare.b()).inflate(0.5))) {
			double speed = Math.hypot(beast.getX() - beast.xo, beast.getZ() - beast.zo);
			AABB body = beast.getBoundingBox();
			if (beast.isAlive() && speed > TRIP_SPEED && !BeastTrips.tripped(beast) && !TRIPPED.containsKey(beast.getUUID())
				&& (body.clip(snare.a(), snare.b()).isPresent() || body.contains(snare.a()) || body.contains(snare.b()))) {
				return beast;
			}
		}
		return null;
	}

	/** Tells everyone near that a line is strung for {@code ticks}, or (at 0) that it is gone. */
	private static void show(final ServerLevel level, final Snare snare, final int ticks) {
		SnarePayload payload = new SnarePayload(snare.id(), snare.a(), snare.b(), ticks);
		Vec3 middle = snare.a().lerp(snare.b(), 0.5);
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(middle) < SHOWN * SHOWN) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}

	public static void register() {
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
