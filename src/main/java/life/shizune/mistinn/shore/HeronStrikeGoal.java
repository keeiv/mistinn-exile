package life.shizune.mistinn.shore;

import java.util.Comparator;
import java.util.EnumSet;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/**
 * A heron after a crab: it stalks up on one step by step with its neck low, draws the neck back, and stabs. Three times in four it
 * swallows the crab; the rest of the time it stabs sand and the crab digs itself in. While it is at this it minds hunters less.
 */
final class HeronStrikeGoal extends Goal {
	/** How far off it sees a crab, how near it stands to stab, and how often it feels like one. */
	private static final double SEES = 10.0;
	private static final double STANDS = 0.85;
	private static final int FEELS = 90;
	private static final int FED = 1800;
	private static final int GIVES_UP = 260;
	private static final double SLOW = 0.55;
	/** How long the neck is drawn back, how long the stab is out, and how long it takes to get one down. */
	private static final int DRAWN = 14;
	private static final int OUT = 5;
	private static final int SWALLOWS = 26;
	private static final float MISSES = 0.25F;

	private final MistHeron heron;
	private @Nullable SaltCrab crab;
	private long hungry;
	private int time;
	private boolean ate;

	HeronStrikeGoal(final MistHeron heron) {
		this.heron = heron;
		this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	@Override
	public boolean canUse() {
		if (this.heron.flying() || this.heron.level().getGameTime() < this.hungry || this.heron.getRandom().nextInt(reducedTickDelay(FEELS)) != 0) {
			return false;
		}
		this.crab = this.heron.level().getEntitiesOfClass(SaltCrab.class, this.heron.getBoundingBox().inflate(SEES, 3.0, SEES), c -> c.isAlive() && !c.buried())
			.stream().min(Comparator.comparingDouble(this.heron::distanceToSqr)).orElse(null);
		return this.crab != null;
	}

	@Override
	public boolean canContinueToUse() {
		return !this.heron.flying() && switch (this.heron.posture()) {
			case STALK -> this.crab != null && this.crab.isAlive() && !this.crab.buried() && this.time < GIVES_UP;
			case DRAWN, STAB, SWALLOW -> true;
			case NONE -> false;
		};
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		this.time = 0;
		this.ate = false;
		this.heron.pose(MistHeron.Posture.STALK);
	}

	@Override
	public void stop() {
		this.heron.pose(MistHeron.Posture.NONE);
		this.heron.getNavigation().stop();
		this.hungry = this.heron.level().getGameTime() + (this.ate ? FED : FED / 6);
		this.crab = null;
	}

	@Override
	public void tick() {
		this.time++;
		switch (this.heron.posture()) {
			case STALK -> this.stalk();
			case DRAWN -> {
				this.aim();
				if (this.time >= DRAWN) {
					this.next(MistHeron.Posture.STAB);
					this.stab();
				}
			}
			case STAB -> {
				if (this.time >= OUT) {
					this.next(this.ate ? MistHeron.Posture.SWALLOW : MistHeron.Posture.NONE);
				}
			}
			case SWALLOW -> {
				if (this.time >= SWALLOWS) {
					this.next(MistHeron.Posture.NONE);
				}
			}
			case NONE -> {
			}
		}
	}

	private void next(final MistHeron.Posture posture) {
		this.time = 0;
		this.heron.pose(posture);
	}

	private void aim() {
		if (this.crab != null) {
			this.heron.getLookControl().setLookAt(this.crab, 30.0F, 40.0F);
		}
	}

	private void stalk() {
		this.aim();
		if (this.crab.position().subtract(this.heron.position()).horizontalDistance() < STANDS) {
			this.heron.getNavigation().stop();
			this.heron.lookAt(this.crab, 60.0F, 40.0F);
			this.next(MistHeron.Posture.DRAWN);
		} else if (this.time % 10 == 1) {
			this.heron.getNavigation().moveTo(this.crab.getX(), this.crab.getY(), this.crab.getZ(), 0, SLOW);
		}
	}

	private void stab() {
		SaltCrab prey = this.crab;
		if (!(this.heron.level() instanceof ServerLevel level) || prey == null || !prey.isAlive()) {
			return;
		}
		boolean near = prey.position().subtract(this.heron.position()).horizontalDistance() < STANDS + 0.5;
		if (!near || prey.buried() || this.heron.getRandom().nextFloat() < MISSES) {
			prey.scare(this.heron.position());
			if (prey.onGround()) {
				prey.dig(level);
			}
			return;
		}
		this.ate = true;
		level.playSound(null, prey.getX(), prey.getY(), prey.getZ(), MistinnSounds.SALT_CRAB_HURT, this.heron.getSoundSource(), 0.9F, 0.9F);
		level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, SaltCrab.caught()), prey.getX(), prey.getY() + 0.2, prey.getZ(), 6, 0.1, 0.1, 0.1, 0.03);
		prey.discard();
		this.heron.heal(2.0F);
	}
}
