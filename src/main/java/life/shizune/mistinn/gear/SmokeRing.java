package life.shizune.mistinn.gear;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.cunning.Cunning;
import life.shizune.mistinn.enemy.NoiseService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * 環型煙霧彈: a canister that, where it lands, pours out a wall of smoke in a ring round itself, a few blocks out and
 * higher than a man, and clear in the middle. It rises in a second, stands for most of twenty and thins away. Nothing
 * sees through the wall: a creature outside loses a hunter inside (and the other way about) once it has looked long
 * enough at nothing, the more cunning the longer, and then goes to where it last saw them; a flash through it is
 * dulled. It hides, and that is all: creatures still hear, and walk through it as through air.
 */
public final class SmokeRing {
	/** The wall's inner and outer edge from the canister, and its height. */
	public static final double INNER = 3.0;
	public static final double OUTER = 4.5;
	public static final double HEIGHT = 3.5;
	private static final double BOTTOM = -0.5;
	/** Ticks it takes to rise, how long it stands in all, and the last ticks it thins over. */
	public static final int RISES = 20;
	public static final int LASTS = 400;
	public static final int THINS = 40;
	/** This much smoke between two eyes and they do not see each other. */
	public static final double BLINDS = 1.0;
	/** Ticks a creature keeps after a hunter lost in the smoke: at the start of its learning, and at its height. */
	public static final int FORGETS = 10;
	public static final int REMEMBERS = 80;
	/** How far the canister's hiss carries to creatures listening. */
	public static final double HEARD = 10.0;

	/** A ring standing: where, and the game time it was thrown. */
	public record Ring(ResourceKey<Level> dimension, Vec3 centre, long start) {
		/** How thick the smoke is now, 0 to 1: rising, standing, thinning. */
		public float thickness(final long now) {
			long age = now - this.start;
			if (age < 0 || age >= LASTS) {
				return 0.0F;
			}
			if (age < RISES) {
				return age / (float) RISES;
			}
			return age > LASTS - THINS ? (LASTS - age) / (float) THINS : 1.0F;
		}

		AABB box() {
			return new AABB(this.centre.x - OUTER, this.centre.y + BOTTOM, this.centre.z - OUTER, this.centre.x + OUTER, this.centre.y + HEIGHT,
				this.centre.z + OUTER);
		}

		/** Whether a point is inside the wall. */
		public boolean within(final Vec3 at) {
			double dx = at.x - this.centre.x;
			double dz = at.z - this.centre.z;
			double across = Math.sqrt(dx * dx + dz * dz);
			return across >= INNER && across <= OUTER && at.y >= this.centre.y + BOTTOM && at.y <= this.centre.y + HEIGHT;
		}

		private RingPayload payload() {
			return new RingPayload(this.centre.x, this.centre.y, this.centre.z, this.start);
		}

		/** The first fraction of a sweep that touches the wall. */
		private double contact(final Vec3 from, final Vec3 sweep) {
			double floor = this.centre.y + BOTTOM;
			double ceiling = this.centre.y + HEIGHT;
			double first = 0.0;
			double last = 1.0;
			if (sweep.y != 0.0) {
				double floorCrossing = (floor - from.y) / sweep.y;
				double ceilingCrossing = (ceiling - from.y) / sweep.y;
				first = Math.max(first, Math.min(floorCrossing, ceilingCrossing));
				last = Math.min(last, Math.max(floorCrossing, ceilingCrossing));
				if (first > last) {
					return Double.POSITIVE_INFINITY;
				}
			} else if (from.y < floor || from.y > ceiling) {
				return Double.POSITIVE_INFINITY;
			}

			// the first point at smoke height may already lie between the two edges
			double dx = from.x - this.centre.x + sweep.x * first;
			double dz = from.z - this.centre.z + sweep.z * first;
			double radiusSquared = dx * dx + dz * dz;
			if (radiusSquared >= INNER * INNER && radiusSquared <= OUTER * OUTER) {
				return first;
			}
			double horizontalSquared = sweep.horizontalDistanceSqr();
			if (horizontalSquared == 0.0) {
				return Double.POSITIVE_INFINITY;
			}
			// a sweep in the hollow leaves the inner circle, while one outside enters the outer circle
			boolean hollow = radiusSquared < INNER * INNER;
			double edge = hollow ? INNER : OUTER;
			double along = dx * sweep.x + dz * sweep.z;
			double discriminant = along * along - horizontalSquared * (radiusSquared - edge * edge);
			if (discriminant < 0.0) {
				return Double.POSITIVE_INFINITY;
			}
			double root = Math.sqrt(discriminant);
			double contact = (-along + (hollow ? root : -root)) / horizontalSquared;
			return contact >= 0.0 && contact <= last - first ? first + contact : Double.POSITIVE_INFINITY;
		}
	}

	private static final List<Ring> RINGS = new ArrayList<>();
	/** For each creature whose hunter is lost in smoke, since when, and where it last saw them. */
	private static final Map<Mob, Long> LOST = new WeakHashMap<>();
	private static final Map<Mob, Vec3> LAST_SEEN = new WeakHashMap<>();

	private SmokeRing() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(RingPayload.TYPE, RingPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DispersePayload.TYPE, DispersePayload.CODEC);
		ServerTickEvents.END_LEVEL_TICK.register(SmokeRing::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> forgetAll());
		// whoever comes while one stands sees it too
		net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.JOIN.register(SmokeRing::show);
		net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((before, after, alive) -> show(after));
		net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> show(player));
	}

	private static void show(final ServerPlayer player) {
		for (Ring ring : RINGS) {
			if (ring.dimension().equals(player.level().dimension())) {
				ServerPlayNetworking.send(player, ring.payload());
			}
		}
	}

	/** The canister came down at {@code at}: the hiss, and the wall begins to rise. */
	public static void start(final ServerLevel level, final Vec3 at) {
		Ring ring = new Ring(level.dimension(), at, level.getGameTime());
		RINGS.add(ring);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.4F, 0.6F);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 0.5F);
		NoiseService.hear(level, at, HEARD);
		RingPayload payload = ring.payload();
		for (ServerPlayer player : level.players()) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	/** Whether a sweep from {@code from} to {@code toward} can reach a standing wall within {@code reach}. */
	public static boolean canDisperse(final ServerLevel level, final Vec3 from, final Vec3 toward, final double reach) {
		return nearestReachable(level, from, toward, reach) != null;
	}

	/** A sweep disperses the first wall it reaches along the bounded path. */
	public static boolean disperse(final ServerLevel level, final Vec3 from, final Vec3 toward, final double reach) {
		Ring ring = nearestReachable(level, from, toward, reach);
		if (ring == null) {
			return false;
		}
		RINGS.remove(ring);
		DispersePayload payload = new DispersePayload(ring.payload());
		for (ServerPlayer player : level.players()) {
			if (ServerPlayNetworking.canSend(player, DispersePayload.TYPE)) {
				ServerPlayNetworking.send(player, payload);
			}
		}
		return true;
	}

	private static Ring nearestReachable(final ServerLevel level, final Vec3 from, final Vec3 toward, final double reach) {
		if (RINGS.isEmpty() || !(reach > 0.0)) {
			return null;
		}
		Vec3 sweep = toward.subtract(from);
		double distance = sweep.length();
		if (distance == 0.0 || !Double.isFinite(distance)) {
			return null;
		}
		if (distance > reach) {
			sweep = sweep.scale(reach / distance);
		}
		Ring nearest = null;
		double closest = Double.POSITIVE_INFINITY;
		long now = level.getGameTime();
		for (Ring ring : RINGS) {
			if (!ring.dimension().equals(level.dimension()) || ring.thickness(now) <= 0.0F) {
				continue;
			}
			double contact = ring.contact(from, sweep);
			if (contact < closest) {
				nearest = ring;
				closest = contact;
			}
		}
		if (nearest == null) {
			return null;
		}
		BlockHitResult block = level.clip(new ClipContext(from, from.add(sweep), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
		return block.getType() == HitResult.Type.MISS || from.distanceToSqr(block.getLocation()) > sweep.scale(closest).lengthSqr() ? nearest : null;
	}

	/** How many blocks of smoke lie between two points in this level now, thickness counted in. */
	public static double between(final Level level, final Vec3 from, final Vec3 to) {
		if (RINGS.isEmpty() || level.isClientSide()) {
			return 0.0;
		}
		long now = level.getGameTime();
		AABB span = new AABB(from, to);
		double smoke = 0.0;
		for (Ring ring : RINGS) {
			if (!ring.dimension().equals(level.dimension()) || !ring.box().intersects(span)) {
				continue;
			}
			float thick = ring.thickness(now);
			if (thick <= 0.0F) {
				continue;
			}
			double length = from.distanceTo(to);
			int steps = Math.max(1, (int) Math.ceil(length / 0.25));
			int inside = 0;
			for (int i = 0; i <= steps; i++) {
				if (ring.within(from.lerp(to, i / (double) steps))) {
					inside++;
				}
			}
			smoke += inside * (length / steps) * thick;
		}
		return smoke;
	}

	/** Whether the smoke stands between two points, too thick to see through. */
	public static boolean hides(final Level level, final Vec3 from, final Vec3 to) {
		return between(level, from, to) >= BLINDS;
	}

	/** Ticks a creature of this cunning keeps hunting a hunter it has lost in the smoke. */
	public static int memory(final float cunning) {
		return Math.round(Mth.lerp(cunning, FORGETS, REMEMBERS));
	}

	private static void tick(final ServerLevel level) {
		long now = level.getGameTime();
		RINGS.removeIf(ring -> ring.dimension().equals(level.dimension()) && now - ring.start() >= LASTS);
		if (RINGS.isEmpty()) {
			LOST.clear();
			LAST_SEEN.clear();
			return;
		}
		if (now % 5 != 0) {
			return;
		}
		for (ServerPlayer hunter : level.players()) {
			int memory = memory(Cunning.level(hunter));
			for (Mob mob : level.getEntitiesOfClass(Mob.class, hunter.getBoundingBox().inflate(32.0), m -> m.getTarget() == hunter && m.isAlive())) {
				if (!hides(level, mob.getEyePosition(), hunter.getEyePosition())) {
					LOST.remove(mob);
					LAST_SEEN.put(mob, hunter.position());
					continue;
				}
				long since = LOST.computeIfAbsent(mob, key -> now);
				if (now - since >= memory) {
					// lost: it lets the hunter go
					mob.setTarget(null);
				}
			}
		}
		// a creature that has let its hunter go (by its own reckoning or the smoke's) goes to look where it last saw
		// them, if it has learnt to; one that has not just stands
		Iterator<Map.Entry<Mob, Vec3>> it = LAST_SEEN.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<Mob, Vec3> entry = it.next();
			Mob mob = entry.getKey();
			if (mob.level() != level || mob.getTarget() != null) {
				continue;
			}
			it.remove();
			LOST.remove(mob);
			if (!mob.isAlive()) {
				continue;
			}
			Vec3 last = entry.getValue();
			if (memory(Cunning.level(level)) > FORGETS) {
				mob.getNavigation().moveTo(last.x, last.y, last.z, 1.0);
			} else {
				mob.getNavigation().stop();
			}
		}
	}

	/** How many rings stand, in every level (for tests). */
	public static int standing() {
		return RINGS.size();
	}

	/** Test hook: a ring already risen at {@code at}, without the hiss. */
	public static void risen(final ServerLevel level, final Vec3 at) {
		RINGS.add(new Ring(level.dimension(), at, level.getGameTime() - RISES));
	}

	/** Test hook. */
	public static void forgetAll() {
		RINGS.clear();
		LOST.clear();
		LAST_SEEN.clear();
	}

	/** A ring was thrown: where, and when, for the client to draw its smoke. */
	public record RingPayload(double x, double y, double z, long start) implements CustomPacketPayload {
		public static final Type<RingPayload> TYPE = new Type<>(Mistinn.id("smoke_ring"));
		public static final StreamCodec<ByteBuf, RingPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.DOUBLE, RingPayload::x,
			ByteBufCodecs.DOUBLE, RingPayload::y,
			ByteBufCodecs.DOUBLE, RingPayload::z,
			ByteBufCodecs.VAR_LONG, RingPayload::start,
			RingPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** The smoke of one ring was swept away. */
	public record DispersePayload(RingPayload ring) implements CustomPacketPayload {
		public static final Type<DispersePayload> TYPE = new Type<>(Mistinn.id("smoke_dispersed"));
		public static final StreamCodec<ByteBuf, DispersePayload> CODEC = StreamCodec.composite(RingPayload.CODEC, DispersePayload::ring, DispersePayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
