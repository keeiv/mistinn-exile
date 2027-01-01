package life.shizune.mistinn.test.mixin;

import life.shizune.mistinn.test.Costs;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Times each creature's tick on the client for {@link Costs}. */
@Mixin(ClientLevel.class)
public abstract class ClientCostMixin {
	@Unique
	private long mistinn$began;

	@Inject(method = "tickNonPassenger", at = @At("HEAD"))
	private void mistinn$begins(final Entity entity, final CallbackInfo ci) {
		this.mistinn$began = System.nanoTime();
	}

	@Inject(method = "tickNonPassenger", at = @At("RETURN"))
	private void mistinn$ends(final Entity entity, final CallbackInfo ci) {
		Costs.add(entity.getType(), Costs.Part.CLIENT, System.nanoTime() - this.mistinn$began);
	}
}
