package life.shizune.mistinn.wendrake;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 走遠路回來: a wendrake parted from its hunter goes back to them, on its own feet, however far that is. It runs a
 * while and stops for breath, sleeps out the night where it stands, and sets off again at first light: something over
 * a mile of ground a day. It goes back along the way the two of them came ({@link Trail}), and off across country where
 * that is shorter, round what it cannot get through, up what it can get its claws into and across what it can swim.
 * Whoever is on its road meets it there: it is never anywhere but where it has got to.
 */
public final class Homeward extends Goal {
	/** How hard it runs, how long it runs before it stops for breath, and how long it stands there. */
	static final double PACE = 1.7;
	static final int RUNS = 620;
	static final int BREATHES = 960;
	/** How long it stays by the place its hunter fell before it goes. */
	static final int WATCHES = 1200;
	/** So near home it no longer stops, for breath or for the dark. */
	static final double IN_SIGHT = 160.0;
	/** The hours the night is between. */
	private static final long DUSK = 13000L;
	private static final long DAWN = 23000L;
	/** How near it counts as there, and how near is near enough when there is no way in to them. */
	static final double THERE = 4.5;

	/** What it is about just now. */
	enum Stage {
		WATCH,
		RUN,
		BREATHE,
		SLEEP,
		WAIT
	}

	private final Wendrake self;
	private Stage stage = Stage.RUN;
	private int left = RUNS;
	private @Nullable BlockPos grave;
	/** What it has done of the way so far: ground covered, and nights slept. */
	private double covered;
	private int nights;
	/** Whether any of the sleep it is in was at night: it lies down in a thunderstorm as well, and that is no night on the road. */
	private boolean night;

	private final Wayfinder finder;
	private int clock;
	private int barred;
	private @Nullable Vec3 before;
	/** Where it was last beaten down on its road. */
	private @Nullable BlockPos beaten;

	Homeward(final Wendrake self) {
		this.self = self;
		this.finder = new Wayfinder(self);
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** Parted from its hunter: it sets out, after a while by the place they fell if they did and it is near. */
	void setOut(final @Nullable BlockPos fell) {
		this.covered = 0.0;
		this.nights = 0;
		this.finder.begin();
		this.grave = fell;
		this.turn(fell == null ? Stage.RUN : Stage.WATCH, fell == null ? RUNS : WATCHES);
	}

	/** Beaten down: a second time in the same place, and it is no place to look for a way out of by itself. */
	void beaten() {
		BlockPos at = this.self.blockPosition();
		if (this.beaten != null && this.beaten.distSqr(at) < 36.0) {
			this.finder.lost();
		}
		this.beaten = at;
	}

	public double covered() {
		return this.covered;
	}

	public int nights() {
		return this.nights;
	}

	public int helped() {
		return this.finder.helped();
	}

	Stage stage() {
		return this.stage;
	}

	@Override
	public boolean canUse() {
		return this.self.isComing() && !this.self.isVehicle() && !this.self.isDowned();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		this.before = null;
		this.finder.rest();
	}

	@Override
	public void stop() {
		this.self.getNavigation().stop();
		this.self.claws(false);
		this.self.setSleeping(false);
	}

	@Override
	public void tick() {
		ServerLevel level = getServerLevel(this.self);
		ServerPlayer hunter = this.self.hunter();
		if (hunter == null) {
			// no one to come to: it stands where it is until they are back in the world
			this.self.getNavigation().stop();
			return;
		}
		this.clock++;
		Vec3 at = this.self.position();
		if (this.before != null) {
			this.covered += at.subtract(this.before).horizontalDistance();
		}
		this.before = at;
		boolean here = hunter.level() == level && hunter.isAlive();
		if (here && this.self.distanceToSqr(hunter) < THERE * THERE) {
			this.self.arrived(hunter, this.covered, this.nights);
			return;
		}
		BlockPos home = here ? hunter.blockPosition() : this.self.trail().door(level.dimension(), hunter.level().dimension());
		boolean door = !here && home != null;
		if (home == null) {
			home = this.self.lastSeen();
		}
		if (home == null || !here && !door && Trail.flat(this.self.blockPosition(), home) < 6.0) {
			// gone where it cannot follow: it waits where it last saw them
			this.turn(Stage.WAIT, 0);
			this.self.getNavigation().stop();
			return;
		}
		if (door && Trail.flat(this.self.blockPosition(), home) < 3.0) {
			this.through(level);
			return;
		}
		switch (this.stage) {
			case WATCH -> this.watch();
			case BREATHE -> this.breathe(home);
			case SLEEP -> this.sleep(level, home);
			case WAIT -> this.turn(Stage.RUN, RUNS);
			default -> this.run(level, home, here ? hunter : null);
		}
	}

	private void turn(final Stage to, final int ticks) {
		if (this.stage != to) {
			this.self.setSleeping(to == Stage.SLEEP);
			this.self.setResting(to == Stage.BREATHE || to == Stage.WATCH || to == Stage.WAIT);
			this.self.claws(false);
			this.finder.rest();
		}
		this.stage = to;
		this.left = ticks;
	}

	/** By the place its hunter fell, for a while. */
	private void watch() {
		if (this.grave == null || this.left-- <= 0 || Trail.flat(this.self.blockPosition(), this.grave) > 64.0) {
			this.grave = null;
			this.turn(Stage.RUN, RUNS);
			return;
		}
		boolean by = this.self.distanceToSqr(Vec3.atCenterOf(this.grave)) < 3.0 * 3.0;
		if (!by && this.left % 20 == 0) {
			this.self.getNavigation().moveTo(this.grave.getX() + 0.5, this.grave.getY(), this.grave.getZ() + 0.5, 2, 1.0);
		} else if (by) {
			this.self.getNavigation().stop();
			this.self.getLookControl().setLookAt(Vec3.atCenterOf(this.grave));
		}
	}

	private void breathe(final BlockPos home) {
		this.self.getNavigation().stop();
		if (this.left-- <= 0 || Trail.flat(this.self.blockPosition(), home) < IN_SIGHT / 2.0) {
			this.turn(Stage.RUN, RUNS - 60 + this.self.getRandom().nextInt(120));
		}
	}

	private void sleep(final ServerLevel level, final BlockPos home) {
		this.self.getNavigation().stop();
		this.night |= hour(level) >= DUSK && hour(level) < DAWN;
		if (!dark(level) || Trail.flat(this.self.blockPosition(), home) < IN_SIGHT / 2.0) {
			this.nights += this.night ? 1 : 0;
			this.night = false;
			this.turn(Stage.BREATHE, 60);
		}
	}

	private void run(final ServerLevel level, final BlockPos home, final @Nullable ServerPlayer hunter) {
		double off = Trail.flat(this.self.blockPosition(), home);
		if (off > IN_SIGHT && this.self.onGround() && !this.self.isInWater()) {
			if (dark(level)) {
				this.turn(Stage.SLEEP, 0);
				return;
			}
			if (this.left-- <= 0) {
				this.turn(Stage.BREATHE, BREATHES - 80 + this.self.getRandom().nextInt(160));
				return;
			}
		}
		if (hunter == null || off >= Wayfinder.REACH || this.barred % 100 > 40) {
			this.barred = hunter == null || off >= Wayfinder.REACH * 1.5 ? 0 : this.barred + 1;
			this.finder.go(level, home);
			return;
		}
		// in sight of them: straight to where they are now, not to where they were
		if (this.clock % 10 != 0) {
			return;
		}
		Path way = this.self.getNavigation().createPath(hunter, 1);
		if (way != null && way.canReach()) {
			this.barred = 0;
			this.self.getNavigation().moveTo(way, PACE);
			return;
		}
		this.barred += 10;
		if (this.barred >= 900) {
			// they are under the ground, or shut in: it has come as near as there is a way to
			this.barred = 0;
			this.self.arrived(hunter, this.covered, this.nights);
		}
	}

	/** Out by the door the two of them came in by. */
	private void through(final ServerLevel level) {
		GlobalPos out = this.self.trail().through();
		ServerLevel other = out == null ? null : level.getServer().getLevel(out.dimension());
		if (other == null) {
			return;
		}
		Keeping.hold(other, net.minecraft.world.level.ChunkPos.containing(out.pos()));
		Vec3 stand = Vec3.atBottomCenterOf(out.pos());
		this.before = null;
		this.self.teleportTo(other, stand.x, stand.y, stand.z, java.util.Set.of(), this.self.getYRot(), 0.0F, false);
	}

	/** Whether it is too dark to go on: by the sky where there is one, and by the hour where there is none. */
	static boolean dark(final ServerLevel level) {
		return level.dimensionType().hasFixedTime() ? hour(level) >= DUSK : level.isDarkOutside();
	}

	/** The hour of the day there, from its dawn: by the clock of a world that has one, and by its age where the sky stands still. */
	private static long hour(final ServerLevel level) {
		return Math.floorMod(level.dimensionType().hasFixedTime() ? level.getGameTime() : level.getOverworldClockTime(), 24000L);
	}

	void save(final ValueOutput output) {
		output.putString("Stage", this.stage.name());
		output.putInt("Left", this.left);
		output.putDouble("Covered", this.covered);
		output.putInt("Nights", this.nights);
		output.putInt("Helped", this.finder.helped());
		output.storeNullable("Grave", BlockPos.CODEC, this.grave);
	}

	void load(final ValueInput input) {
		String kept = input.getStringOr("Stage", Stage.RUN.name());
		for (Stage each : Stage.values()) {
			if (each.name().equals(kept)) {
				this.stage = each;
			}
		}
		this.left = input.getIntOr("Left", RUNS);
		this.covered = input.getDoubleOr("Covered", 0.0);
		this.nights = input.getIntOr("Nights", 0);
		this.finder.setHelped(input.getIntOr("Helped", 0));
		this.grave = input.read("Grave", BlockPos.CODEC).orElse(null);
	}
}
