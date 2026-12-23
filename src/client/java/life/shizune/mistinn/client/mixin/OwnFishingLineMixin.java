package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.client.view.OwnStance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The hunter's own line runs from the end of the rod their body holds, not from where the game would have drawn one. */
@Mixin(FishingHookRenderer.class)
public abstract class OwnFishingLineMixin {
	@Inject(method = "getPlayerHandPos", at = @At("HEAD"), cancellable = true)
	private void mistinn$fromTheRod(final Player owner, final float swing, final float partialTicks, final CallbackInfoReturnable<Vec3> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (owner != mc.player || !OwnBody.active()) {
			return;
		}
		Vector3f tip = OwnStance.rodTip(FishingHookRenderer.getHoldingArm(owner));
		if (tip != null) {
			mc.gameRenderer.mainCamera().rotation().transform(tip);
			cir.setReturnValue(owner.getEyePosition(partialTicks).add(tip.x, tip.y, tip.z));
		}
	}
}
