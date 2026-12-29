package life.shizune.mistinn.dragon;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Where its lamps hang about it: the bone each thread is made fast to, and the place the lamp drifts about at the end of it. */
public final class DragonLines {
	private final WhiteDragon dragon;
	private int @Nullable [] ties;

	DragonLines(final WhiteDragon dragon) {
		this.dragon = dragon;
	}

	/** Where a lamp's thread is made fast. */
	Vec3 tied(final DragonLamp lamp) {
		if (this.ties == null) {
			this.ties = new int[DragonLamp.COUNT];
			for (DragonLamp each : DragonLamp.values()) {
				this.ties[each.ordinal()] = this.dragon.body().pose.bones.find(each.bone);
			}
		}
		return this.dragon.where(this.ties[lamp.ordinal()], lamp.tied);
	}

	/** Where a lamp would hang if nothing moved it. */
	public Vec3 home(final DragonLamp lamp, final int tick) {
		float yaw = this.dragon.getYRot() * Mth.DEG_TO_RAD;
		float scale = this.dragon.getScale();
		double sin = Mth.sin(yaw);
		double cos = Mth.cos(yaw);
		double beat = tick * 0.071 + lamp.ordinal() * 1.9;
		double x = lamp.off.x() + Math.sin(beat * 0.7) * 0.16;
		double y = lamp.off.y() + Math.sin(beat) * 0.2;
		double z = lamp.off.z() + Math.cos(beat * 0.6) * 0.16;
		return this.tied(lamp).add((x * cos - z * sin) * scale, y * scale, (x * sin + z * cos) * scale);
	}

	/** The middle of whichever of its parts lies nearest to this way from here. */
	Vec3 nearestPart(final Vec3 from, final Vec3 way) {
		Vec3 best = this.dragon.position().add(0.0, 4.0, 0.0);
		double most = -2.0;
		for (AABB part : this.dragon.spread()) {
			double dot = part.getCenter().subtract(from).normalize().dot(way);
			if (dot > most) {
				most = dot;
				best = part.getCenter();
			}
		}
		return best;
	}
}
