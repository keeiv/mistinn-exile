package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.edge.EdgeBars;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Wherever the game draws how worn a thing is, a weapon's edge is drawn on top of it ({@link EdgeBars}). */
@Mixin(GuiGraphicsExtractor.class)
public abstract class EdgeBarMixin {
	@Inject(method = "itemBar", at = @At("TAIL"))
	private void mistinn$edge(final ItemStack itemStack, final int x, final int y, final CallbackInfo ci) {
		EdgeBars.slot((GuiGraphicsExtractor) (Object) this, itemStack, x, y);
	}
}
