package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import life.shizune.mistinn.fix.HolderCycles;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.material.MaterialRuleContext;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.material.rule.RuleEvaluator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** A material rule that leads back to itself places nothing on the second pass instead of overflowing the stack (MC-313752). */
@Mixin(MaterialRule.HolderHolder.class)
public abstract class MaterialRuleCycleMixin {
	@Shadow
	@Final
	private Holder<MaterialRule> holder;

	@WrapMethod(method = "compile")
	private RuleEvaluator mistinn$cutLoop(final MaterialRuleContext context, final Operation<RuleEvaluator> original) {
		return HolderCycles.compile("rule", this.holder, () -> original.call(context), () -> (x, y, z) -> null);
	}
}
