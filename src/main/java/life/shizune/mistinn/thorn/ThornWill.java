package life.shizune.mistinn.thorn;

import java.util.function.IntFunction;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.living.Channel;
import life.shizune.mistinn.stamina.RollService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What the thorncrown is after, and what comes of the moves it makes for it beyond the blows themselves: the thorns it
 * leaves, sends and calls home, and where it comes down when it has gone up.
 */
final class ThornWill {
	/** The shares of its health at which it goes on to the next stretch of a fight. */
	private static final float[] STAGES = {0.75F, 0.5F, 0.25F};
	/** How hard it has to run into something to be brought up by it, in metres a second. */
	private static final float STUNS = 9.0F;
	/** How many places it keeps black, once it has them, and does not spend on the ground: they are for the end. */
	private static final int SAVES = 3;
	/** How much more there is in a blow of a place that has gone black. */
	private static final float ARMED = 1.25F;
	/** How many thorns leave its tail together, how much of what grows there goes with them, and when it lets go at the latest. */
	private static final int FLINGS = 5;
	private static final float THINS = 0.5F;
	private static final float FROM = 1.1F;
	private static final float LATEST = 1.95F;
	/** How near the club has to be to the way to them for it to let go, as a cosine. */
	private static final double LINED_UP = 0.75;
	/** How far short of somebody it comes down for its arms to fall on them, and how long that takes. */
	private static final double SHORT_OF = 4.5;
	private static final int STOOPS_IN = 16;
	/** How far ahead of its feet its paws are as it comes down. */
	private static final double PAWS = 6.5;

	/** How long it keeps hold of somebody it has taken in the water, how fast it goes down with them, and how near its jaws they are held. */
	private static final int HOLDS_ON = 18;
	private static final double SINKS = 0.34;
	private static final double IN_ITS_TEETH = 0.35;

	final ThornStakes stakes;
	private final Thorncrown crown;
	private final ThornLie lie;
	private final ThornMind mind;
	private int seen = -1;
	/** How far the present move has got with what it leaves behind, step by step. */
	private int step;
	private boolean flung;
	private @Nullable IntFunction<Vec3> meant;
	private final ThornErrand errand;
	private final ThornLoad load;
	private final ThornScore.Ears ears;
	private @Nullable LivingEntity held;
	private int holds;

	ThornWill(final Thorncrown crown) {
		this.crown = crown;
		this.lie = new ThornLie(crown);
		this.stakes = new ThornStakes(crown, this.lie);
		this.mind = new ThornMind(crown, this, this.lie);
		this.errand = new ThornErrand(crown, this, this.mind, this.lie);
		this.load = new ThornLoad(crown);
		this.ears = new ThornScore.Ears(crown);
	}

	ThornErrand errand() {
		return this.errand;
	}

	ThornLoad load() {
		return this.load;
	}

	ThornScore.Ears ears() {
		return this.ears;
	}

	ThornMind mind() {
		return this.mind;
	}

	ThornLie lie() {
		return this.lie;
	}

	/** How far the fight has gone: 0 at first, 3 at the last. A visitor goes through all of it in what it stays to lose. */
	int stage() {
		float share = this.crown.getHealth() / this.crown.getMaxHealth();
		share = this.crown.visiting() ? (share - Thorncrown.STAYS_FOR) / (1.0F - Thorncrown.STAYS_FOR) : share;
		int stage = 0;
		while (stage < STAGES.length && share <= STAGES[stage]) {
			stage++;
		}
		return stage;
	}

	void tick(final ServerLevel level) {
		this.stakes.tick();
		this.mind.watch(level);
		boolean taken = this.errand.tick(level);
		ThornQuarry foe = this.mind.foe();
		this.crown.setTarget(taken ? this.errand.bides() ? null : this.errand.prey() : foe == null ? null : foe.who);
		float hard = this.crown.ranInto();
		if (hard > STUNS && this.crown.doing() == ThornMove.CHARGE) {
			// it has put its head to something that did not give
			this.mind.bumped();
			this.crown.shaken(0.8F);
			this.crown.perform(ThornMove.STAGGER);
		}
		this.goesOn(level);
		this.drags();
		if (!taken) {
			this.mind.tick(level);
		}
	}

	// ── What its moves leave behind ────────────────────────────────

	/** It begins on this of its own accord, for this hunter. */
	void begun(final ThornMove move, final boolean flings, final @Nullable ThornQuarry one) {
		this.sent(move, flings, one == null ? null : ahead -> one.at(this.crown.level().getGameTime(), ahead));
	}

	/** It begins on this, for something that is going to be there so many ticks from now. */
	void sent(final ThornMove move, final boolean flings, final @Nullable IntFunction<Vec3> there) {
		this.flung = flings;
		this.meant = there;
	}

	/** Whatever a move does besides striking, at the moments it does it. */
	private void goesOn(final ServerLevel level) {
		if (this.crown.times() != this.seen) {
			this.seen = this.crown.times();
			this.step = 0;
		}
		float moment = this.crown.moment();
		switch (this.crown.doing()) {
			case TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT -> this.flings(level, moment);
			case RECALL -> {
				if (this.passes(0, moment, ThornStakes.STIRS * 0.05F)) {
					this.stakes.stir();
				}
				if (this.passes(1, moment, ThornStakes.COMES * 0.05F)) {
					this.stakes.call();
				}
			}
			case BRISTLES -> {
				if (this.passes(0, moment, 1.33F)) {
					for (int i = 0; i < 3; i++) {
						this.crown.wounds().mend(0.4F);
					}
				}
			}
			case PLANT -> {
				if (this.passes(0, moment, 2.86F)) {
					this.stakes.sets(this.crown.where("hoof1_l"), false);
				}
			}
			case SOAR -> this.steers(moment);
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

	/** Lets go of what grows on its tail as that comes round to them. */
	private void flings(final ServerLevel level, final float moment) {
		if (!this.flung || this.meant == null || moment < FROM) {
			return;
		}
		Vec3 club = this.crown.where(this.crown.broken(ThornPart.TAIL) ? "tail12" : "club");
		Vec3 feet = this.crown.position();
		Vec3 out = club.subtract(feet).multiply(1.0, 0.0, 1.0).normalize();
		Vec3 at = this.meant.apply((int) (this.meant.apply(0).distanceTo(club) / ThornStakes.FAST));
		if (out.dot(at.subtract(feet).multiply(1.0, 0.0, 1.0).normalize()) < LINED_UP && moment < LATEST) {
			return;
		}
		this.flung = false;
		boolean black = this.crown.hard(ThornQuarter.TAIL);
		this.stakes.flings(level, club, at.add(0.0, 0.6, 0.0), FLINGS, black);
		this.crown.wounds().thins(ThornQuarter.TAIL, THINS);
	}

	/** Whoever it has in its teeth in the water goes down with it, for as long as it can keep hold of them. */
	private void drags() {
		if (this.held == null) {
			return;
		}
		if (--this.holds <= 0 || !this.held.isAlive() || this.crown.doing() != ThornMove.LUNGE || this.held instanceof Player player && RollService.rolling(player)) {
			this.held = null;
			return;
		}
		Vec3 to = this.crown.where("jaw").subtract(this.held.position()).multiply(1.0, 0.0, 1.0).scale(IN_ITS_TEETH);
		this.held.setDeltaMovement(to.x, -SINKS, to.z);
		this.held.syncVelocity = true;
	}

	/** Up there it turns to where they are going to be. */
	private void steers(final float moment) {
		if (moment > 1.2F && this.meant != null) {
			Vec3 at = this.meant.apply(STOOPS_IN);
			this.crown.walks(0.0F, ThornSteps.yaw(this.crown.position(), at), true);
			this.crown.aimAt(at.add(0.0, 1.0, 0.0));
		}
	}

	/** It has just begun to come down: it comes down on them, or as near to them as that will take it. */
	void stoops() {
		if (this.meant != null) {
			Vec3 at = this.meant.apply(STOOPS_IN);
			double far = at.subtract(this.crown.position()).horizontalDistance();
			double high = this.crown.high();
			double up = Math.min(at.y - this.crown.getY() + high, high - 1.0);
			double ahead = 9.0;
			double arms = SHORT_OF;
			if (up > 3.0) {
				// they are up on something: it is to have its paws on them as it goes by
				float when = 0.2F;
				while (when < 0.88F && -ThornMove.STOOP.clip.at(Channel.GO_UP, when) * high / 8.0 < high - up) {
					when += 0.02F;
				}
				ahead = Math.max(1.0, ThornMove.STOOP.clip.at(Channel.GO_AHEAD, when));
				arms = PAWS;
			}
			this.crown.goes((float) Math.clamp((far - arms) / ahead, 0.0, 2.8), 1.0F);
			this.crown.aimAt(at.add(0.0, 1.0, 0.0));
		}
	}

	/** How much more there is in what it does now for what has gone black. */
	float weighs(final ThornMove move) {
		boolean armed = switch (move) {
			case SLAM_LEFT, RAKE_LEFT -> this.crown.hard(ThornQuarter.LEFT_ARM);
			case SLAM_RIGHT, RAKE_RIGHT -> this.crown.hard(ThornQuarter.RIGHT_ARM);
			case SLAMS, POUNCE, STOOP -> this.crown.hard(ThornQuarter.LEFT_ARM) || this.crown.hard(ThornQuarter.RIGHT_ARM);
			case TAIL_DOWN, TAIL_ROUND_LEFT, TAIL_ROUND_RIGHT -> this.crown.hard(ThornQuarter.TAIL);
			case GORE -> this.crown.hard(ThornQuarter.LEFT_CROWN) || this.crown.hard(ThornQuarter.RIGHT_CROWN);
			default -> false;
		};
		return armed ? ARMED : 1.0F;
	}

	/** A weight of its has just come down here: what was black on it breaks off in the ground, and stands there. */
	void came(final ServerLevel level, final ThornMove move, final Vec3 at) {
		float ahead = this.crown.getYRot();
		switch (move) {
			case SLAM_LEFT -> this.sheds(ThornQuarter.LEFT_ARM, null, at, 4.8, 3, ahead, 110.0F);
			case SLAM_RIGHT -> this.sheds(ThornQuarter.RIGHT_ARM, null, at, 4.8, 3, ahead, 110.0F);
			case SLAMS -> this.sheds(ThornQuarter.LEFT_ARM, ThornQuarter.RIGHT_ARM, at, 7.0, 5, ahead, 150.0F);
			case POUNCE, STOOP -> this.sheds(ThornQuarter.LEFT_ARM, ThornQuarter.RIGHT_ARM, at, 6.5, 4, ahead, 130.0F);
			case TAIL_DOWN -> this.sheds(ThornQuarter.TAIL, null, at, 4.4, 3, ahead + 180.0F, 110.0F);
			case FUNERAL -> {
				int black = this.crown.hardened();
				if (black > 0) {
					this.stakes.round(at, 10.5, Math.min(12, 2 + black * 2), ahead, 360.0F, true);
					this.crown.wounds().spend();
				}
			}
			default -> {
			}
		}
	}

	private void sheds(final ThornQuarter one, final @Nullable ThornQuarter two, final Vec3 at, final double far, final int many, final float middle, final float over) {
		if (this.crown.hardened() >= SAVES) {
			return;
		}
		boolean first = this.crown.wounds().sheds(one);
		boolean second = two != null && this.crown.wounds().sheds(two);
		if (first || second) {
			this.stakes.round(at, far, many, middle, over, true);
		}
	}

	// ── What it hears of ───────────────────────────────────────────

	void harmed(final LivingEntity victim) {
		this.mind.harmed(victim);
		if (victim instanceof GreatBeast beast) {
			this.errand.butcher().met(beast);
		}
		if (this.crown.doing() == ThornMove.LUNGE && this.crown.swims() && !(victim instanceof GreatBeast)) {
			this.held = victim;
			this.holds = HOLDS_ON;
		}
		if (this.crown.doing() == ThornMove.SOAR && !victim.onGround() && victim instanceof Player) {
			// what is up there with it comes down with it
			victim.stopRiding();
			victim.setDeltaMovement(victim.getDeltaMovement().x * 0.3, -1.1, victim.getDeltaMovement().z * 0.3);
			victim.syncVelocity = true;
		}
	}

	void wounded(final DamageSource source, final float harm) {
		ThornQuarry one = this.mind.of(source.getEntity());
		if (one != null && harm > 0.0F) {
			one.dealt(harm, this.crown.level().getGameTime());
			this.errand.struck(harm);
		}
	}

	/** It is over, for this time, and the hunters had the better of it or not: what it has learned of them is kept. */
	void over(final boolean won) {
		this.mind.keeps(won);
		if (this.crown.level() instanceof ServerLevel level) {
			this.stakes.crumble(level);
		}
	}

	/** Which way somebody is from it, as it faces. */
	static float toward(final Thorncrown crown, final Vec3 at) {
		return Mth.wrapDegrees(ThornSteps.yaw(crown.position(), at) - crown.getYRot());
	}
}
