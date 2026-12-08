package life.shizune.mistinn.client.wild;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.PoseCarry;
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
 * 赭鷲的模型: a heavy body, a pale ruff round a bare neck, a small bare head with a hooked beak, long wings of two parts
 * with the primaries spread like fingers at the tips, a short square tail and two grey legs. The boxes between the
 * GENERATED markers come from the ochre vulture's model spec together with its 128x64 texture layout; do not edit them
 * by hand.
 * <p>
 * Aloft it holds its wings out flat and a little raised, the tips flexing as it rides the air, its legs drawn back under
 * the tail; climbing, it beats them in deep slow strokes. In a dive the wings sweep back half closed. On its pillar it
 * stands hunched, wings folded along its sides, its head low on its neck and turning now and then.
 */
public class OchreVultureModel extends EntityModel<OchreVultureRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("ochre_vulture"), "main");

	/** How short the folded hands are drawn, as the long primaries lie stacked under one another. */
	private static final float FOLDED = 0.45F;

	private final ModelPart[] all;
	private final ModelPart body;
	private final ModelPart neck;
	private final ModelPart head;
	private final ModelPart wingRight;
	private final ModelPart wingRightTip;
	private final ModelPart wingLeft;
	private final ModelPart wingLeftTip;
	private final ModelPart tail;
	private final ModelPart legRight;
	private final ModelPart legLeft;

	public OchreVultureModel(final ModelPart root) {
		super(root);
		this.all = root.getAllParts().toArray(ModelPart[]::new);
		this.body = root.getChild("body");
		this.neck = this.body.getChild("neck");
		this.head = this.neck.getChild("head");
		this.wingRight = this.body.getChild("wing_right");
		this.wingRightTip = this.wingRight.getChild("wing_right_tip");
		this.wingLeft = this.body.getChild("wing_left");
		this.wingLeftTip = this.wingLeft.getChild("wing_left_tip");
		this.tail = this.body.getChild("tail");
		this.legRight = root.getChild("leg_right");
		this.legLeft = root.getChild("leg_left");
	}

	public static LayerDefinition createBodyLayer() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// torso
			.texOffs(0, 0).addBox(-3.0F, -3.0F, -5.0F, 6.0F, 5.0F, 10.0F),
			PartPose.offsetAndRotation(0.0F, 18.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
			// ruff
			.texOffs(83, 16).addBox(-2.5F, -2.0F, -1.75F, 5.0F, 3.0F, 3.0F)
			// neck_bare
			.texOffs(38, 24).addBox(-1.0F, -2.0F, -3.75F, 2.0F, 2.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, -2.0F, -5.0F, 0.0F, 0.0F, 0.0F));
		neck.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(100, 16).addBox(-1.5F, -1.75F, -3.0F, 3.0F, 3.0F, 3.0F)
			// beak
			.texOffs(81, 24).addBox(-0.5F, -0.75F, -5.0F, 1.0F, 2.0F, 2.0F)
			// hook
			.texOffs(88, 24).addBox(-0.5F, 1.0F, -5.0F, 1.0F, 1.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, -1.5F, -3.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition wingRight = body.addOrReplaceChild("wing_right", CubeListBuilder.create()
			// arm_r
			.texOffs(33, 0).addBox(-9.0F, -0.5F, -2.0F, 9.0F, 1.0F, 7.0F),
			PartPose.offsetAndRotation(-3.0F, -2.5F, -2.0F, 0.0F, 0.0F, 0.0F));
		wingRight.addOrReplaceChild("wing_right_tip", CubeListBuilder.create()
			// hand_r
			.texOffs(0, 16).addBox(-9.0F, -0.5F, -1.75F, 9.0F, 1.0F, 6.0F)
			// fingers_r
			.texOffs(0, 24).addBox(-13.0F, 0.0F, -1.75F, 4.0F, 0.0F, 5.0F),
			PartPose.offsetAndRotation(-9.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition wingLeft = body.addOrReplaceChild("wing_left", CubeListBuilder.create()
			// arm_l
			.texOffs(66, 0).addBox(0.0F, -0.5F, -2.0F, 9.0F, 1.0F, 7.0F),
			PartPose.offsetAndRotation(3.0F, -2.5F, -2.0F, 0.0F, 0.0F, 0.0F));
		wingLeft.addOrReplaceChild("wing_left_tip", CubeListBuilder.create()
			// hand_l
			.texOffs(31, 16).addBox(0.0F, -0.5F, -1.75F, 9.0F, 1.0F, 6.0F)
			// fingers_l
			.texOffs(19, 24).addBox(9.0F, 0.0F, -1.75F, 4.0F, 0.0F, 5.0F),
			PartPose.offsetAndRotation(9.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
			// tail_fan
			.texOffs(62, 16).addBox(-2.5F, -0.5F, 0.0F, 5.0F, 1.0F, 5.0F),
			PartPose.offsetAndRotation(0.0F, -1.0F, 5.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_right", CubeListBuilder.create()
			// shank_r
			.texOffs(49, 24).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F)
			// foot_r
			.texOffs(59, 24).addBox(-1.0F, 3.75F, -2.25F, 2.0F, 1.0F, 3.0F),
			PartPose.offsetAndRotation(-1.5F, 19.5F, 1.0F, 0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_left", CubeListBuilder.create()
			// shank_l
			.texOffs(54, 24).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F)
			// foot_l
			.texOffs(70, 24).addBox(-1.0F, 3.75F, -2.25F, 2.0F, 1.0F, 3.0F),
			PartPose.offsetAndRotation(1.5F, 19.5F, 1.0F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 128, 64);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final OchreVultureRenderState state) {
		super.setupAnim(state);
		float t = state.ageInTicks;
		this.head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.5F;
		switch (state.mode) {
			case PERCH -> this.perch(t);
			case DIVE -> this.stoop(t);
			default -> this.fly(t, state.flap);
		}
		float hand = Mth.lerp(state.fold, 1.0F, FOLDED);
		this.wingRightTip.xScale = hand;
		this.wingLeftTip.xScale = hand;
		PoseCarry.limbs(state.id, state.taken, this.all);
	}

	/** Wings out, the tips flexing; beating in deep slow strokes as much as it labours. */
	private void fly(final float t, final float flap) {
		float glide = 0.12F + Mth.sin(t * 0.07F) * 0.04F;
		float stroke = Mth.sin(t * 0.45F) * 0.9F * flap;
		float lift = glide + stroke;
		this.wingRight.zRot = lift;
		this.wingLeft.zRot = -lift;
		// the hand lags behind the arm on each stroke, and curls up at the tip as it glides
		float tip = 0.18F + Mth.sin(t * 0.45F - 0.9F) * 0.5F * flap + Mth.sin(t * 0.11F) * 0.05F;
		this.wingRightTip.zRot = tip;
		this.wingLeftTip.zRot = -tip;
		this.wingRight.yRot = 0.0F;
		this.wingLeft.yRot = 0.0F;
		this.wingRightTip.yRot = 0.0F;
		this.wingLeftTip.yRot = 0.0F;
		this.tail.xRot = Mth.sin(t * 0.05F) * 0.08F;
		this.legRight.xRot = 1.3F;
		this.legLeft.xRot = 1.3F;
		this.neck.xRot = -0.15F;
		this.head.xRot = 0.35F;
		this.body.xRot = 0.0F;
	}

	/** Stooping: wings swept back half closed, the tips folded in, legs ready under it. */
	private void stoop(final float t) {
		float shiver = Mth.sin(t * 1.6F) * 0.04F;
		this.wingRight.zRot = 0.25F + shiver;
		this.wingLeft.zRot = -0.25F - shiver;
		this.wingRight.yRot = 0.85F;
		this.wingLeft.yRot = -0.85F;
		this.wingRightTip.zRot = 0.1F;
		this.wingLeftTip.zRot = -0.1F;
		this.wingRightTip.yRot = 0.7F;
		this.wingLeftTip.yRot = -0.7F;
		this.tail.xRot = -0.2F;
		this.legRight.xRot = 0.5F;
		this.legLeft.xRot = 0.5F;
		this.neck.xRot = 0.1F;
		this.head.xRot = 0.2F;
		this.body.xRot = 0.0F;
	}

	/**
	 * Perched: hunched, the wings laid back flat along the top of the back with their trailing edges over the spine and
	 * the hands drawn in short behind, past the tail as a vulture's do; the head low.
	 */
	private void perch(final float t) {
		this.body.xRot = -0.3F;
		this.wingRight.yRot = 1.5F;
		this.wingLeft.yRot = -1.5F;
		this.wingRight.zRot = -0.22F;
		this.wingLeft.zRot = 0.22F;
		this.wingRightTip.yRot = 0.0F;
		this.wingLeftTip.yRot = 0.0F;
		this.wingRightTip.zRot = 0.0F;
		this.wingLeftTip.zRot = 0.0F;
		this.tail.xRot = 0.35F;
		this.legRight.xRot = 0.0F;
		this.legLeft.xRot = 0.0F;
		// the neck sunk into the ruff, now and then a look about
		this.neck.xRot = 0.55F;
		this.head.xRot = -0.2F;
		this.head.yRot += Mth.sin(t * 0.04F) * Mth.sin(t * 0.013F) * 0.6F;
	}
}
