package life.shizune.mistinn.wendrake;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * How a wendrake goes over so much ground: a stretch at a time, as {@link Country} shows it to it, by the steps of the way
 * it came where it has them, and else straight for home. It remembers where it has already been without getting any
 * nearer, and looks for its way somewhere else.
 */
final class Wayfinder {
	/** So near a thing the way to it is looked for whole. */
	static final double REACH = 30.0;
	/** How many places it looks at for a stretch of road, and at most, when it has found none. */
	private static final int LOOKS = 5000;
	private static final int MOST = 24000;
	/** How long it may be about one step of its way before it looks for another way. */
	private static final int STUCK = 50;
	/** How far wide of its way it may come down. */
	private static final double WIDE = 3.0;
	/** How much nearer it has to have come to have come nearer, and how long it may run without before it is helped on. */
	private static final double NEARER = 8.0;
	private static final int LOST = 2400;
	/** How many of the places it has been it keeps in mind, how near one counts as the same, and how little it thinks of it. */
	private static final int MINDS = 48;
	private static final double SAME = 9.0;
	private static final double STALE = 9.0;

	private final Wendrake self;
	private final Deque<BlockPos> been = new ArrayDeque<>();
	private List<BlockPos> way = List.of();
	private int next;
	private int about;
	private int rests;
	private int looks = LOOKS;
	private double nearest = Double.MAX_VALUE;
	private int waited;
	private int helped;

	Wayfinder(final Wendrake self) {
		this.self = self;
	}

	/** A new road: nothing of the last one counts. */
	void begin() {
		this.been.clear();
		this.helped = 0;
		this.nearest = Double.MAX_VALUE;
		this.waited = 0;
		this.rest();
	}

	/** It has stood a while, or been somewhere else: it looks for its way afresh. */
	void rest() {
		this.way = List.of();
		this.next = 0;
		this.about = 0;
		this.rests = 0;
		this.looks = LOOKS;
	}

	/** There is no getting out of where it is: it is helped on as soon as it can be. */
	void lost() {
		this.waited = LOST;
	}

	int helped() {
		return this.helped;
	}

	void setHelped(final int times) {
		this.helped = times;
	}

	void go(final ServerLevel level, final BlockPos home) {
		BlockPos at = this.self.blockPosition();
		BlockPos step = this.self.trail().back(level.dimension(), at, home);
		this.ask(level, at, step != null ? step : home, step == null ? 0.0 : 100000.0 + this.self.trail().size() * Trail.GAP);
		if (this.next < this.way.size()) {
			this.follow(level);
			return;
		}
		if (this.rests-- > 0) {
			return;
		}
		this.look(level, at, step != null ? step : home);
	}

	private Country country(final ServerLevel level) {
		return new Country(level, this.self.isVehicle() ? 3 : 2);
	}

	/** For the next stretch. */
	private void look(final ServerLevel level, final BlockPos at, final BlockPos goal) {
		this.way = this.country(level).way(this.self.position(), goal, this.looks, this::stale);
		this.next = 0;
		this.about = 0;
		BlockPos end = this.way.isEmpty() ? at : this.way.getLast();
		if (end.distSqr(at) < 9.0) {
			// nowhere better within what it looked at: it looks further, but not all the time
			this.looks = Math.min(MOST, this.looks * 2);
			this.rests = 40;
			this.mind(at);
			if (this.self.trail().size() > 0 && this.looks == MOST) {
				this.self.trail().skip();
			}
			return;
		}
		this.looks = LOOKS;
		this.mind(at);
	}

	private void mind(final BlockPos at) {
		this.been.addLast(at);
		if (this.been.size() > MINDS) {
			this.been.removeFirst();
		}
	}

	private double stale(final BlockPos there) {
		double sum = 0.0;
		for (BlockPos was : this.been) {
			if (was.distSqr(there) < SAME * SAME) {
				sum += STALE;
			}
		}
		return sum;
	}

	/** Along the stretch it has: straight for the furthest of it there is nothing before, and up by its claws where it goes up. */
	private void follow(final ServerLevel level) {
		Vec3 at = this.self.position();
		for (int i = Math.min(this.way.size() - 1, this.next + 4); i >= this.next; i--) {
			Vec3 stand = Country.stand(this.way.get(i));
			if (at.subtract(stand).horizontalDistance() < 0.55 && Math.abs(at.y - stand.y) < 0.8) {
				this.next = i + 1;
				this.about = 0;
				break;
			}
		}
		while (!this.self.onGround() && this.next + 1 < this.way.size() && this.way.get(this.next + 1).getY() < this.way.get(this.next).getY()
			&& at.y < this.way.get(this.next).getY() - 0.4 && at.subtract(Country.stand(this.way.get(this.next))).horizontalDistance() < WIDE) {
			// on its way down: what it has come down past is behind it, if not quite under it
			this.next++;
			this.about = 0;
		}
		if (this.next >= this.way.size()) {
			this.self.claws(false);
			return;
		}
		if (++this.about > STUCK) {
			// it cannot be done after all: from here, then, and with this place held against it
			this.mind(this.way.get(this.next));
			this.way = List.of();
			this.self.claws(false);
			return;
		}
		BlockPos to = this.way.get(this.next);
		// as high as the face goes that it is before
		int top = this.next;
		while (top + 1 < this.way.size() && this.way.get(top + 1).getY() > this.way.get(top).getY()) {
			top++;
		}
		double up = this.way.get(top).getY() - at.y;
		if (up > 0.6 && this.about > 1) {
			this.self.scale(this.way.get(top).getY());
		} else if (this.self.onGround()) {
			this.self.claws(false);
			if (this.about % 5 == 1) {
				Country country = this.country(level);
				for (int i = Math.min(this.way.size() - 1, this.next + 9); i > this.next; i--) {
					if (Math.abs(this.way.get(i).getY() - at.y) < 0.6 && country.straight(at, this.way.get(i))) {
						this.next = i;
						to = this.way.get(i);
						this.about = 0;
						break;
					}
				}
			}
		}
		Vec3 stand = Country.stand(to);
		this.self.getNavigation().stop();
		this.self.getMoveControl().setWantedPosition(stand.x, stand.y, stand.z, Homeward.PACE);
		this.self.getLookControl().setLookAt(stand.x, this.self.getEyeY(), stand.z);
	}

	/** Every tick it runs: is it any nearer? If not for long enough, it is helped on. */
	private void ask(final ServerLevel level, final BlockPos at, final BlockPos goal, final double more) {
		double left = more + Trail.flat(at, goal);
		if (left < this.nearest - NEARER) {
			this.nearest = left;
			this.waited = 0;
		} else if (++this.waited >= LOST) {
			this.waited = LOST - 200;
			this.help(level, at, goal);
		}
	}

	/** Nothing it has tried has got it out of there: it is set down a little way on, if nobody is by to see it. */
	private void help(final ServerLevel level, final BlockPos at, final BlockPos goal) {
		if (level.getNearestPlayer(this.self, 48.0) != null) {
			return;
		}
		double heading = Math.atan2(goal.getZ() - at.getZ(), goal.getX() - at.getX());
		for (int i = 0; i < 24; i++) {
			double by = heading + (i % 3 - 1) * 0.6;
			double far = 6.0 + i / 3 * 2.0;
			BlockPos to = BlockPos.containing(at.getX() + Math.cos(by) * far, this.self.getY(), at.getZ() + Math.sin(by) * far);
			if (!level.hasChunkAt(to)) {
				continue;
			}
			to = level.dimensionType().hasCeiling() ? to : level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, to);
			Vec3 stand = Vec3.atBottomCenterOf(to);
			if (level.noCollision(this.self, this.self.getType().getDimensions().makeBoundingBox(stand))) {
				this.self.snapTo(stand.x, stand.y, stand.z);
				this.helped++;
				this.waited = 0;
				this.nearest = Double.MAX_VALUE;
				this.rest();
				return;
			}
		}
	}
}
