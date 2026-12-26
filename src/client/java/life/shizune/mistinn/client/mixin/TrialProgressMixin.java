package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.mistinn.trial.Tally;
import life.shizune.mistinn.trial.Trial;
import life.shizune.mistinn.trial.TrialTab;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * How far the hunter has come with one of the hardest challenges, on its card: the game writes that of an achievement with
 * many marks, and fills the bar with it, but these are counted by the mod ({@link Tally}) and have one mark each.
 */
@Mixin(AdvancementWidget.class)
public abstract class TrialProgressMixin {
	@Shadow
	@Final
	private AdvancementNode advancementNode;
	@Shadow
	@Final
	private Minecraft minecraft;

	/** They ask for more than other achievements do: their cards are wide enough to say it in a few rows. */
	@Unique
	private static final int WIDE = 165;

	/** The challenge this card is of, if it is one. */
	@Unique
	private @Nullable Trial mistinn$trial() {
		String path = this.advancementNode.holder().id().getPath();
		return Trial.of(path.substring(path.lastIndexOf('/') + 1));
	}

	/** And if it is one with something to count. */
	@Unique
	private @Nullable Trial mistinn$counted() {
		Trial trial = this.mistinn$trial();
		return trial == null || trial.goal <= 1 || this.minecraft.player == null ? null : trial;
	}

	@ModifyArg(method = "<init>", index = 1, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/screens/advancements/AdvancementWidget;findOptimalLines(Lnet/minecraft/network/chat/Component;I)Ljava/util/List;"))
	private int mistinn$wide(final int usual) {
		return this.mistinn$trial() != null || TrialTab.root(this.advancementNode) ? Math.max(usual, WIDE) : usual;
	}

	@ModifyReturnValue(method = "getMaxProgressWidth", at = @At("RETURN"))
	private int mistinn$room(final int usual) {
		Trial trial = this.mistinn$counted();
		return trial == null ? usual : this.minecraft.font.width(trial.progress(trial.goal)) + 8;
	}

	@ModifyExpressionValue(method = "extractHover", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/AdvancementProgress;getProgressText()Lnet/minecraft/network/chat/Component;"))
	private @Nullable Component mistinn$count(final @Nullable Component usual) {
		Trial trial = this.mistinn$counted();
		return trial == null ? usual : trial.progress(Tally.of(this.minecraft.player, trial));
	}

	@ModifyExpressionValue(method = "extractHover", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/AdvancementProgress;getPercent()F"))
	private float mistinn$share(final float usual) {
		Trial trial = this.mistinn$counted();
		// met only once it is: the whole of the bar is never the count's to give
		return trial == null || usual >= 1.0F ? usual : Math.min(0.98F, Tally.of(this.minecraft.player, trial) / (float) trial.goal);
	}
}
