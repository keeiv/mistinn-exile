package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.mistinn.client.letter.SeventhTitle;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The name of the hardest challenges' tab, over the window and by the cursor: {@link SeventhTitle}. */
@Mixin(AdvancementTab.class)
public abstract class TrialTabNameMixin {
	@ModifyReturnValue(method = "getTitle", at = @At("RETURN"))
	private Component mistinn$seventh(final Component title) {
		return SeventhTitle.in(title);
	}
}
