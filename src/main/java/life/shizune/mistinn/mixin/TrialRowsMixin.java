package life.shizune.mistinn.mixin;

import life.shizune.mistinn.trial.TrialTab;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.TreeNodePosition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game puts an achievement's children in whatever order they come out of a set; the hardest challenges have rows of their own ({@link TrialTab#place}). */
@Mixin(TreeNodePosition.class)
public abstract class TrialRowsMixin {
	@Inject(method = "run", at = @At("RETURN"))
	private static void mistinn$rows(final AdvancementNode root, final CallbackInfo ci) {
		TrialTab.place(root);
	}
}
