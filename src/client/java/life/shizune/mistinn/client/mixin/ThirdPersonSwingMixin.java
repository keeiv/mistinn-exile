package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.anim.DigPose;
import life.shizune.mistinn.client.anim.WeaponSwings;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity.SwingDescription;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drives humanoid models through each weapon branch's swing, seen from outside. Vanilla's
 * attack animation is skipped for these weapons rather than drawn over, so its own arm swing
 * and torso wobble do not leak into the pose.
 */
@Mixin(HumanoidModel.class)
public abstract class ThirdPersonSwingMixin {
	@Inject(method = "setupAttackAnimation", at = @At("HEAD"), cancellable = true)
	private void mistinn$swing(final HumanoidRenderState state, final CallbackInfo ci) {
		if (Blow.of(state) != null || state.getData(DigPose.KEY) != null) {
			// a hunter's blow has the whole body, last of all (HumanoidHeavyMixin), and so has their work with a tool
			ci.cancel();
			return;
		}
		SwingDescription swing = state.currentSwing;
		if (swing == null || state.swingAnimation <= 0.0F) {
			return;
		}
		ItemStack stack = swing.hand() == InteractionHand.MAIN_HAND ? state.getMainHandItemStack() : (state.mainArm == HumanoidArm.RIGHT ? state.leftHandItemStack : state.rightHandItemStack);
		WeaponStyle style = WeaponStyle.of(stack);
		if (style == null) {
			return;
		}
		HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
		HumanoidArm arm = swing.hand().asArm(state.mainArm);
		WeaponSwings.thirdPerson(style, WeaponSwings.progress(state.swingAnimation), state, model, arm == HumanoidArm.RIGHT ? 1 : -1);
		ci.cancel();
	}
}
