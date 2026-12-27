package life.shizune.mistinn.client.shore;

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
 * 鹽蟹: a flat shell with salt on it, two eyes on stalks, one claw much bigger than the other and six legs. It turns side on to
 * run, legs in two sets that change over, and digs itself in with a shake until only the eyes are out.
 */
public class SaltCrabModel extends EntityModel<SaltCrabRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("salt_crab"), "main");
	private static final String[] ROWS = {"front", "middle", "hind"};
	/** How far down it goes, in pixels: the top of the shell just under the sand. */
	private static final float DEPTH = 6.6F;

	private final ModelPart body;
	private final ModelPart eyeRight;
	private final ModelPart eyeLeft;
	private final ModelPart clawBig;
	private final ModelPart finger;
	private final ModelPart clawSmall;
	private final ModelPart[] right = new ModelPart[ROWS.length];
	private final ModelPart[] left = new ModelPart[ROWS.length];

	public SaltCrabModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.eyeRight = this.body.getChild("eye_right");
		this.eyeLeft = this.body.getChild("eye_left");
		this.clawBig = this.body.getChild("claw_big");
		this.finger = this.clawBig.getChild("finger");
		this.clawSmall = this.body.getChild("claw_small");
		for (int i = 0; i < ROWS.length; i++) {
			this.right[i] = this.body.getChild("leg_right_" + ROWS[i]);
			this.left[i] = this.body.getChild("leg_left_" + ROWS[i]);
		}
	}

	public static LayerDefinition definition() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// carapace
			.texOffs(0, 0).addBox(-3.5F, -1.5F, -2.5F, 7.0F, 3.0F, 5.0F)
			// crust
			.texOffs(0, 8).addBox(-2.5F, -2.5F, -1.5F, 5.0F, 1.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, 20.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("eye_right", CubeListBuilder.create()
			// stalk_r
			.texOffs(24, 0).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F),
			PartPose.offsetAndRotation(-1.5F, -1.5F, -2.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("eye_left", CubeListBuilder.create()
			// stalk_l
			.texOffs(24, 0).mirror().addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F),
			PartPose.offsetAndRotation(1.5F, -1.5F, -2.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition clawBig = body.addOrReplaceChild("claw_big", CubeListBuilder.create()
			// arm_big
			.texOffs(24, 3).addBox(-2.0F, -0.5F, -1.0F, 2.0F, 1.0F, 1.0F)
			// pincer_big
			.texOffs(18, 8).addBox(-4.0F, -1.5F, -4.0F, 3.0F, 2.0F, 3.0F),
			PartPose.offsetAndRotation(-3.5F, 0.5F, -1.5F, 0.0F, 0.0F, 0.0F));
		clawBig.addOrReplaceChild("finger", CubeListBuilder.create()
			// finger_big
			.texOffs(18, 13).addBox(-1.5F, 0.0F, -3.0F, 3.0F, 1.0F, 3.0F),
			PartPose.offsetAndRotation(-2.5F, 0.5F, -1.0F, 0.25F, 0.0F, 0.0F));
		body.addOrReplaceChild("claw_small", CubeListBuilder.create()
			// arm_small
			.texOffs(24, 3).mirror().addBox(0.0F, -0.5F, -1.0F, 2.0F, 1.0F, 1.0F).mirror(false)
			// pincer_small
			.texOffs(0, 13).addBox(1.0F, -1.0F, -3.5F, 2.0F, 2.0F, 3.0F),
			PartPose.offsetAndRotation(3.5F, 0.5F, -1.5F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("leg_right_front", CubeListBuilder.create()
			// shin_right_front
			.texOffs(0, 18).addBox(-5.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F),
			PartPose.offsetAndRotation(-3.5F, 0.5F, -1.0F, 0.0F, -0.35F, -0.78F));
		body.addOrReplaceChild("leg_right_middle", CubeListBuilder.create()
			// shin_right_middle
			.texOffs(0, 20).addBox(-5.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F),
			PartPose.offsetAndRotation(-3.5F, 0.5F, 0.5F, 0.0F, 0.0F, -0.78F));
		body.addOrReplaceChild("leg_right_hind", CubeListBuilder.create()
			// shin_right_hind
			.texOffs(0, 22).addBox(-5.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F),
			PartPose.offsetAndRotation(-3.5F, 0.5F, 2.0F, 0.0F, 0.35F, -0.78F));
		body.addOrReplaceChild("leg_left_front", CubeListBuilder.create()
			// shin_left_front
			.texOffs(0, 18).mirror().addBox(0.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F),
			PartPose.offsetAndRotation(3.5F, 0.5F, -1.0F, 0.0F, 0.35F, 0.78F));
		body.addOrReplaceChild("leg_left_middle", CubeListBuilder.create()
			// shin_left_middle
			.texOffs(0, 20).mirror().addBox(0.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F),
			PartPose.offsetAndRotation(3.5F, 0.5F, 0.5F, 0.0F, 0.0F, 0.78F));
		body.addOrReplaceChild("leg_left_hind", CubeListBuilder.create()
			// shin_left_hind
			.texOffs(0, 22).mirror().addBox(0.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F),
			PartPose.offsetAndRotation(3.5F, 0.5F, 2.0F, 0.0F, -0.35F, 0.78F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	@Override
	public void setupAnim(final SaltCrabRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks + state.own * 9.0F;
		float gait = state.walkAnimationPos * 2.6F;
		float pace = Math.min(1.0F, state.walkAnimationSpeed * 1.6F) * (1.0F - state.buried);
		this.body.yRot = Mth.HALF_PI * state.side * state.sideways * (1.0F - state.buried);
		// the shell rides low and level, with a small dip at each change of legs
		this.body.y += Math.abs(Mth.sin(gait)) * -0.6F * pace;
		this.body.zRot = Mth.sin(gait * 2.0F) * 0.05F * pace;
		for (int i = 0; i < ROWS.length; i++) {
			float beat = gait + (i % 2 == 0 ? 0.0F : Mth.PI);
			step(this.right[i], beat, pace, 1.0F);
			step(this.left[i], beat + Mth.PI, pace, -1.0F);
		}
		// the big claw is held up a little, more when it runs, and its finger works now and then
		float idle = Mth.square(Math.max(0.0F, Mth.sin(age * 0.045F)));
		this.clawBig.xRot = -0.18F - 0.35F * pace + Mth.sin(age * 0.08F) * 0.05F;
		this.clawBig.yRot = -0.3F;
		this.finger.xRot += (Mth.sin(age * 0.6F) * 0.5F + 0.5F) * 0.35F * idle;
		this.clawSmall.xRot = -0.1F - 0.2F * pace + Mth.sin(age * 0.24F) * 0.12F * idle;
		this.clawSmall.yRot = 0.3F;
		// each eye looks about for itself
		this.eyeRight.zRot = -0.12F + Mth.sin(Mth.floor(age / 23.0F) * 1.7F) * 0.2F;
		this.eyeLeft.zRot = 0.12F + Mth.sin(Mth.floor(age / 31.0F) * 2.3F) * 0.2F;
		if (state.buried > 0.0F) {
			float deep = state.buried;
			this.body.y += DEPTH * deep;
			this.body.yRot += Mth.sin(age * 2.4F) * 0.2F * deep * (1.0F - deep) * 4.0F;
			this.clawBig.xRot += 0.5F * deep;
			this.clawSmall.xRot += 0.4F * deep;
		}
	}

	/** One leg: up and forward, then down and back along the way it runs. */
	private static void step(final ModelPart leg, final float beat, final float pace, final float side) {
		leg.zRot += (Mth.sin(beat) * 0.42F - Math.max(0.0F, Mth.cos(beat)) * 0.3F * -side) * pace;
		leg.yRot += Mth.cos(beat) * 0.12F * pace;
	}
}
