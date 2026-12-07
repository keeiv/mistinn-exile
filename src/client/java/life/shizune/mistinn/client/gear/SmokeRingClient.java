package life.shizune.mistinn.client.gear;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import life.shizune.mistinn.gear.SmokeRing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * The smoke of a ring as seen: billows that roll outward from the canister while the wall rises, then a steady
 * pouring along the ring that keeps it standing, which stops early enough that the last of it drifts away as the
 * wall stops hiding anything. The server decides what is hidden; this only draws it.
 */
public final class SmokeRingClient {
	/** A billow lives about this long, so the pouring stops this long before the wall is gone. */
	private static final int BILLOW = 100;
	/** Billows a tick while the wall rises, and while it stands. */
	private static final int RISING = 14;
	private static final int STANDING = 7;

	/** A ring and the particles belonging to its wall. */
	private record Ring(ClientLevel level, Vec3 centre, long start, List<Particle> particles) {
		private void track(final Particle particle) {
			if (particle != null) {
				this.particles.add(particle);
			}
		}
	}

	private static final List<Ring> RINGS = new ArrayList<>();

	private SmokeRingClient() {
	}

	/** A ring was thrown within sight. */
	public static void received(final SmokeRing.RingPayload payload, final ClientLevel level) {
		if (level != null) {
			RINGS.add(new Ring(level, new Vec3(payload.x(), payload.y(), payload.z()), payload.start(), new ArrayList<>()));
		}
	}

	/** Stop the pouring and clear the billows belonging to the ring the sweep reached. */
	public static void dispersed(final SmokeRing.DispersePayload payload, final ClientLevel level) {
		SmokeRing.RingPayload swept = payload.ring();
		Vec3 centre = new Vec3(swept.x(), swept.y(), swept.z());
		Iterator<Ring> rings = RINGS.iterator();
		while (rings.hasNext()) {
			Ring ring = rings.next();
			if (ring.level() == level && ring.start() == swept.start() && ring.centre().equals(centre)) {
				ring.particles().forEach(Particle::remove);
				rings.remove();
				return;
			}
		}
	}

	public static void tick(final Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.isPaused()) {
			return;
		}
		long now = level.getGameTime();
		RINGS.removeIf(ring -> ring.level() != level || now - ring.start() >= SmokeRing.LASTS || now < ring.start() - 40);
		RandomSource random = level.getRandom();
		for (Ring ring : RINGS) {
			ring.particles().removeIf(particle -> !particle.isAlive());
			long age = now - ring.start();
			if (age < SmokeRing.RISES) {
				// the first gush, rolling outward from the canister to where the wall will stand
				float out = (age + 1) / (float) SmokeRing.RISES;
				for (int i = 0; i < RISING; i++) {
					billow(mc, random, ring, Mth.lerp(out, 0.5, SmokeRing.INNER + random.nextDouble() * (SmokeRing.OUTER - SmokeRing.INNER)),
						out * 0.06);
				}
			} else if (age < SmokeRing.LASTS - BILLOW) {
				for (int i = 0; i < STANDING; i++) {
					billow(mc, random, ring, SmokeRing.INNER + random.nextDouble() * (SmokeRing.OUTER - SmokeRing.INNER), 0.0);
				}
			}
			if (age < SmokeRing.LASTS - BILLOW && random.nextInt(3) == 0) {
				hiss(mc, random, ring);
			}
		}
	}

	private static void billow(final Minecraft mc, final RandomSource random, final Ring ring, final double across, final double outward) {
		Vec3 centre = ring.centre();
		double angle = random.nextDouble() * Mth.TWO_PI;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		double y = centre.y + random.nextDouble() * (SmokeRing.HEIGHT - 1.0);
		ring.track(mc.particleEngine.createParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, centre.x + cos * across, y, centre.z + sin * across,
			cos * outward + (random.nextDouble() - 0.5) * 0.01, 0.004 + random.nextDouble() * 0.006, sin * outward + (random.nextDouble() - 0.5) * 0.01));
	}

	private static void hiss(final Minecraft mc, final RandomSource random, final Ring ring) {
		Vec3 at = ring.centre();
		double y = at.y + 0.2;
		ParticleStatus status = mc.options.particles().get();
		// the canister's thin hiss follows the ordinary smoke particle limit
		if (status != ParticleStatus.MINIMAL && (status != ParticleStatus.DECREASED || random.nextInt(3) != 0)
			&& mc.gameRenderer.mainCamera().position().distanceToSqr(at.x, y, at.z) <= 32.0 * 32.0) {
			ring.track(mc.particleEngine.createParticle(ParticleTypes.SMOKE, at.x, y, at.z, 0.0, 0.04, 0.0));
		}
	}

	/** Leaving a world. */
	public static void forgetAll() {
		for (Ring ring : RINGS) {
			ring.particles().forEach(Particle::remove);
		}
		RINGS.clear();
	}

	/** How many rings are being drawn (for tests). */
	public static int drawing() {
		return RINGS.size();
	}
}
