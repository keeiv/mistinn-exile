package life.shizune.mistinn.client.mixin;

import net.minecraft.client.gui.contextualbar.ContextualBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The experience level above the hotbar is set in the base game's bright green. It takes the pale verdigris of the
 * station's experience gauge instead, keeping the black outline that lets it read on any ground.
 */
@Mixin(ContextualBar.class)
public interface ExperienceLevelLookMixin {
	// the four calls before it draw the black outline; the fifth draws the number itself
	@ModifyArg(method = "extractExperienceLevel", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V",
		ordinal = 4), index = 4)
	private static int mistinn$verdigrisLevel(final int colour) {
		// pale verdigris, the light of the gauge's fill
		return 0xFFA6D9BE;
	}
}
