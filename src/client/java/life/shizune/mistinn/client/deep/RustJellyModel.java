package life.shizune.mistinn.client.deep;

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
 * 鏽潮水母的模型: a bell of a wide thin skirt, a body and a dome with a knob on top; four heavy tendrils in two lengths
 * at the corners, four thin strands between them, and two crossed frills hanging from the middle. The boxes between the
 * GENERATED markers come from the rust jelly's model spec together with its 64x64 texture layout; do not edit them by
 * hand. The spec draws it from the ground up; here the bell is brought down to where the creature is, so that its
 * tendrils hang below it.
 * <p>
 * The bell pulses slowly, wider and lower as it closes; the tendrils and strands sway after it, each a little behind
 * the last. Holding a hunter, the tendrils draw in under the bell and curl.
 */
public class RustJellyModel extends EntityModel<RustJellyRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("rust_jelly"), "main");

	private final ModelPart bell;
	private final ModelPart frills;
	private final ModelPart[] tendrils = new ModelPart[4];
	private final ModelPart[] lows = new ModelPart[4];
	private final ModelPart[] strands = new ModelPart[4];

	public RustJellyModel(final ModelPart root) {
		super(root);
		this.bell = root.getChild("bell");
		this.frills = this.bell.getChild("frills");
		String[] corners = {"fr", "fl", "br", "bl"};
		for (int i = 0; i < 4; i++) {
			this.tendrils[i] = this.bell.getChild("tendril_" + corners[i]);
			this.lows[i] = this.tendrils[i].getChild("tendril_" + corners[i] + "_low");
		}
		String[] sides = {"front", "back", "right", "left"};
		for (int i = 0; i < 4; i++) {
			this.strands[i] = this.bell.getChild("strand_" + sides[i]);
		}
	}

	public static LayerDefinition definition() {
		// BEGIN GENERATED LAYER
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition bell = root.addOrReplaceChild("bell", CubeListBuilder.create()
			// skirt
			.texOffs(0, 17).addBox(-5.0F, -1.0F, -5.0F, 10.0F, 1.0F, 10.0F)
			// body
			.texOffs(11, 0).addBox(-4.0F, -5.0F, -4.0F, 8.0F, 4.0F, 8.0F)
			// dome
			.texOffs(25, 29).addBox(-3.0F, -7.0F, -3.0F, 6.0F, 2.0F, 6.0F)
			// knob
			.texOffs(5, 39).addBox(-1.0F, -8.0F, -1.0F, 2.0F, 1.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, 0.0F));
		bell.addOrReplaceChild("frills", CubeListBuilder.create()
			// frill_a
			.texOffs(0, 0).addBox(0.0F, 0.0F, -2.5F, 0.0F, 11.0F, 5.0F)
			// frill_b
			.texOffs(41, 17).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 11.0F, 0.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.7854F, 0.0F));
		PartDefinition tendrilFr = bell.addOrReplaceChild("tendril_fr", CubeListBuilder.create()
			// upper_fr
			.texOffs(50, 29).addBox(-0.5F, -0.75F, -0.5F, 1.0F, 7.0F, 1.0F),
			PartPose.offsetAndRotation(-3.5F, 0.0F, -3.5F, -0.0698F, 0.0F, 0.1047F));
		tendrilFr.addOrReplaceChild("tendril_fr_low", CubeListBuilder.create()
			// lower_fr
			.texOffs(0, 29).addBox(-0.5F, -0.75F, -0.5F, 1.0F, 8.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.1047F, 0.0F, -0.1571F));
		PartDefinition tendrilFl = bell.addOrReplaceChild("tendril_fl", CubeListBuilder.create()
			// upper_fl
			.texOffs(55, 29).addBox(-0.5F, -0.75F, -0.5F, 1.0F, 7.0F, 1.0F),
			PartPose.offsetAndRotation(3.5F, 0.0F, -3.5F, -0.0698F, 0.0F, -0.1047F));
		tendrilFl.addOrReplaceChild("tendril_fl_low", CubeListBuilder.create()
			// lower_fl
			.texOffs(5, 29).addBox(-0.5F, -0.75F, -0.5F, 1.0F, 8.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, 0.1047F, 0.0F, 0.1571F));
		PartDefinition tendrilBr = bell.addOrReplaceChild("tendril_br", CubeListBuilder.create()
			// upper_br
			.texOffs(60, 29).addBox(-0.5F, -0.75F, -0.5F, 1.0F, 7.0F, 1.0F),
			PartPose.offsetAndRotation(-3.5F, 0.0F, 3.5F, 0.0698F, 0.0F, 0.1047F));
		tendrilBr.addOrReplaceChild("tendril_br_low", CubeListBuilder.create()
			// lower_br
			.texOffs(10, 29).addBox(-0.5F, -0.75F, -0.5F, 1.0F, 8.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, -0.1047F, 0.0F, -0.1571F));
		PartDefinition tendrilBl = bell.addOrReplaceChild("tendril_bl", CubeListBuilder.create()
			// upper_bl
			.texOffs(0, 39).addBox(-0.5F, -0.75F, -0.5F, 1.0F, 7.0F, 1.0F),
			PartPose.offsetAndRotation(3.5F, 0.0F, 3.5F, 0.0698F, 0.0F, -0.1047F));
		tendrilBl.addOrReplaceChild("tendril_bl_low", CubeListBuilder.create()
			// lower_bl
			.texOffs(15, 29).addBox(-0.5F, -0.75F, -0.5F, 1.0F, 8.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 6.0F, 0.0F, -0.1047F, 0.0F, 0.1571F));
		bell.addOrReplaceChild("strand_front", CubeListBuilder.create()
			// strand_f
			.texOffs(52, 17).addBox(-0.5F, -0.75F, -0.5F, 1.0F, 10.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, -4.5F, 0.0873F, 0.0F, 0.0F));
		bell.addOrReplaceChild("strand_back", CubeListBuilder.create()
			// strand_b
			.texOffs(57, 17).addBox(-0.5F, -0.75F, -0.5F, 1.0F, 9.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 4.5F, -0.0873F, 0.0F, 0.0F));
		bell.addOrReplaceChild("strand_right", CubeListBuilder.create()
			// strand_r
			.texOffs(20, 29).addBox(-0.5F, -0.75F, -0.5F, 1.0F, 8.0F, 1.0F),
			PartPose.offsetAndRotation(-4.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0873F));
		bell.addOrReplaceChild("strand_left", CubeListBuilder.create()
			// strand_l
			.texOffs(44, 0).addBox(-0.5F, -0.75F, -0.5F, 1.0F, 11.0F, 1.0F),
			PartPose.offsetAndRotation(4.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.0873F));
		return LayerDefinition.create(mesh, 64, 64);
		// END GENERATED LAYER
	}

	@Override
	public void setupAnim(final RustJellyRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		// the spec stands it on the ground; the creature is its bell
		this.bell.y += 16.0F;
		float pulse = Mth.sin(age * 0.12F);
		this.bell.xScale = 1.0F + pulse * 0.06F;
		this.bell.zScale = 1.0F + pulse * 0.06F;
		this.bell.yScale = 1.0F - pulse * 0.05F;
		float hold = state.holding ? 1.0F : 0.0F;
		for (int i = 0; i < 4; i++) {
			float lag = i * 0.9F;
			// front corners lean back and the back ones forward to draw in; right and left likewise
			float inX = i < 2 ? -1.0F : 1.0F;
			float inZ = i % 2 == 0 ? 1.0F : -1.0F;
			this.tendrils[i].xRot += Mth.sin(age * 0.07F + lag) * 0.12F + inX * hold * 0.35F;
			this.tendrils[i].zRot += Mth.cos(age * 0.06F + lag) * 0.1F + inZ * hold * 0.35F;
			this.lows[i].xRot += Mth.sin(age * 0.07F + lag + 0.8F) * 0.2F + inX * hold * 0.6F;
			this.lows[i].zRot += Mth.cos(age * 0.06F + lag + 0.8F) * 0.15F + inZ * hold * 0.6F;
			this.strands[i].xRot += Mth.sin(age * 0.09F + lag + 2.0F) * 0.16F;
			this.strands[i].zRot += Mth.cos(age * 0.08F + lag + 1.0F) * 0.16F;
		}
		this.frills.yRot += Mth.sin(age * 0.03F) * 0.3F;
		this.frills.xRot += Mth.sin(age * 0.05F + 1.0F) * 0.06F;
	}
}
