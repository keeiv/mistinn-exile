package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.bow.BowVolleyClient;
import life.shizune.mistinn.weapon.bow.BowDraw;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The other hand is on the string of a hunting bow, so what it holds is out of sight, as with the game's own bow. */
@Mixin(FirstPersonHandsAndItems.class)
public abstract class BowHandsMixin {
	@Inject(method = "evaluateWhichHandsToRender", at = @At("HEAD"), cancellable = true)
	private static void mistinn$onTheString(final LocalPlayer player, final CallbackInfoReturnable<FirstPersonHandsAndItemsRenderState.HandRenderSelection> cir) {
		if (BowDraw.drawing(player) || BowVolleyClient.sample(player.getId()) != null) {
			cir.setReturnValue(FirstPersonHandsAndItemsRenderState.HandRenderSelection.RENDER_MAIN_HAND_ONLY);
		}
	}
}
