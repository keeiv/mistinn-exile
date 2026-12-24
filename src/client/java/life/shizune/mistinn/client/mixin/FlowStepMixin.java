package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.flow.FlowClient;
import life.shizune.mistinn.client.flow.FlowInput;
import life.shizune.mistinn.weapon.flow.Flow;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The long sword's moves have the hunter's feet: they walk little and do not jump in one, and crouch pressed among them lowers no one. */
@Mixin(KeyboardInput.class)
public abstract class FlowStepMixin extends ClientInput {
	@Inject(method = "tick", at = @At("TAIL"))
	private void mistinn$footwork(final CallbackInfo ci) {
		Flow flow = FlowClient.own();
		boolean waits = flow != null && flow.move.sheathes();
		boolean held = waits || FlowClient.holds();
		Input keys = this.keyPresses;
		if (held) {
			this.moveVector = this.moveVector.scale(waits ? 0.35F : 0.15F);
		}
		if (held || FlowInput.takesCrouch()) {
			this.keyPresses = new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump() && !held, false, keys.sprint() && !held);
		}
	}
}
