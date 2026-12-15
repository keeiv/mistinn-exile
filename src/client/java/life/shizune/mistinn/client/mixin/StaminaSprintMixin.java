package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.medical.TreatmentClient;
import life.shizune.mistinn.stamina.StaminaService;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A hunter with no stamina left cannot keep sprinting, nor one in the middle of a treatment
 * (sprinting is decided on the client).
 */
@Mixin(LocalPlayer.class)
public abstract class StaminaSprintMixin {
	@Shadow
	protected int sprintTriggerTime;

	/**
	 * At the board a place goes at its own pace. Walking after the pointer stops and starts often, and two quick
	 * starts there are not the double tap that would sprint.
	 */
	@Inject(method = "aiStep", at = @At("HEAD"))
	private void mistinn$boardPace(final CallbackInfo ci) {
		if (life.shizune.mistinn.client.board.BoardView.active()) {
			this.sprintTriggerTime = 0;
			LocalPlayer self = (LocalPlayer) (Object) this;
			if (self.isSprinting()) {
				self.setSprinting(false);
			}
		}
	}

	@Inject(method = "aiStep", at = @At("TAIL"))
	private void mistinn$spent(final CallbackInfo ci) {
		LocalPlayer self = (LocalPlayer) (Object) this;
		boolean legLost = life.shizune.mistinn.body.LostLimbs.legs(self) > 0;
		if (StaminaService.applies(self) && self.isSprinting() && (StaminaService.get(self) <= 0.0F || TreatmentClient.busy() || legLost)) {
			self.setSprinting(false);
		}
	}
}
