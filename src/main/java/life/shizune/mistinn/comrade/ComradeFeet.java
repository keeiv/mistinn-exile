package life.shizune.mistinn.comrade;

import life.shizune.mistinn.dragon.DragonOmen;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where their feet take them: to a place, at a walk or a run no quicker than a hunter's, picking up and losing speed as
 * anybody does, and round the dragon rather than through it. They face the way they run, and the dragon when they do not.
 */
final class ComradeFeet {
	static final double WALK = 0.2158;
	static final double RUN = 0.2806;
	/** What is left of their pace while their legs are heavy. */
	private static final double HEAVY = 0.55;
	/** How much their pace changes in a tick, and how near a place is near enough. */
	private static final double GAINS = 0.06;
	private static final double THERE = 0.35;
	/** How far they keep off its body as they go, and how much of the way to one side they look for a way round. */
	private static final double KEEPS = 0.55;
	private final Comrade self;
	private Vec3 going = Vec3.ZERO;
	private @Nullable Vec3 to;
	private boolean runs;
	/** Which way round they are going, and how long they stay with it. */
	private int round;
	private int rounds;

	ComradeFeet(final Comrade self) {
		this.self = self;
	}

	/** On their way to a place. */
	void go(final Vec3 place, final boolean run) {
		this.to = place;
		this.runs = run;
	}

	void stop() {
		this.to = null;
	}

	/** The last of their pace is taken into whatever they do now. */
	void halt() {
		this.to = null;
		this.going = Vec3.ZERO;
	}

	boolean running() {
		return this.to != null && this.runs && this.going.horizontalDistance() > WALK;
	}

	/** Where they are off to, if anywhere. */
	@Nullable Vec3 to() {
		return this.to;
	}

	/** How fast they go now, in blocks a tick. */
	Vec3 going() {
		return this.going;
	}

	/** One tick on their feet, their eyes on this place. */
	void tick(final Vec3 looks) {
		Vec3 wants = Vec3.ZERO;
		if (this.to != null) {
			Vec3 off = this.to.subtract(this.self.position()).multiply(1.0, 0.0, 1.0);
			double far = off.horizontalDistance();
			if (far > THERE) {
				double fast = (this.runs && this.self.breath.left() > 1.0F ? RUN : WALK) * this.self.flesh.hurt().pace() * (this.self.hasEffect(MobEffects.SLOWNESS) ? HEAVY : 1.0);
				wants = this.about(off.normalize()).scale(Math.min(fast, Math.max(0.05, far * 0.4)));
			}
		}
		Vec3 change = wants.subtract(this.going);
		this.going = change.length() > GAINS ? this.going.add(change.normalize().scale(GAINS)) : wants;
		if (!this.self.onGround()) {
			// thrown, or falling: the feet have nothing to say to it
			return;
		}
		Vec3 now = this.self.getDeltaMovement();
		this.self.setDeltaMovement(this.going.x, now.y, this.going.z);
		boolean ahead = this.runs && this.going.horizontalDistance() > WALK;
		Vec3 way = ahead ? this.going : looks.subtract(this.self.position());
		if (way.horizontalDistance() > 0.05) {
			this.self.turns((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, 24.0F);
		}
	}

	/** This way, or as near to it as leads round whatever of the dragon stands there. */
	private Vec3 about(final Vec3 way) {
		if (this.rounds > 0) {
			this.rounds--;
		}
		if (this.free(way)) {
			if (this.rounds == 0) {
				this.round = 0;
			}
			return way;
		}
		for (int i = 1; i <= 5; i++) {
			for (int side : this.round == 0 ? new int[] {1, -1} : new int[] {this.round}) {
				Vec3 turned = way.yRot(side * i * 0.42F);
				if (this.free(turned)) {
					this.round = side;
					this.rounds = 16;
					return turned;
				}
			}
		}
		this.round = -this.round;
		return way;
	}

	private boolean free(final Vec3 way) {
		if (this.self.dragon() == null) {
			return true;
		}
		AABB there = this.self.getBoundingBox().move(way.scale(1.3)).inflate(KEEPS, 0.0, KEEPS);
		AABB here = this.self.getBoundingBox();
		for (DragonOmen.Spot spot : DragonOmen.spots(this.self.dragon())) {
			// whatever they already stand in they may walk out of
			if (spot.box().intersects(there) && !spot.box().intersects(here)) {
				return false;
			}
		}
		return true;
	}

	/** Over the ground as the take has it, for one tick: not into the dragon, unless it is one that goes through, and not off the ground of the fight. */
	void carried(final ComradeMove now, final int t, final float facing) {
		double[] was = now.carried(t, this.self.far());
		double[] is = now.carried(t + 1.0F, this.self.far());
		double share = now.kind == ComradeMove.Kind.ROLL ? this.self.flesh.hurt().roll() : 1.0;
		Vec3 ahead = Vec3.directionFromRotation(0.0F, facing);
		Vec3 step = ahead.scale((is[0] - was[0]) * share).add(new Vec3(-ahead.z, 0.0, ahead.x).scale((is[1] - was[1]) * share));
		if (step.lengthSqr() > 1.0E-8 && !now.passes() && this.meets(step)) {
			step = Vec3.ZERO;
		}
		this.self.setDeltaMovement(step.x, this.self.getDeltaMovement().y, step.z);
	}

	/** Whatever it is that carries them, a take, their feet or a blow: not off the ground of the fight. */
	void keeps() {
		if (this.self.dragon() == null) {
			return;
		}
		Vec3 now = this.self.getDeltaMovement();
		Vec3 out = this.self.position().subtract(DragonOmen.middle(this.self.dragon())).multiply(1.0, 0.0, 1.0).normalize();
		double off = now.dot(out);
		if (off > 0.0 && !DragonOmen.inside(this.self.dragon(), this.self.position().add(now))) {
			this.self.setDeltaMovement(now.subtract(out.scale(off)));
		}
	}

	/** Whether a step this way would take them into some part of the dragon that they are not in already. */
	private boolean meets(final Vec3 step) {
		if (this.self.dragon() == null) {
			return false;
		}
		AABB here = this.self.getBoundingBox();
		AABB there = here.move(step).inflate(0.1, 0.0, 0.1);
		return DragonOmen.spots(this.self.dragon()).stream().anyMatch(spot -> spot.box().intersects(there) && !spot.box().intersects(here));
	}
}
