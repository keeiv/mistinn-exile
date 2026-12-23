package life.shizune.mistinn.client.faction;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.Map;
import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.anim.Carry;
import life.shizune.mistinn.client.anim.SwingChain;
import life.shizune.mistinn.client.team.AidPose;
import life.shizune.mistinn.faction.FactionFighter;
import life.shizune.mistinn.faction.FactionLook;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Draws the bandits and the station's patrol in the player model ({@link MilitiaRenderer} draws the militia as villagers), wide or slim armed as their
 * skins were painted, the bow drawn or the gun brought up to aim. A blade or a hammer they carry and swing as a hunter does.
 */
public class FactionRenderer extends HumanoidMobRenderer<FactionFighter, AvatarRenderState, PlayerModel> {
	private static final Map<FactionLook, PlayerSkin> SKINS = new EnumMap<>(FactionLook.class);
	private final PlayerModel wide;
	private final PlayerModel slim;

	public FactionRenderer(final EntityRendererProvider.Context context) {
		super(context, new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
		this.wide = this.model;
		this.slim = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
	}

	public static void register() {
		net.minecraft.client.renderer.entity.EntityRenderers.register(MistinnEntities.BANDIT, FactionRenderer::new);
		ModelLayerRegistry.registerModelLayer(MilitiaRenderer.LAYER, MilitiaRenderer::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(MistinnEntities.MILITIA, MilitiaRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(MistinnEntities.STATION_PATROL, FactionRenderer::new);
	}

	@Override
	public AvatarRenderState createRenderState() {
		return new State();
	}

	private static FactionLook look(final AvatarRenderState state) {
		return state instanceof State fighter ? fighter.look : FactionLook.BANDIT_1;
	}

	@Override
	public void extractRenderState(final FactionFighter entity, final AvatarRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		if (state instanceof State fighter) {
			fighter.look = entity.look();
		}
		AidPose.State aid = AidPose.sample(entity, partialTicks);
		state.setData(AidPose.KEY, aid);
		if (aid != null) {
			// on their knees over a hunter, with both hands free for it
			state.bodyRot = Mth.rotLerp(aid.weight(), state.bodyRot, aid.facing());
			state.rightHandItemState.clear();
			state.leftHandItemState.clear();
		}
		Blow blow = aid == null && !entity.aiming() ? SwingChain.sample(entity, partialTicks) : null;
		state.setData(Blow.KEY, blow);
		state.setData(Carry.KEY, entity.aiming() ? null : Carry.sample(entity, state));
		if (blow != null) {
			float hips = blow.hips(state);
			state.bodyRot += hips;
			state.yRot -= hips;
		}
		state.skin = skin(entity.look());
		state.showHat = true;
		state.showJacket = true;
		state.showLeftPants = true;
		state.showRightPants = true;
		state.showLeftSleeve = true;
		state.showRightSleeve = true;
	}

	@Override
	protected void setupRotations(final AvatarRenderState state, final PoseStack pose, final float bodyRot, final float entityScale) {
		super.setupRotations(state, pose, bodyRot, entityScale);
		AidPose.State aid = state.getData(AidPose.KEY);
		if (aid != null) {
			AidPose.root(aid, pose, entityScale);
		}
		Blow blow = Blow.of(state);
		if (blow != null) {
			blow.root(state, pose, entityScale);
		}
	}

	@Override
	protected HumanoidModel.ArmPose getArmPose(final FactionFighter entity, final HumanoidArm arm) {
		if (entity.aiming()) {
			return entity.look().arms == FactionLook.Arms.BOW ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.CROSSBOW_HOLD;
		}
		return super.getArmPose(entity, arm);
	}

	/** This one's skin, as the player model reads it. */
	public static PlayerSkin skin(final FactionLook look) {
		return SKINS.computeIfAbsent(look, l -> PlayerSkin.insecure(new ClientAsset.ResourceTexture(l.texture(), l.texture()), null, null,
			l.slim ? PlayerModelType.SLIM : PlayerModelType.WIDE));
	}

	@Override
	public void submit(final AvatarRenderState state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		this.model = look(state).slim ? this.slim : this.wide;
		super.submit(state, poseStack, collector, camera);
	}

	@Override
	public Identifier getTextureLocation(final AvatarRenderState state) {
		return look(state).texture();
	}

	/** The player model's state, and whose skin it wears. */
	public static final class State extends AvatarRenderState {
		public FactionLook look = FactionLook.BANDIT_1;
	}
}
