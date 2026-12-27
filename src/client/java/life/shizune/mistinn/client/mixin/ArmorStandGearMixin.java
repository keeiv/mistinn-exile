package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.gear.StandGearLayer;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Carries what hangs on an armour stand to its renderer. */
@Mixin(ArmorStandRenderer.class)
public abstract class ArmorStandGearMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ArmorStand;Lnet/minecraft/client/renderer/entity/state/ArmorStandRenderState;F)V", at = @At("TAIL"))
	private void mistinn$gear(final ArmorStand entity, final ArmorStandRenderState state, final float partialTicks, final CallbackInfo ci) {
		StandGearLayer.see(entity, state);
	}
}
