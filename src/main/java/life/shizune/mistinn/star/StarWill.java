package life.shizune.mistinn.star;

import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.registry.StarSounds;
import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What the starwake is after, and what comes of the moves it makes for it beyond the blows of its body: how much there is in it
 * to burn and where that goes, whom it throws back as it lets go, and when it goes up to where it came from, and comes back.
 */
final class StarWill {
	/** As much as it holds while there is nothing broken off it. */
	static final int MOST = 3;
	/** The shares of its health at which it goes on to the next stretch of a fight. */
	private static final float[] STAGES = {0.66F, 0.33F};
	/** How far off it sees somebody, and how long after the last of them it has forgotten it all, in ticks. */
	private static final double NOTICES = 44.0;
	private static final int FORGETS = 200;
	/** How often it shows itself when there is nobody there, in ticks. */
	private static final int SHOWS = 900;
	/** When in each of these it does what it does, in seconds. */
	private static final float FILLS = 2.72F;
	private static final float LETS_GO = 0.84F;
	private static final float COMES_ABOUT = 1.95F;
	static final float STRIKES = 0.62F;
	/** For how long before it has settled where something goes it looks where they are, in seconds, and how far ahead of them it goes, in ticks. */
	private static final float LOOKS = 0.55F;
	private static final int LEADS = 5;
	private static final int ROLLS = 3;
	/** How far before it, how far to either side and how hard somebody is thrown back by what comes out of its hands. */
	private static final double THROWN_FAR = 24.0;
	private static final double THROWN_WIDE = 8.0;
	private static final double THROWS = 1.25;
	/** How long it is up there before it has settled where it comes down, and how long it is from then until it comes, in ticks. */
	private static final int SEEKS = 32;
	private static final int COMES = 12;
	/** Where what comes down comes from: so far off along the ground, and so far up. */
	private static final double FROM = 32.0;
	private static final double ABOVE = 28.0;
	/** How much further out than that it comes about, and how much of its way there it leaves to the last of the time. */
	private static final double OUT = 64.0;
	private static final double HURRIES = 1.5;
	/** How long it is between two of those once there is not much left of it, and how long it waits for the sky to be open before it lets it go, in ticks. */
	private static final int AGAIN = 1500;
	private static final int WAITS = 700;
	static final DustParticleOptions PALE = new DustParticleOptions(0xCFEFFF, 1.5F);
	static final DustParticleOptions BLUE = new DustParticleOptions(0x3E8CFF, 1.9F);

	private final Starwake star;
	private final Lie lie;
	private final StarMind mind;
	private final StarPilot pilot;
	private int gas = MOST;
	private int seen = -1;
	private int step;
	private int stage;
	private boolean bides;
	private boolean fights;
	private int alone;
	/** Whether it means to go up, since when, and when it last did; where it comes down, and from which way. */
	private boolean wants;
	private boolean rising;
	private int wantedAt;
	private int wentAt;
	private Vec3 mark = Vec3.ZERO;
	private Vec3 rose = Vec3.ZERO;
	private Vec3 way = new Vec3(0.0, 0.0, 1.0);

	StarWill(final Starwake star) {
		this.star = star;
		this.lie = new Lie(star);
		this.mind = new StarMind(star, this, this.lie);
		this.pilot = new StarPilot(star, this, this.lie);
	}

	StarMind mind() {
		return this.mind;
	}

	StarPilot pilot() {
		return this.pilot;
	}

	// ── What there is in it ────────────────────────────────────────

	int gas() {
		return this.gas;
	}

	/** As much as it can hold: less for every arm that has nothing left to burn it in. */
	int most() {
		return MOST - (this.star.broken(StarPart.LEFT_BLADES) ? 1 : 0) - (this.star.broken(StarPart.RIGHT_BLADES) ? 1 : 0);
	}

	void holds() {
		this.gas = Math.min(this.gas, this.most());
	}

	void empties() {
		this.gas = 0;
	}

	/** How far the fight has gone: 0 at first, 2 at the last. */
	int stage() {
		float share = this.star.getHealth() / this.star.getMaxHealth();
		int now = 0;
		while (now < STAGES.length && share <= STAGES[now]) {
			now++;
		}
		return now;
	}

	// ── Each tick ──────────────────────────────────────────────────

	/** It does no more than it is told. */
	void bides(final boolean still) {
		this.bides = still;
	}

	boolean fights() {
		return this.fights;
	}

	void tick(final ServerLevel level) {
		this.mind.watch(level);
		Quarry foe = this.mind.foe();
		this.fights = !this.bides && this.begins(foe);
		this.star.setTarget(this.fights && foe != null ? foe.who : null);
		int now = this.stage();
		if (now > this.stage) {
			this.stage = now;
			this.wants = true;
			this.wantedAt = this.star.tickCount;
		}
		this.goesOn(level, foe);
		if (this.fights) {
			this.mind.tick(level);
		} else if (!this.bides && this.star.aloft() && this.star.doing() == StarMove.NONE) {
			this.pilot.tick(level, null);
		}
	}

	/** Whether it is at it: from when somebody has come near enough until there has been nobody for a while. */
	private boolean begins(final @Nullable Quarry foe) {
		if (foe == null || !this.fights && foe.at().distanceTo(this.star.position()) > NOTICES) {
			if (++this.alone > FORGETS && this.alone % SHOWS == 0 && this.star.doing() == StarMove.NONE) {
				this.star.perform(StarMove.SHOWS);
			}
			this.star.walks(0.0F, this.star.getYRot(), false);
			return false;
		}
		if (this.alone > 0 && !this.fights) {
			this.mind.meets();
			this.gas = this.most();
			this.star.lookAt(foe.who);
			if (this.star.doing().idle()) {
				this.star.perform(StarMove.ROAR);
			}
		}
		this.alone = 0;
		return true;
	}

	// ── What its moves do besides striking ─────────────────────────

	/** It has just begun on this. */
	void begun(final StarThought.Option option) {
		this.gas = Math.max(0, this.gas - option.move.costs());
		if (option.move == StarMove.RECOIL || option.move == StarMove.TAKE_OFF) {
			this.pilot.goesUp();
			this.star.wounds().goesUp();
		}
	}

	private void goesOn(final ServerLevel level, final @Nullable Quarry foe) {
		StarMove move = this.star.doing();
		if (this.star.times() != this.seen) {
			this.seen = this.star.times();
			this.step = 0;
			if (this.rising && move != StarMove.ASCEND && move != StarMove.GONE) {
				// it was kept from that, and has not given it up
				this.wants = true;
				this.wantedAt = this.star.tickCount;
			}
			this.rising = move == StarMove.ASCEND;
		}
		float moment = this.star.moment();
		if ((move.winged() || move == StarMove.BURST) && !move.down() && this.star.ranInto() > StarPilot.HARD) {
			this.star.wounds().runsInto();
			return;
		}
		if (move == StarMove.PASS || move == StarMove.CUT || move == StarMove.SHEAR_LEFT || move == StarMove.SHEAR_RIGHT) {
			this.pilot.keeps(foe);
		}
		this.settles(level, move, moment, foe);
		switch (move) {
			case INTAKE -> {
				if (this.passes(0, moment, FILLS)) {
					this.gas = this.most();
				}
			}
			case RECOIL -> {
				if (this.passes(0, moment, LETS_GO)) {
					this.throwsBack(level);
				}
			}
			case LAND, DROP -> {
				if (this.passes(0, moment, 0.1F)) {
					this.pilot.down();
				}
				if (this.passes(1, moment, move == StarMove.LAND ? 0.6F : 1.22F)) {
					this.star.shaken(0.7F);
				}
			}
			case GONE -> this.isGone(level, foe);
			case COMET -> {
				if (this.passes(0, moment, STRIKES)) {
					this.lands(level);
				}
			}
			default -> {
			}
		}
	}

	/** While what burns on it is out it keeps its eye on them; and as that comes back it has settled where it goes, and goes by nothing they do any more. */
	private void settles(final ServerLevel level, final StarMove move, final float moment, final @Nullable Quarry foe) {
		if (foe != null && move == StarMove.RECOIL && moment > LETS_GO && moment < COMES_ABOUT) {
			// thrown back off them it keeps its head to them
			this.star.looksFor(StarSteps.yaw(this.star.position(), foe.at(level.getGameTime(), LEADS)));
		}
		if (foe == null || move.settles() <= 0.0F || moment > move.settles() || moment < move.settles() - LOOKS) {
			return;
		}
		// it goes a little ahead of somebody at the end of a roll, and not as far as the whole of one would take them: whoever has only begun on theirs is out of it
		Vec3 them = foe.at(level.getGameTime(), foe.does(PlayerAction.ROLL) ? ROLLS : LEADS);
		this.star.aimAt(them.add(0.0, 1.0, 0.0));
		if (move == StarMove.CUT) {
			this.star.looksFor(StarSteps.yaw(this.star.position(), them));
		}
	}

	/** Whether this step of a move is to be taken now, and has not been. */
	private boolean passes(final int number, final float moment, final float at) {
		if (this.step != number || moment < at) {
			return false;
		}
		this.step++;
		return true;
	}

	/** What throws it back throws whoever is before it the other way. */
	private void throwsBack(final ServerLevel level) {
		this.star.shaken(0.6F);
		for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, new AABB(this.star.position(), this.star.position()).inflate(THROWN_FAR), StarBlows::hurts)) {
			double[] at = StarSight.local(this.star.position(), this.star.getYRot(), each.position());
			if (at[1] > 2.0 && at[1] < THROWN_FAR && Math.abs(at[0]) < THROWN_WIDE && each.getY() < this.star.getY() + 8.0) {
				double much = THROWS * (1.0 - 0.6 * at[1] / THROWN_FAR);
				Vec3 to = StarSight.world(Vec3.ZERO, this.star.getYRot(), at[0] * 0.08, 1.0).normalize().scale(much);
				each.push(to.x, 0.28, to.z);
				each.syncVelocity = true;
			}
		}
	}

	// ── Up where it came from ──────────────────────────────────────

	/** With so much of it gone it goes up; whether it has begun on that. */
	boolean rises(final StarSight sight) {
		int now = this.star.tickCount;
		if (!this.wants && this.stage == STAGES.length && now - this.wentAt > AGAIN) {
			this.wants = true;
			this.wantedAt = now;
		}
		if (!this.wants) {
			return false;
		}
		if (now - this.wantedAt > WAITS) {
			this.wants = false;
			this.wentAt = now;
			return false;
		}
		Vec3 them = sight.foe().at();
		if (!this.pilot.rested() || !this.sky(this.star.position()) || !this.sky(them) || this.comesFrom(them) == null) {
			return false;
		}
		this.wants = false;
		this.wentAt = now;
		this.star.perform(StarMove.ASCEND);
		return true;
	}

	private boolean sky(final Vec3 at) {
		return this.star.level().canSeeSky(net.minecraft.core.BlockPos.containing(at.x, at.y + 3.0, at.z));
	}

	/** The way it can come down to here with nothing much between: first the way it is going, and then any other. */
	private @Nullable Vec3 comesFrom(final Vec3 to) {
		for (int i = 0; i < 8; i++) {
			double turn = Math.toRadians(-this.star.getYRot() + (i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * 45.0);
			Vec3 goes = new Vec3(Math.sin(turn), 0.0, Math.cos(turn));
			if (this.lie.lands(to.add(goes.scale(5.0))) && this.sky(to.subtract(goes.scale(FROM * 0.5)))) {
				return goes;
			}
		}
		return null;
	}

	/** It goes out over the sky and comes about there, and the place it will come down at goes along the ground after them; until it has made up its mind, and then no more. */
	private void isGone(final ServerLevel level, final @Nullable Quarry foe) {
		int gone = Math.round(this.star.moment() * 20.0F);
		if (this.step == 0) {
			this.step++;
			this.rose = this.star.position();
			this.turnsTo(foe == null ? this.rose : foe.at());
		}
		if (gone < SEEKS && foe != null) {
			Vec3 them = foe.at(level.getGameTime(), 8);
			float top = this.lie.top(them.x, them.z, them.y);
			this.mark = new Vec3(them.x, Float.isNaN(top) ? them.y : top, them.z);
			this.star.aimAt(this.mark);
		}
		if (this.step == 1 && gone >= SEEKS) {
			this.step++;
			StarNoise.says(level, this.mark, StarSounds.FALLS, 1.0F);
		}
		double share = Math.pow(Math.min(1.0, gone / (double) (SEEKS + COMES)), HURRIES);
		Vec3 from = this.mark.subtract(this.way.scale(FROM)).add(0.0, ABOVE, 0.0);
		Vec3 by = this.mark.subtract(this.way.scale(FROM + OUT)).add(0.0, ABOVE + OUT * ABOVE / FROM, 0.0);
		this.star.crosses(this.rose.lerp(by, share).lerp(by.lerp(from, share), share));
		if (gone >= SEEKS + COMES) {
			this.star.perform(StarMove.COMET);
			this.star.aimAt(this.mark);
		}
	}

	/** It settles from which way it comes down to here. */
	private void turnsTo(final Vec3 at) {
		this.mark = at;
		Vec3 goes = this.comesFrom(at);
		this.way = goes == null ? this.way : goes;
	}

	private void lands(final ServerLevel level) {
		this.gas = 0;
		this.pilot.down();
		this.star.shaken(1.0F);
		Vec3 at = this.star.position();
		level.sendParticles(ParticleTypes.SONIC_BOOM, at.x, at.y + 2.0, at.z, 7, 4.0, 1.2, 4.0, 0.0);
		motes(level, at, 260, 9.0);
		level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 1.0, at.z, 14, 5.0, 0.6, 5.0, 0.0);
	}

	/** Grains of what it is made of, going every way. */
	static void motes(final ServerLevel level, final Vec3 at, final int many, final double wide) {
		level.sendParticles(BLUE, at.x, at.y, at.z, many, wide * 0.4, 1.3, wide * 0.4, 0.02);
		level.sendParticles(PALE, at.x, at.y, at.z, many / 2, wide * 0.4, 1.5, wide * 0.4, 0.02);
		level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.6, at.z, many / 3, wide * 0.35, 0.8, wide * 0.35, 0.12);
	}

	// ── What it hears of ───────────────────────────────────────────

	void harmed(final LivingEntity victim) {
		this.mind.harmed(victim);
	}

	/** A blow has done it this much harm. */
	void wounded(final DamageSource source, final float harm) {
		Quarry one = this.mind.of(source.getEntity());
		if (harm > 0.0F && source.getEntity() instanceof Player && one != null) {
			one.dealt(harm, this.star.level().getGameTime());
		}
	}

	/** It is over, for this time, and the hunters had the better of it or not: what it has learned of them is kept. */
	void over(final boolean won) {
		this.mind.keeps(won);
	}
}
