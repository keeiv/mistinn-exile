package life.shizune.mistinn.path;

import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.weapon.WeaponStyle;

/**
 * 傷勢: what 3412's wounds take from the fight, read off the body. Whole, every number here leaves the fight exactly
 * as it was. A part that has given out counts in full and one badly hurt counts for less; painkillers hide both, as
 * they do for any hunter.
 * <ul>
 * <li>{@code pace}: the share of their walking speed the legs still give.</li>
 * <li>{@code power}: the share of a blow's weight the arms still put behind it.</li>
 * <li>{@code guard}: how much a guard is worth with these arms.</li>
 * <li>{@code roll}: how much a roll is worth on these legs.</li>
 * <li>{@code springs}: whether the legs still carry a leap or a lunge across the ground.</li>
 * <li>{@code bothHands}: whether both arms can still take a weapon that needs the two of them.</li>
 * <li>{@code late}: ticks later that everything is seen, for a head that has been struck.</li>
 * <li>{@code breath}: how much longer each rest between blows runs, for a chest that has been struck.</li>
 * </ul>
 */
public record ApostleHurt(double pace, float power, double guard, double roll, boolean springs, boolean bothHands, int late, double breath) {
	public static final ApostleHurt WHOLE = new ApostleHurt(1.0, 1.0F, 1.0, 1.0, true, true, 0, 1.0);
	/** Under this share of its health a part is badly hurt, and felt. */
	public static final float BAD = 0.4F;
	/** What a badly hurt part counts for beside one that has given out. */
	public static final double BAD_WEIGHT = 0.4;

	/** How much of a part is felt as gone, 0 to 1. */
	public static double felt(final Body body, final BodyPart part, final boolean numb) {
		if (numb) {
			return 0.0;
		}
		return body.destroyed(part) ? 1.0 : body.get(part) < BodyPart.MAX * BAD ? BAD_WEIGHT : 0.0;
	}

	public static ApostleHurt of(final Body body, final boolean numb) {
		double legs = felt(body, BodyPart.LEFT_LEG, numb) + felt(body, BodyPart.RIGHT_LEG, numb);
		double sword = felt(body, BodyPart.RIGHT_ARM, numb);
		double off = felt(body, BodyPart.LEFT_ARM, numb);
		double head = felt(body, BodyPart.HEAD, numb);
		double chest = felt(body, BodyPart.TORSO, numb);
		if (legs + sword + off + head + chest <= 0.0) {
			return WHOLE;
		}
		return new ApostleHurt(
			1.0 - 0.25 * legs,
			(float) (1.0 - 0.25 * sword - 0.1 * off),
			Math.max(0.1, 1.0 - 0.6 * off - 0.3 * sword),
			Math.max(0.1, 1.0 - 0.45 * legs),
			legs < 1.0,
			sword < 1.0 && off < 1.0,
			(int) Math.round(3.0 * head),
			1.0 + 0.5 * chest);
	}

	/** Whether a move can still be made with this body. */
	public boolean allows(final ApostleMove move) {
		if (!this.springs && (move == ApostleMove.LEAP_CLEAVE || move == ApostleMove.SPEAR_LUNGE)) {
			return false;
		}
		return this.bothHands || move.style == null || !twoHanded(move.style);
	}

	/** The branches that take both arms. */
	public static boolean twoHanded(final WeaponStyle style) {
		return style == WeaponStyle.CLEAVE || style == WeaponStyle.THRUST || style == WeaponStyle.REAP || style == WeaponStyle.DRAW;
	}
}
