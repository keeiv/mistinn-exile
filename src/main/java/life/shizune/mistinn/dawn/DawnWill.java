package life.shizune.mistinn.dawn;

import java.util.Objects;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.wits.Coming;
import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What the dawnmane is after, and what comes of the moves it makes for it beyond the blows themselves: the prints it leaves,
 * the way back to them, who it calls, when it burns and where it comes down when it has gone up.
 */
final class DawnWill {
	/** The shares of its health at which it goes on to the next stretch of a fight. */
	private static final float[] STAGES = {0.75F, 0.5F, 0.25F};
	/** How hard it has to run into something to be brought up by it, in metres a second. */
	private static final float STUNS = 10.0F;
	/** How far ahead of its feet its paws are as it comes down from up there, and how far that has carried it by then. */
	private static final double PAWS = 4.4;
	private static final double AHEAD = 9.0;
	/** How long it is from the first of its coming down until it is there, in ticks. */
	private static final int PLUNGES = 17;
	private static final int BREAKS = 23;
	/** When in each of these it does what it does. */
	private static final float KINDLES = 1.44F;
	private static final float CALLS = 0.96F;
	private static final float LANDS = 1.14F;
	/** How far out from it the light of a daybreak stands up, one ring after another, and for how long, in ticks. */
	private static final double[] ROUND = {5.0, 9.5, 14.0};
	private static final int STANDS = 13;

	private final Dawnmane dawn;
	private final Lie lie;
	private final DawnPrints prints;
	private final DawnPack pack;
	private final DawnMind mind;
	private final DawnAlone alone;
	private final DawnErrand errand;
	private final DawnDeep deep;
	private int seen = -1;
	/** How far the present move has got with what it does besides striking, step by step. */
	private int step;
	private int trod;

	DawnWill(final Dawnmane dawn) {
		this.dawn = dawn;
		this.lie = new Lie(dawn);
		this.prints = new DawnPrints(dawn, this.lie);
		this.pack = new DawnPack(dawn, this.lie);
		this.mind = new DawnMind(dawn, this, this.lie);
		this.alone = new DawnAlone(dawn, this.mind, this.lie);
		this.errand = new DawnErrand(dawn, this, this.lie);
		this.deep = new DawnDeep(dawn, this.lie);
	}

	DawnPrints prints() {
		return this.prints;
	}

	DawnPack pack() {
		return this.pack;
	}

	DawnMind mind() {
		return this.mind;
	}

	DawnAlone alone() {
		return this.alone;
	}

	/** What it has come for, when it has come to a hunt that is not its own. */
	DawnErrand errand() {
		return this.errand;
	}

	/** Whether it goes about on the water or on the bed of it. */
	DawnDeep deep() {
		return this.deep;
	}

	/** How far the fight has gone: 0 at first, 3 at the last. */
	int stage() {
		float share = this.dawn.summons().share();
		int stage = 0;
		while (stage < STAGES.length && share <= STAGES[stage]) {
			stage++;
		}
		return stage;
	}

	void tick(final ServerLevel level) {
		this.prints.tick();
		boolean fell = this.mind.watch(level);
		Quarry foe = this.mind.foe();
		boolean fights = this.dawn.visiting() ? this.errand.tick(foe) : this.alone.tick(foe, fell);
		this.dawn.setTarget(fights && foe != null ? foe.who : null);
		float hard = this.dawn.ranInto();
		if (hard > STUNS && this.dawn.doing() == DawnMove.RUSH) {
			// it has put its head to something that did not give
			this.mind.bumped();
			this.dawn.shaken(0.8F);
			this.dawn.perform(DawnMove.STAGGER);
		}
		this.deep.tick(level, fights ? foe : null);
		this.goesOn(level, foe);
		this.pack.tick(level, foe);
		if (fights) {
			this.mind.tick(level);
		}
	}

	// ── What its moves do besides striking ─────────────────────────

	private void goesOn(final ServerLevel level, final @Nullable Quarry foe) {
		if (this.dawn.times() != this.seen) {
			this.seen = this.dawn.times();
			this.step = 0;
			this.trod = 0;
		}
		DawnMove move = this.dawn.doing();
		float moment = this.dawn.moment();
		this.treads(move, moment);
		switch (move) {
			case RETURN -> this.goesBack(moment);
			case FLARE -> {
				if (this.passes(0, moment, 1.12F)) {
					this.dawn.embers().spend(DawnRepertoire.FLARES);
				}
			}
			case IGNITE -> {
				if (this.passes(0, moment, KINDLES)) {
					this.dawn.embers().ignite();
				}
			}
			case PACK -> {
				if (this.passes(0, moment, CALLS) && foe != null) {
					this.dawn.embers().spend(DawnRepertoire.CALLS);
					this.pack.calls(foe);
				}
			}
			case TREAD -> this.climbs(moment, foe);
			case DAYBREAK_RISE -> this.follows(moment > 1.6F, foe, BREAKS + Math.round((move.clip().length - moment) * 20.0F));
			case DAYBREAK -> {
				if (this.passes(0, moment, LANDS)) {
					this.breaks(level);
				}
				for (int i = 0; i < ROUND.length; i++) {
					if (this.passes(i + 1, moment, LANDS + 0.05F + i * 0.15F)) {
						this.stands(ROUND[i]);
					}
				}
			}
			default -> {
			}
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

	/** Leaves a print wherever this move treads hard enough to. */
	private void treads(final DawnMove move, final float moment) {
		float[] when = DawnTracks.when(move);
		while (this.trod < when.length && moment >= when[this.trod]) {
			int step = this.trod++;
			if (DawnTracks.leaves(step, this.dawn.paws())) {
				Vec3 on = Vec3.directionFromRotation(0.0F, this.dawn.getYRot()).scale(DawnTracks.fore(move, when[step]) ? DawnTracks.PAWS : 0.0);
				this.prints.lay(this.dawn.position().add(on), this.dawn.getYRot());
			}
		}
	}

	/** Leaves one here as it runs; whether it did. */
	boolean treads(final Vec3 at) {
		return this.dawn.paws() != 0 && this.prints.lay(at, this.dawn.getYRot());
	}

	/** On its way back to a print: if that has been put out under it, there is nothing there for it to be in. */
	private void goesBack(final float moment) {
		if (moment < DawnLight.GOES && this.prints.lost()) {
			this.prints.quiet();
			this.dawn.perform(DawnMove.TRIP);
			return;
		}
		if (this.passes(0, moment, DawnLight.THERE)) {
			this.prints.taken();
		}
	}

	/** Up, over prints of its own in the air. */
	private void climbs(final float moment, final @Nullable Quarry foe) {
		if (this.passes(0, moment, 0.02F)) {
			this.dawn.embers().spend(DawnRepertoire.TREADS);
		}
		if (this.passes(1, moment, 0.55F) || this.passes(2, moment, 0.98F) || this.passes(3, moment, 1.42F)) {
			this.prints.treads(this.dawn.position(), this.dawn.getYRot());
		}
		this.follows(moment > 0.7F, foe, PLUNGES + Math.round((DawnMove.TREAD.clip().length - moment) * 20.0F));
	}

	/** Up there it turns to where they are going to be. */
	private void follows(final boolean up, final @Nullable Quarry foe, final int soon) {
		if (up && foe != null) {
			Vec3 at = foe.at(this.dawn.level().getGameTime(), Math.min(soon, 20));
			this.dawn.walks(0.0F, DawnSteps.yaw(this.dawn.position(), at), true);
			this.dawn.aimAt(at.add(0.0, 1.0, 0.0));
		}
	}

	/** It has just begun to come down: it comes down on them, or as near to them as that will take it, and where that is can be seen from now on. */
	void stoops(final DawnMove move) {
		Quarry foe = this.mind.foe();
		if (foe == null) {
			return;
		}
		Vec3 at = foe.at(this.dawn.level().getGameTime(), move == DawnMove.DAYBREAK ? BREAKS : PLUNGES);
		double far = at.subtract(this.dawn.position()).horizontalDistance();
		double high = this.dawn.high();
		double up = Math.min(at.y - this.dawn.getY() + high, high - 1.0);
		double ahead = AHEAD;
		if (up > 3.0) {
			// they are up on something: it is to have its paws on them as it goes by
			float when = 0.2F;
			while (when < move.clip().length && -move.clip().at(Channel.GO_UP, when) * high / 8.0 < high - up) {
				when += 0.02F;
			}
			ahead = Math.max(1.0, move.clip().at(Channel.GO_AHEAD, when));
		}
		float stride = (float) Math.clamp((far - PAWS) / ahead, 0.0, 3.2);
		this.dawn.goes(stride, 1.0F);
		this.dawn.aimAt(at.add(0.0, 1.0, 0.0));
		if (move == DawnMove.PLUNGE) {
			Coming blow = Coming.of(DawnKnows.BLOWS, move, 0.0, AHEAD + PAWS, stride, 0.0);
			if (blow != null) {
				this.mind.shows(foe, move, blow);
			}
		}
		if (this.dawn.level() instanceof ServerLevel level) {
			Vec3 lands = this.dawn.position().add(Vec3.directionFromRotation(0.0F, this.dawn.getYRot()).scale(stride * AHEAD + PAWS));
			float top = this.lie.top(lands.x, lands.z, at.y);
			double ground = Float.isNaN(top) ? at.y : top;
			ring(level, lands.x, ground, lands.z, move == DawnMove.DAYBREAK ? 13.0 : 7.0, 1);
			DawnPrint.stands(this.dawn, new Vec3(lands.x, ground + 0.03, lands.z), this.dawn.getYRot(), move == DawnMove.DAYBREAK ? BREAKS : PLUNGES);
		}
	}

	/** The light goes out from it over the ground, and stands up wherever it has come to. */
	private void stands(final double far) {
		int many = (int) Math.round(far * 1.1);
		for (int i = 0; i < many; i++) {
			double turn = Math.PI * 2.0 * i / many + far;
			Vec3 at = this.dawn.position().add(Math.sin(turn) * far, 0.0, Math.cos(turn) * far);
			float top = this.lie.top(at.x, at.z, at.y);
			if (!Float.isNaN(top) && Math.abs(top - at.y) < 4.0) {
				DawnPrint.stands(this.dawn, new Vec3(at.x, top + 0.03, at.z), (float) Math.toDegrees(-turn), STANDS);
			}
		}
	}

	/** All there was in it, at once; and then there is none. */
	private void breaks(final ServerLevel level) {
		Vec3 at = this.dawn.position();
		for (int i = 1; i <= 5; i++) {
			ring(level, at.x, at.y, at.z, i * 3.0, 2);
		}
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 1.0, at.z, 1, 0.0, 0.0, 0.0, 0.0);
		this.dawn.shaken(1.0F);
		this.dawn.embers().gutter();
	}

	private static void ring(final ServerLevel level, final double x, final double y, final double z, final double wide, final int each) {
		int count = (int) (wide * 7.0);
		for (int i = 0; i < count; i++) {
			double turn = i * Math.PI * 2.0 / count;
			level.sendParticles(DawnPrint.LIGHT, x + Math.cos(turn) * wide, y + 0.25, z + Math.sin(turn) * wide, each, 0.1, 0.15, 0.1, 0.02);
		}
	}

	/** One of those it has called goes for them: what they do about it is learned as if it were itself. */
	void shows(final Quarry foe, final DawnMove move) {
		this.mind.shows(foe, move, Objects.requireNonNull(Coming.of(DawnKnows.BLOWS, move, 0.0, 13.0, 1.0F, 0.0)));
	}

	// ── What it hears of ───────────────────────────────────────────

	/** A weight of its has just come down here. */
	void came(final Vec3 at) {
		this.dawn.shaken(0.7F);
	}

	void harmed(final LivingEntity victim) {
		this.mind.harmed(victim);
		if (this.dawn.doing() == DawnMove.TREAD && !victim.onGround() && victim instanceof Player) {
			// what is up there with it comes down with it
			victim.stopRiding();
			victim.setDeltaMovement(victim.getDeltaMovement().x * 0.3, -1.1, victim.getDeltaMovement().z * 0.3);
			victim.syncVelocity = true;
		}
	}

	void wounded(final DamageSource source, final float harm) {
		Quarry one = this.mind.of(source.getEntity());
		if (harm > 0.0F && source.getEntity() instanceof Player) {
			this.alone.struck();
			this.errand.struck(harm);
			if (one != null) {
				one.dealt(harm, this.dawn.level().getGameTime());
			}
		}
	}

	/** Somebody has put out a print of its: whatever it was at, it has seen who. */
	void snuffed(final @Nullable Entity by) {
		if (by instanceof Player) {
			this.alone.struck();
		}
	}

	/** It is over, for this time, and the hunters had the better of it or not: what it has learned of them is kept. */
	void over(final boolean won) {
		this.mind.keeps(won);
		this.pack.silenced();
		if (this.dawn.level() instanceof ServerLevel level) {
			this.prints.crumble(level);
		}
	}
}
