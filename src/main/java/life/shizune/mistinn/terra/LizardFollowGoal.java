package life.shizune.mistinn.terra;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/** Keeps near its hunter: walks after them, and slips to their side when left far behind. */
final class LizardFollowGoal extends Goal {
	private final CrystalLizard self;

	LizardFollowGoal(final CrystalLizard self) {
		this.self = self;
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		Player owner = this.self.owner();
		return this.self.tamed() && !this.self.cracked() && !this.self.staying && owner != null && !owner.isSpectator()
			&& this.self.getTarget() == null && this.self.distanceTo(owner) > CrystalLizard.FOLLOW;
	}

	@Override
	public boolean canContinueToUse() {
		Player owner = this.self.owner();
		return this.self.tamed() && !this.self.cracked() && !this.self.staying && owner != null && this.self.getTarget() == null && this.self.distanceTo(owner) > 3.0F;
	}

	@Override
	public void start() {
		this.self.lieStill(0);
	}

	@Override
	public void tick() {
		Player owner = this.self.owner();
		if (owner == null) {
			return;
		}
		this.self.getLookControl().setLookAt(owner, 10.0F, this.self.getMaxHeadXRot());
		if (this.self.distanceTo(owner) > CrystalLizard.LEFT_BEHIND) {
			for (int i = 0; i < 10; i++) {
				double x = owner.getX() + this.self.getRandom().nextInt(5) - 2;
				double z = owner.getZ() + this.self.getRandom().nextInt(5) - 2;
				BlockPos at = BlockPos.containing(x, owner.getY(), z);
				if (this.self.level().getBlockState(at.below()).isSolid() && this.self.level().noCollision(this.self, this.self.getBoundingBox().move(
					x - this.self.getX(), at.getY() - this.self.getY(), z - this.self.getZ()))) {
					this.self.teleportTo(x, at.getY(), z);
					this.self.getNavigation().stop();
					return;
				}
			}
		} else if (this.self.tickCount % 10 == 0 || this.self.getNavigation().isDone()) {
			this.self.getNavigation().moveTo(owner, 1.25);
		}
	}
}
