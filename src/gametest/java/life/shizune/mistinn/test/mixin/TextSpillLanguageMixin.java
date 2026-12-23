package life.shizune.mistinn.test.mixin;

import life.shizune.mistinn.test.TextSpill;
import net.minecraft.client.resources.language.LanguageManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Keeps the game in the language words are being looked at in, whichever one a test asks for. */
@Mixin(LanguageManager.class)
public abstract class TextSpillLanguageMixin {
	@ModifyVariable(method = "<init>", at = @At("CTOR_HEAD"), argsOnly = true)
	private String mistinn$made(final String asked) {
		return TextSpill.LANGUAGE == null ? asked : TextSpill.LANGUAGE;
	}

	@ModifyVariable(method = "setSelected", at = @At("HEAD"), argsOnly = true)
	private String mistinn$chosen(final String asked) {
		return TextSpill.LANGUAGE == null ? asked : TextSpill.LANGUAGE;
	}
}
