package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.still.StillClient;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the scene has the hunter's legs, they go where it takes them. */
@Mixin(value = KeyboardInput.class, priority = 1100)
public abstract class StillWalkMixin extends ClientInput {
	@Inject(method = "tick", at = @At("TAIL"))
	private void mistinn$walked(final CallbackInfo ci) {
		float pace = StillClient.walks();
		if (pace >= 0.0F) {
			this.keyPresses = Input.EMPTY;
			this.moveVector = new Vec2(0.0F, pace);
		}
	}
}
