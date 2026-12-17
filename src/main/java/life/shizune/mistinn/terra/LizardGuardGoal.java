package life.shizune.mistinn.terra;

import java.util.EnumSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Goes for whatever hurts its hunter, and whatever its hunter goes for. */
final class LizardGuardGoal extends TargetGoal {
	private final CrystalLizard self;
	private @Nullable LivingEntity quarry;

	LizardGuardGoal(final CrystalLizard self) {
		super(self, false);
		this.self = self;
		this.setFlags(EnumSet.of(Goal.Flag.TARGET));
	}

	@Override
	public boolean canUse() {
		Player owner = this.self.owner();
		if (!this.self.tamed() || owner == null) {
			return false;
		}
		LivingEntity hurt = owner.getLastHurtByMob();
		if (hurt != null && owner.tickCount - owner.getLastHurtByMobTimestamp() < 100 && this.fair(hurt)) {
			this.quarry = hurt;
			return true;
		}
		LivingEntity struck = owner.getLastHurtMob();
		if (struck != null && owner.tickCount - owner.getLastHurtMobTimestamp() < 100 && this.fair(struck)) {
			this.quarry = struck;
			return true;
		}
		return false;
	}

	private boolean fair(final LivingEntity entity) {
		return entity.isAlive() && entity != this.self.getTarget() && this.self.canAttack(entity)
			&& entity.distanceTo(this.self) < 24.0F;
	}

	@Override
	public void start() {
		this.self.setTarget(this.quarry);
		super.start();
	}
}
