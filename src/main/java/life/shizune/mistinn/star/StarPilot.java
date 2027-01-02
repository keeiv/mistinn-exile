package life.shizune.mistinn.star;

import java.util.List;
import life.shizune.mistinn.wits.Coming;
import life.shizune.mistinn.wits.Guess;
import life.shizune.mistinn.wits.Lie;
import life.shizune.mistinn.wits.Quarry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * How it goes along on its jets, no higher over the ground than it has to. It goes out from somebody until there is room to come
 * about, comes about lying over on its side, and is not at them before they are right ahead of it and as far off as what it
 * means to do wants them. It is never up there for long: a turn or two, and it comes down on them or beside them, and has
 * nothing left.
 */
final class StarPilot {
	/** How much quicker it comes round there than on its feet, how fast it goes, in metres a second, and how high over what lies ahead. */
	static final float NIMBLE = 4.0F;
	static final float FAST = 20.0F;
	/** The same as it goes out, with nobody before it. */
	private static final float FASTEST = 26.0F;
	private static final double LOOKS = 20.0;
	/** For how long it sees what is ahead of it before it is there, in ticks. */
	private static final double SEES = 15.0;
	/** How often it comes by before it comes down, by how far the fight has gone, and how long it is up there at the most, in ticks. */
	private static final int[] PASSES = {1, 2, 2};
	private static final int[] LASTS = {160, 200, 200};
	private static final int OVERSTAYS = 50;
	/** How long it is on the ground again at the least before it goes up: that, and so much for every tick it was up. */
	private static final int STAYS = 200;
	private static final double FOR_EACH = 1.5;
	/** How far off somebody is to be when it begins on something, how far out of that is near enough, and how far to either side. */
	private static final double OFF = 32.0;
	private static final double ABOUT = 4.5;
	private static final double ASIDE = 1.7;
	/** How much nearer somebody comes while it goes back from them, and how much further out it goes than that before it comes about. */
	private static final double COMES_ON = 4.0;
	private static final double BEYOND = 5.0;
	/** How far to its side they are when it lets the blades of that arm run along the ground. */
	private static final double ARM = 13.0;
	/** How far ahead of their place now it goes for, in ticks. */
	private static final int LEADS = 14;
	/** How much ground has to be open about somebody, and how many ways out of so many. */
	private static final double ROOM = 28.0;
	private static final int WAYS = 12;
	private static final int OPEN = 8;
	private static final int ASKS = 40;
	/** How fast it has to have run into something to come down for it. */
	static final float HARD = 11.0F;
	/** How much higher than the ground under it somebody has to be for it to go up to them, and how high it goes. */
	private static final double RAISED = 2.5;
	private static final double HIGHEST = 22.0;
	/** How far under the top of the water somebody has to be for it to go down after them. */
	private static final double DEEP = 2.5;

	private final Starwake star;
	private final StarWill will;
	private final Lie lie;
	private int rose;
	private int ready;
	private int landed = -STAYS;
	private int passes;
	private int failed;
	private @Nullable StarMove plan;
	private boolean out;
	/** Whether whoever it is after has gone up something, and it after them. */
	private boolean raised;
	private int asked = -ASKS;
	private boolean open;

	StarPilot(final Starwake star, final StarWill will, final Lie lie) {
		this.star = star;
		this.will = will;
		this.lie = lie;
	}

	/** How far this is to carry it, to be as far off them as it wants to be by the end of it. */
	static float stride(final StarMove move, final double z) {
		return move == StarMove.RECOIL ? (float) Math.clamp((OFF + COMES_ON - z) / 17.0, 0.4, 1.7) : 1.0F;
	}

	// ── Going up ───────────────────────────────────────────────────

	/** Whether it may go up at all: it has been down long enough, there is enough in it, and there is room to come about in. */
	boolean may() {
		return this.star.tickCount >= this.ready && this.star.gas() >= 2 && this.open();
	}

	/** How much it would like to, over and above what there is to be had by it: the more the longer it has been kept from it. */
	double wants() {
		return Math.min(3.0, (this.star.tickCount - this.ready) / 160.0);
	}

	private boolean open() {
		Quarry foe = this.will.mind().foe();
		if (foe == null) {
			return false;
		}
		if (this.star.tickCount - this.asked >= ASKS) {
			this.asked = this.star.tickCount;
			int ways = 0;
			// whatever they have gone up is no matter, as long as there is room about that
			for (int i = 0; i < WAYS; i++) {
				double turn = i * 2.0 * Math.PI / WAYS;
				Vec3 way = new Vec3(Math.sin(turn), 0.0, Math.cos(turn));
				Vec3 from = foe.at().add(way.scale(ABOUT));
				float top = this.lie.top(from.x, from.z, this.star.getY());
				ways += !Float.isNaN(top) && this.lie.bears(new Vec3(from.x, top, from.z), from.add(way.scale(ROOM - ABOUT))) ? 1 : 0;
			}
			this.open = ways >= OPEN && this.lie.open(this.star.position(), 6.0);
		}
		return this.open;
	}

	/** Whether going up so puts it where it wants to be: thrown back off them if they are near, and straight ahead if they are far. */
	boolean fits(final StarMove move, final StarSight sight) {
		double z = sight.stand().z();
		if (Math.abs(sight.round()) > 20.0) {
			return false;
		}
		if (move == StarMove.TAKE_OFF) {
			return z > OFF + 14.0;
		}
		Vec3 back = sight.world(0.0, -Math.max(8.0, OFF - z + 6.0));
		return z > 2.0 && z < OFF - 6.0 && this.lie.bears(sight.feet(), back);
	}

	/** It has begun to go up. */
	void goesUp() {
		this.rose = this.star.tickCount;
		this.passes = Math.min(PASSES[this.will.stage()], this.star.gas() - 1);
		this.plan = null;
		this.out = false;
		this.failed = 0;
	}

	/** It is on the ground again, of its own accord or not. */
	void down() {
		this.landed = this.star.tickCount;
		this.ready = this.star.tickCount + STAYS + (int) ((this.star.tickCount - this.rose) * FOR_EACH);
		this.plan = null;
	}

	/** Whether it has been down long enough for anybody to have had something of that. */
	boolean rested() {
		return this.star.tickCount - this.landed >= STAYS;
	}

	// ── Up there ───────────────────────────────────────────────────

	/** One tick of it with no move on hand. */
	void tick(final ServerLevel level, final @Nullable Quarry foe) {
		int up = this.star.tickCount - this.rose;
		boolean over = foe == null || up > LASTS[this.will.stage()] || this.star.gas() < 1;
		this.keeps(over ? null : foe);
		if (this.star.ranInto() > HARD) {
			this.star.wounds().runsInto();
			return;
		}
		if (foe == null || up > LASTS[this.will.stage()] + OVERSTAYS) {
			this.lands(1.0F);
			return;
		}
		StarSight sight = this.sight(level, foe);
		if (over) {
			this.comesIn(sight);
			return;
		}
		if (this.plan == null) {
			this.plan = this.plans(sight);
		}
		double wide = this.plan == StarMove.SHEAR_LEFT ? ARM : this.plan == StarMove.SHEAR_RIGHT ? -ARM : 0.0;
		if (this.steers(sight, wide) && Math.abs(sight.stand().z() - OFF) < ABOUT) {
			this.begins(sight);
		}
	}

	/** Where they are from it, all of it taken to go along on the level they are on. */
	private StarSight sight(final ServerLevel level, final Quarry foe) {
		Vec3 feet = this.star.position().add(0.0, -StarMove.LOW, 0.0);
		feet = this.deep(foe) ? new Vec3(feet.x, foe.at().y, feet.z) : feet;
		return StarSight.of(foe, this.lie, level.getGameTime(), feet, this.star.getYRot(), 0, false);
	}

	/** Whether somebody has gone down into the water, further than it comes to from over that. */
	private boolean deep(final Quarry foe) {
		return this.lie.deep(foe.at()) && this.lie.surface(foe.at()) - foe.at().y > DEEP;
	}

	/** Goes for having them so far to its left and right ahead, by way of wherever there is room for that; whether that is so. */
	private boolean steers(final StarSight sight, final double wide) {
		Vec3 them = sight.foe().at(sight.time(), LEADS);
		double[] at = StarSight.local(sight.feet(), sight.yaw(), them);
		double far = Math.hypot(at[0], at[1]);
		double round = Math.toDegrees(Math.atan2(at[0], at[1]) - Math.asin(Math.clamp(wide / Math.max(1.0, far), -0.95, 0.95)));
		if (this.out ? far > OFF + BEYOND : far < OFF - ABOUT) {
			this.out = !this.out;
		}
		if (this.out) {
			// straight out, or as near to that as it goes without coming about here
			double away = Mth.wrapDegrees(round + 180.0);
			this.goes(Math.abs(round) > 100.0 ? (float) Math.clamp(away, -40.0, 40.0) : 0.0F, FASTEST);
			return false;
		}
		this.goes((float) round, FAST);
		return Math.abs(at[0] - wide) < ASIDE && at[1] > 0.0;
	}

	private void goes(final float left, final float fast) {
		float yaw = this.star.getYRot() - left;
		for (float by : new float[] {0.0F, 20.0F, -20.0F, 45.0F, -45.0F}) {
			if (this.clear(yaw + by)) {
				this.star.walks(fast, yaw + by, false);
				return;
			}
		}
		this.star.walks(fast, yaw, false);
	}

	private boolean clear(final float way) {
		Vec3 feet = this.star.position().add(0.0, -this.star.high(), 0.0);
		return this.lie.bears(feet, feet.add(Vec3.directionFromRotation(0.0F, way).scale(LOOKS)));
	}

	/** Keeps over whatever lies ahead of it, and as high as whoever has gone up something. */
	void keeps(final @Nullable Quarry foe) {
		double ground = this.star.getY() - this.star.high();
		double top = ground;
		Vec3 ahead = Vec3.directionFromRotation(0.0F, this.star.getYRot());
		// the faster it goes the further on it has to look
		double looks = Math.clamp(this.star.getDeltaMovement().horizontalDistance() * SEES, 15.0, 27.0);
		for (double far = 3.0; far <= looks; far += 3.0) {
			float there = this.lie.top(this.star.getX() + ahead.x * far, this.star.getZ() + ahead.z * far, ground);
			top = Float.isNaN(there) ? top : Math.max(top, there);
		}
		this.raised = foe != null && foe.at().y > top + RAISED;
		if (this.raised) {
			top = Math.min(foe.at().y, ground + HIGHEST);
		}
		this.star.keepsTo((float) (top + StarMove.LOW - ground));
	}

	// ── What it does there ─────────────────────────────────────────

	/** What it comes about for: to come by them, on this side or that, or for the last time. */
	private StarMove plans(final StarSight sight) {
		if (this.deep(sight.foe())) {
			return StarMove.DROP;
		}
		if (this.passes <= 0 || this.star.gas() < 2) {
			return sight.up() || this.raised ? StarMove.PASS : StarMove.DROP;
		}
		StarMove best = StarMove.PASS;
		double most = this.hopes(StarMove.PASS, sight, 0.0);
		if (this.will.stage() > 0) {
			for (StarMove each : List.of(StarMove.SHEAR_LEFT, StarMove.SHEAR_RIGHT)) {
				double hopes = this.will.mind().can().may(each) ? this.hopes(each, sight, each == StarMove.SHEAR_LEFT ? ARM : -ARM) : -99.0;
				if (hopes > most + 1.0E-6) {
					most = hopes;
					best = each;
				}
			}
		}
		return best;
	}

	/** What there is to be hoped of this, if they were where it wants them. */
	private double hopes(final StarMove move, final StarSight sight, final double wide) {
		Coming blow = Coming.of(StarKnows.BLOWS, move, wide, OFF, 1.0F, 0.0);
		if (blow == null) {
			return -99.0;
		}
		double[] off = StarSight.off(wide, OFF);
		Guess.Stand stand = new Guess.Stand(wide, 0.0, OFF, 0.0, 0.0, off[0], off[1], false);
		return Guess.expects(blow, stand, sight.foe().model(), move.family(), off[2], 2.0F, (x, z, chance) -> {
		}) - 3.0 * this.will.mind().can().tires(move);
	}

	/** They are where it wants them: it settles whether it is there at once or a little later, and goes. */
	private void begins(final StarSight sight) {
		StarMove about = this.plan;
		StarThought thought = new StarThought(sight, this.will.mind(), move -> move == about || move == about.later());
		while (!thought.on()) {
			continue;
		}
		StarThought.Option best = thought.best(-9.0);
		if (best == null) {
			// there is no way out of it where they stand, or it is too near for that to be seen in time: once more round
			this.failed++;
			this.plan = this.failed > 1 ? StarMove.PASS : null;
			this.out = true;
			return;
		}
		this.passes--;
		this.plan = null;
		this.out = true;
		this.will.mind().begins(sight, best);
		if (about == StarMove.DROP && this.deep(sight.foe())) {
			this.star.dives();
		}
	}

	/** It has had its time: it comes in to where they are, and down a few paces before them. */
	private void comesIn(final StarSight sight) {
		boolean ahead = this.steers(sight, 0.0);
		double z = sight.stand().z();
		if (ahead && z > 22.0 && z < 42.0 && this.star.high() < StarMove.LOW * 2.0F) {
			this.lands((float) Math.clamp((z - 18.0) / 16.1, 0.5, 1.4));
		}
	}

	private void lands(final float stride) {
		this.star.perform(StarMove.LAND);
		this.star.goes(stride);
	}
}
