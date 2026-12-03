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
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/**
 * 燈背蟾的模型: a wide flat body low on the ground, a broad head with two bulging eyes on top, short front legs, thick
 * folded hind legs on broad feet, and on its back a stalk that bends forward over its head and hangs the glowing sac. The
 * boxes between the GENERATED markers come from the lantern toad's model spec together with its 64x64 texture layout; do
 * not edit them by hand.
 * <p>
 * It goes in short hops, its hind legs kicking out behind; the lantern sways on its stalk as it goes and, standing, drifts
 * a little in the air. Now and then its throat swells.
 */
public class LanternToadModel extends EntityModel<LivingEntityRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("lantern_toad"), "main");

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart lantern;
	private final ModelPart frontRight;
	private final ModelPart frontLeft;
	private final ModelPart hindRight;
	private final ModelPart hindLeft;

	public LanternToadModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.lantern = this.body.getChild("lantern");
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
			// torso
			.texOffs(0, 0).addBox(-4.5F, -3.0F, -3.0F, 9.0F, 4.0F, 8.0F),
			PartPose.offsetAndRotation(0.0F, 21.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(17, 13).addBox(-4.0F, -1.0F, -5.0F, 8.0F, 3.0F, 5.0F)
			// jaw
			.texOffs(35, 23).addBox(-3.5F, 2.0F, -4.0F, 7.0F, 1.0F, 4.0F)
			// eye_right
			.texOffs(18, 30).addBox(-3.5F, -3.0F, -3.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.02F))
			// eye_left
			.texOffs(27, 30).addBox(1.5F, -3.0F, -3.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, -1.0F, -3.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("lantern", CubeListBuilder.create()
			// stalk
			.texOffs(30, 23).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F)
			// crook
			.texOffs(36, 30).addBox(-0.5F, -5.0F, -3.5F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.06F))
			// pod
			.texOffs(17, 23).addBox(-1.5F, -4.0F, -5.0F, 3.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, -3.0F, 2.5F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
			// arm_fr
			.texOffs(0, 30).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F),
			PartPose.offsetAndRotation(-5.0F, 21.0F, -2.5F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
			// arm_fl
			.texOffs(9, 30).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F),
			PartPose.offsetAndRotation(5.0F, 21.0F, -2.5F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_hind_right", CubeListBuilder.create()
			// thigh_hr
			.texOffs(35, 0).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 4.0F, 5.0F)
			// foot_hr
			.texOffs(44, 13).addBox(-2.0F, 2.0F, -4.0F, 3.0F, 1.0F, 5.0F),
			PartPose.offsetAndRotation(-5.5F, 21.0F, 3.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_hind_left", CubeListBuilder.create()
			// thigh_hl
			.texOffs(0, 13).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 4.0F, 5.0F)
			// foot_hl
			.texOffs(0, 23).addBox(-1.0F, 2.0F, -4.0F, 3.0F, 1.0F, 5.0F),
			PartPose.offsetAndRotation(5.5F, 21.0F, 3.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final LivingEntityRenderState state) {
		super.setupAnim(state);
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.5F);
		// a hop each half step: up and down, the hind legs kicking out behind
		float hop = Math.abs(Mth.sin(state.walkAnimationPos * 0.6F)) * speed;
		this.body.y -= hop * 2.5F;
		this.body.xRot -= hop * 0.15F;
		this.hindRight.xRot += hop * 0.9F;
		this.hindLeft.xRot += hop * 0.9F;
		this.hindRight.y -= hop * 1.5F;
		this.hindLeft.y -= hop * 1.5F;
		this.frontRight.xRot -= hop * 0.5F;
		this.frontLeft.xRot -= hop * 0.5F;
		this.frontRight.y -= hop * 1.5F;
		this.frontLeft.y -= hop * 1.5F;
		this.head.yRot += state.yRot * Mth.DEG_TO_RAD * 0.4F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.3F;
		// the lantern drifts on its stalk, and swings behind a hop
		this.lantern.xRot += Mth.sin(state.ageInTicks * 0.07F) * 0.05F + hop * 0.25F;
		this.lantern.zRot += Mth.sin(state.ageInTicks * 0.05F + 1.3F) * 0.06F;
		// now and then the throat swells
		float swell = Math.max(0.0F, Mth.sin(state.ageInTicks * 0.11F) - 0.85F) * 6.0F;
		this.head.yScale = 1.0F + swell * 0.12F;
	}
}
