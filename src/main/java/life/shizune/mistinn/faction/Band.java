package life.shizune.mistinn.faction;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/** A band: whose, who is in it, where it is bound, and the square it is fighting for, if any. */
final class Band {
	/** Seconds without a hunter in sight before sighting one is called out again. */
	static final int QUIET = 30;
	/** Ticks since a blow that the fight still counts as one, and seconds without any before it is given up as out of reach. */
	private static final int BLOWS = 200;
	static final int STARES = 30;

	final Faction faction;
	final List<Mob> people = new ArrayList<>();
	BlockPos bound;
	Clashes.@Nullable Clash clash;
	int stood;
	/** The nearest its leader has been to where it is bound, and the seconds gone since it last got nearer. */
	double nearest = Double.MAX_VALUE;
	int halted;
	/** Ticks it has been about, and whether it is on its way off again. */
	int about;
	boolean leaving;
	/** How many of them came, and whether they have had enough: too few left of too many. */
	int came;
	boolean beaten;
	/** Seconds they have had somebody in their eye with no blow given or taken. */
	int staring;
	/** The hunter it came to look at, whom it follows about for its first minutes. */
	@Nullable UUID toward;
	/** The village it keeps watch in, if it is one's watch. */
	@Nullable Village post;
	/** Seconds since any of them had a hunter in their eye; they call out when one comes into it after a while without. */
	int unseen = QUIET;

	Band(final Faction faction, final BlockPos bound) {
		this.faction = faction;
		this.bound = bound;
	}

	/** Whether it is still somebody to reckon with: there are some of them left, and they have not turned and run. */
	boolean stands() {
		return !this.people.isEmpty() && !this.beaten;
	}

	/**
	 * Whether they have just had enough: at least two of them down, and no more than a third left. What comes out of the rifts knows no
	 * fear, and a village's watch has its own people behind it: those stay to the last.
	 */
	boolean breaks() {
		return !this.beaten && this.faction != Faction.RIFT && this.post == null && this.came - this.people.size() >= 2 && this.people.size() * 3 <= this.came;
	}

	/** Whether any of them has given or taken a blow in the last few seconds. */
	private boolean trading() {
		return this.people.stream().anyMatch(mob -> mob.getLastHurtByMob() != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < BLOWS
			|| mob.getLastHurtMob() != null && mob.tickCount - mob.getLastHurtMobTimestamp() < BLOWS);
	}

	/** Whether they are at a fight: they have somebody to go for, and have not only been looking at them across a river all this while. */
	boolean fighting() {
		return !this.beaten && this.staring < STARES && this.people.stream().anyMatch(mob -> mob.getTarget() != null);
	}

	/** One more second: a quarry nobody has come to blows with for long is let go of. */
	void look() {
		if (this.people.stream().noneMatch(mob -> mob.getTarget() != null) || this.trading()) {
			this.staring = 0;
		} else if (++this.staring >= STARES) {
			this.people.forEach(mob -> mob.setTarget(null));
			this.staring = this.staring >= STARES * 2 ? 0 : this.staring;
		}
	}

	/** Sets it to watch this village: it goes from house to house there, and nowhere else. */
	void posted(final Village village) {
		this.post = village;
		this.people.forEach(mob -> mob.addTag(Bands.WATCH));
	}
}
