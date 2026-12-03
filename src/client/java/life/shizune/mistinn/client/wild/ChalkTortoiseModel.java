package life.shizune.mistinn.client.wild;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * 堊背龜的模型: a domed shell over a flat belly plate, on it a leaning pillar of chalk in three weathered steps, a blunt
 * beaked head on a thick neck, four stumpy legs, a short tail. The boxes between the GENERATED markers come from the chalk
 * tortoise's model spec together with its 128x64 texture layout; do not edit them by hand.
 * <p>
 * It plods with its legs in diagonal pairs, its head nodding with each step. Drawn in, its shell sinks onto the ground,
 * its legs shrink up under the shell and its head and tail pull in.
 */
public class ChalkTortoiseModel extends EntityModel<ChalkTortoiseRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("chalk_tortoise"), "main");

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart frontRight;
	private final ModelPart frontLeft;
	private final ModelPart hindRight;
	private final ModelPart hindLeft;

	public ChalkTortoiseModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.tail = this.body.getChild("tail");
		this.frontRight = root.getChild("leg_front_right");
		this.frontLeft = root.getChild("leg_front_left");
		this.hindRight = root.getChild("leg_hind_right");
		this.hindLeft = root.getChild("leg_hind_left");
	}

	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// plastron
			.texOffs(49, 0).addBox(-5.0F, 0.0F, -6.0F, 10.0F, 2.0F, 12.0F)
			// shell
			.texOffs(0, 0).addBox(-5.5F, -4.0F, -6.5F, 11.0F, 4.0F, 13.0F)
			// dome
			.texOffs(0, 18).addBox(-4.5F, -6.0F, -5.5F, 9.0F, 2.0F, 11.0F),
			PartPose.offsetAndRotation(0.0F, 19.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("pillar", CubeListBuilder.create()
			// pillar_base
			.texOffs(41, 18).addBox(-2.5F, -4.25F, -2.5F, 5.0F, 5.0F, 5.0F)
			// pillar_mid
			.texOffs(62, 18).addBox(-1.5F, -9.0F, -1.5F, 3.0F, 5.0F, 3.0F)
			// pillar_tip
			.texOffs(50, 32).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 3.0F, 2.0F),
			PartPose.offsetAndRotation(0.5F, -6.0F, 2.0F, 0.1047F, 0.0F, 0.0873F));
		body.addOrReplaceChild("head", CubeListBuilder.create()
			// neck
			.texOffs(26, 32).addBox(-1.5F, -1.25F, -3.0F, 3.0F, 3.0F, 3.0F)
			// skull
			.texOffs(75, 18).addBox(-2.0F, -2.0F, -6.0F, 4.0F, 3.0F, 4.0F)
			// beak
			.texOffs(59, 32).addBox(-1.5F, -1.0F, -7.0F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
			// tail_core
			.texOffs(39, 32).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, 6.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
			// leg_fr
			.texOffs(92, 18).addBox(-2.0F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F),
			PartPose.offsetAndRotation(-4.0F, 20.0F, -4.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
			// leg_fl
			.texOffs(105, 18).addBox(-1.0F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F),
			PartPose.offsetAndRotation(4.0F, 20.0F, -4.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_hind_right", CubeListBuilder.create()
			// leg_hr
			.texOffs(0, 32).addBox(-2.0F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F),
			PartPose.offsetAndRotation(-4.0F, 20.0F, 4.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_hind_left", CubeListBuilder.create()
			// leg_hl
			.texOffs(13, 32).addBox(-1.0F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F),
			PartPose.offsetAndRotation(4.0F, 20.0F, 4.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 128, 64);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final ChalkTortoiseRenderState state) {
		super.setupAnim(state);
		float tuck = state.tuck;
		float out = 1.0F - tuck;
		float pos = state.walkAnimationPos * 0.6F;
		float speed = Math.min(1.0F, state.walkAnimationSpeed) * out;
		float step = Mth.cos(pos) * 0.6F * speed;
		this.frontRight.xRot += step;
		this.hindLeft.xRot += step;
		this.frontLeft.xRot -= step;
		this.hindRight.xRot -= step;
		// the shell rocks a little from side to side as it plods
		this.body.zRot += Mth.sin(pos) * 0.04F * speed;
		this.head.xRot += Mth.sin(pos * 2.0F) * 0.08F * speed + state.xRot * Mth.DEG_TO_RAD * 0.4F * out;
		this.head.yRot += state.yRot * Mth.DEG_TO_RAD * 0.5F * out;
		// drawn in: the shell sinks onto the ground, the legs shrink up under it, the head and tail pull in
		this.body.y += tuck * 3.0F;
		for (ModelPart leg : new ModelPart[] {this.frontRight, this.frontLeft, this.hindRight, this.hindLeft}) {
			leg.yScale = 1.0F - tuck * 0.8F;
			leg.y += tuck * 3.0F;
		}
		this.head.z += tuck * 4.0F;
		this.head.y += tuck * 1.0F;
		this.tail.z -= tuck * 2.5F;
	}
}
