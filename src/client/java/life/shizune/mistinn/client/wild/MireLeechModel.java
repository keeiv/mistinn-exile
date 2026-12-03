package life.shizune.mistinn.client.wild;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * 沼蛭的模型: a fat leech of three ridged rings, a round sucking mouth at the front and a blunt tail. The boxes between
 * the GENERATED markers come from the mire leech's model spec together with its 64x32 texture layout; do not edit them by
 * hand.
 * <p>
 * It goes through the mud in a wave from mouth to tail, side to side; lying still it barely breathes. Fastened on a
 * leg it swells and slackens slowly as it drinks, its mouth pressed in.
 */
public class MireLeechModel extends EntityModel<MireLeechRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("mire_leech"), "main");

	private final ModelPart front;
	private final ModelPart middle;
	private final ModelPart back;
	private final ModelPart tail;

	public MireLeechModel(final ModelPart root) {
		super(root);
		this.front = root.getChild("front");
		this.middle = root.getChild("middle");
		this.back = this.middle.getChild("back");
		this.tail = this.back.getChild("tail");
	}

	/** The leech's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("front", CubeListBuilder.create()
			// mouth
			.texOffs(13, 8).addBox(-1.5F, -1.75F, -5.0F, 3.0F, 3.0F, 1.0F)
			// neck
			.texOffs(49, 0).addBox(-1.5F, -1.0F, -4.0F, 3.0F, 2.0F, 3.0F)
			// ring_front
			.texOffs(19, 0).addBox(-2.0F, -1.75F, -1.0F, 4.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, 23.0F, -3.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition middle = root.addOrReplaceChild("middle", CubeListBuilder.create()
			// ring_middle
			.texOffs(0, 0).addBox(-2.5F, -2.0F, -1.0F, 5.0F, 3.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, 23.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition back = middle.addOrReplaceChild("back", CubeListBuilder.create()
			// ring_back
			.texOffs(34, 0).addBox(-2.0F, -1.75F, 0.0F, 4.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, 0.0F, 0.0F, 0.0F));
		back.addOrReplaceChild("tail", CubeListBuilder.create()
			// tail_tip
			.texOffs(0, 8).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 2.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 3.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 32);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final MireLeechRenderState state) {
		super.setupAnim(state);
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 2.0F);
		if (state.holding) {
			// it drinks: the body swells and slackens, the mouth pressed in
			float drink = Mth.sin(state.ageInTicks * 0.15F);
			float swell = 1.0F + 0.08F * drink;
			this.middle.xScale = swell;
			this.middle.yScale = swell;
			this.back.xScale = 1.0F + 0.05F * Mth.sin(state.ageInTicks * 0.15F - 0.8F);
			this.front.xRot = 0.15F;
			this.tail.yRot = 0.2F * Mth.sin(state.ageInTicks * 0.05F);
			return;
		}
		// a wave from mouth to tail, side to side, quick when it goes and slow when it lies still
		float pace = state.sunk ? 0.03F : 0.1F + 0.5F * speed;
		float wave = state.sunk ? 0.04F : 0.12F + 0.25F * speed;
		float t = speed > 0.05F ? state.walkAnimationPos * 1.2F : state.ageInTicks * pace;
		this.front.yRot = wave * Mth.sin(t);
		this.middle.yRot = wave * 0.5F * Mth.sin(t - 1.0F);
		this.back.yRot = wave * Mth.sin(t - 2.0F);
		this.tail.yRot = wave * 1.4F * Mth.sin(t - 3.0F);
		// the rings bunch and stretch as it goes
		float bunch = 1.0F + 0.06F * speed * Mth.sin(t * 2.0F);
		this.middle.zScale = bunch;
		this.middle.yScale = 1.0F + 0.03F * Mth.sin(state.ageInTicks * 0.06F);
	}
}
