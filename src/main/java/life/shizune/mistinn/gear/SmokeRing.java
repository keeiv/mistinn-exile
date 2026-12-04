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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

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
			return new AABB(this.centre.x - OUTER, this.centre.y - 0.5, this.centre.z - OUTER, this.centre.x + OUTER, this.centre.y + HEIGHT,
				this.centre.z + OUTER);
		}

		/** Whether a point is inside the wall. */
		public boolean within(final Vec3 at) {
			double dx = at.x - this.centre.x;
			double dz = at.z - this.centre.z;
			double across = Math.sqrt(dx * dx + dz * dz);
			return across >= INNER && across <= OUTER && at.y >= this.centre.y - 0.5 && at.y <= this.centre.y + HEIGHT;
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
		ServerTickEvents.END_LEVEL_TICK.register(SmokeRing::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> forgetAll());
	}

	/** The canister came down at {@code at}: the hiss, and the wall begins to rise. */
	public static void start(final ServerLevel level, final Vec3 at) {
		Ring ring = new Ring(level.dimension(), at, level.getGameTime());
		RINGS.add(ring);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.4F, 0.6F);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 0.5F);
		NoiseService.hear(level, at, HEARD);
		RingPayload payload = new RingPayload(at.x, at.y, at.z, ring.start());
		for (ServerPlayer player : level.players()) {
			if (player.position().distanceToSqr(at) < 160.0 * 160.0) {
				ServerPlayNetworking.send(player, payload);
			}
		}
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
		int memory = memory(Cunning.level(level));
		for (ServerPlayer hunter : level.players()) {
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
			if (memory > FORGETS) {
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
}
