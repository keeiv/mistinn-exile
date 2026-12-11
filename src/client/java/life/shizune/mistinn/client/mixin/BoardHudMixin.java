package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.board.BoardView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** At a game on the board nothing of the game's usual is drawn over it: the board draws its own. */
@Mixin(Hud.class)
public abstract class BoardHudMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void mistinn$theBoardDrawsItsOwn(final GuiGraphicsExtractor g, final DeltaTracker deltaTracker, final CallbackInfo ci) {
		if (BoardView.active()) {
			ci.cancel();
		}
	}
}
