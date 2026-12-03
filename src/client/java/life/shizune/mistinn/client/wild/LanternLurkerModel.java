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
 * 燈誘鯢的模型: a long flat body, a wide frog-mouthed head over a hinged lower jaw, four short splayed legs on broad
 * hands, a tail flattened into a blade, and from the top of the head a stalk that bends forward and hangs a glowing pod
 * before the mouth. The boxes between the GENERATED markers come from the lantern lurker's model spec together with its
 * 128x64 texture layout; do not edit them by hand.
 * <p>
 * It crawls with its body swinging side to side and the tail sweeping the other way. The lure drifts a little, as a
 * lantern would, and goes dead still as the jaw drops open when prey comes close.
 */
public class LanternLurkerModel extends EntityModel<LanternLurkerRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("lantern_lurker"), "main");

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart lure;
	private final ModelPart tail;
	private final ModelPart tailTip;
	private final ModelPart frontRight;
	private final ModelPart frontLeft;
	private final ModelPart hindRight;
	private final ModelPart hindLeft;

	public LanternLurkerModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.lure = this.head.getChild("lure");
		this.tail = this.body.getChild("tail");
		this.tailTip = this.tail.getChild("tail_tip");
		this.frontRight = root.getChild("leg_front_right");
		this.frontLeft = root.getChild("leg_front_left");
		this.hindRight = root.getChild("leg_hind_right");
		this.hindLeft = root.getChild("leg_hind_left");
	}

	/** The lurker's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// torso
			.texOffs(0, 0).addBox(-6.0F, -2.0F, -6.0F, 12.0F, 4.0F, 12.0F),
			PartPose.offsetAndRotation(0.0F, 21.0F, 2.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(49, 0).addBox(-7.0F, -2.0F, -9.0F, 14.0F, 3.0F, 9.0F)
			// eye_right
			.texOffs(100, 28).addBox(-5.0F, -3.0F, -6.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.02F))
			// eye_left
			.texOffs(109, 28).addBox(3.0F, -3.0F, -6.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
			// lower_jaw
			.texOffs(0, 17).addBox(-6.5F, 0.0F, -7.5F, 13.0F, 2.0F, 8.0F),
			PartPose.offsetAndRotation(0.0F, 1.0F, -1.0F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("lure", CubeListBuilder.create()
			// stalk
			.texOffs(32, 28).addBox(-0.5F, -5.0F, -1.0F, 1.0F, 5.0F, 1.0F)
			// crook
			.texOffs(89, 28).addBox(-0.5F, -5.0F, -5.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.06F))
			// pod
			.texOffs(19, 28).addBox(-1.5F, -4.0F, -7.0F, 3.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, -2.0F, -4.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
			// tail_base
			.texOffs(43, 17).addBox(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 0.0F, 0.0F, 0.0F));
		tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
			// tail_blade
			.texOffs(96, 0).addBox(-1.0F, -2.0F, 0.0F, 2.0F, 4.0F, 7.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 6.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_front_right", CubeListBuilder.create()
			// arm_fr
			.texOffs(37, 28).addBox(-3.0F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F)
			// hand_fr
			.texOffs(66, 17).addBox(-5.0F, 1.0F, -2.5F, 4.0F, 1.0F, 5.0F),
			PartPose.offsetAndRotation(-6.0F, 22.0F, -2.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_front_left", CubeListBuilder.create()
			// arm_fl
			.texOffs(50, 28).addBox(0.0F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F)
			// hand_fl
			.texOffs(85, 17).addBox(1.0F, 1.0F, -2.5F, 4.0F, 1.0F, 5.0F),
			PartPose.offsetAndRotation(6.0F, 22.0F, -2.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_hind_right", CubeListBuilder.create()
			// arm_hr
			.texOffs(63, 28).addBox(-3.0F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F)
			// hand_hr
			.texOffs(104, 17).addBox(-5.0F, 1.0F, -2.5F, 4.0F, 1.0F, 5.0F),
			PartPose.offsetAndRotation(-6.0F, 22.0F, 6.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_hind_left", CubeListBuilder.create()
			// arm_hl
			.texOffs(76, 28).addBox(0.0F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F)
			// hand_hl
			.texOffs(0, 28).addBox(1.0F, 1.0F, -2.5F, 4.0F, 1.0F, 5.0F),
			PartPose.offsetAndRotation(6.0F, 22.0F, 6.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 128, 64);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final LanternLurkerRenderState state) {
		super.setupAnim(state);
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.5F);
		float stride = Mth.sin(state.walkAnimationPos * 0.5F) * speed;
		// the body snakes while it crawls, the tail sweeping against it
		this.body.yRot += stride * 0.18F;
		this.tail.yRot -= stride * 0.45F;
		this.tailTip.yRot -= stride * 0.6F + Mth.sin(state.ageInTicks * 0.06F) * 0.08F;
		// diagonal pairs reach forward together, like a newt's
		this.frontRight.yRot += stride * 0.7F;
		this.hindLeft.yRot += stride * 0.7F;
		this.frontLeft.yRot -= stride * 0.7F;
		this.hindRight.yRot -= stride * 0.7F;
		float lift = Math.abs(Mth.cos(state.walkAnimationPos * 0.5F)) * speed;
		this.frontRight.y -= Math.max(0.0F, stride) * 1.2F;
		this.hindLeft.y -= Math.max(0.0F, stride) * 1.2F;
		this.frontLeft.y -= Math.max(0.0F, -stride) * 1.2F;
		this.hindRight.y -= Math.max(0.0F, -stride) * 1.2F;
		this.body.y -= lift * 0.4F;
		this.head.yRot += state.yRot * Mth.DEG_TO_RAD * 0.3F - stride * 0.12F;
		// the jaw drops and the head tips back to meet it
		this.jaw.xRot += state.jaw * 0.85F;
		this.head.xRot -= state.jaw * 0.2F;
		// the lure drifts a little like a lantern in still air, and goes dead still as the jaw opens: the tell
		float drift = 1.0F - state.jaw;
		this.lure.xRot += Mth.sin(state.ageInTicks * 0.04F) * 0.05F * drift + state.jaw * 0.2F;
		this.lure.zRot += Mth.sin(state.ageInTicks * 0.03F + 0.7F) * 0.06F * drift;
	}
}
