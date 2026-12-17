package life.shizune.mistinn.client.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.Grindmaw;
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
 * 磨晶獸的模型: three overlapping bands of domed shell studded with crystal, a low wedge head with a spade snout and a
 * grinding jaw, two huge flat digging claws on short thick arms, stubby hind legs and a short tail. The boxes between the
 * GENERATED markers come from the grindmaw's model spec together with its 256x128 texture layout; do not edit them by
 * hand.
 * <p>
 * It walks on its knuckles, the claws turned in, the shell rocking. The right claw rises high before a swipe; it tips
 * nose down and its claws churn before it sinks; it rears out of the ground nose up; it tucks head and tail in to curl
 * before a roll (the renderer turns the ball). A broken shell loses its crystal.
 */
public class GrindmawModel extends EntityModel<GreatBeastRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("grindmaw"), "main");

	private final ModelPart body;
	private final ModelPart shell;
	private final ModelPart crystals;
	private final ModelPart head;
	private final ModelPart clawRight;
	private final ModelPart clawLeft;
	private final ModelPart tail;
	private final ModelPart hindRight;
	private final ModelPart hindLeft;

	public GrindmawModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.shell = this.body.getChild("shell");
		this.crystals = this.shell.getChild("crystals");
		this.head = this.body.getChild("head");
		this.clawRight = this.body.getChild("claw_right");
		this.clawLeft = this.body.getChild("claw_left");
		this.tail = this.body.getChild("tail");
		this.hindRight = root.getChild("leg_hind_right");
		this.hindLeft = root.getChild("leg_hind_left");
	}

	/** The grindmaw's boxes and their place on the texture. */
	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// belly
			.texOffs(144, 0).addBox(-8.0F, 4.0F, -8.5F, 16.0F, 4.0F, 19.0F)
			// trunk
			.texOffs(0, 0).addBox(-9.0F, -3.0F, -9.0F, 18.0F, 8.0F, 20.0F),
			PartPose.offsetAndRotation(0.0F, 12.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition shell = body.addOrReplaceChild("shell", CubeListBuilder.create()
			// band_1
			.texOffs(0, 29).addBox(-11.0F, -3.5F, -11.5F, 22.0F, 13.0F, 8.0F)
			// band_2
			.texOffs(77, 0).addBox(-12.0F, -5.0F, -4.0F, 24.0F, 15.0F, 9.0F)
			// band_3
			.texOffs(61, 29).addBox(-10.0F, -0.5F, 4.5F, 20.0F, 11.0F, 8.0F),
			PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		shell.addOrReplaceChild("crystals", CubeListBuilder.create()
			// crystal_1
			.texOffs(186, 51).addBox(2.0F, -8.0F, -8.0F, 3.0F, 5.0F, 3.0F)
			// crystal_2
			.texOffs(199, 51).addBox(-5.0F, -10.0F, -1.0F, 3.0F, 5.0F, 3.0F)
			// crystal_3
			.texOffs(212, 51).addBox(0.0F, -5.0F, 6.0F, 3.0F, 4.0F, 3.0F)
			// crystal_4
			.texOffs(225, 51).addBox(-11.5F, -4.0F, -7.0F, 3.0F, 4.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(118, 29).addBox(-6.0F, -3.0F, -9.0F, 12.0F, 8.0F, 9.0F)
			// spade
			.texOffs(132, 51).addBox(-5.0F, 1.0F, -15.0F, 10.0F, 5.0F, 6.0F)
			// grinder
			.texOffs(0, 67).addBox(-4.0F, 5.0F, -14.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.02F))
			// eye_l
			.texOffs(25, 67).addBox(5.5F, -2.0F, -7.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.02F))
			// eye_r
			.texOffs(32, 67).addBox(-6.5F, -2.0F, -7.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.02F)),
			PartPose.offsetAndRotation(0.0F, 2.0F, -10.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("claw_right", CubeListBuilder.create()
			// arm_r
			.texOffs(0, 51).addBox(-5.0F, -2.0F, -4.0F, 6.0F, 8.0F, 7.0F)
			// claw_r
			.texOffs(54, 51).addBox(-7.0F, 6.0F, -11.0F, 9.0F, 4.0F, 10.0F),
			PartPose.offsetAndRotation(-10.0F, 2.0F, -6.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("claw_left", CubeListBuilder.create()
			// arm_l
			.texOffs(27, 51).addBox(-1.0F, -2.0F, -4.0F, 6.0F, 8.0F, 7.0F)
			// claw_l
			.texOffs(93, 51).addBox(-2.0F, 6.0F, -11.0F, 9.0F, 4.0F, 10.0F),
			PartPose.offsetAndRotation(10.0F, 2.0F, -6.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
			// tail_box
			.texOffs(215, 29).addBox(-3.0F, -1.0F, 0.0F, 6.0F, 5.0F, 10.0F)
			// tail_tip
			.texOffs(165, 51).addBox(-2.0F, 1.0F, 10.0F, 4.0F, 3.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, 2.0F, 12.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_hind_right", CubeListBuilder.create()
			// hind_r
			.texOffs(161, 29).addBox(-4.0F, 0.0F, -3.0F, 6.0F, 9.0F, 7.0F),
			PartPose.offsetAndRotation(-9.0F, 15.0F, 8.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_hind_left", CubeListBuilder.create()
			// hind_l
			.texOffs(188, 29).addBox(-2.0F, 0.0F, -3.0F, 6.0F, 9.0F, 7.0F),
			PartPose.offsetAndRotation(9.0F, 15.0F, 8.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 256, 128);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final GreatBeastRenderState state) {
		super.setupAnim(state);
		this.crystals.visible = !state.broken[2];
		float age = state.ageInTicks;
		float t = state.moveAge;
		if (state.sleeping) {
			this.curl(1.0F);
			this.body.y += Mth.sin(age * 0.05F) * 0.3F;
			return;
		}
		float speed = Math.min(1.0F, state.walkAnimationSpeed * 1.5F);
		float phase = state.walkAnimationPos * 0.7F;
		float swing = Mth.sin(phase) * 0.55F * speed;
		this.clawRight.xRot += swing;
		this.hindLeft.xRot += swing;
		this.clawLeft.xRot -= swing;
		this.hindRight.xRot -= swing;
		this.shell.zRot += Mth.sin(phase) * 0.05F * speed;
		this.tail.yRot += Mth.sin(phase) * 0.2F * speed + Mth.sin(age * 0.07F) * 0.08F;
		this.body.y += Mth.sin(age * 0.07F) * 0.25F;
		this.head.yRot += Mth.clamp(state.yRot, -35.0F, 35.0F) * Mth.DEG_TO_RAD * 0.6F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.4F + Mth.sin(age * 0.11F) * 0.03F;
		if (state.angry) {
			// raging: the shell plates flared, the head low and grinding
			this.shell.y -= 0.5F;
			this.head.xRot += 0.1F;
			this.head.zRot += Mth.sin(age * 0.9F) * 0.03F;
		}
		if (state.limping) {
			this.clawLeft.xRot = 0.4F;
			this.head.xRot += 0.25F;
		}
		this.pose(state.move, t, age);
		if (state.entrance != null) {
			this.head.xRot += state.joint("joints.head_x");
			this.shell.zRot += state.joint("joints.shell_z");
			this.crystals.zRot += state.joint("joints.crystals_z");
			this.clawRight.xRot += state.joint("joints.clawRight_x");
			this.clawLeft.xRot += state.joint("joints.clawLeft_x");
			this.tail.yRot += state.joint("joints.tail_y");
		}
	}

	private void pose(final int move, final float t, final float age) {
		switch (move) {
			case Grindmaw.ROAR -> {
				float p = CinderbackModel.rise(t, 8.0F) * CinderbackModel.fall(t, 22.0F, 8.0F);
				this.body.xRot -= p * 0.45F;
				this.body.y -= p * 2.0F;
				this.clawRight.xRot -= p * 1.0F;
				this.clawLeft.xRot -= p * 1.0F;
				this.clawRight.zRot -= p * 0.35F;
				this.clawLeft.zRot += p * 0.35F;
				this.head.xRot -= p * 0.4F;
				this.head.zRot += p * Mth.sin(age * 1.3F) * 0.05F;
			}
			case Grindmaw.SWIPE_WINDUP -> {
				float p = CinderbackModel.rise(t, 12.0F);
				this.clawRight.xRot -= p * 1.3F;
				this.clawRight.zRot -= p * 0.4F;
				this.body.zRot += p * 0.08F;
				this.body.yRot -= p * 0.15F;
				this.head.yRot += p * 0.2F;
			}
			case Grindmaw.SWIPE -> {
				float p = CinderbackModel.rise(t, 4.0F);
				this.clawRight.xRot += -1.3F + p * 1.9F;
				this.clawRight.yRot -= p * 0.7F;
				this.clawRight.zRot -= 0.4F * (1.0F - p);
				this.body.yRot += p * 0.25F;
				this.body.zRot -= p * 0.06F;
			}
			case Grindmaw.BURROW -> {
				float p = CinderbackModel.rise(t, 6.0F);
				this.body.xRot += p * 0.6F;
				this.head.xRot += p * 0.4F;
				// the claws churn the ground away
				this.clawRight.xRot += p * (0.6F + Mth.sin(t * 1.8F) * 0.7F);
				this.clawLeft.xRot += p * (0.6F + Mth.sin(t * 1.8F + Mth.PI) * 0.7F);
				this.tail.xRot -= p * 0.5F;
			}
			case Grindmaw.EMERGE -> {
				float p = 1.0F - CinderbackModel.rise(t, 14.0F);
				this.body.xRot -= p * 0.8F;
				this.body.y -= p * 3.0F;
				this.clawRight.xRot -= p * 1.1F;
				this.clawLeft.xRot -= p * 1.1F;
				this.head.xRot -= p * 0.3F;
			}
			case Grindmaw.ROLL_WINDUP -> this.curl(CinderbackModel.rise(t, 10.0F));
			case Grindmaw.ROLL -> this.curl(1.0F);
			case Grindmaw.SPRAY_WINDUP -> {
				float p = CinderbackModel.rise(t, 12.0F);
				this.head.xRot -= p * 0.5F;
				this.body.xRot -= p * 0.12F;
				this.shell.y -= p * 0.8F;
				this.clawRight.zRot -= p * 0.2F;
				this.clawLeft.zRot += p * 0.2F;
			}
			case Grindmaw.SPRAY -> {
				this.head.xRot += 0.2F;
				this.head.yRot += Mth.sin(t * 0.6F) * 0.3F;
				this.head.zRot += Mth.sin(age * 1.7F) * 0.05F;
				this.shell.y -= 0.8F;
			}
			case Grindmaw.STUNNED -> {
				float p = CinderbackModel.rise(t, 6.0F);
				this.body.y += p * 1.5F;
				this.body.zRot += p * 0.12F;
				this.head.xRot += p * 0.45F;
				this.head.zRot += Mth.sin(age * 0.3F) * 0.14F * p;
				this.clawRight.zRot -= p * 0.3F;
				this.clawLeft.zRot += p * 0.3F;
			}
			default -> {
			}
		}
	}

	/** Curled into a ball, as far as this (0 to 1): head and tail tucked under, claws folded in, legs drawn up. */
	private void curl(final float p) {
		this.head.xRot += p * 1.3F;
		this.head.z += p * 3.0F;
		this.head.y += p * 1.0F;
		this.tail.xRot += p * 1.6F;
		this.clawRight.xRot -= p * 0.6F;
		this.clawLeft.xRot -= p * 0.6F;
		this.clawRight.zRot += p * 0.5F;
		this.clawLeft.zRot -= p * 0.5F;
		this.clawRight.y -= p * 2.0F;
		this.clawLeft.y -= p * 2.0F;
		this.hindRight.xRot -= p * 0.9F;
		this.hindLeft.xRot -= p * 0.9F;
		this.hindRight.y -= p * 3.0F;
		this.hindLeft.y -= p * 3.0F;
		this.body.y += p * 1.0F;
	}
}
