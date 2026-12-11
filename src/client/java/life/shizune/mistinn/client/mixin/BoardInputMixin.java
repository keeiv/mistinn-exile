package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.board.BoardHand;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** At a game on the board the hunter's place walks where the pointer sent it, not where the keys say. */
@Mixin(KeyboardInput.class)
public abstract class BoardInputMixin extends ClientInput {
	@Inject(method = "tick", at = @At("TAIL"))
	private void mistinn$walkToThePointer(final CallbackInfo ci) {
		float[] steer = BoardHand.steer();
		if (steer != null) {
			this.keyPresses = new Input(steer[1] > 0.0F, false, steer[0] > 0.0F, steer[0] < 0.0F, false, false, false);
			this.moveVector = new Vec2(steer[0], steer[1]);
		}
	}
}
