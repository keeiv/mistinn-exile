package life.shizune.mistinn.mixin;

import java.util.function.Predicate;
import life.shizune.mistinn.trial.TrialTab;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.server.advancements.AdvancementVisibilityEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The game shows no achievement more than two steps past an earned one; the hardest challenges are all to be seen from the first ({@link TrialTab#seen}). */
@Mixin(AdvancementVisibilityEvaluator.class)
public abstract class TrialSeenMixin {
	@ModifyVariable(method = "evaluateVisibility(Lnet/minecraft/advancements/AdvancementNode;Ljava/util/function/Predicate;Lnet/minecraft/server/advancements/AdvancementVisibilityEvaluator$Output;)V",
		at = @At("HEAD"), argsOnly = true)
	private static AdvancementVisibilityEvaluator.Output mistinn$all(final AdvancementVisibilityEvaluator.Output output, final AdvancementNode node,
			final Predicate<AdvancementNode> done) {
		return TrialTab.seen(node.root(), done, output);
	}
}
