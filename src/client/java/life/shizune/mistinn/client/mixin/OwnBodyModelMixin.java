package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.client.body.LostLimbsView;
import life.shizune.mistinn.client.view.OwnArms;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.client.view.OwnNear;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In the hunter's own view their head is not drawn, and their arms reach up to the work in front of the eye
 * ({@link OwnArms}); an arm the game draws there itself, holding up a map, is left off. Any player's lost limbs
 * are left off in every view.
 */
@Mixin(PlayerModel.class)
public abstract class OwnBodyModelMixin {
	/** A slim arm's held thing is half a pixel over: half of the arm's own pixels, however small it is drawn. */
	@ModifyExpressionValue(method = "translateToHand(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/world/entity/HumanoidArm;"
		+ "Lcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At(value = "CONSTANT", args = "floatValue=0.5F"))
	private float mistinn$slim(final float half, @Local(argsOnly = true) final HumanoidArm arm) {
		return half * ((PlayerModel) (Object) this).getArm(arm).xScale;
	}

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void mistinn$ownBody(final AvatarRenderState state, final CallbackInfo ci) {
		PlayerModel model = (PlayerModel) (Object) this;
		boolean own = Boolean.TRUE.equals(state.getData(OwnBody.KEY));
		model.head.visible = !own;
		model.hat.visible = !own && state.showHat;
		Integer lost = state.getData(LostLimbsView.KEY);
		model.leftLeg.visible = !LostLimbsView.lost(lost, BodyPart.LEFT_LEG);
		model.rightLeg.visible = !LostLimbsView.lost(lost, BodyPart.RIGHT_LEG);
		model.leftPants.visible = model.leftLeg.visible && state.showLeftPants;
		model.rightPants.visible = model.rightLeg.visible && state.showRightPants;
		if (state.isSpectator) {
			return;
		}
		OwnBody.Hands up = own ? state.getData(OwnBody.HANDS_UP) : null;
		boolean right = state.mainArm == HumanoidArm.RIGHT;
		boolean mainUp = up != null && up.main();
		boolean offUp = up != null && up.off();
		model.rightArm.visible = !(right ? mainUp : offUp) && !LostLimbsView.lost(lost, BodyPart.RIGHT_ARM);
		model.leftArm.visible = !(right ? offUp : mainUp) && !LostLimbsView.lost(lost, BodyPart.LEFT_ARM);
		model.rightSleeve.visible = model.rightArm.visible && state.showRightSleeve;
		model.leftSleeve.visible = model.leftArm.visible && state.showLeftSleeve;
		Float raised = state.getData(OwnBody.RAISED);
		if (own && !(mainUp && offUp) && raised != null) {
			OwnArms.pose(model, state, raised);
			OwnNear.draw(model, state);
		}
	}
}
