package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.body.MudLayer;
import life.shizune.mistinn.enemy.Mud;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Carries the mud on a player to the renderer. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarMudMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void mistinn$mud(final Avatar entity, final AvatarRenderState state, final float partialTicks, final CallbackInfo ci) {
		state.setData(MudLayer.KEY, entity instanceof Player player && Mud.left(player) > 0L ? Boolean.TRUE : null);
	}
}
