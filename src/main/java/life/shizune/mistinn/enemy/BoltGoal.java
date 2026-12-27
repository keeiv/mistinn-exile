package life.shizune.mistinn.enemy;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.terra.JadeAntelope;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 驚逃: a loud noise puts the wild animals near it to flight, away from it, and once they are clear they stop and look
 * back. So a herd running by itself tells a hunter that something is over there. Only what is really loud does it (a
 * heavy blow, a long fall, a creature's cry, a lure), never a step, a door or an arrow.
 *
 * <p>What belongs to somebody stays: a tame, led or ridden animal, one with a name, and any that lives where hunters have been
 * for so long that it has got used to them.
 */
public final class BoltGoal extends Goal {
	/** How far a noise must carry, in blocks, before an animal runs from it, and how much of that reach they mind. */
	public static final double LOUD = 14.0;
	public static final double MIND = 0.75;
	/** How long hunters must have been about a place, in ticks, before its animals mind no noise. */
	public static final long SETTLED = 36000L;
	/** At most this many run from one noise, the nearest first. */
	private static final int MOST = 16;
	private static final int STARTLED = 100;
	private static final int LOOK_BACK = 40;
	private static final int AWAY = 14;
	private static final double SPEED = 1.7;
	/** How many places it looks at, and how much further from the noise one has to be to run for, and to look no further, in blocks. */
	private static final int TRIES = 4;
	private static final double AT_LEAST = 2.0;
	private static final double CLEAR = 6.0;
	private static final TagKey<EntityType<?>> BOLTS = TagKey.create(Registries.ENTITY_TYPE, Mistinn.id("bolts_from_noise"));

	/** What each heard, where, and until when it is still startled by it. */
	private static final Map<Animal, Fright> FRIGHTS = new WeakHashMap<>();

	private record Fright(Vec3 from, long until) {
	}

	private final Animal animal;
	private @Nullable Fright fright;
	private @Nullable Path way;
	private int lookBack;

	public BoltGoal(final Animal animal) {
		this.animal = animal;
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Animal animal && animal.is(BOLTS) && animal.getGoalSelector().getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof BoltGoal)) {
				// with its panic at being struck
				animal.getGoalSelector().addGoal(1, new BoltGoal(animal));
			}
		});
	}

	/** A noise that carries this far was made here: the wild animals that hear it run from it. */
	static void startle(final ServerLevel level, final Vec3 at, final double radius) {
		if (radius < LOUD) {
			return;
		}
		double near = radius * MIND;
		life.shizune.mistinn.shore.MistFinch.hear(level, at, near);
		life.shizune.mistinn.shore.SaltCrab.hear(level, at, near);
		life.shizune.mistinn.wild.DozeGoal.rouse(level, at, near);
		List<Animal> herd = level.getEntitiesOfClass(Animal.class, new AABB(at, at).inflate(near), a -> a.position().closerThan(at, near) && wild(a));
		if (herd.size() > MOST) {
			herd.sort(Comparator.comparingDouble(a -> a.distanceToSqr(at)));
			herd = herd.subList(0, MOST);
		}
		long until = level.getGameTime() + STARTLED;
		for (Animal animal : herd) {
			if (NoiseService.carries(level, at, near, animal)) {
				FRIGHTS.put(animal, new Fright(at, until));
			}
		}
	}

	/** Whether this one belongs to nobody and is used to nobody. */
	public static boolean wild(final Animal animal) {
		return animal.is(BOLTS) && animal.isAlive() && !animal.isNoAi() && !animal.isLeashed() && !animal.isPassenger() && !animal.isVehicle()
			&& !animal.hasCustomName() && !(animal instanceof OwnableEntity owned && owned.getOwnerReference() != null)
			&& !(animal instanceof AbstractHorse horse && horse.isTamed()) && !(animal instanceof JadeAntelope antelope && antelope.isSettled())
			&& animal.level().getChunkAt(animal.blockPosition()).getInhabitedTime() < SETTLED;
	}

	/** Whether this one is running from something it heard. */
	public static boolean startled(final Animal animal) {
		Fright fright = FRIGHTS.get(animal);
		return fright != null && animal.level().getGameTime() <= fright.until();
	}

	@Override
	public boolean canUse() {
		if (!startled(this.animal)) {
			return false;
		}
		this.way = this.seek();
		return this.way != null;
	}

	@Override
	public boolean canContinueToUse() {
		return this.fright != null && this.lookBack < LOOK_BACK && !this.animal.isInLove();
	}

	/** The way to somewhere its feet will really take it: the first of a few places that is well clear of the noise, else the furthest of them. */
	private @Nullable Path seek() {
		this.fright = FRIGHTS.get(this.animal);
		Vec3 from = this.fright.from();
		double here = this.animal.position().distanceTo(from);
		double far = here + AT_LEAST;
		Path way = null;
		for (int i = 0; i < TRIES && far < here + CLEAR; i++) {
			Vec3 away = DefaultRandomPos.getPosAway(this.animal, AWAY, 6, from);
			Path path = away == null ? null : this.animal.getNavigation().createPath(away.x, away.y, away.z, 0);
			Node end = path == null ? null : path.getEndNode();
			double ends = end == null ? 0.0 : Vec3.atBottomCenterOf(end.asBlockPos()).distanceTo(from);
			if (ends > far) {
				far = ends;
				way = path;
			}
		}
		return way;
	}

	/** Sets off only here: what it was at before, a stroll or a graze, is stopped after {@link #canUse} and takes any way already begun with it. */
	@Override
	public void start() {
		this.lookBack = 0;
		this.animal.getNavigation().moveTo(this.way, SPEED);
	}

	@Override
	public void stop() {
		FRIGHTS.remove(this.animal);
		this.fright = null;
		this.way = null;
		this.animal.getNavigation().stop();
	}

	@Override
	public void tick() {
		if (!this.animal.getNavigation().isDone()) {
			return;
		}
		if (startled(this.animal) && FRIGHTS.get(this.animal) != this.fright) {
			// frightened again while it ran
			this.way = this.seek();
			if (this.way != null) {
				this.start();
				return;
			}
		}
		// clear of it: it stands and looks where it came from
		this.lookBack += 2;
		this.animal.getLookControl().setLookAt(this.fright.from().x, this.fright.from().y + 1.0, this.fright.from().z);
	}
}
