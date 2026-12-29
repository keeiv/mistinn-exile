package life.shizune.mistinn.wendrake;

import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.weapon.bow.BowDraw;
import life.shizune.mistinn.wild.Airs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 風勢: how a wendrake goes under a rider. It gathers speed over the first seconds of a straight run and loses it on a sharp
 * turn; it leaps at once, spreads its wings for as long as the rider holds on in the air, and goes up a face it is
 * ridden at by its claws. The one who rides works this out, and the world sees where that has taken them.
 */
public final class Gait {
	/** How much faster it goes with all its way on, and how long that takes to gather, in ticks. */
	public static final float GAINS = 0.45F;
	public static final int GATHERS = 130;
	/** It has to be going at least this fast to gather any, in blocks a tick, and to turn no more than this, in degrees. */
	private static final double GOING = 0.4;
	private static final float STEADY = 3.0F;
	/** How hard it leaps, how much further with all its way on, and how long before it can again. */
	static final double LEAPS = 0.66;
	private static final double FURTHER = 0.3;
	private static final int BETWEEN = 7;
	/** Aloft: how fast it goes and how fast it sinks, in blocks a tick, and how much the wind is in both. */
	static final double GLIDES = 0.6;
	static final double SINKS = 0.125;
	private static final double CARRIED = 0.9;
	/** Up a face under a rider: how fast, and how high on one leap. */
	private static final double CLAWS = 0.22;
	static final double REACHES = 12.0;
	/** By itself: how fast it goes up a face, how far it falls before its wings are open, and how fast it comes down on them. */
	private static final double CLAWS_UP = 0.3;
	private static final double ALIGHTS = 1.6;
	private static final double SETTLES = 0.32;

	/** Degrees a tick it turns at the touch of a rein, and comes round to where its rider looks once they are done aiming. */
	private static final float REINS = 3.0F;
	private static final float COMES_ROUND = 9.0F;

	private final Wendrake self;
	private boolean apart;
	private float way;
	private int rests;
	private double climbed;
	private boolean gliding;
	private boolean clinging;
	private @Nullable Vec3 was;
	private float faced;
	private double went;
	private double rose;
	private double rising;
	private float turned;

	Gait(final Wendrake self) {
		this.self = self;
	}

	/** How much way it has on, 0 to 1. */
	public float way() {
		return this.way;
	}

	boolean gliding() {
		return this.gliding;
	}

	boolean clinging() {
		return this.clinging;
	}

	/** How far it goes in a tick, across the ground. */
	double went() {
		return this.went;
	}

	/** How far up it went this tick. */
	double rose() {
		return this.rose;
	}

	/**
	 * How far it has gone and turned since the last tick. What a rider's own side has moved comes to the world between its
	 * ticks and wipes out where it was a tick ago, and not one move comes to each tick: so that is kept here, and evened out.
	 */
	private void measure() {
		Vec3 at = this.self.position();
		Vec3 step = this.was == null || at.distanceToSqr(this.was) > 16.0 ? Vec3.ZERO : at.subtract(this.was);
		double share = this.self.isLocalInstanceAuthoritative() ? 1.0 : 0.4;
		this.went = Mth.lerp(share, this.went, step.horizontalDistance());
		this.rose = step.y;
		this.rising = Mth.lerp(share, this.rising, step.y);
		this.turned = this.was == null ? 0.0F : Math.abs(Mth.wrapDegrees(this.self.getYRot() - this.faced));
		this.was = at;
		this.faced = this.self.getYRot();
	}

	/** Each tick, wherever it is seen: how straight and how fast it went. */
	void feel() {
		this.measure();
		if (this.rests > 0) {
			this.rests--;
		}
		if (!this.self.isVehicle()) {
			this.way = Math.max(0.0F, this.way - 0.05F);
			this.gliding = false;
			this.clinging = false;
			return;
		}
		if (this.went < GOING * 0.6) {
			this.way = Math.max(0.0F, this.way - 0.06F);
		} else if (this.turned > STEADY) {
			this.way = Math.max(0.0F, this.way - (this.turned - STEADY) * 0.008F);
		} else if (this.went > GOING) {
			this.way = Math.min(1.0F, this.way + 1.0F / GATHERS);
		}
	}

	/**
	 * Which way it faces under a rider: the way they look, but not with a bow drawn, when they need their eyes for something
	 * else. Then it keeps its way and the keys to either side turn it; and once the arrow is gone it comes round to them again.
	 */
	Vec2 heading(final LivingEntity rider, final Vec2 looks) {
		boolean aims = rider instanceof Player hunter && BowDraw.drawing(hunter);
		this.apart |= aims;
		if (!this.apart) {
			return looks;
		}
		float faces = this.self.getYRot();
		float off = Mth.wrapDegrees(looks.y - faces);
		this.apart = aims || Math.abs(off) > COMES_ROUND;
		if (!this.self.isLocalInstanceAuthoritative()) {
			// the rider's own side says where it faces
			return new Vec2(aims ? 0.0F : looks.x, faces);
		}
		return new Vec2(aims ? 0.0F : looks.x, faces + (aims ? -rider.xxa * REINS : Mth.clamp(off, -COMES_ROUND, COMES_ROUND)));
	}

	/** What the rider asks of it this tick, on the rider's own side. */
	void ridden(final Player rider) {
		Vec3 move = this.self.getDeltaMovement();
		boolean holds = rider.isJumping();
		if (this.self.onGround() || this.self.isInWater()) {
			this.gliding = false;
			this.clinging = false;
			this.climbed = 0.0;
			if (this.self.onGround() && holds && this.rests == 0) {
				this.rests = BETWEEN;
				double on = rider.zza > 0.0F ? 0.1 + FURTHER * this.way : 0.0;
				Vec3 ahead = this.ahead();
				this.self.setDeltaMovement(move.x + ahead.x * on, LEAPS, move.z + ahead.z * on);
				this.self.needsSync = true;
			}
			return;
		}
		if (holds && rider.zza > 0.0F && this.self.horizontalCollision && this.climbed < REACHES) {
			this.clinging = true;
			this.gliding = false;
			this.climbed += CLAWS;
			this.self.setDeltaMovement(move.x, CLAWS, move.z);
			this.self.resetFallDistance();
			return;
		}
		this.clinging = false;
		this.gliding = holds && move.y < 0.08 && !this.self.isInLava();
	}

	/** After it has been moved: how its wings carry it. */
	void carried() {
		if (!this.gliding) {
			return;
		}
		Vec3 ahead = this.ahead();
		Vec3 wind = Airs.over(this.self.level());
		double behind = wind.dot(ahead);
		double pace = GLIDES * (1.0 + 0.25 * this.way) + behind * CARRIED;
		// with the wind in its face it goes slower and hangs longer
		double sinks = Math.max(0.05, SINKS - Math.max(0.0, -behind) * 0.35);
		Vec3 move = this.self.getDeltaMovement();
		Vec3 to = new Vec3(Mth.lerp(0.12, move.x, ahead.x * pace), Math.max(move.y, -sinks), Mth.lerp(0.12, move.z, ahead.z * pace));
		this.self.setDeltaMovement(to);
		this.self.resetFallDistance();
	}

	private Vec3 ahead() {
		return Vec3.directionFromRotation(0.0F, this.self.getYRot());
	}

	/** By itself, up a face it has seen the top of. Returns whether there is one to get its claws into. */
	boolean climb(final double to) {
		if (this.self.level().noCollision(this.self, this.self.getBoundingBox().inflate(0.45, 0.0, 0.45)) && !this.self.isInWater()) {
			return false;
		}
		Vec3 way = this.self.getDeltaMovement();
		double up = to + 0.15 - this.self.getY();
		this.self.setDeltaMovement(way.x, up > 0.0 ? Math.min(CLAWS_UP, up + 0.05) : Math.max(way.y, 0.0), way.z);
		this.self.resetFallDistance();
		return true;
	}

	/** By itself, off a ledge: down on its wings. */
	void alight() {
		boolean off = !this.self.onGround() && !this.self.isInWater() && !this.self.isInPowderSnow && !this.self.isDowned();
		boolean open = off && (this.self.showsWings() || this.self.fallDistance > ALIGHTS);
		if (open && !this.self.showsWings()) {
			this.self.cry(MistinnSounds.WENDRAKE_WINGS, 0.8F);
		}
		this.self.showWings(open);
		if (open) {
			Vec3 way = this.self.getDeltaMovement();
			this.self.setDeltaMovement(way.x, Math.max(way.y, -SETTLES), way.z);
			this.self.resetFallDistance();
		}
	}

	/** What the world makes of it from where it has got to: whether it is aloft on its wings, or on a face. */
	void seen(final boolean holds) {
		boolean off = !this.self.onGround() && !this.self.isInWater();
		boolean faced = off && holds && this.rising > 0.05 && this.rising < CLAWS + 0.06
			&& !this.self.level().noCollision(this.self, this.self.getBoundingBox().inflate(0.35, -0.3, 0.35));
		this.self.showClaws(faced);
		this.self.showWings(off && holds && !faced && this.rising < 0.05);
		if (off && holds && this.rising > -SINKS * 2.0) {
			// borne on its wings or its claws it does not fall, however far down it comes
			this.self.resetFallDistance();
		}
	}
}
