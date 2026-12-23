package life.shizune.mistinn.faction;

import java.util.EnumSet;
import life.shizune.mistinn.mixin.MobTargetsAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** What being one of a band ({@link Band}) adds to a creature's own mind: whom it is there to fight, and when it has had enough. */
final class BandGoals {
	/** Ticks after a hunter's blow that one in a fight for a square still has eyes for the hunter first. */
	private static final int STUNG = 160;
	/** How far off somebody must be to be run from, and how far each run goes. */
	private static final double FEARED = 40.0;
	private static final double RUN = 16.0;

	private BandGoals() {
	}

	/** Given once to everyone who joins a band. */
	static void join(final Mob mob) {
		if (mob.getGoalSelector().getAvailableGoals().stream().anyMatch(goal -> goal.getGoal() instanceof Flee)) {
			return;
		}
		mob.getGoalSelector().addGoal(0, new Flee(mob));
		((MobTargetsAccessor) mob).mistinn$targetSelector().addGoal(1, new Foe(mob));
	}

	/**
	 * In a fight for a square, the other side: before any hunter who is only looking on. One who has just been struck by a hunter turns
	 * on the hunter instead, as it would anywhere.
	 */
	private static final class Foe extends Goal {
		private final Mob mob;
		private @Nullable LivingEntity foe;

		Foe(final Mob mob) {
			this.mob = mob;
			this.setFlags(EnumSet.of(Flag.TARGET));
		}

		private boolean stung() {
			return this.mob.getLastHurtByMob() instanceof Player && this.mob.tickCount - this.mob.getLastHurtByMobTimestamp() < STUNG;
		}

		@Override
		public boolean canUse() {
			this.foe = this.stung() ? null : Clashes.foe(this.mob);
			return this.foe != null;
		}

		@Override
		public boolean canContinueToUse() {
			return this.foe != null && this.foe.isAlive() && !this.stung() && Clashes.foe(this.mob) != null;
		}

		@Override
		public void start() {
			this.mob.setTarget(this.foe);
		}

		@Override
		public void stop() {
			if (this.mob.getTarget() == this.foe) {
				this.mob.setTarget(null);
			}
			this.foe = null;
		}
	}

	/** One of a beaten band: away from whoever is nearest, and no more fighting. */
	private static final class Flee extends Goal {
		private final Mob mob;

		Flee(final Mob mob) {
			this.mob = mob;
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			// one of the patrol with a hunter down near them does not run from that
			return Bands.beaten(this.mob) && !(this.mob instanceof FactionFighter fighter && StationAid.patient(fighter) != null);
		}

		@Override
		public void start() {
			this.mob.stopUsingItem();
			this.mob.setTarget(null);
			this.mob.setAggressive(false);
			this.run();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			this.mob.setTarget(null);
			if (this.mob.getNavigation().isDone() || this.mob.tickCount % 40 == 0) {
				this.run();
			}
			if (this.mob.isInWater()) {
				this.mob.getJumpControl().jump();
			}
		}

		private void run() {
			if (!(this.mob.level() instanceof ServerLevel level)) {
				return;
			}
			LivingEntity from = Bands.feared(level, this.mob, FEARED);
			double angle = from == null ? this.mob.getRandom().nextDouble() * Math.PI * 2.0 : Math.atan2(this.mob.getZ() - from.getZ(), this.mob.getX() - from.getX());
			for (double turn : new double[] {0.0, 0.6, -0.6, 1.2, -1.2}) {
				BlockPos to = BandGround.ground(level, Mth.floor(this.mob.getX() + Math.cos(angle + turn) * RUN), Mth.floor(this.mob.getZ() + Math.sin(angle + turn) * RUN));
				if (to != null && this.mob.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 1.25)) {
					return;
				}
			}
		}
	}
}
