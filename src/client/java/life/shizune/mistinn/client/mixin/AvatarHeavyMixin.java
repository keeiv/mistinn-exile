package life.shizune.mistinn.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.client.anim.AirPose;
import life.shizune.mistinn.client.anim.AsleepPose;
import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.anim.Carry;
import life.shizune.mistinn.client.anim.DigPose;
import life.shizune.mistinn.client.anim.Grasp;
import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.anim.MealPose;
import life.shizune.mistinn.client.anim.Reins;
import life.shizune.mistinn.client.anim.SwingChain;
import life.shizune.mistinn.client.anim.WoundPose;
import life.shizune.mistinn.client.duel.DuelDraw;
import life.shizune.mistinn.client.duel.DuelStage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Carries a hunter's blow, a light swing or a heavy one (the charge stance or the strike), to the renderer, turns them on
 * their feet with it, and carries their weight over the feet that stand.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarHeavyMixin {
	/** After everything else that says which way the body faces and what it is busy with. */
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"), order = 1500)
	private void mistinn$heavyState(final Avatar entity, final AvatarRenderState state, final float partialTicks, final CallbackInfo ci) {
		state.setData(HeavyClient.KEY, HeavyClient.sample(entity, partialTicks));
		state.setData(Blow.KEY, SwingChain.sample(entity, partialTicks));
		state.setData(DuelDraw.KEY, DuelDraw.sample(entity, state.getData(DuelStage.KEY)));
		state.setData(Grasp.KEY, state.getData(DuelStage.KEY) != null ? null : Grasp.sample(entity, state, partialTicks));
		state.setData(Carry.KEY, Carry.sample(entity, state));
		state.setData(Reins.KEY, Reins.sample(entity, state, partialTicks));
		state.setData(AirPose.KEY, state.getData(DuelStage.KEY) != null ? null : AirPose.sample(entity, state));
		state.setData(MealPose.KEY, MealPose.sample(entity, state));
		state.setData(DigPose.KEY, DigPose.sample(entity, state));
		AsleepPose.putAway(state);
		state.setData(WoundPose.KEY, WoundPose.sample(entity, state));
		if (Grasp.stowed(state) && Grasp.puts(entity)) {
			(state.mainArm == HumanoidArm.RIGHT ? state.rightHandItemState : state.leftHandItemState).clear();
		}
		Minecraft mc = Minecraft.getInstance();
		// the picture through their own eyes is made from a state of this body too: there the weapon is in hand at once
		if (Carry.reaching(state) && !(entity == mc.player && mc.options.getCameraType().isFirstPerson())) {
			(state.mainArm == HumanoidArm.RIGHT ? state.rightHandItemState : state.leftHandItemState).clear();
		}
		Blow blow = Blow.of(state);
		if (blow != null) {
			// a blow is turned from the hips: the whole body goes round on its feet, the head kept on what it looks at
			float hips = blow.hips(state);
			state.bodyRot += hips;
			state.yRot -= hips;
		}
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
	private void mistinn$overTheFeet(final AvatarRenderState state, final PoseStack pose, final float bodyRot, final float entityScale, final CallbackInfo ci) {
		Blow blow = Blow.of(state);
		if (blow != null) {
			blow.root(state, pose, entityScale);
		}
		WoundPose.State wounds = state.getData(WoundPose.KEY);
		if (wounds != null) {
			float[] root = WoundPose.root(state, wounds);
			pose.translate(0.0F, -root[1] * entityScale, 0.0F);
			pose.rotateDegrees(Axis.ZP, root[0]);
		}
	}
}
