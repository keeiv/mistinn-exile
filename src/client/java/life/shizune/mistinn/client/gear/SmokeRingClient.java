package life.shizune.mistinn.client.gear;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.gear.SmokeRing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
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

	private record Ring(Vec3 centre, long start) {
	}

	private static final List<Ring> RINGS = new ArrayList<>();

	private SmokeRingClient() {
	}

	/** A ring was thrown within sight. */
	public static void received(final SmokeRing.RingPayload payload) {
		RINGS.add(new Ring(new Vec3(payload.x(), payload.y(), payload.z()), payload.start()));
	}

	public static void tick(final Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.isPaused()) {
			return;
		}
		long now = level.getGameTime();
		RINGS.removeIf(ring -> now - ring.start() >= SmokeRing.LASTS || now < ring.start() - 40);
		RandomSource random = level.getRandom();
		for (Ring ring : RINGS) {
			long age = now - ring.start();
			if (age < SmokeRing.RISES) {
				// the first gush, rolling outward from the canister to where the wall will stand
				float out = (age + 1) / (float) SmokeRing.RISES;
				for (int i = 0; i < RISING; i++) {
					billow(level, random, ring.centre(), Mth.lerp(out, 0.5, SmokeRing.INNER + random.nextDouble() * (SmokeRing.OUTER - SmokeRing.INNER)),
						out * 0.06);
				}
			} else if (age < SmokeRing.LASTS - BILLOW) {
				for (int i = 0; i < STANDING; i++) {
					billow(level, random, ring.centre(), SmokeRing.INNER + random.nextDouble() * (SmokeRing.OUTER - SmokeRing.INNER), 0.0);
				}
			}
			if (age < SmokeRing.LASTS - BILLOW && random.nextInt(3) == 0) {
				// the canister's own thin hiss
				level.addParticle(ParticleTypes.SMOKE, ring.centre().x, ring.centre().y + 0.2, ring.centre().z, 0.0, 0.04, 0.0);
			}
		}
	}

	private static void billow(final ClientLevel level, final RandomSource random, final Vec3 centre, final double across, final double outward) {
		double angle = random.nextDouble() * Mth.TWO_PI;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		double y = centre.y + random.nextDouble() * (SmokeRing.HEIGHT - 1.0);
		level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, centre.x + cos * across, y, centre.z + sin * across,
			cos * outward + (random.nextDouble() - 0.5) * 0.01, 0.004 + random.nextDouble() * 0.006, sin * outward + (random.nextDouble() - 0.5) * 0.01);
	}

	/** Leaving a world. */
	public static void forgetAll() {
		RINGS.clear();
	}

	/** How many rings are being drawn (for tests). */
	public static int drawing() {
		return RINGS.size();
	}
}
