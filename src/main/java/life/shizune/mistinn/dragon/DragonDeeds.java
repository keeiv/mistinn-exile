package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.List;

import life.shizune.mistinn.comrade.ComradeSongs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What comes of its moves besides the blows of its body: the salt that burns, and all it does with its lamps. */
final class DragonDeeds {
	/** How far from its teeth a lamp may lie to be taken up, in blocks. */
	static final double TAKES = 4.2;
	/** From how far lamps on the ground are drawn in to its breast, and how near is home. */
	private static final double DRAWS = 27.0;
	private static final double HOME = 2.8;
	/** The longest its breath runs along the ground, and how far it may lie off the way it faces, in degrees. */
	static final double BREATH = 28.0;
	static final float ASIDE = 14.0F;
	/** Whoever is under the beats of its wings is blown this hard, and from how far. */
	private static final double BLOWN = 0.85;
	private static final double BLOWS = 17.0;
	/** The pace of the lamps shaken loose beside the lane, for their kind. */
	private static final double SHAKEN = 0.72;
	private static final double SLUNG = 1.25;
	/** How far to either side somebody the bow is meant for has the middle of the lane, when nobody says. */
	private static final double LANE_ASIDE = 7.0;

	private final WhiteDragon dragon;
	private final DragonPeril peril;
	private final DragonSalt salt;
	private int seen = -1;
	private float was;
	private DragonAct act = DragonAct.of(DragonMove.NONE, null, Vec3.ZERO);
	private boolean fed;
	private int taken;

	DragonDeeds(final WhiteDragon dragon, final DragonPeril peril, final DragonSalt salt) {
		this.dragon = dragon;
		this.peril = peril;
		this.salt = salt;
	}

	/** The next move it begins is this one, and is meant so. */
	void means(final DragonAct next) {
		this.act = next;
	}

	/** Whoever what it does now is meant for. */
	@Nullable LivingEntity meant() {
		return this.act.meant() != null && this.act.meant().isAlive() ? this.act.meant() : null;
	}

	/** Whether a bite of somebody still warms it: the next of its great moves is the greater for it. */
	boolean fed() {
		return this.fed;
	}

	void feeds(final boolean now) {
		this.fed = now;
	}

	void tick(final ServerLevel level) {
		DragonMove move = this.dragon.doing();
		if (this.dragon.times() != this.seen) {
			this.seen = this.dragon.times();
			this.was = -1.0F;
			this.salt.quench(level.getGameTime());
			if (this.act.move() != move) {
				// nobody said what this one is meant for: it is meant for whoever is nearest
				LivingEntity near = this.nearest(level);
				this.act = DragonAct.of(move, near, near == null ? this.dragon.position().add(this.dragon.getLookAngle().scale(16.0)) : near.position());
			}
			this.begins(level, move);
		}
		float now = this.dragon.moment();
		this.goesOn(level, move, now);
		this.was = now;
	}

	private @Nullable LivingEntity nearest(final ServerLevel level) {
		LivingEntity best = null;
		double least = 60.0 * 60.0;
		for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, new AABB(this.dragon.position(), this.dragon.position()).inflate(60.0, 20.0, 60.0), DragonBlows::harms)) {
			double far = each.distanceToSqr(this.dragon);
			if (far < least) {
				least = far;
				best = each;
			}
		}
		return best;
	}

	/** Whether this moment of the move has just come. */
	private boolean comes(final float now, final float at) {
		return this.was < at && now >= at;
	}

	private void begins(final ServerLevel level, final DragonMove move) {
		long now = level.getGameTime();
		Vec3 feet = this.dragon.position();
		float yaw = this.dragon.getYRot();
		GhostFire held = this.dragon.fires().held();
		if (held != null && move != DragonMove.SLING_LEFT && move != DragonMove.SLING_RIGHT) {
			if (move.suffered() || !this.dragon.fires().tie(held)) {
				held.lose(new Vec3(0.0, 0.1, 0.0));
			}
		}
		if (move.down() || move == DragonMove.CHEST) {
			this.fed = false;
		}
		this.taken = 0;
		switch (move) {
			case BOW, BOW_CLAWS -> {
				float lane = this.act.lane();
				if (Float.isNaN(lane)) {
					lane = SaltFire.lane(SaltFire.from(feet, yaw, 0.0, SaltFire.BROW), yaw, this.act.at(), LANE_ASIDE, this.dragon.getId() % 2 == 0);
				}
				this.salt.begin(SaltFire.bow(this.dragon.getId(), now, feet, yaw, lane, this.fed));
				this.fed = false;
			}
			case LIGHT_LEFT, LIGHT_RIGHT -> {
				for (int stop = 0; stop < 3; stop++) {
					this.salt.begin(SaltFire.light(this.dragon.getId(), now, feet, yaw, stop, move == DragonMove.LIGHT_LEFT));
				}
			}
			case BREATH_LINE -> {
				Vec3 mouth = SaltFire.from(feet, yaw, 0.0, SaltFire.MOUTH);
				Vec3 toward = this.act.at().subtract(mouth);
				float way = yaw + Math.clamp(Mth.wrapDegrees((float) (Mth.atan2(-toward.x, toward.z) * Mth.RAD_TO_DEG) - yaw), -ASIDE, ASIDE);
				this.salt.begin(SaltFire.line(this.dragon.getId(), now, feet, yaw, way, this.runs(level, mouth, way)));
			}
			default -> {
			}
		}
	}

	/** How far its breath runs this way before it comes to something that stands. */
	private float runs(final ServerLevel level, final Vec3 mouth, final float way) {
		Vec3 from = mouth.add(0.0, 1.2, 0.0);
		HitResult hit = level.clip(new ClipContext(from, SaltFire.from(from, way, 0.0, BREATH), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.dragon));
		return (float) (hit.getType() == HitResult.Type.MISS ? BREATH : Math.max(1.0, hit.getLocation().distanceTo(from)));
	}

	private void goesOn(final ServerLevel level, final DragonMove move, final float now) {
		switch (move) {
			case BOW_CLAWS -> {
				if (this.comes(now, 2.95F)) {
					this.shakes(0);
				}
				if (this.comes(now, 3.65F)) {
					this.shakes(1);
				}
			}
			case TAKE_LAMP -> {
				if (this.comes(now, 1.10F)) {
					GhostFire near = this.dragon.fires().nearest(this.dragon.where("jaw"), TAKES);
					if (near != null) {
						this.dragon.fires().hold(near);
					}
				}
			}
			case SLING_LEFT, SLING_RIGHT -> {
				GhostFire held = this.dragon.fires().held();
				if (held != null && this.comes(now, 1.10F)) {
					LivingEntity to = this.meant();
					held.cast(to, to == null ? this.act.at() : to.position().add(0.0, to.getBbHeight() * 0.55, 0.0), SLUNG);
					this.peril.thrown();
					if (to != null) {
						this.dragon.will().mind.sent(to);
					}
				}
			}
			case DRAW_IN -> {
				if (now >= 1.0F && now < 3.4F) {
					this.draws(level);
				}
			}
			case SHAKE -> {
				if (this.comes(now, 1.15F)) {
					this.lays(level);
				}
			}
			case ROAR, CRY -> {
				for (DragonRoar each : DragonRoar.of(move)) {
					if (this.comes(now, each.at)) {
						each.out(level, this.dragon);
					}
				}
			}
			case HANG_BEAT -> {
				if (this.comes(now, 0.98F) || this.comes(now, 1.80F)) {
					this.blows(level);
				}
			}
			default -> {
			}
		}
	}

	/** One of its lamps is jolted loose beside the lane, and goes down it at whoever has taken it. */
	private void shakes(final int which) {
		LivingEntity to = this.meant();
		if (to == null) {
			return;
		}
		int skipped = 0;
		for (DragonLamp lamp : DragonLamp.values()) {
			GhostFire fire = this.dragon.fires().at(lamp);
			if (fire != null && fire.state() == GhostFire.State.KEPT && skipped++ == which && this.peril.go(lamp, to, SHAKEN)) {
				return;
			}
		}
	}

	/** Whatever of its lies on the ground about it is drawn to its breast, and tied there again. */
	private void draws(final ServerLevel level) {
		Vec3 breast = this.dragon.where("chest");
		for (GhostFire fire : List.copyOf(this.dragon.fires().loose())) {
			if (fire.state() != GhostFire.State.LOST) {
				continue;
			}
			double far = fire.middle().distanceTo(breast);
			if (far < HOME) {
				if (this.dragon.fires().tie(fire)) {
					this.taken++;
				}
			} else if (far < DRAWS) {
				fire.drawTo(breast);
			}
		}
	}

	/** How many it has drawn in since the move began. */
	int taken() {
		return this.taken;
	}

	/** Shakes up to two of its lamps off, to lie in wait where whoever it is after is going to want to be. */
	private void lays(final ServerLevel level) {
		LivingEntity to = this.meant();
		if (to == null || this.dragon.phase() == DragonPhase.WHITE) {
			return;
		}
		List<Vec3> places = new ArrayList<>();
		Vec3 off = to.position().subtract(this.dragon.position()).multiply(1.0, 0.0, 1.0).normalize();
		Vec3 across = new Vec3(-off.z, 0.0, off.x);
		// one where it said, and the other to the far side of them: never under anybody's feet
		places.add(this.act.at().distanceTo(to.position()) > 4.0 ? this.act.at() : to.position().add(off.scale(3.0)).add(across.scale(4.6)));
		places.add(to.position().add(off.scale(3.0)).subtract(across.scale(4.6)));
		for (Vec3 place : places) {
			GhostFire fire = this.loosest();
			if (fire == null || !this.peril.lays(1) || this.dragon.fires().hanging() <= 2) {
				return;
			}
			this.dragon.fires().lay(fire, this.ground(level, place));
		}
	}

	private @Nullable GhostFire loosest() {
		for (int i = DragonLamp.COUNT - 1; i >= 0; i--) {
			GhostFire fire = this.dragon.fires().at(DragonLamp.of(i));
			if (fire != null && fire.state() == GhostFire.State.KEPT) {
				return fire;
			}
		}
		return null;
	}

	private Vec3 ground(final ServerLevel level, final Vec3 at) {
		HitResult hit = level.clip(new ClipContext(at.add(0.0, 4.0, 0.0), at.subtract(0.0, 6.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.dragon));
		return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation();
	}

	/** The wind of its wings comes down: whoever is under it is driven off, and so is whatever burns there. */
	private void blows(final ServerLevel level) {
		Vec3 under = SaltFire.from(this.dragon.position(), this.dragon.getYRot(), 0.0, 5.0);
		for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, new AABB(under, under).inflate(BLOWS, 24.0, BLOWS))) {
			Vec3 away = each.position().subtract(under).multiply(1.0, 0.0, 1.0);
			double far = away.length();
			boolean lost = each instanceof GhostFire fire && fire.state() == GhostFire.State.LOST && fire.dragon() == this.dragon;
			if (far > BLOWS || !lost && !DragonBlows.harms(each)) {
				continue;
			}
			if (ComradeSongs.stands(each)) {
				continue;
			}
			double hard = BLOWN * (1.0 - 0.6 * far / BLOWS);
			away = far < 0.2 ? SaltFire.from(Vec3.ZERO, this.dragon.getYRot(), 0.0, 1.0) : away.scale(1.0 / far);
			each.push(away.x * hard, 0.16, away.z * hard);
			each.syncVelocity = true;
		}
	}
}
