package life.shizune.mistinn.dragon;

import org.joml.Vector3f;

/**
 * The ten places about the white dragon that a lamp may be tied to: the bone its thread runs to, where on that bone, how
 * far off the lamp floats, and the quarter that has to be worked at to part the thread. They are lit in this order.
 */
public enum DragonLamp {
	HORN_LEFT(DragonQuarter.HEAD, "head", 1.9F, 14.0F, 10.0F, 1.7F, 1.0F, -1.0F),
	HORN_RIGHT(DragonQuarter.HEAD, "head", -1.9F, 14.0F, 10.0F, -1.7F, 1.0F, -1.0F),
	SHOULDER_LEFT(DragonQuarter.FORE_LEFT, "blade_l", 2.2F, 6.6F, 3.4F, 2.6F, -0.6F, 1.6F),
	SHOULDER_RIGHT(DragonQuarter.FORE_RIGHT, "blade_r", -2.2F, 6.6F, 3.4F, -2.6F, -0.6F, 1.6F),
	BREAST(DragonQuarter.CHEST, "chest", 0.0F, 3.6F, 4.6F, 0.0F, -1.0F, 2.6F),
	NECK_LEFT(DragonQuarter.NECK, "neck5", 0.9F, 10.4F, 6.9F, 2.3F, 0.2F, 0.0F),
	ROOT(DragonQuarter.TAIL, "tail3", 0.0F, 5.4F, -8.1F, 0.6F, 2.0F, -0.8F),
	NECK_RIGHT(DragonQuarter.NECK, "neck5", -0.9F, 10.4F, 6.9F, -2.3F, 0.2F, 0.0F),
	WRIST_LEFT(DragonQuarter.WING_LEFT, "thumb_l", 9.8F, 7.1F, 4.6F, 1.2F, 1.2F, 0.8F),
	WRIST_RIGHT(DragonQuarter.WING_RIGHT, "thumb_r", -9.8F, 7.1F, 4.6F, -1.2F, 1.2F, 0.8F);

	private static final DragonLamp[] ALL = values();
	public static final int COUNT = ALL.length;
	public final DragonQuarter quarter;
	/** The bone the thread is tied to, and the place on it, as it lies at rest. */
	public final String bone;
	public final Vector3f tied;
	/** Where the lamp floats from there, turned only as the whole creature is. */
	public final Vector3f off;

	DragonLamp(final DragonQuarter quarter, final String bone, final float x, final float y, final float z, final float offX, final float offY, final float offZ) {
		this.quarter = quarter;
		this.bone = bone;
		this.tied = new Vector3f(x, y, z);
		this.off = new Vector3f(offX, offY, offZ);
	}

	public static DragonLamp of(final int place) {
		return ALL[Math.clamp(place, 0, COUNT - 1)];
	}
}
