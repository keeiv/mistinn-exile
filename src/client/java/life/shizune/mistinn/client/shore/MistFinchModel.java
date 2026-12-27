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
 * 霧雀: a round body, a head, two wings that lie along its sides and open in the air, and a tail. It sits up and looks about in
 * quick turns; in the air it goes as small birds do, a burst of beats that carries it up and a moment with the wings shut in
 * which it falls.
 */
public class MistFinchModel extends EntityModel<MistFinchRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("mist_finch"), "main");
	private static final float QUARTER = Mth.HALF_PI;
	/** A beat, a bound (beats, then wings shut), and how much of a bound is beats. */
	private static final float BEAT = 1.75F;
	private static final float BOUND = 14.0F;
	private static final float BEATING = 0.68F;

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart wingRight;
	private final ModelPart wingLeft;
	private final ModelPart tipRight;
	private final ModelPart tipLeft;
	private final ModelPart tail;

	public MistFinchModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.wingRight = this.body.getChild("wing_right");
		this.wingLeft = this.body.getChild("wing_left");
		this.tipRight = this.wingRight.getChild("tip_right");
		this.tipLeft = this.wingLeft.getChild("tip_left");
		this.tail = this.body.getChild("tail");
	}

	public static LayerDefinition definition() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			// torso
			.texOffs(0, 0).addBox(-1.5F, -1.5F, -2.5F, 3.0F, 3.0F, 5.0F),
			PartPose.offsetAndRotation(0.0F, 22.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("head", CubeListBuilder.create()
			// skull
			.texOffs(16, 0).addBox(-1.5F, -2.0F, -2.5F, 3.0F, 3.0F, 3.0F)
			// beak
			.texOffs(28, 0).addBox(-0.5F, -0.5F, -3.5F, 1.0F, 1.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, -0.5F, -2.5F, 0.0F, 0.0F, 0.0F));
		PartDefinition wingRight = body.addOrReplaceChild("wing_right", CubeListBuilder.create()
			// arm_right
			.texOffs(0, 8).addBox(-4.0F, 0.0F, -1.0F, 4.0F, 1.0F, 4.0F),
			PartPose.offsetAndRotation(-1.5F, -1.0F, -1.0F, 0.0F, 0.0F, 0.0F));
		wingRight.addOrReplaceChild("tip_right", CubeListBuilder.create()
			// hand_right
			.texOffs(0, 13).addBox(-4.0F, 0.0F, -1.0F, 4.0F, 1.0F, 3.0F),
			PartPose.offsetAndRotation(-4.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		PartDefinition wingLeft = body.addOrReplaceChild("wing_left", CubeListBuilder.create()
			// arm_left
			.texOffs(0, 8).mirror().addBox(0.0F, 0.0F, -1.0F, 4.0F, 1.0F, 4.0F),
			PartPose.offsetAndRotation(1.5F, -1.0F, -1.0F, 0.0F, 0.0F, 0.0F));
		wingLeft.addOrReplaceChild("tip_left", CubeListBuilder.create()
			// hand_left
			.texOffs(0, 13).mirror().addBox(0.0F, 0.0F, -1.0F, 4.0F, 1.0F, 3.0F),
			PartPose.offsetAndRotation(4.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
			// fan
			.texOffs(16, 8).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 1.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, -0.5F, 2.5F, 0.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 32, 32);
	}

	@Override
	public void setupAnim(final MistFinchRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks + state.own * 7.0F;
		float bound = age % BOUND / BOUND;
		// shut for the last part of each bound, but never while it is still climbing out of its tree
		float open = state.climb > 0.12F ? 1.0F : Mth.clamp((bound < 0.5F ? bound : BEATING - bound) * BOUND * 0.6F + 0.5F, 0.0F, 1.0F);
		float spread = state.flying * open;
		float beat = age * BEAT;
		float flap = Mth.sin(beat) * 0.95F * spread;
		float fold = 1.0F - spread;
		this.wing(this.wingRight, this.tipRight, 1.0F, fold, flap, Mth.sin(beat - 0.9F) * 0.6F * spread);
		this.wing(this.wingLeft, this.tipLeft, -1.0F, fold, flap, Mth.sin(beat - 0.9F) * 0.6F * spread);
		float sit = 1.0F - state.flying;
		// it sits up, and tips its tail now and then
		this.body.xRot = -0.32F * sit + Mth.clamp(-state.climb * 1.6F, -0.6F, 0.5F) * state.flying;
		this.body.y += -Mth.cos(beat) * 0.35F * spread - 0.9F * sit;
		this.tail.xRot = (0.1F + Mth.square(Math.max(0.0F, Mth.sin(age * 0.11F))) * Mth.sin(age * 0.9F) * 0.18F) * sit;
		this.head.xRot = -this.body.xRot + state.xRot * Mth.DEG_TO_RAD * 0.6F * sit;
		// the head turns in jerks, never smoothly
		this.head.yRot = Math.round(state.yRot / 24.0F) * 24.0F * Mth.DEG_TO_RAD * 0.8F * sit;
		this.head.zRot = Mth.sin(Mth.floor(age / 17.0F) * 2.1F) * 0.22F * sit;
	}

	/** Folded, a wing is turned on edge along the body with its hand shut away; opened, it lies flat and beats. */
	private void wing(final ModelPart arm, final ModelPart hand, final float side, final float fold, final float flap, final float follow) {
		arm.xRot = -QUARTER * fold;
		arm.yRot = QUARTER * side * fold;
		arm.zRot = flap * side;
		hand.zRot = follow * side;
		hand.visible = fold < 0.6F;
	}
}
