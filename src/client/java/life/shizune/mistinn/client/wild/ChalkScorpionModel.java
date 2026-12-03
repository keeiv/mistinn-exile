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
 * 堊蠍的模型: a broad flat body of two plates, a low head with a row of eyes, two heavy pincers held forward, three pairs
 * of jointed legs, and a tail of three segments curled up over the back to a swollen sting. The boxes between the
 * GENERATED markers come from the chalk scorpion's model spec together with its 128x64 texture layout; do not edit them
 * by hand.
 * <p>
 * It walks on alternating triplets of legs, its pincers working a little. On a wall it waits with its legs spread flat;
 * as the grit runs before it lets go, its tail draws back and its pincers open. A pincer blow snaps both pincers in, the
 * sting whips the tail over the back.
 */
public class ChalkScorpionModel extends EntityModel<ChalkScorpionRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("chalk_scorpion"), "main");

	private final ModelPart body;
	private final ModelPart clawRight;
	private final ModelPart clawLeft;
	private final ModelPart tail;
	private final ModelPart tailMid;
	private final ModelPart tailEnd;
	private final ModelPart[] right;
	private final ModelPart[] left;

	public ChalkScorpionModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.clawRight = this.body.getChild("claw_right");
		this.clawLeft = this.body.getChild("claw_left");
		this.tail = this.body.getChild("tail");
		this.tailMid = this.tail.getChild("tail_mid");
		this.tailEnd = this.tailMid.getChild("tail_end");
		this.right = new ModelPart[] {root.getChild("leg_right_1"), root.getChild("leg_right_2"), root.getChild("leg_right_3")};
		this.left = new ModelPart[] {root.getChild("leg_left_1"), root.getChild("leg_left_2"), root.getChild("leg_left_3")};
	}

	/** The scorpion's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// carapace
			.texOffs(0, 0).addBox(-4.0F, -2.0F, -6.0F, 8.0F, 3.0F, 8.0F)
			// abdomen
			.texOffs(33, 0).addBox(-3.5F, -1.75F, 2.0F, 7.0F, 3.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, 21.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("head", CubeListBuilder.create()
			// head_plate
			.texOffs(24, 12).addBox(-3.0F, -1.5F, -3.0F, 6.0F, 2.0F, 3.0F)
			// eyes
			.texOffs(95, 12).addBox(-1.5F, -2.25F, -2.75F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("claw_right", CubeListBuilder.create()
			// arm_r
			.texOffs(43, 12).addBox(-2.0F, -1.25F, -2.0F, 2.0F, 2.0F, 3.0F)
			// pincer_r
			.texOffs(60, 0).addBox(-3.5F, -1.75F, -7.0F, 4.0F, 3.0F, 5.0F),
			PartPose.offsetAndRotation(-4.0F, 0.0F, -7.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("claw_left", CubeListBuilder.create()
			// arm_l
			.texOffs(54, 12).addBox(0.0F, -1.25F, -2.0F, 2.0F, 2.0F, 3.0F)
			// pincer_l
			.texOffs(79, 0).addBox(-0.5F, -1.75F, -7.0F, 4.0F, 3.0F, 5.0F),
			PartPose.offsetAndRotation(4.0F, 0.0F, -7.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
			// tail_1
			.texOffs(0, 12).addBox(-1.5F, -2.0F, 0.0F, 3.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, -1.0F, 8.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tailMid = tail.addOrReplaceChild("tail_mid", CubeListBuilder.create()
			// tail_2
			.texOffs(113, 0).addBox(-1.5F, -3.0F, -1.0F, 3.0F, 4.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, -3.0F, 2.0F, 0.0F, 0.0F, 0.0F));
		tailMid.addOrReplaceChild("tail_end", CubeListBuilder.create()
			// tail_3
			.texOffs(98, 0).addBox(-1.5F, -2.0F, -3.0F, 3.0F, 3.0F, 4.0F)
			// sting
			.texOffs(13, 12).addBox(-1.0F, -0.5F, -5.75F, 2.0F, 3.0F, 3.0F)
			// barb
			.texOffs(106, 12).addBox(-0.5F, 2.0F, -6.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, -4.0F, -1.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_right_1", CubeListBuilder.create()
			// thigh_r1
			.texOffs(13, 19).addBox(-4.0F, -1.0F, -0.5F, 4.0F, 1.0F, 1.0F)
			// shin_r1
			.texOffs(65, 12).addBox(-4.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
			PartPose.offsetAndRotation(-4.0F, 21.0F, -3.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_left_1", CubeListBuilder.create()
			// thigh_l1
			.texOffs(24, 19).addBox(0.0F, -1.0F, -0.5F, 4.0F, 1.0F, 1.0F)
			// shin_l1
			.texOffs(70, 12).addBox(3.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
			PartPose.offsetAndRotation(4.0F, 21.0F, -3.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_right_2", CubeListBuilder.create()
			// thigh_r2
			.texOffs(111, 12).addBox(-4.75F, -1.0F, -0.5F, 5.0F, 1.0F, 1.0F)
			// shin_r2
			.texOffs(75, 12).addBox(-4.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
			PartPose.offsetAndRotation(-4.0F, 21.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_left_2", CubeListBuilder.create()
			// thigh_l2
			.texOffs(0, 19).addBox(-0.25F, -1.0F, -0.5F, 5.0F, 1.0F, 1.0F)
			// shin_l2
			.texOffs(80, 12).addBox(3.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
			PartPose.offsetAndRotation(4.0F, 21.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_right_3", CubeListBuilder.create()
			// thigh_r3
			.texOffs(35, 19).addBox(-4.0F, -1.0F, -0.5F, 4.0F, 1.0F, 1.0F)
			// shin_r3
			.texOffs(85, 12).addBox(-4.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
			PartPose.offsetAndRotation(-4.0F, 21.0F, 3.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_left_3", CubeListBuilder.create()
			// thigh_l3
			.texOffs(46, 19).addBox(0.0F, -1.0F, -0.5F, 4.0F, 1.0F, 1.0F)
			// shin_l3
			.texOffs(90, 12).addBox(3.0F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F),
			PartPose.offsetAndRotation(4.0F, 21.0F, 3.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 128, 64);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final ChalkScorpionRenderState state) {
		super.setupAnim(state);
		float speed = state.climbing ? 0.8F : Math.min(1.0F, state.walkAnimationSpeed * 1.5F);
		float phase = state.climbing ? state.ageInTicks * 0.9F : state.walkAnimationPos * 0.9F;
		for (int i = 0; i < 3; i++) {
			// triplets: front and back of one side step with the middle of the other
			float swing = Mth.sin(phase + (i % 2 == 0 ? 0.0F : Mth.PI)) * speed;
			float lift = Math.max(0.0F, Mth.cos(phase + (i % 2 == 0 ? 0.0F : Mth.PI))) * speed;
			this.right[i].yRot += swing * 0.45F;
			this.right[i].zRot += lift * 0.5F;
			this.left[i].yRot += swing * 0.45F;
			this.left[i].zRot -= Math.max(0.0F, -Mth.cos(phase + (i % 2 == 0 ? 0.0F : Mth.PI))) * speed * 0.5F;
		}
		if (state.clinging && !state.climbing) {
			// pressed flat to the chalk
			for (int i = 0; i < 3; i++) {
				this.right[i].zRot -= 0.15F;
				this.left[i].zRot += 0.15F;
			}
		}
		float idle = Mth.sin(state.ageInTicks * 0.08F);
		this.tail.xRot += idle * 0.03F;
		this.tailEnd.xRot += idle * 0.05F;
		this.clawRight.yRot += 0.06F * Mth.sin(state.ageInTicks * 0.11F) * (1.0F - speed);
		this.clawLeft.yRot -= 0.06F * Mth.sin(state.ageInTicks * 0.11F + 1.0F) * (1.0F - speed);
		// the grit running: the tail draws back, the pincers open wide
		float warned = state.warned;
		this.tail.xRot -= warned * 0.25F;
		this.tailEnd.xRot -= warned * 0.3F;
		this.clawRight.yRot -= warned * 0.45F;
		this.clawLeft.yRot += warned * 0.45F;
		// a pincer blow: both snap in toward the middle
		float pinch = Mth.sin(state.pinch * Mth.PI);
		this.clawRight.yRot += pinch * 0.55F;
		this.clawLeft.yRot -= pinch * 0.55F;
		this.clawRight.xRot -= pinch * 0.2F;
		this.clawLeft.xRot -= pinch * 0.2F;
		// the sting: the whole tail whips over the back
		float sting = Mth.sin(state.sting * Mth.PI);
		this.tail.xRot += sting * 0.35F;
		this.tailMid.xRot += sting * 0.45F;
		this.tailEnd.xRot += sting * 0.7F;
		this.body.xRot -= sting * 0.06F;
	}
}
