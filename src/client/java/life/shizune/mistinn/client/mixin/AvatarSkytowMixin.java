package life.shizune.mistinn.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.client.skytow.SkytowPose;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Carries a hunter's line to the renderer, and tips the body into the pull ({@link SkytowPose}). Applied after the other
 * body mixins, so a roll, a death or a staged scene already set on the state keeps the body.
 */
@Mixin(value = AvatarRenderer.class, priority = 1500)
public abstract class AvatarSkytowMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void mistinn$skytowState(final Avatar entity, final AvatarRenderState state, final float partialTicks, final CallbackInfo ci) {
		// a roll, a death or a staged scene has the body; the line waits its turn
		boolean taken = state.getData(life.shizune.mistinn.client.move.RollClient.KEY) != null
			|| state.getData(life.shizune.mistinn.client.enemy.ExecutionView.KEY) != null
			|| state.getData(life.shizune.mistinn.client.team.DownPose.KEY) != null
			|| state.getData(life.shizune.mistinn.client.duel.DuelStage.KEY) != null;
		state.setData(SkytowPose.KEY, taken ? null : SkytowPose.sample(entity, partialTicks));
		if (state.getData(SkytowPose.KEY) != null) {
			state.setData(life.shizune.mistinn.client.view.RunPose.KEY, null);
		}
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
	private void mistinn$skytowLean(final AvatarRenderState state, final PoseStack pose, final float bodyRot, final float entityScale, final CallbackInfo ci) {
		SkytowPose.State line = state.getData(SkytowPose.KEY);
		if (line != null) {
			SkytowPose.root(line, pose, entityScale);
		}
	}
}
