package life.shizune.mistinn.client.home;

import life.shizune.mistinn.Mistinn;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** 練習樁: two crossed boards that stay put, a stake that leans, and a bundle of straw that leans further. */
public class PracticePostModel extends EntityModel<PracticePostRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("practice_post"), "main");
	/** How far the stake goes over at the most, in radians, and how much further the straw on it. */
	private static final float OVER = 0.16F;
	private static final float LAGS = 0.55F;

	private final ModelPart stake;
	private final ModelPart straw;

	public PracticePostModel(final ModelPart root) {
		super(root);
		this.stake = root.getChild("stake");
		this.straw = this.stake.getChild("straw");
	}

	public static LayerDefinition definition() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("boards", CubeListBuilder.create().texOffs(8, 20).addBox(-7.0F, -2.0F, -1.5F, 14.0F, 2.0F, 3.0F)
			.texOffs(8, 25).addBox(-1.5F, -1.0F, -7.0F, 3.0F, 1.0F, 14.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
		PartDefinition stake = root.addOrReplaceChild("stake", CubeListBuilder.create().texOffs(0, 20).addBox(-1.0F, -12.0F, -1.0F, 2.0F, 11.0F, 2.0F),
			PartPose.offset(0.0F, 24.0F, 0.0F));
		stake.addOrReplaceChild("straw", CubeListBuilder.create()
			.texOffs(0, 0).addBox(-4.0F, -11.0F, -2.5F, 8.0F, 11.0F, 5.0F)
			.texOffs(26, 0).addBox(-3.0F, -18.0F, -3.0F, 6.0F, 7.0F, 6.0F)
			.texOffs(0, 16).addBox(-10.0F, -9.0F, -1.0F, 20.0F, 2.0F, 2.0F)
			.texOffs(44, 16).addBox(-9.0F, -10.0F, -1.5F, 4.0F, 4.0F, 3.0F)
			.texOffs(44, 16).mirror().addBox(5.0F, -10.0F, -1.5F, 4.0F, 4.0F, 3.0F), PartPose.offset(0.0F, -12.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(final PracticePostRenderState state) {
		super.setupAnim(state);
		// up is down in here, so going over towards +z is a turn of -x about, and towards +x one of +z
		this.stake.xRot = -state.leanZ * OVER;
		this.stake.zRot = state.leanX * OVER;
		this.straw.xRot = this.stake.xRot * LAGS;
		this.straw.zRot = this.stake.zRot * LAGS;
	}
}
