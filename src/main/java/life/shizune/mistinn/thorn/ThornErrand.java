package life.shizune.mistinn.thorn;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.hunt.BeastTrips;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.trap.TrapBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 來意: what one that nobody has sent for has come for, and that is never the hunters. Somebody is wearing a beast down, and
 * it would have that beast for as little as it can be had for. So it lies down where it can see, and lets them. It helps
 * where they are too slow about it, it gets up when one blow of its will do, and it has no time for whoever minds, unless
 * they mind it hard enough. Nothing here is left to chance: it does what it does because of how things stand.
 */
public final class ThornErrand {
	/** What it is about just now. */
	enum About {
		LOOKS_ON, TREADS, SHUTS_OUT, STEPS_IN, REAPS, BESIDE_THEM, BURIES, MINDS_THEM
	}

	/** How far off a beast it finds by itself, how far from one it lies down, and how near a hunter may come to it there. */
	private static final double FINDS = 48.0;
	private static final int LONG_DOWN = 1200;
	/** How long there has to be nobody at all about, before the beast is simply its own. */
	private static final int ALONE = 200;
	private static final double BESIDE = 5.0;
	/** How long blows of theirs count as one quarrel, how many of them it puts up with, and for how long it answers the next. */
	private static final int QUARREL = 320;
	private static final int PUTS_UP_WITH = 2;
	private static final int ANSWERS = 90;
	private static final int ANSWERS_LONG = 320;
	/** The share of its health that is more than a nuisance, and the share it thinks is a good moment to be seen leaving at. */
	private static final float MINDS = 0.05F;
	private static final float SHAMS = 0.12F;
	private static final int TOO_SLOW = 640;
	private static final int LENDS_AGAIN = 460;
	/** How near the end a beast has to be for it to shut the hunters out from it, against what it could take at once itself. */
	private static final float NEARLY = 2.1F;
	/** And how near for it to be looking forward to that. */
	private static final float SOON = 1.7F;
	/** How many ticks of theirs it goes by when it reckons how fast they are. */
	private static final float RECKONS = 160.0F;
	private static final int SHUTS_AGAIN = 700;
	private static final double SPARES_TRAPS = 34.0;
	/** How long it stays at the most, and how long for whoever wants back what it has taken. */
	private static final int LONGEST = 14400;
	private static final int WANTED_BACK = 900;
	private static final int GIVES_UP = 520;
	/** How far round itself it has set its thorns where it waits, how many, and how near somebody has to come. */
	private static final double RING = 16.0;
	private static final int RINGS = 9;
	private static final double COMES = 19.0;

	private final Thorncrown crown;
	private final ThornWill will;
	private final ThornMind mind;
	private final ThornLie lie;
	private final ThornButcher butcher;
	private final ThornLookout lookout;
	private @Nullable GreatBeast prey;
	private boolean sent;
	private About about = About.LOOKS_ON;
	private int since;
	private float was;
	/** What the hunters take off the beast in a tick, over the last few seconds. */
	private float theirs;
	/** When something of theirs last told on the beast. */
	private int told;
	private int lent = -LENDS_AGAIN;
	private int shut = -SHUTS_AGAIN;
	private int reaped = -200;
	private int hits;
	private int hitAt = -QUARREL;
	private float harm;
	/** All that they have taken off it since it came. */
	private float all;
	private boolean shies;
	private boolean lashed;
	private int answers;
	/** Where the last of them went down, and beside which of them it has set a thorn. */
	private @Nullable Vec3 fallen;
	private int fellAt;
	private int company;
	private final List<Vec3> beside = new ArrayList<>();
	private @Nullable Vec3 place;
	private @Nullable Vec3 grave;
	private int robbedAt;
	private boolean dug;
	private boolean planted;
	private boolean wanted;
	private boolean sham;
	private boolean shammed;
	private boolean mourns;
	private boolean ringed;

	ThornErrand(final Thorncrown crown, final ThornWill will, final ThornMind mind, final ThornLie lie) {
		this.crown = crown;
		this.will = will;
		this.mind = mind;
		this.lie = lie;
		this.butcher = new ThornButcher(crown, will, lie);
		this.lookout = new ThornLookout(crown, mind, lie);
	}

	ThornButcher butcher() {
		return this.butcher;
	}

	About about() {
		return this.about;
	}

	@Nullable GreatBeast prey() {
		return this.prey;
	}

	/** It has come for this one, and has been here before in this hunt or not. */
	public void after(final GreatBeast beast, final boolean again) {
		this.prey = beast;
		this.sent = true;
		this.shammed = again;
		this.was = beast.getHealth();
		this.told = this.crown.tickCount;
		this.company = this.crown.tickCount;
	}

	/** Whether it is only passing the time. */
	boolean bides() {
		return !this.crown.visiting() ? this.mourns && this.crown.doing() != ThornMove.ROAR : this.prey != null && (this.about == About.LOOKS_ON || this.about == About.TREADS);
	}

	/** Whether it has something to stay for. */
	boolean stays() {
		if (this.grave != null) {
			return !this.planted || this.wanted && this.crown.tickCount - this.robbedAt < WANTED_BACK;
		}
		return this.prey != null && this.prey.isAlive() && this.crown.tickCount < LONGEST;
	}

	/** Whether it has only let on that it is leaving. */
	public boolean shams() {
		return this.sham;
	}

	/** Whether it has had a beast from under somebody's hands. */
	public boolean robbed() {
		return this.grave != null;
	}

	/** Has what it has taken from somebody on its back, for everybody to see. */
	public void shows(final List<ItemStack> things) {
		if (this.crown.level() instanceof ServerLevel level) {
			this.will.load().hangs(level, things);
		}
	}

	/** Stands over what it has buried here, until somebody comes for it. */
	public void mourns() {
		this.mourns = true;
	}

	// ── What it hears of ───────────────────────────────────────────

	/** The beast has died by it: what there was to be had for that is its own. */
	public void robs() {
		if (this.grave == null && this.prey != null) {
			this.grave = this.prey.position();
			this.robbedAt = this.crown.tickCount;
			this.hits = 0;
			this.harm = 0.0F;
		}
	}

	/** A hunter has died here. */
	void fell(final Vec3 where) {
		this.fallen = where;
		this.fellAt = this.crown.tickCount;
	}

	/** A hunter has struck it. */
	void struck(final float much) {
		int now = this.crown.tickCount;
		if (now - this.hitAt > QUARREL) {
			this.hits = 0;
			this.harm = 0.0F;
		}
		if (now - this.hitAt > 8) {
			this.hits++;
			this.shies = this.hits <= PUTS_UP_WITH;
			this.lashed = false;
		}
		this.hitAt = now;
		this.harm += much;
		this.all += much;
		this.wanted |= this.grave != null;
	}

	// ── Each tick ──────────────────────────────────────────────────

	/** One tick of what it has come for; whether that takes the whole of it, so that it has no mind for the hunters. */
	boolean tick(final ServerLevel level) {
		if (!this.crown.visiting()) {
			return this.mourns && this.waits(level);
		}
		this.butcher.holds(level);
		if (this.prey == null) {
			this.finds(level);
			if (this.prey == null) {
				return false;
			}
		}
		this.counts();
		ThornMove doing = this.crown.doing();
		if (!doing.idle() && doing != ThornMove.NONE) {
			// whatever it is in the middle of it sees out
			return this.about != About.MINDS_THEM;
		}
		this.settles(level);
		if (this.crown.leaving()) {
			// it has made up its mind to go, and does nothing else on the way
			return true;
		}
		if (doing == ThornMove.NONE && this.about != About.REAPS && this.about != About.STEPS_IN && this.about != About.MINDS_THEM && this.crown.waters().drips(false)) {
			this.crown.perform(ThornMove.DRIES);
			return true;
		}
		switch (this.about) {
			case LOOKS_ON -> {
				if (this.shies) {
					this.shies = false;
					this.lookout.shies();
				} else {
					this.lookout.tick(this.prey, this.hunters(), this.told, this.lent, this.prey.getHealth() < this.butcher.reaps(this.prey, this.theirs) * SOON);
				}
			}
			case TREADS -> this.treads();
			case SHUTS_OUT -> this.shutsOut();
			case STEPS_IN -> {
				if (this.butcher.goes(level, this.prey, this.mind.steps(), this.whom())) {
					this.lent = this.crown.tickCount;
				}
			}
			case REAPS -> this.butcher.goes(level, this.prey, this.mind.steps(), this.whom());
			case BESIDE_THEM -> this.plants(this.place);
			case BURIES -> this.plants(this.grave);
			case MINDS_THEM -> {
				return false;
			}
		}
		return true;
	}

	/** Whoever has sent for it finds it with its head down, among thorns that it has set itself. It gets up when they are there. */
	private boolean waits(final ServerLevel level) {
		ThornMove doing = this.crown.doing();
		if (doing == ThornMove.RISE_UP || doing == ThornMove.ROAR) {
			return true;
		}
		if (doing != ThornMove.MOURN) {
			if (this.ringed) {
				this.mourns = false;
				return false;
			}
			this.ringed = true;
			this.will.stakes.round(this.crown.position(), RING, RINGS, this.crown.getYRot() + 180.0F / RINGS, 360.0F, false);
			this.crown.perform(ThornMove.MOURN);
			return true;
		}
		this.crown.lookAt(null);
		boolean come = this.crown.getHealth() < this.crown.getMaxHealth();
		for (ThornQuarry each : this.mind.hunters()) {
			come |= ThornQuarry.nearest(this.crown, each.who.position()).distanceTo(each.who.position()) < COMES;
		}
		if (come) {
			this.crown.perform(ThornMove.RISE_UP);
		}
		return true;
	}

	/** One that has not been sent after any beast finds its own. */
	private void finds(final ServerLevel level) {
		if (this.crown.tickCount % 20 != 1) {
			return;
		}
		GreatBeast best = null;
		double least = FINDS;
		for (GreatBeast each : level.getEntitiesOfClass(GreatBeast.class, this.crown.getBoundingBox().inflate(FINDS), one -> one.isAlive() && !(one instanceof Thorncrown))) {
			double far = each.distanceTo(this.crown);
			if (far < least) {
				least = far;
				best = each;
			}
		}
		if (best != null) {
			this.after(best, false);
			this.sent = false;
		}
	}

	private void counts() {
		float left = this.prey.getHealth();
		if (!this.butcher.busy() && this.about != About.STEPS_IN && this.about != About.REAPS) {
			// what it does to it itself is not to be counted as theirs
			this.theirs += (Math.max(0.0F, this.was - left) - this.theirs) / RECKONS;
			if (left < this.was - 0.5F) {
				this.told = this.crown.tickCount;
			}
		}
		this.was = left;
	}

	private List<ThornQuarry> hunters() {
		List<ThornQuarry> all = new ArrayList<>();
		this.mind.hunters().forEach(all::add);
		return all;
	}

	private @Nullable LivingEntity whom() {
		return ThornButcher.nearest(this.prey, this.hunters());
	}

	/** Takes up another thing. */
	private void turns(final About to) {
		if (this.about != to) {
			this.about = to;
			this.since = this.crown.tickCount;
		}
	}

	private int been() {
		return this.crown.tickCount - this.since;
	}

	/** Casts up what there is to be had, and at what cost, and settles what to do about it. */
	private void settles(final ServerLevel level) {
		int now = this.crown.tickCount;
		if (this.grave != null) {
			if (!this.planted) {
				this.turns(About.BURIES);
			} else if (this.wanted) {
				// they want it back, and may try for it
				this.turns(About.MINDS_THEM);
			} else {
				this.crown.leave();
			}
			return;
		}
		if (!this.prey.isAlive() || this.prey.isRemoved()) {
			// they were quicker: there is nothing here for it any more
			this.crown.leave();
			return;
		}
		List<ThornQuarry> hunters = this.hunters();
		Vec3 down = this.lies(hunters);
		if (down != null && this.beside.stream().noneMatch(set -> set.distanceTo(down) < BESIDE)) {
			this.place = down;
			this.turns(About.BESIDE_THEM);
			return;
		}
		if (this.about == About.REAPS && this.been() > GIVES_UP && down == null && !hunters.isEmpty()) {
			this.reaped = now;
			this.turns(About.LOOKS_ON);
		}
		if (!hunters.isEmpty()) {
			this.company = now;
		}
		// with nobody about, there is nobody to leave the work to
		boolean alone = down != null || now - this.company > ALONE;
		if (now - this.reaped > 120 && (this.butcher.fells(this.prey, this.theirs) || alone || this.about == About.REAPS)) {
			this.turns(About.REAPS);
			return;
		}
		if (this.all > this.crown.getMaxHealth() * SHAMS && !this.shammed && this.sent) {
			// let them think that was all it took
			this.sham = true;
			this.crown.leave();
			return;
		}
		if (this.about == About.MINDS_THEM && now < this.answers) {
			return;
		}
		if (this.quarrels(now)) {
			return;
		}
		if (this.about == About.TREADS && this.place != null && this.been() < GIVES_UP) {
			return;
		}
		if (this.shutsOut(now, hunters)) {
			this.turns(About.SHUTS_OUT);
			return;
		}
		BlockPos trap = now % 20 == 0 ? TrapBlockEntity.near(level, this.prey.blockPosition(), SPARES_TRAPS) : null;
		if (trap != null) {
			this.place = Vec3.atBottomCenterOf(trap);
			this.turns(About.TREADS);
			return;
		}
		if (this.about == About.STEPS_IN && this.lent < this.since && this.been() < GIVES_UP) {
			return;
		}
		if (now - this.lent > LENDS_AGAIN && this.lends(now, hunters)) {
			this.turns(About.STEPS_IN);
			return;
		}
		this.turns(About.LOOKS_ON);
	}

	/** Where the last of them lies, once there is none left standing. */
	private @Nullable Vec3 lies(final List<ThornQuarry> hunters) {
		Vec3 at = this.fallen != null && this.crown.tickCount - this.fellAt < LONG_DOWN ? this.fallen : null;
		for (ThornQuarry each : hunters) {
			if (!each.down()) {
				this.fallen = null;
				this.beside.clear();
				return null;
			}
			at = each.who.position();
		}
		return at;
	}

	/** Whether it has had more from them than it means to put up with, and what it does about that. */
	private boolean quarrels(final int now) {
		if (now - this.hitAt > QUARREL) {
			return false;
		}
		float share = this.harm / this.crown.getMaxHealth();
		if (share > MINDS || this.hits > PUTS_UP_WITH && !this.lashed) {
			this.lashed = true;
			this.answers = now + (share > MINDS ? ANSWERS_LONG : ANSWERS);
			this.harm = 0.0F;
			this.turns(About.MINDS_THEM);
			return true;
		}
		return false;
	}

	/** Whether it is time to have something standing between them and the beast. */
	private boolean shutsOut(final int now, final List<ThornQuarry> hunters) {
		if (now - this.shut < SHUTS_AGAIN || this.prey.getHealth() > this.butcher.reaps(this.prey, this.theirs) * NEARLY || this.prey.distanceTo(this.crown) > 34.0F) {
			return false;
		}
		LivingEntity near = ThornButcher.nearest(this.prey, hunters);
		return near != null && near.distanceTo(this.prey) > 5.0F;
	}

	/** Whether it is worth its while to help: the beast is getting away from them, or getting the better of them, or they are getting nowhere. */
	private boolean lends(final int now, final List<ThornQuarry> hunters) {
		boolean near = hunters.stream().anyMatch(each -> !each.down() && each.who.distanceTo(this.prey) < 13.0F);
		if ((this.prey.limping() || this.prey.sleeping()) && !near) {
			return true;
		}
		boolean losing = hunters.stream().anyMatch(each -> !each.down() && each.health() < 0.25F && each.who.distanceTo(this.prey) < 11.0F);
		return losing && !BeastTrips.tripped(this.prey) || now - this.told > TOO_SLOW;
	}

	// ── What it does about it ──────────────────────────────────────

	/** Goes and puts its foot in what they have set for the beast. */
	private void treads() {
		ThornLookout.up(this.crown);
		if (this.place == null || !(this.crown.level() instanceof ServerLevel level) || TrapBlockEntity.near(level, BlockPos.containing(this.place), 1.5) == null) {
			this.place = null;
			this.turns(About.LOOKS_ON);
			return;
		}
		this.crown.lookAt(null);
		this.mind.steps().makes(this.place, 6.5F, true);
	}

	/** Throws what grows on its tail down between them and the beast. */
	private void shutsOut() {
		ThornLookout.up(this.crown);
		LivingEntity near = this.whom();
		this.shut = this.crown.tickCount;
		if (near == null) {
			return;
		}
		Vec3 between = near.position().lerp(this.prey.position(), 0.5);
		boolean left = ThornWill.toward(this.crown, between) < 0.0F;
		this.crown.aimAt(between);
		this.crown.perform(ThornMove.TAIL_ROUND_LEFT.side(left));
		this.crown.goes(1.0F, 1.0F);
		this.will.sent(this.crown.doing(), true, ahead -> between);
	}

	/** Drives one of its thorns into the ground beside somebody who will not be getting up, as it does for all of them. */
	private void plants(final @Nullable Vec3 where) {
		if (where == null) {
			return;
		}
		ThornLookout.up(this.crown);
		double far = where.subtract(this.crown.position()).horizontalDistance();
		float toward = ThornWill.toward(this.crown, where);
		if (far > 10.5 && this.been() < GIVES_UP) {
			this.mind.steps().makes(where, (float) Math.clamp((far - 8.0) * 0.9, 2.6, 8.0), true);
			return;
		}
		if (Math.abs(toward) > 20.0F && far > 3.0 && this.been() < GIVES_UP) {
			this.crown.walks(0.6F, this.crown.getYRot() + toward, true);
			return;
		}
		this.crown.aimAt(where);
		this.crown.lookAt(null);
		if (this.about == About.BURIES && !this.dug) {
			// what is its own goes in the ground first
			this.dug = true;
			this.crown.perform(ThornMove.DIGS);
			return;
		}
		this.crown.perform(ThornMove.PLANT);
		if (this.about == About.BURIES) {
			this.planted = true;
		} else {
			this.beside.add(where);
		}
	}
}
