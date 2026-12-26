package life.shizune.mistinn.nemesis;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/**
 * A nemesis with nobody to fight goes back to where it felled its hunter, and loiters there: whoever comes for what the
 * stone holds finds it waiting. Near the place it wanders as its kind does.
 */
public final class GraveGoal extends Goal {
	/** This near the place it is left to wander; walking back, it comes this much nearer first. */
	public static final double NEAR = 9.0;
	public static final double BACK = 4.0;

	private final PathfinderMob mob;
	private int repath;

	public GraveGoal(final PathfinderMob mob) {
		this.mob = mob;
		this.setFlags(EnumSet.of(Goal.Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		return this.away(NEAR);
	}

	@Override
	public boolean canContinueToUse() {
		return this.away(BACK);
	}

	@Override
	public void start() {
		this.repath = 0;
	}

	@Override
	public void stop() {
		this.mob.getNavigation().stop();
	}

	@Override
	public void tick() {
		BlockPos grave = this.grave();
		if (grave != null && --this.repath <= 0) {
			this.repath = this.adjustedTickDelay(40);
			this.mob.getNavigation().moveTo(grave.getX() + 0.5, grave.getY(), grave.getZ() + 0.5, 1.0);
		}
	}

	private boolean away(final double reach) {
		if (this.mob.getTarget() != null) {
			return false;
		}
		BlockPos grave = this.grave();
		return grave != null && Math.hypot(this.mob.getX() - grave.getX() - 0.5, this.mob.getZ() - grave.getZ() - 0.5) > reach;
	}

	/** Where it felled its hunter, if that is in the world it is in. */
	private @Nullable BlockPos grave() {
		GlobalPos grave = NemesisService.grave(this.mob);
		return grave == null || grave.dimension() != this.mob.level().dimension() ? null : grave.pos();
	}
}
