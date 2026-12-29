package life.shizune.mistinn.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.anim.Poser;
import life.shizune.mistinn.client.bow.BowLeapClient;
import life.shizune.mistinn.client.bow.BowStepClient;
import life.shizune.mistinn.client.bow.BowVolleyClient;
import life.shizune.mistinn.client.edge.SharpenPose;
import life.shizune.mistinn.client.enemy.ExecutionView;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.client.trap.SetPose;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.stamina.RollService;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Turns a rolling player's whole body: it faces the way it rolls and goes forward over its
 * curled back, staying on the ground through the turn ({@code anim/move/roll}). A weak arm
 * makes the roll lean to that side; with both arms gone it cannot complete the turn and rocks
 * back up off a shoulder. A dive throws the body forward flat onto hands and chest
 * ({@code anim/move/dive}). Also carries the worn mask, backpack and rig to the renderer.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRollMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void mistinn$rollState(final Avatar entity, final AvatarRenderState state, final float partialTicks, final CallbackInfo ci) {
		state.setData(RollClient.KEY, RollClient.sample(entity.getId()));
		state.setData(BowStepClient.KEY, BowStepClient.sample(entity.getId()));
		state.setData(BowVolleyClient.KEY, BowVolleyClient.sample(entity.getId()));
		state.setData(BowLeapClient.KEY, BowLeapClient.sample(entity));
		state.setData(life.shizune.mistinn.client.combat.ParryClient.KEY, life.shizune.mistinn.client.combat.ParryClient.sample(entity.getId()));
		state.setData(life.shizune.mistinn.client.gear.DetectorClient.KEY, life.shizune.mistinn.client.gear.DetectorClient.reach(entity.getId()));
		int mask = entity.getAttachedOrElse(life.shizune.mistinn.registry.MistinnAttachments.WORN_MASK, -1);
		state.setData(life.shizune.mistinn.client.gear.MaskLayer.KEY, mask >= 0 ? mask : null);
		int mouth = entity.getAttachedOrElse(life.shizune.mistinn.registry.MistinnAttachments.WORN_MOUTH, -1);
		state.setData(life.shizune.mistinn.client.gear.MaskLayer.MOUTH_KEY, mouth >= 0 ? mouth : null);
		int pack = entity.getAttachedOrElse(life.shizune.mistinn.registry.MistinnAttachments.WORN_BACKPACK, -1);
		state.setData(life.shizune.mistinn.client.gear.GearLayer.BACKPACK, pack >= 0 ? pack : null);
		int rig = entity.getAttachedOrElse(life.shizune.mistinn.registry.MistinnAttachments.WORN_RIG, -1);
		state.setData(life.shizune.mistinn.client.gear.GearLayer.RIG, rig >= 0 ? rig : null);
		int bugs = entity.getAttachedOrElse(life.shizune.mistinn.registry.MistinnAttachments.WORN_CASE, -1);
		state.setData(life.shizune.mistinn.client.gear.GearLayer.CASE, bugs >= 0 ? bugs : null);
		int necklace = entity.getAttachedOrElse(life.shizune.mistinn.registry.MistinnAttachments.WORN_NECKLACE, -1);
		state.setData(life.shizune.mistinn.client.gear.NecklaceLayer.KEY, necklace >= 0 ? necklace : null);
		// the thirteenth wears the best of everything, and none of it shows: only the twelve, stitched
		if (entity instanceof net.minecraft.world.entity.player.Player wearer && life.shizune.mistinn.path.Thirteenth.stitched(wearer)) {
			state.setData(life.shizune.mistinn.client.gear.MaskLayer.KEY, null);
			state.setData(life.shizune.mistinn.client.gear.MaskLayer.MOUTH_KEY, null);
			state.setData(life.shizune.mistinn.client.gear.GearLayer.BACKPACK, null);
			state.setData(life.shizune.mistinn.client.gear.GearLayer.RIG, null);
			state.setData(life.shizune.mistinn.client.gear.GearLayer.CASE, null);
			state.setData(life.shizune.mistinn.client.gear.NecklaceLayer.KEY, null);
			state.headEquipment = net.minecraft.world.item.ItemStack.EMPTY;
			state.chestEquipment = net.minecraft.world.item.ItemStack.EMPTY;
			state.legsEquipment = net.minecraft.world.item.ItemStack.EMPTY;
			state.feetEquipment = net.minecraft.world.item.ItemStack.EMPTY;
			state.headItem.clear();
			state.wornHeadType = null;
		}
		// the local hunter's death is the scene's to draw, not vanilla's red tilt
		life.shizune.mistinn.client.death.DeathScene.Pose death = entity == net.minecraft.client.Minecraft.getInstance().player ? life.shizune.mistinn.client.death.DeathScene.pose() : null;
		state.setData(life.shizune.mistinn.client.death.DeathScene.KEY, death);
		ExecutionView.Pose execution = ExecutionView.sample(entity, partialTicks);
		state.setData(ExecutionView.KEY, execution);
		// a downed hunter lies on their back: not the swimmer's crawl their low pose would otherwise draw
		life.shizune.mistinn.client.team.DownPose.State down = death == null && execution == null
			? life.shizune.mistinn.client.team.DownPose.sample(entity, partialTicks) : null;
		state.setData(life.shizune.mistinn.client.team.DownPose.KEY, down);
		// their blade held, they stand as the holding has them, squared to the one who holds it
		life.shizune.mistinn.client.path.FlooredPose.Shown bound = death == null && execution == null && entity instanceof net.minecraft.world.entity.player.Player held
			? life.shizune.mistinn.client.path.BoundPose.sample(held, partialTicks) : null;
		state.setData(life.shizune.mistinn.client.path.BoundPose.KEY, bound);
		if (bound != null && down == null) {
			state.bodyRot = life.shizune.mistinn.path.BladeBind.get((net.minecraft.world.entity.player.Player) entity).yaw();
			state.yRot = 0.0F;
			state.xRot = 0.0F;
			state.isCrouching = false;
			state.walkAnimationSpeed = 0.0F;
		}
		if (down != null) {
			state.swimAmount = 0.0F;
			state.isCrouching = false;
			// dragged, they turn to lie head toward the rescuer
			state.bodyRot = life.shizune.mistinn.client.team.DownPose.facing(down, state.bodyRot);
			// put on their back in a fight they lie the way they went over, wherever they look
			life.shizune.mistinn.path.Floored.State floored = entity instanceof net.minecraft.world.entity.player.Player lying
				&& !life.shizune.mistinn.team.DownService.isDown(lying) ? life.shizune.mistinn.path.Floored.get(lying) : null;
			if (floored != null) {
				state.bodyRot = floored.yaw();
				state.yRot = 0.0F;
				state.xRot = 0.0F;
				if (entity == net.minecraft.client.Minecraft.getInstance().player && life.shizune.mistinn.client.path.FlooredView.active()) {
					// through their own eyes the hand lying on their chest would hold what it carries up against the eye
					state.rightHandItemState.clear();
					state.leftHandItemState.clear();
				}
			}
		}
		// a rescuer dragging someone bends into the pull
		boolean dragging = down == null && death == null && execution == null && life.shizune.mistinn.client.team.DragPose.dragging(entity);
		state.setData(life.shizune.mistinn.client.team.DragPose.KEY, dragging ? Boolean.TRUE : null);
		if (dragging) {
			state.isCrouching = true;
		}
		if (death != null || execution != null) {
			state.deathTime = 0.0F;
			state.hasRedOverlay = false;
		}
		state.setData(life.shizune.mistinn.client.view.RunPose.KEY, death == null && execution == null && down == null && !dragging && state.getData(RollClient.KEY) == null
			&& state.getData(life.shizune.mistinn.client.combat.ParryClient.KEY) == null ? life.shizune.mistinn.client.view.RunPose.sample(entity) : null);
		// through their own eyes: nothing worn on the head is drawn, nor what a hand holds up in front of the eye
		boolean own = OwnBody.inWorldPass() && entity == net.minecraft.client.Minecraft.getInstance().player && OwnBody.active();
		state.setData(OwnBody.KEY, own ? Boolean.TRUE : null);
		// a rescuer bringing someone back where they lie kneels at their side (not drawn so through their own eyes)
		life.shizune.mistinn.client.team.AidPose.State aid = down == null && death == null && execution == null && !dragging && !own
			? life.shizune.mistinn.client.team.AidPose.sample(entity, partialTicks) : null;
		state.setData(life.shizune.mistinn.client.team.AidPose.KEY, aid);
		if (aid != null) {
			state.isCrouching = false;
			state.setData(life.shizune.mistinn.client.view.RunPose.KEY, null);
			state.bodyRot = net.minecraft.util.Mth.rotLerp(aid.weight(), state.bodyRot, aid.facing());
		}
		state.setData(OwnBody.HANDS_UP, null);
		float raised = own ? OwnBody.raised(partialTicks) : 0.0F;
		state.setData(OwnBody.RAISED, own ? raised : null);
		if (own && down == null && bound == null) {
			// square to where the hunter looks: left to lag behind their eye, a turned shoulder would come up against it as they look down
			state.bodyRot += state.yRot;
			state.yRot = 0.0F;
		}
		if (own) {
			state.headEquipment = net.minecraft.world.item.ItemStack.EMPTY;
			state.headItem.clear();
			state.heldOnHead.clear();
			state.wornHeadType = null;
			state.setData(life.shizune.mistinn.client.gear.MaskLayer.KEY, null);
			state.setData(life.shizune.mistinn.client.gear.MaskLayer.MOUTH_KEY, null);
			// a map held up is drawn by the game's own hands in front of the eye: those arms are left off the body
			OwnBody.Hands up = OwnBody.handsUp(net.minecraft.client.Minecraft.getInstance().player, partialTicks);
			state.setData(OwnBody.HANDS_UP, up);
			if (up != null) {
				boolean right = state.mainArm == net.minecraft.world.entity.HumanoidArm.RIGHT;
				if (up.main()) {
					(right ? state.rightHandItemState : state.leftHandItemState).clear();
				}
				if (up.off()) {
					(right ? state.leftHandItemState : state.rightHandItemState).clear();
				}
			}
		}
		mistinn$stage(entity, state, partialTicks);
		life.shizune.mistinn.client.gear.GearLayer.moveTail(entity, state, partialTicks);
	}

	/** A body staged by a fight's opening is the clip's alone: nothing of its own moves it, and its hands hold what the clip says. */
	private static void mistinn$stage(final Avatar entity, final AvatarRenderState state, final float partialTicks) {
		life.shizune.mistinn.client.duel.DuelStage.Pose staged = life.shizune.mistinn.client.duel.DuelStage.sample(entity, partialTicks);
		state.setData(life.shizune.mistinn.client.duel.DuelStage.KEY, staged);
		if (staged == null) {
			return;
		}
		state.setData(RollClient.KEY, null);
		state.setData(life.shizune.mistinn.client.combat.ParryClient.KEY, null);
		state.setData(life.shizune.mistinn.client.view.RunPose.KEY, null);
		state.setData(life.shizune.mistinn.client.team.DragPose.KEY, null);
		state.isCrouching = false;
		state.swimAmount = 0.0F;
		state.walkAnimationSpeed = 0.0F;
		state.isUsingItem = false;
		state.isVisuallySwimming = false;
		state.hasRedOverlay = false;
		state.pose = net.minecraft.world.entity.Pose.STANDING;
		state.bodyRot = staged.yaw();
		state.yRot = 0.0F;
		state.xRot = 0.0F;
		state.rightArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
		state.leftArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
		net.minecraft.client.renderer.item.ItemModelResolver items = net.minecraft.client.Minecraft.getInstance().getItemModelResolver();
		if (staged.blade()) {
			items.updateForLiving(state.rightHandItemState, life.shizune.mistinn.client.duel.DuelDraw.weapon(entity),
				net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, entity);
		} else {
			// not yet drawn: it is where it hangs on the body
			state.rightHandItemState.clear();
		}
		if (staged.oil()) {
			life.shizune.mistinn.client.duel.DuelCutscene scene = life.shizune.mistinn.client.duel.DuelCutscene.current();
			net.minecraft.world.item.Item carried = scene == null ? life.shizune.mistinn.registry.MistinnItems.LAMP_OIL
				: net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(scene.script.carry));
			items.updateForLiving(state.leftHandItemState, new net.minecraft.world.item.ItemStack(carried),
				net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_LEFT_HAND, entity);
		} else {
			state.leftHandItemState.clear();
		}
		if (life.shizune.mistinn.client.still.StillActor.is(entity)) {
			life.shizune.mistinn.client.still.StillActor.hold(entity, state, partialTicks);
		}
	}

	/**
	 * The body stands a little behind the eye, so the hunter looks down their own chest and never out of it; while the
	 * arms work in front of the eye it steps up under it.
	 */
	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
	private void mistinn$standBack(final AvatarRenderState state, final PoseStack pose, final float bodyRot, final float entityScale, final CallbackInfo ci) {
		if (Boolean.TRUE.equals(state.getData(OwnBody.KEY)) && state.getData(life.shizune.mistinn.client.team.DownPose.KEY) == null) {
			Float raised = state.getData(OwnBody.RAISED);
			pose.translate(0.0F, 0.0F, OwnBody.back(raised == null ? 0.0F : raised, state.xRot) * entityScale);
		}
		Float run = state.getData(life.shizune.mistinn.client.view.RunPose.KEY);
		if (run != null) {
			// leaning into the run about the feet, and down a little at each footfall
			float[] root = life.shizune.mistinn.client.view.RunPose.root(state, run);
			pose.translate(0.0F, -root[1] * entityScale, 0.0F);
			pose.rotateDegrees(Axis.XP, -root[0]);
		}
	}

	@ModifyVariable(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float mistinn$faceTheRoll(final float bodyRot, final AvatarRenderState state) {
		life.shizune.mistinn.client.duel.DuelStage.Pose staged = state.getData(life.shizune.mistinn.client.duel.DuelStage.KEY);
		if (staged != null) {
			return staged.yaw();
		}
		ExecutionView.Pose execution = state.getData(ExecutionView.KEY);
		if (execution != null) {
			return execution.yaw();
		}
		RollClient.Pose pose = state.getData(RollClient.KEY);
		return pose == null ? bodyRot : pose.yaw();
	}

	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
	private void mistinn$tumble(final AvatarRenderState state, final PoseStack pose, final float bodyRot, final float entityScale, final CallbackInfo ci) {
		life.shizune.mistinn.client.duel.DuelStage.Pose staged = state.getData(life.shizune.mistinn.client.duel.DuelStage.KEY);
		if (staged != null) {
			Poser.root(staged.clip(), staged.p(), pose, 1, entityScale);
			return;
		}
		life.shizune.mistinn.client.death.DeathScene.Pose death = state.getData(life.shizune.mistinn.client.death.DeathScene.KEY);
		ExecutionView.Pose execution = state.getData(ExecutionView.KEY);
		if (execution != null && (death == null || death.seconds() < life.shizune.mistinn.client.death.DeathScene.GONE)) {
			ExecutionView.root(execution, pose, entityScale);
			return;
		}
		if (death != null) {
			mistinn$fall(death, pose);
			return;
		}
		life.shizune.mistinn.client.team.DownPose.State down = state.getData(life.shizune.mistinn.client.team.DownPose.KEY);
		if (down != null) {
			life.shizune.mistinn.client.team.DownPose.root(down, pose, entityScale);
			return;
		}
		life.shizune.mistinn.client.path.FlooredPose.Shown bound = state.getData(life.shizune.mistinn.client.path.BoundPose.KEY);
		if (bound != null) {
			life.shizune.mistinn.client.path.FlooredPose.root(bound, pose, entityScale);
			return;
		}
		life.shizune.mistinn.client.team.AidPose.State aid = state.getData(life.shizune.mistinn.client.team.AidPose.KEY);
		if (aid != null) {
			life.shizune.mistinn.client.team.AidPose.root(aid, pose, entityScale);
			return;
		}
		RollClient.Pose roll = state.getData(RollClient.KEY);
		if (roll == null) {
			pose.translate(0.0F, (SharpenPose.root(state) + SetPose.root(state)) * entityScale, 0.0F);
			BowStepClient.Pose step = state.getData(BowStepClient.KEY);
			if (step != null) {
				float[] root = BowStepClient.root(step, state.bodyRot);
				pose.translate(0.0F, -root[0] * entityScale, 0.0F);
				pose.rotateDegrees(Axis.XP, root[1]);
				pose.rotateDegrees(Axis.ZP, root[2]);
			}
			BowLeapClient.Pose leap = state.getData(BowLeapClient.KEY);
			if (leap != null) {
				float[] root = BowLeapClient.root(leap);
				pose.translate(0.0F, -root[0] * entityScale, 0.0F);
				pose.rotateDegrees(Axis.XP, root[1]);
			}
			BowVolleyClient.Pose volley = state.getData(BowVolleyClient.KEY);
			if (volley != null) {
				pose.rotateDegrees(Axis.XP, BowVolleyClient.lean(volley));
			}
			return;
		}
		float t = roll.t();
		if (roll.kind() == RollService.Kind.SLIDE) {
			Poser.root(Clip.get("move/slide"), t, pose, 1, entityScale);
		} else if (roll.kind() == RollService.Kind.ROLL) {
			boolean armless = roll.leftArm() <= 0.0F && roll.rightArm() <= 0.0F;
			Poser.root(Clip.get(armless ? "move/roll_armless" : "move/roll"), t, pose, 1, entityScale);
			// a weak arm gives way under the turn: the roll leans over to that side
			float lopsided = roll.leftArm() - roll.rightArm();
			if (!armless && lopsided != 0.0F) {
				pose.translate(0.0F, 0.9F * entityScale, 0.0F);
				pose.rotateDegrees(Axis.ZP, -24.0F * lopsided * Mth.sin(t * Mth.PI));
				pose.translate(0.0F, -0.9F * entityScale, 0.0F);
			}
		} else {
			Poser.root(Clip.get("move/dive"), t, pose, 1, entityScale);
		}
	}

	/**
	 * The body in the death scene, from its clip: killed by a creature, it recoils, kneels and
	 * topples onto its side; any other death is a stagger and a fall onto the face. Gone with
	 * the smoke.
	 */
	private static void mistinn$fall(final life.shizune.mistinn.client.death.DeathScene.Pose death, final PoseStack pose) {
		float s = death.seconds();
		if (s >= life.shizune.mistinn.client.death.DeathScene.GONE) {
			pose.scale(0.0F, 0.0F, 0.0F);
			return;
		}
		Poser.root(Clip.get(death.kneel() ? "death/kneel" : "death/collapse"), s / life.shizune.mistinn.client.death.DeathScene.GONE, pose, death.side(), 1.0F);
	}
}
