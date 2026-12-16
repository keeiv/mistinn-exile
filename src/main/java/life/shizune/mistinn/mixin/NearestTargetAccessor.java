package life.shizune.mistinn.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads what kind of creature a look-about goal goes for, so a village golem's old one can be told apart and replaced. */
@Mixin(NearestAttackableTargetGoal.class)
public interface NearestTargetAccessor {
	@Accessor("targetType")
	Class<? extends LivingEntity> mistinn$targetType();
}
