package life.shizune.mistinn.client.flow;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.anim.DrawPose;
import life.shizune.mistinn.client.anim.Grasp;
import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.duel.DuelDraw;
import life.shizune.mistinn.client.duel.DuelStage;
import life.shizune.mistinn.client.edge.SharpenPose;
import life.shizune.mistinn.client.skytow.SkytowPose;
import life.shizune.mistinn.client.still.StillActor;
import life.shizune.mistinn.gear.Hung;
import life.shizune.mistinn.path.Thirteenth;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.Weapons;
import life.shizune.mistinn.weapon.flow.Scabbards;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 刀鞘: the scabbard a hunter wears, at the hip away from the hand that draws, whatever is in the hand. A long sword anywhere in the hotbar is in it
 * until it is drawn.
 */
public final class ScabbardLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public static final RenderStateDataKey<ScabbardShape.Worn> KEY = RenderStateDataKey.create(() -> "mistinn:scabbard");

	public ScabbardLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	/** The scabbard this body wears in this frame, or null. The state must have the rest of the body in it already. */
	public static ScabbardShape.@Nullable Worn worn(final LivingEntity entity, final AvatarRenderState state, final Hung hung) {
		DuelStage.Pose staged = state.getData(DuelStage.KEY);
		int metal = entity.getAttachedOrElse(MistinnAttachments.WORN_SCABBARD, -1);
		// a body that is nobody's has a scabbard of the sword's own, unless it has been given another
		boolean wears = entity instanceof Player || metal >= 0;
		ItemStack sword = staged != null ? DuelDraw.weapon(entity) : wears ? hung.at(Hung.Place.SCABBARD) : entity.getMainHandItem();
		Weapons.Profile profile = Weapons.profile(sword);
		WeaponMaterial blade = profile != null && profile.style() == WeaponStyle.DRAW ? profile.material() : null;
		WeaponMaterial scabbard = entity instanceof Player hunter ? Scabbards.metal(hunter, blade) : metal >= 0 ? WeaponMaterial.values()[metal] : blade;
		if (scabbard == null || entity instanceof Player hunter && Thirteenth.stitched(hunter)) {
			return null;
		}
		boolean held = !wears || hung.holds(Hung.Place.SCABBARD);
		boolean home = (staged != null ? !staged.blade() : !held || home(state)) && !SharpenPose.has(state, sword);
		float sway = Mth.sin(state.walkAnimationPos * 0.6662F - 0.5F) * Math.min(1.0F, state.walkAnimationSpeed);
		StillActor.Acting acting = state.getData(StillActor.KEY);
		if (acting != null) {
			float[] turned = StillActor.scabbard(acting);
			return new ScabbardShape.Worn(scabbard, home ? blade : null, turned[0], 0.0F, turned[1]);
		}
		Blow blow = Blow.of(state);
		float ready = !held ? 0.0F : blow != null ? blow.scabbard() : DrawPose.scabbard(state);
		return new ScabbardShape.Worn(scabbard, home ? blade : null, ready, staged != null ? 0.0F : sway * (1.0F - ready), blow == null ? DrawPose.across(state) : 0.0F);
	}

	/** Whether the hand that should hold a weapon has not got it out yet, or has put it away for other work. */
	public static boolean home(final AvatarRenderState state) {
		HeavyClient.Pose pose = state.getData(HeavyClient.KEY);
		return pose != null && FlowClient.sheathed(pose.flow()) || DrawPose.reaching(state) || Grasp.stowed(state)
			|| state.getData(SkytowPose.KEY) != null && (state.mainArm == HumanoidArm.RIGHT ? state.rightHandItemState : state.leftHandItemState).isEmpty();
	}

	@Override
	public void submit(final PoseStack pose, final SubmitNodeCollector collector, final int light, final AvatarRenderState state, final float yRot, final float xRot) {
		ScabbardShape.Worn worn = state.getData(KEY);
		if (worn == null || state.isInvisible) {
			return;
		}
		pose.pushPose();
		this.getParentModel().body.translateAndRotate(pose);
		ScabbardShape.submit(pose, collector, light, worn, state.mainArm == HumanoidArm.RIGHT ? 1 : -1, state.isCrouching);
		pose.popPose();
	}
}
