package life.shizune.mistinn.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.client.anim.AsleepPose;
import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.anim.Carry;
import life.shizune.mistinn.client.anim.DigPose;
import life.shizune.mistinn.client.anim.DrawPose;
import life.shizune.mistinn.client.anim.Lying;
import life.shizune.mistinn.client.anim.MealPose;
import life.shizune.mistinn.client.anim.WeaponSwings;
import life.shizune.mistinn.client.keeper.SnufferModel;
import life.shizune.mistinn.client.keeper.SnufferRenderState;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Turns a swung weapon in the hand, seen from outside: a spear is levelled along the arm as it
 * is driven out, a hammer laid flat for its sweep. The turn is about the middle of the fist
 * ({@link WeaponSwings#turnInHand}), so the hand stays closed on the handle. The keeper's pole turns with its move instead.
 */
@Mixin(ItemInHandLayer.class)
public abstract class ThirdPersonItemSwingMixin {
	@Inject(
		method = "submitArmWithItem",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;"
			+ "Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V")
	)
	private void mistinn$tiltWeapon(
		final ArmedEntityRenderState state,
		final ItemStackRenderState item,
		final ItemStack itemStack,
		final HumanoidArm arm,
		final PoseStack poseStack,
		final SubmitNodeCollector submitNodeCollector,
		final int lightCoords,
		final CallbackInfo ci
	) {
		if (state instanceof SnufferRenderState keeper && arm == keeper.mainArm) {
			// the keeper's move owns its pole, whatever swing runs underneath; with no move it is carried upright
			WeaponSwings.turnInHand(poseStack, SnufferModel.pole(keeper));
			return;
		}
		if (state instanceof life.shizune.mistinn.client.path.ApostleRenderState apostle && arm == apostle.mainArm) {
			// 3412's move (or stance) owns how the weapon sits in the hand: turned, levelled, spun
			if (apostle.posed || apostle.getData(life.shizune.mistinn.client.duel.DuelStage.KEY) != null) {
				WeaponSwings.turnInHand(poseStack, apostle.arm("item_x"), apostle.arm("item_roll"));
				WeaponSwings.within(poseStack, life.shizune.mistinn.client.flow.ScabbardShape.fit(item), apostle.sheath[life.shizune.mistinn.client.path.ApostleRenderState.WITHIN]);
			}
			return;
		}
		if (!(state instanceof HumanoidRenderState body)) {
			return;
		}
		life.shizune.mistinn.client.still.StillActor.Acting acting = body.getData(life.shizune.mistinn.client.still.StillActor.KEY);
		if (acting != null) {
			life.shizune.mistinn.client.still.StillActor.inHand(poseStack, acting);
			return;
		}
		Blow blow = Blow.of(body);
		if (blow != null) {
			if (blow.side() > 0 == (arm == HumanoidArm.RIGHT)) {
				blow.item(body, poseStack);
			}
			return;
		}
		if (arm == body.mainArm && DrawPose.item(body, poseStack)) {
			return;
		}
		Quaternionf meal = MealPose.grip(body, arm);
		if (meal != null) {
			WeaponSwings.turnInHand(poseStack, meal);
			return;
		}
		if (AsleepPose.of(body)) {
			WeaponSwings.turnInHand(poseStack, AsleepPose.grip());
			return;
		}
		Quaternionf dig = DigPose.grip(body, arm);
		if (dig != null) {
			WeaponSwings.turnInHand(poseStack, dig);
			return;
		}
		boolean struck = state.currentSwing != null && state.swingAnimation > 0.0F && state.currentSwing.hand().asArm(state.mainArm) == arm;
		if (arm == body.mainArm && !struck && ((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> model) {
			WeaponSwings.turnInHand(poseStack, Lying.grip(body, model, itemStack, Carry.grip(body)));
			return;
		}
		if (body.getData(Carry.KEY) != null && arm == body.mainArm) {
			WeaponSwings.turnInHand(poseStack, Carry.grip(body));
			return;
		}
		if (!struck) {
			return;
		}
		WeaponStyle style = WeaponStyle.of(itemStack);
		if (style != null) {
			WeaponSwings.thirdPersonItem(style, WeaponSwings.progress(state.swingAnimation), body, poseStack, arm == HumanoidArm.RIGHT ? 1 : -1);
		}
	}
}
