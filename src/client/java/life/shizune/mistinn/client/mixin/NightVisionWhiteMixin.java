package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.gear.NightVisionClient;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Through the night-vision goggles a creature in sight is drawn white: its body in its texture's white twin, unlit, and
 * none of its layers (armour, what it holds, its glowing eyes) over it. One behind a wall stays hidden by the wall.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class NightVisionWhiteMixin<T extends LivingEntity, S extends LivingEntityRenderState> {
	@Shadow
	public abstract Identifier getTextureLocation(S state);

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
	private void mistinn$white(final T entity, final S state, final float partialTicks, final CallbackInfo ci) {
		state.setData(NightVisionClient.WHITE, NightVisionClient.whitens(entity));
	}

	@Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
	private void mistinn$whiteBody(final S state, final boolean bodyVisible, final boolean translucent, final boolean glowing,
		final CallbackInfoReturnable<RenderType> cir) {
		if (bodyVisible && Boolean.TRUE.equals(state.getData(NightVisionClient.WHITE))) {
			cir.setReturnValue(NightVisionClient.whiteType(this.getTextureLocation(state)));
		}
	}

	@Inject(method = "shouldRenderLayers", at = @At("HEAD"), cancellable = true)
	private void mistinn$noLayers(final S state, final CallbackInfoReturnable<Boolean> cir) {
		if (Boolean.TRUE.equals(state.getData(NightVisionClient.WHITE))) {
			cir.setReturnValue(false);
		}
	}
}
