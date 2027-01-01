package life.shizune.mistinn.wild;

import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 風向: which way the wind blows, and how hard. It is worked out from the world's own time and weather alone, so that the
 * world and everyone in it agree on it with nothing sent: it wanders round over a day or two, backs and veers a little
 * by the minute, rises in rain and more in a storm. Whatever goes by the wind goes by this one.
 */
public final class Airs {
	/** How fast it blows of a quiet day, in blocks a tick, and how much a gust adds at most. */
	private static final float STEADY = 0.07F;
	private static final float GUST = 0.05F;
	private static final float RAIN = 0.06F;
	private static final float STORM = 0.11F;

	private Airs() {
	}

	/** The way it blows, in radians: along (cos, sin) of this in x and z. */
	public static float way(final long time, final float partial) {
		double t = time % 1920000L + (double) partial;
		return (float) (t / 96000.0 * Mth.TWO_PI * 1.7 + 1.9 * Math.sin(t / 9100.0 + 1.3) + 0.7 * Math.sin(t / 2300.0) + 0.16 * Math.sin(t / 190.0) + 0.07 * Math.sin(t / 47.0));
	}

	/** How hard it blows, in blocks a tick, with so much rain and thunder in it (0 to 1). */
	public static float force(final long time, final float partial, final float rain, final float thunder) {
		double t = time % 1920000L + (double) partial;
		double swell = 0.5 + 0.5 * Math.sin(t / 97.0) * Math.sin(t / 31.0 + 0.7);
		double hour = 0.75 + 0.25 * Math.sin(t / 5200.0 + 0.4);
		return (float) (STEADY * hour + GUST * swell * (0.6 + rain * 0.6) + RAIN * rain + STORM * thunder);
	}

	/** The wind over this world now: the way it blows, as long as it is hard. There is none where there is no sky. */
	public static Vec3 over(final Level level, final float partial) {
		if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) {
			return Vec3.ZERO;
		}
		float way = way(level.getGameTime(), partial);
		float force = force(level.getGameTime(), partial, level.getRainLevel(partial), level.getThunderLevel(partial));
		return new Vec3(Mth.cos(way) * force, 0.0, Mth.sin(way) * force);
	}

	public static Vec3 over(final Level level) {
		return over(level, 1.0F);
	}

	/** How far {@code to} lies down the wind from {@code from}: 1 straight down it, -1 straight up it. */
	public static double down(final Level level, final Vec3 from, final Vec3 to) {
		Vec3 wind = over(level);
		Vec3 off = new Vec3(to.x - from.x, 0.0, to.z - from.z);
		return wind.lengthSqr() < 1.0E-6 || off.lengthSqr() < 1.0E-6 ? 0.0 : off.normalize().dot(wind.normalize());
	}
}
