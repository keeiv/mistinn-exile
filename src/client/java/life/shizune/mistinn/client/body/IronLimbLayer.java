package life.shizune.mistinn.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyPart;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;

/**
 * 義肢: the iron arm or leg over the stump of a lost one, in every view of any hunter who wears one. It is a player's
 * own model a little larger with only the iron limbs showing, so it takes every pose the hunter's body takes.
 */
public final class IronLimbLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public static final ModelLayerLocation WIDE = new ModelLayerLocation(Mistinn.id("iron_limb"), "main");
	public static final ModelLayerLocation SLIM = new ModelLayerLocation(Mistinn.id("iron_limb"), "slim");
	/** Which limbs of the player being drawn are iron; absent for none. */
	public static final RenderStateDataKey<Integer> KEY = RenderStateDataKey.create(() -> "mistinn:iron_limbs");
	private static final Identifier WIDE_TEXTURE = Mistinn.id("textures/entity/gear/iron_limb.png");
	private static final Identifier SLIM_TEXTURE = Mistinn.id("textures/entity/gear/iron_limb_slim.png");
	/** Clear of a skin's sleeves and trousers, and inside any armour. */
	private static final CubeDeformation FIT = new CubeDeformation(0.35F);

	private final Limbs wide;
	private final Limbs slim;

	public IronLimbLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent, final EntityRendererProvider.Context context) {
		super(parent);
		this.wide = new Limbs(context.bakeLayer(WIDE), false);
		this.slim = new Limbs(context.bakeLayer(SLIM), true);
	}

	public static LayerDefinition wide() {
		return LayerDefinition.create(PlayerModel.createMesh(FIT, false), 64, 64);
	}

	public static LayerDefinition slim() {
		return LayerDefinition.create(PlayerModel.createMesh(FIT, true), 64, 64);
	}

	@Override
	public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int light, final AvatarRenderState state, final float yRot, final float xRot) {
		if (state.getData(KEY) == null || state.isInvisible) {
			return;
		}
		boolean thin = state.skin.model() == PlayerModelType.SLIM;
		coloredCutoutModelCopyLayerRender(thin ? this.slim : this.wide, thin ? SLIM_TEXTURE : WIDE_TEXTURE, poseStack, collector, light, state, -1, 1);
	}

	/** A player's body with nothing of it showing but the limbs that are iron. */
	private static final class Limbs extends PlayerModel {
		Limbs(final ModelPart root, final boolean slim) {
			super(root, slim);
		}

		@Override
		public void setupAnim(final AvatarRenderState state) {
			super.setupAnim(state);
			Integer iron = state.getData(KEY);
			this.head.visible = false;
			this.body.visible = false;
			this.leftSleeve.visible = false;
			this.rightSleeve.visible = false;
			this.leftPants.visible = false;
			this.rightPants.visible = false;
			// an arm the game draws elsewhere, holding up a map, stays off here too
			this.leftArm.visible &= LostLimbsView.lost(iron, BodyPart.LEFT_ARM);
			this.rightArm.visible &= LostLimbsView.lost(iron, BodyPart.RIGHT_ARM);
			this.leftLeg.visible = LostLimbsView.lost(iron, BodyPart.LEFT_LEG);
			this.rightLeg.visible = LostLimbsView.lost(iron, BodyPart.RIGHT_LEG);
		}
	}
}
