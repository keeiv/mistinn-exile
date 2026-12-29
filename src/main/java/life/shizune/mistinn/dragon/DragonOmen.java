package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What can be told of a move of the white dragon by somebody who has seen it before: which it is, which way it goes, and
 * when and where it falls. It is told from the way the dragon draws itself up, so there is nothing of it before the move
 * has begun, and nothing of what the dragon has in mind for after it.
 */
public final class DragonOmen {
	/** Somebody's way from now on. */
	public interface Way {
		/** Where their feet are, this many seconds from now. */
		Vec3 at(float seconds);

		/** Whether nothing reaches them at that moment. */
		default boolean spared(final float seconds) {
			return false;
		}
	}

	/** One of its boxes in the world, and the quarter it belongs to. */
	public record Spot(DragonQuarter quarter, AABB box) {
	}

	/** One of its lamps, swelling or on its way: whom it is for, and how many seconds it is from them. */
	public record Flight(GhostFire fire, LivingEntity meant, float left) {
	}

	/** How finely the moment at which a way is first struck is looked for, in seconds. */
	private static final float STEP = 0.1F;

	public final DragonMove move;
	/** Whom it is meant for, as far as it is for anybody. */
	public final @Nullable LivingEntity meant;
	private final Vec3 feet;
	private final float yaw;
	private final @Nullable DragonComing coming;
	private final long began;
	private final int times;

	DragonOmen(final WhiteDragon dragon, final DragonAct act) {
		this(dragon, act.move(), act.meant(), act.at(), act.stride(), act.lane(), 0);
	}

	private DragonOmen(final WhiteDragon dragon, final DragonMove move, final @Nullable LivingEntity meant, final Vec3 at, final float stride, final float lane, final int gone) {
		this.move = move;
		this.meant = meant;
		this.feet = dragon.position();
		this.yaw = dragon.getYRot();
		double[] aim = DragonSight.local(this.feet, this.yaw, at);
		this.coming = move == DragonMove.NONE || move.staged() ? null : DragonComing.of(move, aim[0], aim[1], stride, lane, dragon.fed());
		this.began = dragon.level().getGameTime() - gone;
		this.times = dragon.times();
	}

	/** What it is about now. */
	public static DragonOmen of(final WhiteDragon dragon) {
		DragonWill will = dragon.will();
		if (will.omen == null || will.omen.times != dragon.times()) {
			// something it did not settle on: it was struck, or it goes on to another stretch of the fight
			Vec3 ahead = SaltFire.from(dragon.position(), dragon.getYRot(), 0.0, 12.0);
			will.omen = new DragonOmen(dragon, dragon.doing(), null, ahead, 1.0F, SaltFire.NONE, Math.round(dragon.moment() * 20.0F));
		}
		return will.omen;
	}

	/** Whether the fight has not begun yet, and it only stands there. */
	public static boolean waits(final WhiteDragon dragon) {
		return dragon.staged();
	}

	/** Seconds since it began. */
	public float gone(final long now) {
		return (now - this.began) * 0.05F;
	}

	/** Whether there is still something of it to come. */
	public boolean comes(final long now) {
		return this.coming != null && this.gone(now) < this.coming.last();
	}

	/** Seconds until the first of it falls, or 0 once it has begun to. */
	public float falls(final long now) {
		return this.coming == null ? 99.0F : Math.max(0.0F, this.coming.first() - this.gone(now));
	}

	/** Seconds until the dragon is out of it again. */
	public float left(final long now) {
		return this.move == DragonMove.NONE || this.move.clip == null ? 0.0F : Math.max(0.0F, this.move.ticks() * 0.05F - this.gone(now));
	}

	/** Seconds until its roar next goes over somebody who stands here, or more than they could ever wait. */
	public float roars(final Vec3 at, final long now) {
		for (DragonRoar each : DragonRoar.of(this.move)) {
			if (each.at > this.gone(now) && each.reaches(this.feet, at)) {
				return each.at - this.gone(now);
			}
		}
		return 99.0F;
	}

	/** Whether it is one that is met alone, with everybody's whole mind. */
	public boolean great() {
		return DragonPeril.great(this.move);
	}

	/** Whether it is down, or reeling, and can do nothing for as long as this lasts. */
	public boolean open() {
		return this.move.suffered();
	}

	/** What it costs somebody who goes this way from now on, all its parts thought this much wider than they are. */
	public float harm(final Way way, final long now, final double margin) {
		return this.harm(way, now, margin, 99.0F);
	}

	private float harm(final Way way, final long now, final double margin, final float until) {
		if (!this.comes(now)) {
			return 0.0F;
		}
		float gone = this.gone(now);
		return this.coming.harm(new DragonReach.Path() {
			@Override
			public void at(final float time, final double[] into) {
				Vec3 at = way.at(Math.max(0.0F, time - gone));
				double[] here = DragonSight.local(DragonOmen.this.feet, DragonOmen.this.yaw, at);
				into[0] = here[0];
				into[1] = at.y - DragonOmen.this.feet.y;
				into[2] = here[1];
			}

			@Override
			public boolean spared(final float time) {
				return time < gone || time > gone + until || way.spared(time - gone);
			}
		}, margin);
	}

	/** Seconds until somebody who goes this way is first struck by it; more than they could ever wait if they are not. */
	public float first(final Way way, final long now, final double margin) {
		if (this.harm(way, now, margin) <= 0.0F) {
			return 99.0F;
		}
		float low = 0.0F;
		float high = Math.max(STEP, this.coming.last() - this.gone(now));
		while (high - low > STEP) {
			float middle = (low + high) * 0.5F;
			if (this.harm(way, now, margin, middle) > 0.0F) {
				high = middle;
			} else {
				low = middle;
			}
		}
		return low;
	}

	// ── What else of it there is to be seen ────────────────────────

	/** Whether the salt burns here, or will within so many ticks from now. */
	public static boolean burns(final WhiteDragon dragon, final Vec3 at, final long now, final int within) {
		for (SaltFire fire : dragon.will().salt.all()) {
			for (int ahead = 0; ahead <= within; ahead += 4) {
				if (fire.burns(at.x, at.z, now + ahead - fire.begun(), -0.4)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Its lamps that swell or fly, and how long each has to go. */
	public static List<Flight> flights(final WhiteDragon dragon) {
		List<Flight> all = new ArrayList<>();
		for (GhostFire fire : dragon.fires().about()) {
			if ((fire.state() == GhostFire.State.READY || fire.state() == GhostFire.State.SENT) && fire.meant() instanceof LivingEntity meant) {
				all.add(new Flight(fire, meant, fire.reaches(meant)));
			}
		}
		return all;
	}

	/** Its lamps that lie in wait for somebody to come near. */
	public static List<Vec3> traps(final WhiteDragon dragon) {
		List<Vec3> all = new ArrayList<>();
		for (GhostFire fire : dragon.fires().about()) {
			if (fire.state() == GhostFire.State.LAID) {
				all.add(fire.position());
			}
		}
		return all;
	}

	/** Its lamps that lie on the ground for anybody to put out. */
	public static List<Vec3> lost(final WhiteDragon dragon) {
		return dragon.fires().about().stream().filter(fire -> fire.state() == GhostFire.State.LOST && fire.onGround()).map(GhostFire::position).toList();
	}

	/** How many of its lamps a lamp of the ground keeps from it. */
	public static int keeps(final WhiteDragon dragon) {
		return dragon.will().glims == null ? 0 : dragon.will().glims.keeps();
	}

	/** What the part of it is called that has been hurt the most, once that can be seen: null for nothing yet. */
	public static @Nullable String sorest(final WhiteDragon dragon) {
		DragonQuarter worst = dragon.wounds().worst();
		return worst == null ? null : worst.name().toLowerCase(Locale.ROOT);
	}

	/** Every box of its body, where it is now. */
	public static List<Spot> spots(final WhiteDragon dragon) {
		List<AABB> spread = dragon.spread();
		List<Spot> all = new ArrayList<>(spread.size());
		for (int i = 0; i < spread.size(); i++) {
			all.add(new Spot(DragonQuarter.of(i), spread.get(i)));
		}
		return all;
	}

	/** Whether somebody could stand here: it is on the ground of the fight. */
	public static boolean inside(final WhiteDragon dragon, final Vec3 at) {
		DragonField field = dragon.will().field();
		return at.subtract(field.middle()).horizontalDistance() < field.reach() - 1.5;
	}

	/** The middle of the ground they fight on. */
	public static Vec3 middle(final WhiteDragon dragon) {
		return dragon.will().field().middle();
	}

	/** Whether it is at that part of the fight in which it takes to the air. */
	public static boolean flies(final WhiteDragon dragon) {
		return dragon.phase() == DragonPhase.LIT;
	}

	/** How near it is to losing the part of it that has been worked at most, 0 to 1. */
	public static double worn(final WhiteDragon dragon) {
		return dragon.wounds().sorest();
	}

	/** How much of its health is still theirs to take, as a share of the whole, if they are to do {@code portion} of what the hunter has done and {@code ahead} more. */
	public static float owed(final WhiteDragon dragon, final float portion, final float ahead) {
		return dragon.wounds().owed(portion, ahead);
	}

	/** The middles of the pillars that stand about on it. */
	public static List<Vec3> pillars(final WhiteDragon dragon) {
		return dragon.will().field().pillars();
	}

	/** Somebody has come with the hunter. */
	public static void joins(final WhiteDragon dragon, final Mob ally) {
		dragon.will().crowd.joins(ally);
	}
}
