package life.shizune.mistinn.comrade;

import java.util.List;
import life.shizune.mistinn.dragon.DragonOmen;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.WhiteDragon;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Which part of the dragon they work at, and where they stand to do it. The hunter's part is left to the hunter, and so is
 * its face, above all when it is down; two of them never crowd one leg; and nobody stands between the hunter and what the
 * hunter is looking at.
 */
final class ComradePost {
	/** How often they look for a better place, in ticks, and how much better one has to be to be gone to. */
	private static final int LOOKS = 10;
	private static final double STAYS = 0.35;
	/** How high somebody on their feet can strike. */
	private static final double HIGH = 2.7;
	/** The hunter this near the dragon is about to make something of its being down. */
	private static final double HUNTERS = 13.0;
	private static final int BEARINGS = 12;
	/** How far from where they last struck they strike from next. */
	private static final double KEEPS_OFF = 2.4;
	private final Comrade self;
	private @Nullable DragonQuarter quarter;
	private int box = -1;
	private @Nullable Vec3 place;
	private int looks;
	private @Nullable Vec3 left;
	private boolean seen;

	ComradePost(final Comrade self) {
		this.self = self;
	}

	/** The part they work at now. */
	@Nullable DragonQuarter quarter() {
		return this.quarter;
	}

	/** Which of its boxes that is, or -1 for none. */
	int box() {
		return this.box;
	}

	/** Where they mean to stand. */
	Vec3 place() {
		return this.place == null ? this.self.position() : this.place;
	}

	/** This is no place to be any longer. */
	void leaves(final Vec3 at) {
		this.left = at;
		this.looks = 0;
	}

	/** Where the part they work at is, or null if there is none within anybody's reach. */
	@Nullable AABB at(final WhiteDragon dragon) {
		List<AABB> spread = dragon.spread();
		return this.box < 0 || this.box >= spread.size() ? null : spread.get(this.box);
	}

	/** Whether they are to be where the hunter can see them. */
	void seen(final boolean now) {
		this.seen = now;
	}

	void look(final WhiteDragon dragon, final @Nullable DragonOmen omen) {
		if (--this.looks > 0 && this.box >= 0) {
			this.place = this.stand(dragon, this.at(dragon));
			return;
		}
		this.looks = LOOKS;
		List<DragonOmen.Spot> spots = DragonOmen.spots(dragon);
		boolean open = omen != null && omen.open();
		int best = -1;
		double most = -Double.MAX_VALUE;
		for (int i = 0; i < spots.size(); i++) {
			DragonOmen.Spot spot = spots.get(i);
			if (spot.box().minY - this.self.getY() > (this.self.arm() == ComradeArm.BOW ? 40.0 : HIGH)) {
				continue;
			}
			double worth = this.worth(dragon, spot, open) + (i == this.box ? STAYS : 0.0);
			if (worth > most) {
				most = worth;
				best = i;
			}
		}
		this.box = best;
		this.quarter = best < 0 ? null : spots.get(best).quarter();
		this.place = best < 0 ? null : this.stand(dragon, spots.get(best).box());
	}

	private double worth(final WhiteDragon dragon, final DragonOmen.Spot spot, final boolean open) {
		DragonQuarter of = spot.quarter();
		Vec3 middle = spot.box().getCenter();
		double worth = of.tells - 0.05 * flat(middle, this.self.position()) - (dragon.broken(of) ? 0.15 : 0.0);
		LivingEntity hunter = this.self.hunter();
		boolean face = of == DragonQuarter.HEAD || of == DragonQuarter.CHEST || of == DragonQuarter.NECK;
		if (hunter != null) {
			worth -= face ? open && flat(hunter.position(), dragon.position()) < HUNTERS ? 3.0 : 0.4 : 0.0;
			worth -= Math.max(0.0, 4.5 - flat(middle, hunter.position())) * 0.3;
		}
		for (Comrade other : this.self.others()) {
			worth -= other.mind.post.quarter == of ? 0.6 : 0.0;
		}
		return worth;
	}

	/** The best place round a part of it to strike that part from. */
	private Vec3 stand(final WhiteDragon dragon, final @Nullable AABB part) {
		Vec3 me = this.self.position();
		if (part == null) {
			return me;
		}
		Vec3 middle = part.getCenter();
		double off = this.self.arm().reach * 0.6;
		LivingEntity hunter = this.self.hunter();
		List<DragonOmen.Spot> spots = DragonOmen.spots(dragon);
		Vec3 best = me;
		double least = Double.MAX_VALUE;
		for (int i = 0; i < BEARINGS; i++) {
			Vec3 way = new Vec3(Mth.sin(i * Mth.TWO_PI / BEARINGS), 0.0, Mth.cos(i * Mth.TWO_PI / BEARINGS));
			double out = Math.min(Math.abs(way.x) < 1.0E-3 ? 99.0 : part.getXsize() * 0.5 / Math.abs(way.x), Math.abs(way.z) < 1.0E-3 ? 99.0 : part.getZsize() * 0.5 / Math.abs(way.z));
			Vec3 at = new Vec3(middle.x, me.y, middle.z).add(way.scale(out + off));
			double cost = flat(at, me);
			AABB there = this.self.getBoundingBox().move(at.subtract(me)).inflate(0.4, 0.0, 0.4);
			for (DragonOmen.Spot spot : spots) {
				cost += spot.box().intersects(there) ? 6.0 : 0.0;
			}
			if (hunter != null) {
				cost += Math.max(0.0, 3.0 - flat(at, hunter.position())) * 4.0;
				cost += between(hunter.getEyePosition(), middle, at) ? 5.0 : 0.0;
				cost += this.seen ? hides(dragon, hunter, at) : 0.0;
			}
			for (Comrade other : this.self.others()) {
				cost += Math.max(0.0, 2.6 - flat(at, other.position())) * 2.0;
			}
			for (Vec3 trap : DragonOmen.traps(dragon)) {
				cost += flat(at, trap) < 3.0 ? 8.0 : 0.0;
			}
			cost += this.left == null ? 0.0 : Math.max(0.0, KEEPS_OFF - flat(at, this.left)) * 2.0;
			cost += this.self.stands(at) ? 0.0 : 50.0;
			if (cost < least) {
				least = cost;
				best = at;
			}
		}
		return best;
	}

	/** What there is against being here for somebody who wants to be looked at: too near to the hunter, off to one side of what they see, or behind the dragon. */
	private static double hides(final WhiteDragon dragon, final LivingEntity hunter, final Vec3 at) {
		Vec3 off = at.subtract(hunter.position());
		double cost = Math.max(0.0, ComradeShow.NEAR + 0.6 - off.horizontalDistance()) * 3.0;
		cost += Math.max(0.0, ComradeShow.SEEN + 0.1 - off.normalize().dot(hunter.getLookAngle())) * 12.0;
		return cost + (dragon.crossed(hunter.getEyePosition(), at.add(0.0, 1.6, 0.0), 0.0) == null ? 0.0 : 6.0);
	}

	/** Whether somebody here is in the way of somebody there who looks at this. */
	private static boolean between(final Vec3 eye, final Vec3 to, final Vec3 at) {
		Vec3 way = to.subtract(eye).multiply(1.0, 0.0, 1.0);
		Vec3 off = at.subtract(eye).multiply(1.0, 0.0, 1.0);
		double along = off.dot(way) / Math.max(1.0E-3, way.lengthSqr());
		return along > 0.0 && along < 1.0 && off.subtract(way.scale(along)).length() < 1.2;
	}

	static double flat(final Vec3 a, final Vec3 b) {
		return a.subtract(b).horizontalDistance();
	}
}
