package life.shizune.mistinn.comrade;

import life.shizune.mistinn.dragon.DragonFalls;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.registry.ComradeSounds;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.stamina.StaminaService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What they do for the hunter besides fighting beside them: 3412's line, which has them out from under a blow they cannot get
 * away from themselves; the shield held up flat for them to go up from; and a guard before them while they lie there. Each is
 * only so often, for the fight is theirs.
 */
final class ComradeAids {
	/** How long it is between two of the same, in ticks. */
	private static final int AGAIN = 900;
	private static final int WARDS = 400;
	/** When the line comes taut, and how long before a blow falls that is still soon enough, and already late enough, in seconds. */
	private static final int HAULS = 7;
	private static final float SOON = 0.5F;
	private static final float LATE = 1.0F;
	private static final double LINE = 16.0;
	/** How much harm it has to be, for them to do something about it. */
	private static final float HARM = 6.0F;
	private static final double[] FAR = {4.0, 3.0};
	private static final int WAYS = 16;
	/** How far a push of one carries somebody who is just off the ground, and how far off it that has them. */
	private static final double CARRIES = 5.3;
	private static final double LIFT = 0.25;
	/** From when to when the shield is there to be stepped on, in ticks, and when it goes up under them. */
	private static final int THERE = 12;
	private static final int GONE = 76;
	private static final int UP = 5;
	private static final double HIGH = 1.28;
	private static final double ON = 0.6;
	/** How high the head of the dragon is for them to think the hunter would be the better for a step up. */
	private static final double ABOVE = 5.5;
	private static final float STAYS = 2.4F;
	private static final double NEAR = 3.2;
	private static final double WIDEST = 12.0;
	private final ComradeBand band;
	private long hauled = -AGAIN;
	private long lifted = -AGAIN;
	private long warded = -WARDS;
	private @Nullable Vec3 place;
	private boolean aloft;
	private long since;
	/** What came of it, for the tests. */
	int hauls;
	int offers;
	int lifts;
	int wards;

	ComradeAids(final ComradeBand band) {
		this.band = band;
	}

	/** Whether any of it is to be done by this one now, and is begun. */
	boolean begins(final Comrade self, final WhiteDragon dragon, final @Nullable DragonOmen omen, final long now) {
		return this.wards(self, dragon, now) || this.offers(self, dragon, omen, now);
	}

	/** One tick of whatever of it this one is at. */
	void goes(final ServerLevel level, final Comrade self, final ComradeMove move, final int tick) {
		if (move == ComradeMove.SILK_SAVE && tick == HAULS) {
			this.pulls(level, self);
		} else if (move == ComradeMove.PLATFORM_UP && tick == UP) {
			this.throwsUp(level, self);
		}
	}

	/** Whoever has been sent up does not come down hard. */
	void tick(final long now) {
		if (this.aloft) {
			this.band.hunter().resetFallDistance();
			if (now - this.since > 2 * UP && this.band.hunter().onGround()) {
				this.aloft = false;
			}
		}
	}

	// ── The line ───────────────────────────────────────────────────

	/** Whether they cannot help themselves: seeing to a wound, or out of breath. */
	private static boolean stuck(final ServerPlayer hunter) {
		return TreatmentService.active(hunter) || QuickUse.eating(hunter) || StaminaService.get(hunter) < StaminaService.ROLL;
	}

	/** They let go of whatever they are at for it, so long as they can stand where they are while they do. */
	boolean hauls(final Comrade self, final WhiteDragon dragon, final @Nullable DragonOmen omen, final long now) {
		ServerPlayer hunter = this.band.hunter();
		if (self.who() != ComradeWho.APOSTLE || omen == null || now - this.hauled < AGAIN || !omen.comes(now) || this.band.standing() == null || !stuck(hunter)
			|| !self.breath.has(ComradeMove.SILK_SAVE.price) || self.distanceTo(hunter) > LINE || dragon.crossed(self.getEyePosition(), hunter.getEyePosition(), 0.0) != null) {
			return false;
		}
		ComradeWays.Stand stands = new ComradeWays.Stand(hunter.position());
		float falls = omen.first(stands, now, 0.0);
		if (falls < SOON || falls > LATE || omen.harm(stands, now, 0.0) < HARM || omen.first(new ComradeWays.Stand(self.position()), now, 0.2) < LATE) {
			return false;
		}
		Vec3 to = this.lands(self, dragon, omen, now);
		if (to == null) {
			return false;
		}
		this.hauled = now;
		this.place = to;
		self.begins(ComradeMove.SILK_SAVE, hunter.position().subtract(self.position()), self.distanceTo(hunter));
		return true;
	}

	/** Where nothing of it comes down, within reach of one haul: the nearest to whoever does the hauling. */
	private @Nullable Vec3 lands(final Comrade self, final WhiteDragon dragon, final DragonOmen omen, final long now) {
		ServerPlayer hunter = this.band.hunter();
		Vec3 best = null;
		double least = Double.MAX_VALUE;
		for (double far : FAR) {
			for (int i = 0; i < WAYS; i++) {
				Vec3 at = hunter.position().add(Mth.sin(i * Mth.TWO_PI / WAYS) * far, 0.0, Mth.cos(i * Mth.TWO_PI / WAYS) * far);
				AABB there = hunter.getBoundingBox().move(at.subtract(hunter.position()));
				double cost = ComradePost.flat(at, self.position());
				if (cost < least && self.stands(at) && omen.harm(new ComradeWays.Stand(at), now, 0.4) <= 0.0F && hunter.level().noCollision(hunter, there.move(0.0, 0.05, 0.0))
					&& DragonOmen.spots(dragon).stream().noneMatch(spot -> spot.box().intersects(there))) {
					least = cost;
					best = at;
				}
			}
		}
		return best;
	}

	/** Their eyes are left where they were: only their feet go. */
	private void pulls(final ServerLevel level, final Comrade self) {
		ServerPlayer hunter = this.band.hunter();
		if (this.place == null || this.band.standing() == null) {
			return;
		}
		Vec3 way = this.place.subtract(hunter.position()).multiply(1.0, 0.0, 1.0);
		this.place = null;
		if (way.length() > FAR[0] + 1.5) {
			return;
		}
		this.hauls++;
		hunter.setDeltaMovement(way.x / CARRIES, LIFT, way.z / CARRIES);
		hunter.syncVelocity = true;
		hunter.resetFallDistance();
		level.playSound(null, self, MistinnSounds.SKYTOW_CAST, SoundSource.NEUTRAL, 0.9F, 1.1F);
		level.playSound(null, hunter, MistinnSounds.SKYTOW_SNAP, SoundSource.NEUTRAL, 0.6F, 1.3F);
	}

	// ── The step ───────────────────────────────────────────────────

	/** Whether there is a shield of this one's to be stepped on. */
	static boolean offered(final Comrade one) {
		long into = one.level().getGameTime() - one.moveStart();
		return one.move() == ComradeMove.PLATFORM && into >= THERE && into <= GONE;
	}

	private boolean offers(final Comrade self, final WhiteDragon dragon, final @Nullable DragonOmen omen, final long now) {
		LivingEntity hunter = this.band.standing();
		if (self.arm() != ComradeArm.SHIELD || omen == null || hunter == null || now - this.lifted < AGAIN || !this.band.calm(now) || this.band.archer() || !hunter.onGround()) {
			return false;
		}
		Vec3 off = self.position().subtract(hunter.position());
		if (off.horizontalDistance() < NEAR || off.horizontalDistance() > WIDEST || off.normalize().dot(hunter.getLookAngle()) < 0.4) {
			return false;
		}
		if (!dragon.aloft() && dragon.where("head").y - hunter.getY() < ABOVE || ComradePost.flat(dragon.position(), self.position()) > 1.5 * WIDEST
			|| omen.great() || omen.comes(now) && omen.first(new ComradeWays.Stand(self.position()), now, 0.4) < STAYS) {
			return false;
		}
		this.lifted = now;
		this.offers++;
		self.begins(ComradeMove.PLATFORM, off.scale(-1.0));
		level(self).playSound(null, self, SoundEvents.SHIELD_BLOCK.value(), SoundSource.NEUTRAL, 0.8F, 0.7F);
		return true;
	}

	private static ServerLevel level(final Comrade self) {
		return (ServerLevel) self.level();
	}

	/** The hunter steps on it. */
	boolean steps(final Comrade self, final ServerPlayer hunter) {
		if (hunter != this.band.hunter() || !offered(self) || this.band.standing() == null) {
			return false;
		}
		this.lifts++;
		this.aloft = true;
		this.since = level(self).getGameTime();
		Vec3 onto = self.position().subtract(hunter.position()).multiply(1.0, 0.0, 1.0).scale(1.0 / UP);
		double fast = Math.min(1.0, ON / Math.max(1.0E-3, onto.length()));
		hunter.setDeltaMovement(onto.x * fast, 0.46, onto.z * fast);
		hunter.syncVelocity = true;
		self.begins(ComradeMove.PLATFORM_UP, self.faces());
		return true;
	}

	/** And is sent up from it, toward the dragon; whoever has a bow there looses at the same time. */
	private void throwsUp(final ServerLevel level, final Comrade self) {
		WhiteDragon dragon = this.band.dragon();
		ServerPlayer hunter = this.band.hunter();
		if (dragon == null || this.band.standing() == null) {
			return;
		}
		Vec3 way = dragon.where("head").subtract(hunter.position()).multiply(1.0, 0.0, 1.0);
		double fast = Math.min(0.62, way.length() / 16.0);
		way = way.lengthSqr() < 0.01 ? Vec3.ZERO : way.normalize().scale(fast);
		hunter.setDeltaMovement(way.x, HIGH, way.z);
		hunter.syncVelocity = true;
		hunter.resetFallDistance();
		level.playSound(null, self, ComradeSounds.HORN_SET, SoundSource.NEUTRAL, 1.0F, 1.3F);
		level.playSound(null, self, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.NEUTRAL, 1.0F, 0.8F);
		level.sendParticles(ParticleTypes.POOF, self.getX(), self.getY() + 1.8, self.getZ(), 12, 0.4, 0.1, 0.4, 0.08);
		for (Comrade other : this.band.others(self)) {
			if (other.arm() == ComradeArm.BOW && other.move() == null && other.breath.has(ComradeMove.THREE_BEATS.price)) {
				other.begins(ComradeMove.THREE_BEATS, dragon.position().subtract(other.position()));
			}
		}
	}

	// ── Before them, while they are down ───────────────────────────

	/** A lamp is on its way to the hunter, who lies there: the nearest of them gets between, once in a while, and stops it. */
	private boolean wards(final Comrade self, final WhiteDragon dragon, final long now) {
		ServerPlayer hunter = this.band.hunter();
		if (!DragonFalls.of(hunter).down() || now - this.warded < WARDS) {
			return false;
		}
		ComradeMove guard = ComradeMove.of(ComradeMove.Kind.GUARD, self.who(), self.arm());
		DragonOmen.Flight flight = null;
		for (DragonOmen.Flight each : DragonOmen.flights(dragon)) {
			flight = each.meant() == hunter && (flight == null || each.left() < flight.left()) ? each : flight;
		}
		if (guard == null || flight == null || !self.breath.has(guard.price) || self.distanceTo(hunter) > 8.0F) {
			return false;
		}
		for (Comrade other : this.band.others(self)) {
			if (other.move() == null && other.distanceToSqr(hunter) < self.distanceToSqr(hunter) && ComradeMove.of(ComradeMove.Kind.GUARD, other.who(), other.arm()) != null) {
				return false;
			}
		}
		Vec3 toward = flight.fire().position().subtract(hunter.position()).multiply(1.0, 0.0, 1.0);
		Vec3 at = hunter.position().add(toward.normalize().scale(1.5));
		if (ComradePost.flat(at, self.position()) > 0.8) {
			self.feet.go(at, true);
			return true;
		}
		self.feet.stop();
		if (flight.left() < 0.4F) {
			this.warded = now;
			this.wards++;
			self.shields = true;
			self.begins(guard, toward);
		}
		return true;
	}
}
