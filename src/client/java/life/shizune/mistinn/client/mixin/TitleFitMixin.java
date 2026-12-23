package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import life.shizune.mistinn.client.TitleFit;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The game draws a title four times the size of its letters and the line under it twice, however long they are: one too long for the screen is drawn smaller. */
@Mixin(Hud.class)
public abstract class TitleFitMixin {
	@Shadow
	private @Nullable Component title;
	@Shadow
	private @Nullable Component subtitle;

	@WrapOperation(method = "extractTitle", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;scale(FF)Lorg/joml/Matrix3x2f;", ordinal = 0))
	private Matrix3x2f mistinn$title(final Matrix3x2fStack pose, final float x, final float y, final Operation<Matrix3x2f> original,
		@Local(argsOnly = true) final GuiGraphicsExtractor graphics) {
		float fit = TitleFit.scale(this.title, x, graphics.guiWidth());
		return original.call(pose, fit, fit);
	}

	@WrapOperation(method = "extractTitle", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;scale(FF)Lorg/joml/Matrix3x2f;", ordinal = 1))
	private Matrix3x2f mistinn$subtitle(final Matrix3x2fStack pose, final float x, final float y, final Operation<Matrix3x2f> original,
		@Local(argsOnly = true) final GuiGraphicsExtractor graphics) {
		float fit = TitleFit.scale(this.subtitle, x, graphics.guiWidth());
		return original.call(pose, fit, fit);
	}
}
