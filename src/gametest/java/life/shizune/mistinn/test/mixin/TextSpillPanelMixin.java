package life.shizune.mistinn.test.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import life.shizune.mistinn.test.TextSpill;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every plain panel drawn on the screen, for the words it hides. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class TextSpillPanelMixin {
	@Shadow
	@Final
	private Matrix3x2fStack pose;

	@Inject(method = "innerFill", at = @At("HEAD"))
	private void mistinn$covered(final RenderPipeline pipeline, final TextureSetup textures, final int x0, final int y0, final int x1, final int y1,
		final int color, final Integer second, final CallbackInfo ci) {
		if (TextSpill.LANGUAGE != null) {
			TextSpill.covered(this.pose, x0, y0, x1, y1, color);
		}
	}
}
