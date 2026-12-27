package life.shizune.mistinn.wild;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.enemy.BoltGoal;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 夜裡臥下: when it is dark the cattle, sheep, pigs and hens lie down close together and sleep. A step near them, something
 * hostile or a loud noise has them up, and one that gets up like that gets the ones beside it up too. So a herd asleep means
 * nothing has come by for a while, and one on its feet at midnight means something has.
 */
public final class DozeGoal extends Goal {
	private static final TagKey<EntityType<?>> SLEEPS = TagKey.create(Registries.ENTITY_TYPE, Mistinn.id("sleeps_at_night"));
	/** How near someone wakes one: running, walking, and creeping or standing still. */
	public static final double RUNS = 9.0;
	public static final double WALKS = 5.0;
	public static final double CREEPS = 1.8;
	public static final double FOE = 9.0;
	/** Those this near one that starts up start up after it. */
	private static final double BESIDE = 6.0;
	/** One lies down by another of its kind if there is one this near, and no nearer than this. */
	private static final double HERD = 10.0;
	private static final double ROOM = 2.6;
	private static final int UP_FOR = 400;
	private static final int SETTLES = 90;
	private static final int LISTENS = 10;

	/** Every one that is lying down now. */
	private static final Map<Animal, DozeGoal> ASLEEP = new WeakHashMap<>();

	private final Animal animal;
	private long upUntil;
	private int walk;
	/** Ticks until it starts up, or less than nothing if nothing has woken it. */
	private int starts = -1;
	private boolean startled;

	public DozeGoal(final Animal animal) {
		this.animal = animal;
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Animal animal && animal.is(SLEEPS) && animal.getGoalSelector().getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof DozeGoal)) {
				// after being fed, led and bred, before wandering about
				animal.getGoalSelector().addGoal(5, new DozeGoal(animal));
			}
		});
	}

	/** Whether this one lies asleep. */
	public static boolean asleep(final LivingEntity body) {
		return body instanceof Animal && body.hasPose(Pose.SITTING) && body.is(SLEEPS);
	}

	/** A loud noise carried this far from here: whatever sleeps within it, tame or wild, is up. */
	public static void rouse(final ServerLevel level, final Vec3 at, final double near) {
		for (DozeGoal goal : List.copyOf(ASLEEP.values())) {
			if (goal.animal.level() == level && goal.animal.position().closerThan(at, near)) {
				goal.start(goal.animal.getRandom().nextInt(6));
			}
		}
	}

	private void start(final int in) {
		if (this.starts < 0) {
			this.starts = in;
			this.startled = true;
		}
	}

	private boolean sleepy() {
		return this.animal.level().isDarkOutside() && this.animal.onGround() && !this.animal.isInWater() && !this.animal.isInLove() && !this.animal.isLeashed()
			&& !this.animal.isPassenger() && !this.animal.isVehicle() && this.animal.hurtTime == 0 && !this.animal.isOnFire() && !BoltGoal.startled(this.animal);
	}

	@Override
	public boolean canUse() {
		return this.animal.getRandom().nextInt(reducedTickDelay(SETTLES)) == 0 && this.animal.level().getGameTime() >= this.upUntil && this.sleepy() && !this.disturbed();
	}

	@Override
	public boolean canContinueToUse() {
		// they get up at dawn one after another
		boolean on = this.starts != 0 && this.animal.hurtTime == 0 && (this.sleepy() || this.animal.level().isBrightOutside() && this.animal.getRandom().nextInt(80) != 0);
		return on && !this.animal.isInLove() && !this.animal.isLeashed();
	}

	@Override
	public void start() {
		this.starts = -1;
		this.startled = false;
		this.walk = 0;
		Animal beside = this.beside();
		if (beside != null && !this.animal.closerThan(beside, ROOM + 1.0)) {
			this.walk = 200;
			this.animal.getNavigation().moveTo(beside, 0.9);
		} else {
			this.lie();
		}
	}

	/** The nearest of its kind that already lies down, or null. */
	private @Nullable Animal beside() {
		Animal nearest = null;
		for (Animal other : ASLEEP.keySet()) {
			if (other != this.animal && other.isAlive() && other.level() == this.animal.level() && other.getType() == this.animal.getType() && other.closerThan(this.animal, HERD)
				&& (nearest == null || other.distanceToSqr(this.animal) < nearest.distanceToSqr(this.animal))) {
				nearest = other;
			}
		}
		return nearest;
	}

	private void lie() {
		this.walk = 0;
		this.animal.getNavigation().stop();
		this.animal.setPose(Pose.SITTING);
		ASLEEP.put(this.animal, this);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (this.walk > 0) {
			Animal beside = this.beside();
			if (--this.walk == 0 || beside == null || this.animal.closerThan(beside, ROOM) || this.animal.getNavigation().isDone()) {
				this.lie();
			}
			return;
		}
		if (this.starts > 0) {
			this.starts--;
		} else if (this.starts < 0 && (this.animal.tickCount + this.animal.getId()) % LISTENS == 0 && this.disturbed()) {
			this.start(0);
		}
	}

	@Override
	public void stop() {
		ASLEEP.remove(this.animal);
		if (this.animal.hasPose(Pose.SITTING)) {
			this.animal.setPose(Pose.STANDING);
		}
		boolean struck = this.animal.hurtTime > 0;
		if (!this.startled && !struck) {
			return;
		}
		this.upUntil = this.animal.level().getGameTime() + UP_FOR;
		this.animal.playAmbientSound();
		for (DozeGoal other : List.copyOf(ASLEEP.values())) {
			if (other.animal.level() == this.animal.level() && other.animal.closerThan(this.animal, BESIDE)) {
				other.start(4 + this.animal.getRandom().nextInt(16));
			}
		}
	}

	/** Whether something is about that would wake it. */
	private boolean disturbed() {
		AABB about = this.animal.getBoundingBox().inflate(RUNS, 4.0, RUNS);
		for (LivingEntity body : this.animal.level().getEntitiesOfClass(LivingEntity.class, about, b -> b instanceof Player || b instanceof Enemy)) {
			if (!body.isAlive() || body.isSpectator()) {
				continue;
			}
			double reach = body instanceof Enemy ? FOE : body.isSprinting() ? RUNS
				: body.isCrouching() || body.getKnownMovement().horizontalDistanceSqr() < 1.0E-4 ? CREEPS : WALKS;
			if (body.closerThan(this.animal, reach + this.animal.getBbWidth() * 0.5)) {
				return true;
			}
		}
		return false;
	}
}
