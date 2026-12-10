package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import life.shizune.mistinn.fix.HolderCycles;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.condition.ConditionEvaluator;
import net.minecraft.world.level.levelgen.material.condition.MaterialCondition;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** A material condition that leads back to itself reads as false on the second pass instead of overflowing the stack (MC-313752). */
@Mixin(MaterialCondition.HolderHolder.class)
public abstract class MaterialConditionCycleMixin {
	@Shadow
	@Final
	private Holder<MaterialCondition> holder;

	@WrapMethod(method = "compile")
	private ConditionEvaluator mistinn$cutLoop(final MaterialRuleContext context, final Operation<ConditionEvaluator> original) {
		return HolderCycles.compile("condition", this.holder, () -> original.call(context), () -> () -> false);
	}
}
