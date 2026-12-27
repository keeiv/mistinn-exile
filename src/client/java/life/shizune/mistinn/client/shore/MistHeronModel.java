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
 * 霧鷺的模型: a long body tilted breast-up, a short tail, wings folded along the sides, an S-bent neck in two parts, a
 * small head with a dagger beak and a black plume, two long legs. The boxes between the GENERATED markers come from the
 * mist heron's model spec together with its 64x64 texture layout; do not edit them by hand.
 * <p>
 * Standing, it turns its head to look and steps slowly. In flight the folded wings give way to two spread ones that
 * beat slow and deep, the body levels out, the neck draws in and the legs trail behind.
 */
public class MistHeronModel extends EntityModel<MistHeronRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("mist_heron"), "main");

	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart neckUpper;
	private final ModelPart head;
	private final ModelPart foldRight;
	private final ModelPart foldLeft;
	private final ModelPart wingRight;
	private final ModelPart wingLeft;
	private final ModelPart legRight;
	private final ModelPart legLeft;

	public MistHeronModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.neck = this.body.getChild("neck");
		this.neckUpper = this.neck.getChild("neck_upper");
		this.head = this.neckUpper.getChild("head");
		this.foldRight = this.body.getChild("fold_right");
		this.foldLeft = this.body.getChild("fold_left");
		this.wingRight = this.body.getChild("wing_right");
		this.wingLeft = this.body.getChild("wing_left");
		this.legRight = root.getChild("leg_right");
		this.legLeft = root.getChild("leg_left");
	}

	public static LayerDefinition definition() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// torso
			.texOffs(0, 0).addBox(-2.0F, -3.0F, -3.0F, 4.0F, 4.0F, 7.0F)
			// tail
			.texOffs(33, 30).addBox(-1.5F, -2.0F, 4.0F, 3.0F, 2.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, 14.0F, 0.0F, -0.2094F, 0.0F, 0.0F));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
			// neck_low
			.texOffs(35, 22).addBox(-1.0F, -3.5F, -1.0F, 2.0F, 4.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, -2.5F, -2.5F, 0.6458F, 0.0F, 0.0F));
		PartDefinition neckUpper = neck.addOrReplaceChild("neck_upper", CubeListBuilder.create()
			// neck_high
			.texOffs(44, 22).addBox(-1.0F, -3.25F, -1.0F, 2.0F, 4.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, -3.5F, 0.0F, -0.5236F, 0.0F, 0.0F));
		neckUpper.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(0, 30).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 2.0F, 3.0F)
			// beak
			.texOffs(13, 30).addBox(-0.5F, -1.0F, -6.0F, 1.0F, 1.0F, 4.0F)
			// plume
			.texOffs(24, 30).addBox(0.0F, -1.5F, 1.0F, 0.0F, 1.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, -3.0F, -0.5F, 0.2618F, 0.0F, 0.0F));
		body.addOrReplaceChild("fold_right", CubeListBuilder.create()
			// folded_right
			.texOffs(23, 0).addBox(-1.0F, 0.0F, -0.75F, 1.0F, 3.0F, 8.0F),
			PartPose.offsetAndRotation(-2.0F, -2.5F, -2.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("fold_left", CubeListBuilder.create()
			// folded_left
			.texOffs(42, 0).addBox(0.0F, 0.0F, -0.75F, 1.0F, 3.0F, 8.0F),
			PartPose.offsetAndRotation(2.0F, -2.5F, -2.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("wing_right", CubeListBuilder.create()
			// spread_right
			.texOffs(10, 12).addBox(-10.0F, 0.0F, -2.0F, 10.0F, 0.0F, 7.0F),
			PartPose.offsetAndRotation(-2.0F, -2.5F, -1.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("wing_left", CubeListBuilder.create()
			// spread_left
			.texOffs(0, 22).addBox(0.0F, 0.0F, -2.0F, 10.0F, 0.0F, 7.0F),
			PartPose.offsetAndRotation(2.0F, -2.5F, -1.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_right", CubeListBuilder.create()
			// shank_right
			.texOffs(0, 12).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 8.0F, 1.0F)
			// toes_right
			.texOffs(44, 30).addBox(-1.0F, 8.0F, -2.0F, 2.0F, 1.0F, 3.0F),
			PartPose.offsetAndRotation(-1.0F, 15.0F, 0.5F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_left", CubeListBuilder.create()
			// shank_left
			.texOffs(5, 12).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 8.0F, 1.0F)
			// toes_left
			.texOffs(0, 36).addBox(-1.0F, 8.0F, -2.0F, 2.0F, 1.0F, 3.0F),
			PartPose.offsetAndRotation(1.0F, 15.0F, 0.5F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final MistHeronRenderState state) {
		super.setupAnim(state);
		// the wings open out of their folds as it goes up, and the legs swing back behind
		float flying = state.flying;
		float ground = 1.0F - flying;
		this.foldRight.visible = flying < 0.5F;
		this.foldLeft.visible = flying < 0.5F;
		this.wingRight.visible = flying > 0.0F;
		this.wingLeft.visible = flying > 0.0F;
		this.wingRight.xScale = flying;
		this.wingLeft.xScale = flying;
		float t = state.ageInTicks * 0.45F;
		// slow deep beats, the downstroke a little quicker than the lift
		float flap = (Mth.sin(t) * 0.75F + Mth.sin(t * 2.0F) * 0.12F) * flying;
		this.wingRight.zRot = flap;
		this.wingLeft.zRot = -flap;
		this.body.xRot *= ground;
		this.body.y += Mth.cos(t) * 0.5F * flying;
		float busy = Math.min(1.0F, state.stalk + state.drawn + state.stab + state.swallow);
		float look = state.yRot * Mth.DEG_TO_RAD * ground * (1.0F - 0.7F * busy);
		this.neck.yRot = look * 0.4F;
		this.head.yRot = look * 0.4F;
		this.head.xRot += state.xRot * Mth.DEG_TO_RAD * 0.5F * ground * (1.0F - busy);
		float step = state.walkAnimationPos * 0.6662F;
		float swing = Math.min(1.0F, state.walkAnimationSpeed) * 0.9F * ground;
		this.legRight.xRot = Mth.cos(step) * swing + 1.35F * flying;
		this.legLeft.xRot = Mth.cos(step + Mth.PI) * swing + 1.35F * flying;
		this.neck.xRot += 0.7F * flying;
		// a heron's walk nods its head with each step
		this.neckUpper.xRot += Mth.sin(step * 2.0F) * 0.12F * swing - 0.5F * flying;
		this.hunt(state, ground);
	}

	/** After a crab: low and level to creep up, the neck folded back over the body, all of it thrown down along the beak, and the beak up to swallow. */
	private void hunt(final MistHeronRenderState state, final float ground) {
		this.reach(state.stalk * ground, 0.12F, 1.05F, -0.15F, -0.75F);
		this.reach(state.drawn * ground, 0.3F, 0.05F, -1.25F, 1.55F);
		this.reach(state.stab * ground, 0.75F, 1.45F, 0.15F, -0.85F);
		// it goes in with its whole weight, over feet that stay where they are
		float lunge = state.stab * ground * 3.0F;
		this.body.z -= lunge;
		for (ModelPart leg : new ModelPart[] {this.legRight, this.legLeft}) {
			leg.z -= lunge;
			leg.xRot += lunge * 0.11F;
		}
		float gulp = Mth.sin(state.ageInTicks * 0.8F) * 0.1F;
		this.reach(state.swallow * ground, -0.35F, 0.35F, -0.1F + gulp, -0.65F - gulp);
	}

	/** Brings body, neck and head this much of the way to these bends, each measured from the part it hangs on. */
	private void reach(final float much, final float bodyBend, final float low, final float high, final float beak) {
		this.body.xRot = Mth.lerp(much, this.body.xRot, bodyBend);
		this.neck.xRot = Mth.lerp(much, this.neck.xRot, low);
		this.neckUpper.xRot = Mth.lerp(much, this.neckUpper.xRot, high);
		this.head.xRot = Mth.lerp(much, this.head.xRot, beak);
	}
}
