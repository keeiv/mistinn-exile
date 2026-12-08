package life.shizune.mistinn.client.rift;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.PoseCarry;
import life.shizune.mistinn.client.enemy.Dying;
import life.shizune.mistinn.rift.RiftChild;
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
 * 裂隙之子的模型: a tall hanging figure, its tether running up out of a faceless head crowned with crystal spikes, a narrow
 * chest of ribs over its core, long thin arms ending in crystal blades, and torn strips below the waist. The boxes
 * between the GENERATED markers come from the rift's child's model spec together with its 128x128 texture layout; do
 * not edit them by hand.
 * <p>
 * It hangs and sways, its strips trailing. For the skyfall its blades go up over its head and come down; for the pull
 * its arms spread wide and draw in; spent, it slumps, its head hangs and its ribs swing open on its core; for the sweep
 * its right blade goes back and across.
 */
public class RiftChildModel extends EntityModel<RiftChildRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("rift_child"), "main");

	private final ModelPart[] all;
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart core;
	private final ModelPart ribRight;
	private final ModelPart ribLeft;
	private final ModelPart armRight;
	private final ModelPart armLeft;
	private final ModelPart forearmRight;
	private final ModelPart forearmLeft;
	private final ModelPart[] strips;

	public RiftChildModel(final ModelPart root) {
		super(root);
		this.all = root.getAllParts().toArray(ModelPart[]::new);
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.core = this.body.getChild("core");
		this.ribRight = this.body.getChild("rib_right");
		this.ribLeft = this.body.getChild("rib_left");
		this.armRight = this.body.getChild("arm_right");
		this.armLeft = this.body.getChild("arm_left");
		this.forearmRight = this.armRight.getChild("forearm_right");
		this.forearmLeft = this.armLeft.getChild("forearm_left");
		this.strips = new ModelPart[] {this.body.getChild("strip_1"), this.body.getChild("strip_2"), this.body.getChild("strip_3"),
			this.body.getChild("strip_4")};
	}

	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// spine
			.texOffs(70, 0).addBox(-2.0F, -12.0F, 1.0F, 4.0F, 14.0F, 3.0F)
			// shoulders
			.texOffs(19, 43).addBox(-8.0F, -14.0F, -2.0F, 16.0F, 4.0F, 5.0F)
			// waist
			.texOffs(62, 43).addBox(-3.5F, -1.0F, -2.0F, 7.0F, 4.0F, 5.0F),
			PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("tether", CubeListBuilder.create()
			// tether_low
			.texOffs(73, 28).addBox(-1.5F, -6.0F, -1.5F, 3.0F, 10.0F, 3.0F)
			// tether_high
			.texOffs(85, 0).addBox(-1.0F, -20.0F, -1.0F, 2.0F, 14.0F, 2.0F)
			// tether_shard_1
			.texOffs(71, 54).addBox(-3.0F, -6.0F, -1.0F, 2.0F, 4.0F, 2.0F)
			// tether_shard_2
			.texOffs(89, 54).addBox(1.0F, -13.0F, -0.5F, 2.0F, 3.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, -24.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("head", CubeListBuilder.create()
			// head_shard
			.texOffs(0, 28).addBox(-3.0F, -4.0F, -3.0F, 6.0F, 8.0F, 6.0F)
			// head_chin
			.texOffs(0, 54).addBox(-2.0F, 4.0F, -2.75F, 4.0F, 2.0F, 5.0F)
			// crown_front
			.texOffs(80, 54).addBox(-1.0F, -8.0F, -3.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.01F))
			// crown_right
			.texOffs(19, 54).addBox(-5.0F, -7.0F, -1.0F, 2.0F, 5.0F, 2.0F)
			// crown_left
			.texOffs(28, 54).addBox(3.0F, -7.0F, -1.0F, 2.0F, 5.0F, 2.0F)
			// crown_back_right
			.texOffs(87, 43).addBox(-3.5F, -9.0F, 2.0F, 2.0F, 6.0F, 2.0F)
			// crown_back_left
			.texOffs(96, 43).addBox(1.5F, -9.0F, 2.0F, 2.0F, 6.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, -16.0F, -1.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("core", CubeListBuilder.create()
			// core_crystal
			.texOffs(0, 43).addBox(-2.5F, -1.0F, -3.0F, 5.0F, 6.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("rib_right", CubeListBuilder.create()
			// rib_right_plate
			.texOffs(86, 28).addBox(-3.0F, -2.0F, -1.0F, 6.0F, 9.0F, 2.0F, new CubeDeformation(0.02F))
			// rib_right_edge
			.texOffs(25, 28).addBox(-4.0F, -2.0F, 0.0F, 2.0F, 9.0F, 5.0F),
			PartPose.offsetAndRotation(-3.0F, -8.0F, -3.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("rib_left", CubeListBuilder.create()
			// rib_left_plate
			.texOffs(103, 28).addBox(-3.0F, -2.0F, -1.0F, 6.0F, 9.0F, 2.0F, new CubeDeformation(0.02F))
			// rib_left_edge
			.texOffs(40, 28).addBox(2.0F, -2.0F, 0.0F, 2.0F, 9.0F, 5.0F),
			PartPose.offsetAndRotation(3.0F, -8.0F, -3.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition armRight = body.addOrReplaceChild("arm_right", CubeListBuilder.create()
			// upper_arm_right
			.texOffs(94, 0).addBox(-3.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F)
			// elbow_right
			.texOffs(37, 54).addBox(-4.0F, 11.0F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(-7.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.1396F));
		armRight.addOrReplaceChild("forearm_right", CubeListBuilder.create()
			// forearm_right_core
			.texOffs(55, 28).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F)
			// blade_right
			.texOffs(22, 0).addBox(-0.5F, 11.0F, -2.5F, 1.0F, 15.0F, 5.0F)
			// blade_right_spur
			.texOffs(105, 43).addBox(-1.0F, 12.0F, 2.0F, 2.0F, 6.0F, 2.0F),
			PartPose.offsetAndRotation(-2.0F, 12.0F, 0.0F, 0.1745F, 0.0F, 0.0F));
		PartDefinition armLeft = body.addOrReplaceChild("arm_left", CubeListBuilder.create()
			// upper_arm_left
			.texOffs(107, 0).addBox(0.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F)
			// elbow_left
			.texOffs(54, 54).addBox(0.0F, 11.0F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(7.0F, -14.0F, 0.0F, 0.0F, 0.0F, -0.1396F));
		armLeft.addOrReplaceChild("forearm_left", CubeListBuilder.create()
			// forearm_left_core
			.texOffs(64, 28).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F)
			// blade_left
			.texOffs(35, 0).addBox(-0.5F, 11.0F, -2.5F, 1.0F, 15.0F, 5.0F)
			// blade_left_spur
			.texOffs(114, 43).addBox(-1.0F, 12.0F, 2.0F, 2.0F, 6.0F, 2.0F),
			PartPose.offsetAndRotation(2.0F, 12.0F, 0.0F, 0.1745F, 0.0F, 0.0F));
		body.addOrReplaceChild("strip_1", CubeListBuilder.create()
			// strip_1_cloth
			.texOffs(11, 0).addBox(-2.0F, 0.0F, -1.0F, 4.0F, 23.0F, 1.0F),
			PartPose.offsetAndRotation(4.0F, 1.0F, -2.0F, -0.0698F, 0.0F, 0.0F));
		body.addOrReplaceChild("strip_2", CubeListBuilder.create()
			// strip_2_cloth
			.texOffs(0, 0).addBox(-2.0F, 0.0F, -1.0F, 4.0F, 26.0F, 1.0F),
			PartPose.offsetAndRotation(-2.0F, 1.0F, -2.0F, -0.0349F, 0.0F, 0.0F));
		body.addOrReplaceChild("strip_3", CubeListBuilder.create()
			// strip_3_cloth
			.texOffs(48, 0).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 19.0F, 1.0F),
			PartPose.offsetAndRotation(2.0F, 1.0F, 2.0F, 0.0524F, 0.0F, 0.0F));
		body.addOrReplaceChild("strip_4", CubeListBuilder.create()
			// strip_4_cloth
			.texOffs(59, 0).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 17.0F, 1.0F),
			PartPose.offsetAndRotation(-4.0F, 1.0F, 2.0F, 0.0873F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 128, 128);
		// END GENERATED LAYER
	}

	private static float ease(final float t) {
		float c = Mth.clamp(t, 0.0F, 1.0F);
		return c * c * (3.0F - 2.0F * c);
	}

	@Override
	public void setupAnim(final RiftChildRenderState state) {
		super.setupAnim(state);
		float t = state.ageInTicks;
		float age = state.moveAge;

		// it hangs and sways; its strips trail and ripple
		this.body.zRot += Mth.sin(t * 0.05F) * 0.05F;
		this.body.xRot += Mth.sin(t * 0.037F + 1.0F) * 0.04F;
		for (int i = 0; i < this.strips.length; i++) {
			this.strips[i].xRot += Mth.sin(t * 0.11F + i * 1.3F) * 0.12F + 0.08F;
			this.strips[i].zRot += Mth.sin(t * 0.07F + i * 0.9F) * 0.06F;
		}
		this.armRight.zRot += Mth.sin(t * 0.06F) * 0.04F;
		this.armLeft.zRot -= Mth.sin(t * 0.06F + 0.5F) * 0.04F;
		this.core.y += Mth.sin(t * 0.2F) * 0.15F;

		float raise = 0.0F;
		float spread = 0.0F;
		float open = 0.0F;
		float slump = 0.0F;
		float sweep = 0.0F;
		switch (state.move) {
			case SKYFALL -> {
				// the blades go up over its head, then come down
				float up = ease(age / 10.0F);
				float down = ease((age - RiftChild.SKYFALL_WARNING + 6.0F) / 6.0F);
				raise = 2.6F * up * (1.0F - down) + 0.4F * down;
			}
			case PULL_WINDUP -> spread = ease(age / (RiftChild.PULL_WINDUP * 0.7F));
			case PULL -> spread = 1.0F - 0.6F * ease(age / RiftChild.PULL_TIME);
			case SPENT -> {
				float in = ease(age / 12.0F);
				float out = ease((age - RiftChild.SPENT + 14.0F) / 14.0F);
				open = in * (1.0F - out);
				slump = open;
			}
			case SWEEP_WINDUP -> sweep = -ease(age / RiftChild.SWEEP_WINDUP);
			case SWEEP -> sweep = -1.0F + 2.2F * ease(age / RiftChild.SWEEP_TIME);
			default -> {
			}
		}
		this.armRight.xRot -= raise;
		this.armLeft.xRot -= raise;
		this.armRight.zRot += spread * 1.1F;
		this.armLeft.zRot -= spread * 1.1F;
		this.forearmRight.xRot -= spread * 0.5F;
		this.forearmLeft.xRot -= spread * 0.5F;
		this.ribRight.yRot -= open * 1.1F;
		this.ribLeft.yRot += open * 1.1F;
		this.body.xRot += slump * 0.25F;
		this.head.xRot += slump * 0.45F;
		this.armRight.xRot += slump * 0.3F;
		this.armLeft.xRot += slump * 0.3F;
		this.armRight.yRot += sweep * 0.9F;
		this.armRight.xRot -= Math.abs(sweep) * 0.9F;
		this.body.yRot += sweep * 0.3F;
		// dead: the strands give one after the other, and it hangs slack and open
		float first = Dying.share(state, 8.0F, 5.0F);
		float slack = Dying.share(state, 18.0F, 8.0F);
		float swing = state.deathTime > 8.0F ? Mth.sin((state.deathTime - 8.0F) * 0.45F) * Math.max(0.0F, 1.0F - (state.deathTime - 8.0F) / 30.0F) : 0.0F;
		this.body.zRot += 0.3F * first - 0.12F * slack + 0.2F * swing;
		this.body.xRot += 0.2F * slack;
		this.head.xRot += 0.8F * slack;
		this.head.zRot += 0.3F * first;
		this.armRight.xRot += 0.15F * first - 0.3F * swing * first;
		this.armLeft.xRot += 0.15F * slack - 0.25F * swing * slack;
		this.ribRight.yRot -= 1.2F * first;
		this.ribLeft.yRot += 1.2F * slack;
		PoseCarry.limbs(state.id, state.taken, this.all);
	}
}
