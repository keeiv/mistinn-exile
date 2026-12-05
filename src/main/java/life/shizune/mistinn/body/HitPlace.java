package life.shizune.mistinn.body;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * 落點: which part of a body a blow lands on, from how high on it and from which side it came. The same reckoning
 * for anything that has a hunter's six parts, whoever moves it.
 */
public final class HitPlace {
	private HitPlace() {
	}

	/**
	 * Picks the part of a body standing at ({@code x}, {@code z}) and facing {@code yaw} from where on it the blow
	 * landed (0 feet, 1 crown) and where it came from.
	 */
	public static BodyService.Hit locate(final double x, final double z, final float yaw, final double heightShare, final Vec3 origin,
		final RandomSource random) {
		double dx = origin.x - x;
		double dz = origin.z - z;
		double length = Math.sqrt(dx * dx + dz * dz);
		double side = 0.0;
		double front = 1.0;
		if (length > 1.0E-4) {
			float turn = yaw * Mth.DEG_TO_RAD;
			// facing (-sin, cos); the right hand points to (-cos, -sin)
			front = (dx * -Mth.sin(turn) + dz * Mth.cos(turn)) / length;
			side = (dx * -Mth.cos(turn) + dz * -Mth.sin(turn)) / length;
		}
		boolean right = Math.abs(side) < 0.15 ? random.nextBoolean() : side > 0.0;
		if (heightShare >= 0.8) {
			return front > 0.4 ? BodyService.Hit.face(heightShare < BodyService.LOWER_FACE) : BodyService.Hit.on(BodyPart.HEAD, false);
		}
		if (heightShare >= 0.45) {
			double armChance = 0.25 + 0.35 * Math.abs(side);
			if (random.nextDouble() < armChance) {
				return BodyService.Hit.on(right ? BodyPart.RIGHT_ARM : BodyPart.LEFT_ARM, false);
			}
			return BodyService.Hit.on(BodyPart.TORSO, false);
		}
		return BodyService.Hit.on(right ? BodyPart.RIGHT_LEG : BodyPart.LEFT_LEG, false);
	}
}
