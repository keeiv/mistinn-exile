package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.body.IronLimbs;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.client.body.IronLimbLayer;
import life.shizune.mistinn.client.body.LostLimbsView;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Carries a player's missing limbs, and their iron ones, to the renderer. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarLostLimbsMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void mistinn$lostLimbs(final Avatar entity, final AvatarRenderState state, final float partialTicks, final CallbackInfo ci) {
		int missing = entity instanceof Player player ? LostLimbs.missing(player) : 0;
		state.setData(LostLimbsView.KEY, missing == 0 ? null : missing);
		if (life.shizune.mistinn.client.still.StillActor.is(entity)) {
			state.setData(LostLimbsView.KEY, life.shizune.mistinn.client.still.StillActor.gone());
			state.setData(life.shizune.mistinn.client.still.StillActor.KEY, life.shizune.mistinn.client.still.StillActor.acting(partialTicks));
		} else {
			state.setData(life.shizune.mistinn.client.still.StillActor.KEY, null);
		}
		int iron = entity instanceof Player player ? IronLimbs.mask(player) : 0;
		state.setData(IronLimbLayer.KEY, iron == 0 ? null : iron);
	}
}
