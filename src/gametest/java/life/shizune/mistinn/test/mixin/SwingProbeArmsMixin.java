package life.shizune.mistinn.test.mixin;

import life.shizune.mistinn.client.view.OwnArms;
import life.shizune.mistinn.test.SwingProbe;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.InteractionHand;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reads what the own body's arms reached for, and how the main arm ended up turned, for {@link SwingProbe}. */
@Mixin(OwnArms.class)
public abstract class SwingProbeArmsMixin {
	@Inject(method = "begin", at = @At("HEAD"))
	private static void mistinn$handPass(final CallbackInfo ci) {
		SwingProbe.handPasses++;
	}

	@Inject(method = "hold", at = @At("HEAD"))
	private static void mistinn$atWork(final InteractionHand hand, final OwnArms.Hold hold, final CallbackInfo ci) {
		SwingProbe.holds++;
	}

	@Inject(method = "pose", at = @At("HEAD"))
	private static void mistinn$found(final PlayerModel model, final AvatarRenderState state, final float raised, final CallbackInfo ci) {
		OwnArms.Hold hold = OwnArmsAccessor.mistinn$hold()[0];
		SwingProbe.poses++;
		SwingProbe.attack = state.swingAnimation;
		SwingProbe.held = hold != null;
		SwingProbe.target = hold == null || hold.item() == null ? null : new Matrix4f(hold.item());
	}

	@Inject(method = "pose", at = @At("RETURN"))
	private static void mistinn$turned(final PlayerModel model, final AvatarRenderState state, final float raised, final CallbackInfo ci) {
		ModelPart arm = model.getArm(state.mainArm);
		SwingProbe.armX = (float) Math.toDegrees(arm.xRot);
		SwingProbe.armY = (float) Math.toDegrees(arm.yRot);
		SwingProbe.armZ = (float) Math.toDegrees(arm.zRot);
		SwingProbe.armVisible = arm.visible;
	}
}
