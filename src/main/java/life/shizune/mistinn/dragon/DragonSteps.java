package life.shizune.mistinn.dragon;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * What it does with its feet while it makes up its mind: comes round to face them, closes to where its head can get at them
 * or keeps off, prowls about them with its head turned their way, and goes for a lamp of its that lies about. It never
 * walks with its back to the wall if it can help it.
 */
final class DragonSteps {
	/** How much further or nearer than it likes they may be before it does anything about it, in blocks. */
	private static final double SLACK = 3.0;
	/** How far from straight at them it goes as it prowls, in degrees, and how fast. */
	private static final float ASIDE = 62.0F;
	private static final float PROWLS = 2.7F;
	/** How long it prowls one way before it goes the other, in ticks. */
	private static final int TURNS = 110;
	private static final float SLOWEST = 2.4F;
	private static final float FASTEST = 9.5F;

	private final WhiteDragon dragon;
	private int prowled;
	private boolean fetching;
	private boolean left;

	DragonSteps(final WhiteDragon dragon) {
		this.dragon = dragon;
	}

	/** One tick of going about on the ground. */
	void goes(final DragonSight sight, final DragonIntent intent, final DragonField field) {
		double far = sight.far();
		double round = sight.leads();
		double[] ahead = sight.ahead();
		float toward = yaw(sight.feet(), sight.world(ahead[0], ahead[1]));
		Vec3 lamp = intent == DragonIntent.LAMPS ? this.lamp() : null;
		this.fetching = lamp != null && !this.within(lamp);
		if (lamp != null) {
			this.fetches(sight, lamp);
			return;
		}
		Vec3 flame = this.dragon.will().glims == null ? null : this.dragon.will().glims.troubles();
		if (flame != null) {
			// what holds its lamps from it has to be before it to be blown out, whoever stands about meanwhile
			boolean near = flame.subtract(sight.feet()).horizontalDistance() < 14.0;
			this.treads(sight, field, near ? 0.0F : SLOWEST, yaw(sight.feet(), flame), near);
			return;
		}
		if (Math.abs(round) > 48.0) {
			// first of all it has them before it; with somebody close in at its side it walks on out from beside them as it turns
			this.treads(sight, field, sight.near() < 5.0 ? 3.4F : 1.2F, toward, false);
			return;
		}
		double keeps = intent.keeps();
		if (far > keeps + SLACK) {
			this.treads(sight, field, (float) Math.clamp((far - keeps) * 0.85, SLOWEST, FASTEST), toward, far > 26.0);
			return;
		}
		boolean prowls = intent == DragonIntent.BREATHE || intent == DragonIntent.PROBE || intent == DragonIntent.GUARD || intent == DragonIntent.SNARE;
		if (!prowls || far < 9.0) {
			this.treads(sight, field, 0.0F, toward, true);
			return;
		}
		if (++this.prowled > TURNS) {
			this.prowled = 0;
			this.left = !this.left;
		}
		float way = toward + (this.left ? -ASIDE : ASIDE);
		Vec3 there = sight.feet().add(Vec3.directionFromRotation(0.0F, way).scale(8.0));
		if (field.room(there) < 2.0) {
			// the edge is that way
			this.left = !this.left;
			this.prowled = 0;
			way = toward + (this.left ? -ASIDE : ASIDE);
		}
		this.treads(sight, field, PROWLS, way, false);
	}

	/** Goes this way this fast, but for the edge of its ground: there it only turns. */
	private void treads(final DragonSight sight, final DragonField field, final float fast, final float toward, final boolean hurry) {
		Vec3 next = sight.feet().add(Vec3.directionFromRotation(0.0F, sight.yaw()).scale(3.0));
		boolean off = field.room(sight.feet()) < 0.0 && field.room(next) < field.room(sight.feet());
		if (!off && fast > 0.0F && field.bars(sight.feet(), sight.feet().add(Vec3.directionFromRotation(0.0F, sight.yaw()).scale(6.0)), 5.0)) {
			// round a pillar and not through it
			float left = toward - 42.0F;
			boolean clear = !field.bars(sight.feet(), sight.feet().add(Vec3.directionFromRotation(0.0F, left).scale(7.0)), 5.0);
			this.dragon.walks(Math.min(fast, 2.0F), clear ? left : toward + 42.0F, hurry);
			return;
		}
		this.dragon.walks(off ? 0.0F : fast, toward, hurry);
	}

	/** One tick of going about on the wing. */
	void flies(final DragonSight sight) {
		if (sight.feet().subtract(sight.middle()).horizontalDistance() > sight.reach() - 7.0) {
			// it comes back in over the ground before anything else
			this.dragon.walks(8.0F, yaw(sight.feet(), sight.middle()), false);
			return;
		}
		double[] ahead = sight.ahead();
		this.dragon.walks(sight.far() > 16.0 ? 6.0F : 0.0F, yaw(sight.feet(), sight.world(ahead[0], ahead[1])), false);
	}

	/** Goes for a lamp on the ground, so that it comes to lie before its teeth. */
	private void fetches(final DragonSight sight, final Vec3 lamp) {
		double[] at = DragonSight.local(sight.feet(), sight.yaw(), lamp);
		double ahead = at[1] - 12.5;
		this.dragon.walks(ahead > 1.0 && Math.abs(at[0]) < at[1] ? (float) Math.clamp(ahead * 1.2, SLOWEST, 9.0) : ahead < -6.0 ? 3.0F : 0.0F, yaw(sight.feet(), lamp), ahead < 2.0);
	}

	/** Whether it is on its way to a lamp and not there yet. */
	boolean fetching() {
		return this.fetching;
	}

	/** Whether its teeth can get at a lamp from here. */
	private boolean within(final Vec3 lamp) {
		return this.dragon.where("jaw").distanceTo(lamp) < DragonDeeds.TAKES * 1.3;
	}

	/** The lamp on the ground that it has least far to go for. */
	private @org.jspecify.annotations.Nullable Vec3 lamp() {
		GhostFire near = this.dragon.fires().nearest(this.dragon.where("jaw"), 22.0);
		return near == null ? null : near.position();
	}

	static float yaw(final Vec3 from, final Vec3 to) {
		return (float) (Mth.atan2(from.x - to.x, to.z - from.z) * Mth.RAD_TO_DEG);
	}
}
