package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.anim.AirPose;
import life.shizune.mistinn.client.anim.AsleepPose;
import life.shizune.mistinn.client.anim.Astride;
import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.anim.Carry;
import life.shizune.mistinn.client.anim.DigPose;
import life.shizune.mistinn.client.anim.DrawPose;
import life.shizune.mistinn.client.anim.Grasp;
import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.anim.MealPose;
import life.shizune.mistinn.client.anim.Reins;
import life.shizune.mistinn.client.anim.WoundPose;
import life.shizune.mistinn.client.duel.DuelStage;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses a hunter through a blow, light ({@code anim/swing/*}) or heavy ({@code anim/heavy/*}). */
@Mixin(HumanoidModel.class)
public abstract class HumanoidHeavyMixin {
	/** Before the run's, which takes the arm over as it comes in. */
	@Inject(method = "setupAnim", at = @At("TAIL"), order = 890)
	private void mistinn$carry(final HumanoidRenderState state, final CallbackInfo ci) {
		AirPose.limbs(state, (HumanoidModel<?>) (Object) this);
		Reins.limbs(state, (HumanoidModel<?>) (Object) this);
		Astride.limbs(state, (HumanoidModel<?>) (Object) this);
		Carry.limbs(state, (HumanoidModel<?>) (Object) this);
		WoundPose.limbs(state, (HumanoidModel<?>) (Object) this);
		MealPose.limbs(state, (HumanoidModel<?>) (Object) this);
		DigPose.limbs(state, (HumanoidModel<?>) (Object) this);
		if (state instanceof AvatarRenderState) {
			AsleepPose.limbs(state, (HumanoidModel<?>) (Object) this);
		}
	}

	/** Over the walk and the run, which it comes back to. */
	@Inject(method = "setupAnim", at = @At("TAIL"), order = 920)
	private void mistinn$take(final HumanoidRenderState state, final CallbackInfo ci) {
		DrawPose.limbs(state, (HumanoidModel<?>) (Object) this);
	}

	/** Hands on a ladder or on oars; a blow struck from there has its arm. */
	@Inject(method = "setupAnim", at = @At("TAIL"), order = 930)
	private void mistinn$grasp(final HumanoidRenderState state, final CallbackInfo ci) {
		Grasp.limbs(state, (HumanoidModel<?>) (Object) this);
	}

	/** After the run's pumping arms and before the lantern's, so a lantern is still held up through a light swing. */
	@Inject(method = "setupAnim", at = @At("TAIL"), order = 940)
	private void mistinn$swing(final HumanoidRenderState state, final CallbackInfo ci) {
		if (state.getData(HeavyClient.KEY) == null && state.getData(DuelStage.KEY) == null) {
			this.mistinn$pose(state);
		}
	}

	/** A heavy blow has both arms, lantern or not. */
	@Inject(method = "setupAnim", at = @At("TAIL"))
	private void mistinn$heavy(final HumanoidRenderState state, final CallbackInfo ci) {
		if (state.getData(HeavyClient.KEY) != null && state.getData(DuelStage.KEY) == null) {
			this.mistinn$pose(state);
		}
	}

	/** The draw of a fight's opening, over the pose the opening has the body in. */
	@Inject(method = "setupAnim", at = @At("TAIL"), order = 1100)
	private void mistinn$draw(final HumanoidRenderState state, final CallbackInfo ci) {
		if (state.getData(DuelStage.KEY) != null) {
			this.mistinn$pose(state);
		}
	}

	@org.spongepowered.asm.mixin.Unique
	private void mistinn$pose(final HumanoidRenderState state) {
		Blow blow = Blow.of(state);
		if (blow != null) {
			blow.limbs(state, (HumanoidModel<?>) (Object) this);
		}
	}
}
