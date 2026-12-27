package life.shizune.mistinn.client.wendrake;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The wendrake's boxes, written out from its Blockbench model together with the layout of its 256x128 skin; do not edit them by hand. */
final class WendrakeLayer {
	private WendrakeLayer() {
	}

	static LayerDefinition create() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
			.texOffs(41, 0).addBox(-4.5F, -4.0F, -2.0F, 9.0F, 9.0F, 10.0F)
			.texOffs(107, 80).addBox(-3.5F, -4.0F, 8.0F, 7.0F, 7.0F, 3.0F)
			.texOffs(82, 68).addBox(-3.5F, 5.0F, -3.0F, 7.0F, 2.0F, 9.0F, new CubeDeformation(0.06F))
			.texOffs(101, 55).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 1.0F, 11.0F)
			.texOffs(83, 39).addBox(-5.5F, -3.0F, 1.0F, 1.0F, 6.0F, 8.0F)
			.texOffs(83, 39).mirror().addBox(4.5F, -3.0F, 1.0F, 1.0F, 6.0F, 8.0F).mirror(false),
			PartPose.offsetAndRotation(0.0F, -3.0F, 3.0F, 0.0F, 0.0F, 0.0F));
		body.addOrReplaceChild("rump_fan", CubeListBuilder.create()
			.texOffs(109, 92).addBox(-3.0F, -0.5F, 0.0F, 6.0F, 1.0F, 7.0F),
			PartPose.offsetAndRotation(0.0F, -4.0F, 8.0F, 0.2443F, 0.0F, 0.0F));
		body.addOrReplaceChild("rump_fan_right", CubeListBuilder.create()
			.texOffs(186, 92).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 1.0F, 7.0F),
			PartPose.offsetAndRotation(-3.0F, -3.0F, 8.0F, 0.1745F, 0.2793F, 0.2443F));
		body.addOrReplaceChild("rump_fan_left", CubeListBuilder.create()
			.texOffs(186, 92).mirror().addBox(-1.5F, 0.0F, 0.0F, 3.0F, 1.0F, 7.0F).mirror(false),
			PartPose.offsetAndRotation(3.0F, -3.0F, 8.0F, 0.1745F, -0.2793F, -0.2443F));
		PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
			.texOffs(0, 0).addBox(-5.0F, -4.0F, -10.0F, 10.0F, 11.0F, 10.0F)
			.texOffs(115, 39).addBox(-4.0F, 4.0F, -11.0F, 8.0F, 5.0F, 8.0F)
			.texOffs(43, 68).addBox(-5.5F, -5.0F, -9.0F, 11.0F, 3.0F, 8.0F, new CubeDeformation(0.06F))
			.texOffs(121, 102).addBox(-2.5F, -6.0F, -8.0F, 5.0F, 1.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, -2.0F, 0.0F, 0.0F, 0.0F));
		chest.addOrReplaceChild("ruff", CubeListBuilder.create()
			.texOffs(177, 68).addBox(-4.5F, 0.0F, -3.0F, 9.0F, 8.0F, 3.0F)
			.texOffs(50, 92).addBox(-3.5F, 5.5F, -4.0F, 7.0F, 6.0F, 3.0F)
			.texOffs(216, 111).addBox(-2.0F, 10.5F, -3.0F, 4.0F, 3.0F, 2.0F, new CubeDeformation(0.06F)),
			PartPose.offsetAndRotation(0.0F, -2.0F, -10.0F, 0.1047F, 0.0F, 0.0F));
		chest.addOrReplaceChild("ruff_right", CubeListBuilder.create()
			.texOffs(203, 55).addBox(-0.5F, 0.0F, -3.0F, 1.0F, 7.0F, 5.0F),
			PartPose.offsetAndRotation(-4.5F, -1.0F, -9.0F, 0.0F, -0.2443F, 0.1047F));
		chest.addOrReplaceChild("ruff_left", CubeListBuilder.create()
			.texOffs(203, 55).mirror().addBox(-0.5F, 0.0F, -3.0F, 1.0F, 7.0F, 5.0F).mirror(false),
			PartPose.offsetAndRotation(4.5F, -1.0F, -9.0F, 0.0F, 0.2443F, -0.1047F));
		PartDefinition neck1 = chest.addOrReplaceChild("neck_1", CubeListBuilder.create()
			.texOffs(214, 22).addBox(-3.0F, -3.5F, -8.0F, 6.0F, 7.0F, 8.0F)
			.texOffs(80, 80).addBox(-3.5F, 1.0F, -7.0F, 7.0F, 4.0F, 6.0F)
			.texOffs(71, 92).addBox(-1.0F, -5.5F, -7.0F, 2.0F, 2.0F, 7.0F),
			PartPose.offsetAndRotation(0.0F, -1.0F, -9.0F, -0.6632F, 0.0F, 0.0F));
		PartDefinition neck2 = neck1.addOrReplaceChild("neck_2", CubeListBuilder.create()
			.texOffs(148, 39).addBox(-2.5F, -2.5F, -7.0F, 5.0F, 5.0F, 8.0F)
			.texOffs(163, 92).addBox(-3.0F, 1.0F, -5.0F, 6.0F, 3.0F, 5.0F, new CubeDeformation(0.06F))
			.texOffs(0, 102).addBox(-1.0F, -4.5F, -6.0F, 2.0F, 2.0F, 6.0F, new CubeDeformation(0.06F)),
			PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, -0.4712F, 0.0F, 0.0F));
		PartDefinition neck3 = neck2.addOrReplaceChild("neck_3", CubeListBuilder.create()
			.texOffs(202, 68).addBox(-2.0F, -2.0F, -6.5F, 4.0F, 4.0F, 7.0F, new CubeDeformation(0.06F))
			.texOffs(144, 102).addBox(-1.0F, -3.0F, -5.5F, 2.0F, 1.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, -6.5F, 0.1222F, 0.0F, 0.0F));
		PartDefinition head = neck3.addOrReplaceChild("head", CubeListBuilder.create()
			.texOffs(132, 55).addBox(-2.5F, -3.0F, -5.5F, 5.0F, 5.0F, 7.0F, new CubeDeformation(0.06F))
			.texOffs(21, 111).addBox(-3.5F, -3.5F, -6.5F, 2.0F, 1.0F, 5.0F)
			.texOffs(21, 111).mirror().addBox(1.5F, -3.5F, -6.5F, 2.0F, 1.0F, 5.0F).mirror(false)
			.texOffs(191, 102).addBox(-3.5F, -0.5F, -3.5F, 1.0F, 3.0F, 4.0F)
			.texOffs(191, 102).mirror().addBox(2.5F, -0.5F, -3.5F, 1.0F, 3.0F, 4.0F).mirror(false)
			.texOffs(90, 92).addBox(-1.5F, -2.0F, -11.5F, 3.0F, 3.0F, 6.0F)
			.texOffs(66, 111).addBox(-0.5F, -3.0F, -10.5F, 1.0F, 1.0F, 5.0F)
			.texOffs(33, 118).addBox(-1.0F, -1.0F, -13.5F, 2.0F, 3.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, -6.0F, 1.0821F, 0.0F, 0.0F));
		head.addOrReplaceChild("lid_right", CubeListBuilder.create()
			.texOffs(113, 118).addBox(0.0F, -1.0F, -1.0F, 0.0F, 2.0F, 2.0F),
			PartPose.offsetAndRotation(-2.55F, -2.0F, -3.5F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("lid_left", CubeListBuilder.create()
			.texOffs(113, 118).mirror().addBox(0.0F, -1.0F, -1.0F, 0.0F, 2.0F, 2.0F).mirror(false),
			PartPose.offsetAndRotation(2.55F, -2.0F, -3.5F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("jaw", CubeListBuilder.create()
			.texOffs(207, 92).addBox(-2.0F, 0.0F, -5.0F, 4.0F, 2.0F, 6.0F)
			.texOffs(36, 111).addBox(-1.0F, 0.0F, -10.0F, 2.0F, 1.0F, 5.0F)
			.texOffs(157, 111).addBox(-1.0F, 2.0F, -4.0F, 2.0F, 3.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, 1.5F, -0.5F, 0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("horn_right", CubeListBuilder.create()
			.texOffs(79, 111).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 5.0F)
			.texOffs(0, 118).addBox(-0.5F, -1.0F, 3.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.06F)),
			PartPose.offsetAndRotation(-2.0F, -3.0F, -1.5F, 0.2793F, 0.1745F, 0.0F));
		head.addOrReplaceChild("horn_left", CubeListBuilder.create()
			.texOffs(79, 111).mirror().addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 5.0F).mirror(false)
			.texOffs(0, 118).mirror().addBox(-0.5F, -1.0F, 3.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.06F)).mirror(false),
			PartPose.offsetAndRotation(2.0F, -3.0F, -1.5F, 0.2793F, -0.1745F, 0.0F));
		PartDefinition crest = head.addOrReplaceChild("crest", CubeListBuilder.create()
			.texOffs(0, 80).addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 9.0F),
			PartPose.offsetAndRotation(0.0F, -2.5F, 0.5F, 0.4189F, 0.0F, 0.0F));
		crest.addOrReplaceChild("crest_tip", CubeListBuilder.create()
			.texOffs(17, 102).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 7.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 9.0F, -0.2443F, 0.0F, 0.0F));
		PartDefinition crestRight = head.addOrReplaceChild("crest_right", CubeListBuilder.create()
			.texOffs(128, 80).addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 8.0F),
			PartPose.offsetAndRotation(-2.0F, -1.5F, 0.5F, 0.2094F, -0.2094F, 0.0F));
		crestRight.addOrReplaceChild("crest_tip_right", CubeListBuilder.create()
			.texOffs(161, 102).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 6.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 8.0F, -0.2094F, -0.1047F, 0.0F));
		PartDefinition crestLeft = head.addOrReplaceChild("crest_left", CubeListBuilder.create()
			.texOffs(128, 80).mirror().addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 8.0F).mirror(false),
			PartPose.offsetAndRotation(2.0F, -1.5F, 0.5F, 0.2094F, 0.2094F, 0.0F));
		crestLeft.addOrReplaceChild("crest_tip_left", CubeListBuilder.create()
			.texOffs(161, 102).mirror().addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 6.0F).mirror(false),
			PartPose.offsetAndRotation(0.0F, 0.0F, 8.0F, -0.2094F, 0.1047F, 0.0F));
		head.addOrReplaceChild("tuft_right", CubeListBuilder.create()
			.texOffs(51, 102).addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 6.0F),
			PartPose.offsetAndRotation(-3.0F, 0.5F, 0.5F, -0.1745F, -0.384F, 0.0F));
		head.addOrReplaceChild("tuft_left", CubeListBuilder.create()
			.texOffs(51, 102).mirror().addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 6.0F).mirror(false),
			PartPose.offsetAndRotation(3.0F, 0.5F, 0.5F, -0.1745F, 0.384F, 0.0F));
		head.addOrReplaceChild("bridle", CubeListBuilder.create()
			.texOffs(11, 118).addBox(-2.0F, -2.5F, -3.0F, 4.0F, 4.0F, 1.0F)
			.texOffs(176, 102).addBox(-3.0F, -3.5F, 5.0F, 6.0F, 6.0F, 1.0F, new CubeDeformation(0.06F))
			.texOffs(158, 118).addBox(-3.0F, -0.5F, -3.0F, 1.0F, 1.0F, 1.0F)
			.texOffs(158, 118).mirror().addBox(2.0F, -0.5F, -3.0F, 1.0F, 1.0F, 1.0F).mirror(false),
			PartPose.offsetAndRotation(0.0F, 0.0F, -5.5F, 0.0F, 0.0F, 0.0F));
		PartDefinition collar = neck1.addOrReplaceChild("collar", CubeListBuilder.create()
			.texOffs(21, 80).addBox(-4.0F, -4.25F, -1.0F, 8.0F, 10.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, -3.0F, 0.0F, 0.0F, 0.0F));
		collar.addOrReplaceChild("bell", CubeListBuilder.create()
			.texOffs(92, 111).addBox(-1.5F, 0.5F, -1.5F, 3.0F, 3.0F, 3.0F)
			.texOffs(163, 118).addBox(-0.5F, 3.5F, -0.5F, 1.0F, 1.0F, 1.0F),
			PartPose.offsetAndRotation(0.0F, 5.0F, -0.5F, 0.6632F, 0.0F, 0.0F));
		PartDefinition wingRight = chest.addOrReplaceChild("wing_right", CubeListBuilder.create(),
			PartPose.offsetAndRotation(-6.0F, -1.5F, -7.0F, 1.5708F, 1.4486F, 0.0F));
		PartDefinition armRight = wingRight.addOrReplaceChild("arm_right", CubeListBuilder.create()
			.texOffs(229, 102).addBox(-9.0F, -1.5F, -1.5F, 9.0F, 3.0F, 3.0F, new CubeDeformation(0.06F))
			.texOffs(168, 111).addBox(-9.0F, -2.0F, -1.0F, 9.0F, 1.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.4363F, 0.0F));
		PartDefinition foreRight = armRight.addOrReplaceChild("fore_right", CubeListBuilder.create()
			.texOffs(42, 118).addBox(-11.0F, -1.0F, -1.0F, 11.0F, 2.0F, 2.0F, new CubeDeformation(0.06F))
			.texOffs(86, 102).addBox(-11.0F, -1.5F, -1.5F, 11.0F, 1.0F, 6.0F),
			PartPose.offsetAndRotation(-9.0F, 0.0F, 0.0F, 0.0F, -2.4435F, 0.0F));
		PartDefinition handRight = foreRight.addOrReplaceChild("hand_right", CubeListBuilder.create()
			.texOffs(69, 118).addBox(-6.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F)
			.texOffs(195, 111).addBox(-6.0F, -1.5F, -0.5F, 6.0F, 1.0F, 4.0F, new CubeDeformation(0.06F))
			.texOffs(86, 118).addBox(-1.0F, 0.0F, -4.0F, 1.0F, 1.0F, 3.0F)
			.texOffs(123, 118).addBox(-5.5F, 0.0F, -3.0F, 1.0F, 1.0F, 2.0F),
			PartPose.offsetAndRotation(-11.0F, 0.0F, 0.0F, 0.0F, 2.7925F, 0.0F));
		handRight.addOrReplaceChild("pri_1_right", CubeListBuilder.create()
			.texOffs(82, 22).addBox(-1.5F, 0.6F, 0.0F, 3.0F, 0.0F, 16.0F),
			PartPose.offsetAndRotation(-0.5F, 0.0F, 0.5F, 0.0F, -1.6057F, 0.0F));
		handRight.addOrReplaceChild("pri_2_right", CubeListBuilder.create()
			.texOffs(166, 0).addBox(-1.5F, 0.78F, 0.0F, 3.0F, 0.0F, 17.0F),
			PartPose.offsetAndRotation(-2.0F, 0.0F, 0.5F, 0.0F, -1.6493F, 0.0F));
		handRight.addOrReplaceChild("pri_3_right", CubeListBuilder.create()
			.texOffs(80, 0).addBox(-1.5F, 0.96F, 0.0F, 3.0F, 0.0F, 18.0F),
			PartPose.offsetAndRotation(-3.5F, 0.0F, 0.5F, 0.0F, -1.693F, 0.0F));
		handRight.addOrReplaceChild("pri_4_right", CubeListBuilder.create()
			.texOffs(123, 0).addBox(-1.5F, 1.14F, 0.0F, 3.0F, 0.0F, 18.0F),
			PartPose.offsetAndRotation(-5.0F, 0.0F, 0.5F, 0.0F, -1.7366F, 0.0F));
		handRight.addOrReplaceChild("pri_5_right", CubeListBuilder.create()
			.texOffs(207, 0).addBox(-1.5F, 1.32F, 0.0F, 3.0F, 0.0F, 17.0F),
			PartPose.offsetAndRotation(-6.0F, 0.0F, 0.5F, 0.0F, -1.7802F, 0.0F));
		foreRight.addOrReplaceChild("sec_1_right", CubeListBuilder.create()
			.texOffs(19, 39).addBox(-2.0F, -0.2F, 0.0F, 4.0F, 0.0F, 14.0F),
			PartPose.offsetAndRotation(-1.5F, 0.0F, 1.0F, 0.0F, 1.0123F, 0.0F));
		foreRight.addOrReplaceChild("sec_2_right", CubeListBuilder.create()
			.texOffs(144, 22).addBox(-2.0F, -0.02F, 0.0F, 4.0F, 0.0F, 15.0F),
			PartPose.offsetAndRotation(-4.0F, 0.0F, 1.0F, 0.0F, 1.0647F, 0.0F));
		foreRight.addOrReplaceChild("sec_3_right", CubeListBuilder.create()
			.texOffs(0, 22).addBox(-2.0F, 0.16F, 0.0F, 4.0F, 0.0F, 16.0F),
			PartPose.offsetAndRotation(-6.5F, 0.0F, 1.0F, 0.0F, 1.117F, 0.0F));
		foreRight.addOrReplaceChild("sec_4_right", CubeListBuilder.create()
			.texOffs(41, 22).addBox(-2.0F, 0.34F, 0.0F, 4.0F, 0.0F, 16.0F),
			PartPose.offsetAndRotation(-9.0F, 0.0F, 1.0F, 0.0F, 1.1694F, 0.0F));
		armRight.addOrReplaceChild("ter_1_right", CubeListBuilder.create()
			.texOffs(115, 68).addBox(-2.0F, -0.9F, 0.0F, 4.0F, 0.0F, 11.0F),
			PartPose.offsetAndRotation(-2.0F, 0.0F, 1.0F, 0.0F, -1.1519F, 0.0F));
		armRight.addOrReplaceChild("ter_2_right", CubeListBuilder.create()
			.texOffs(35, 55).addBox(-2.0F, -0.72F, 0.0F, 4.0F, 0.0F, 12.0F),
			PartPose.offsetAndRotation(-5.0F, 0.0F, 1.0F, 0.0F, -1.2217F, 0.0F));
		armRight.addOrReplaceChild("ter_3_right", CubeListBuilder.create()
			.texOffs(68, 55).addBox(-2.0F, -0.54F, 0.0F, 4.0F, 0.0F, 12.0F),
			PartPose.offsetAndRotation(-8.0F, 0.0F, 1.0F, 0.0F, -1.2915F, 0.0F));
		PartDefinition wingLeft = chest.addOrReplaceChild("wing_left", CubeListBuilder.create(),
			PartPose.offsetAndRotation(6.0F, -1.5F, -7.0F, 1.5708F, -1.4486F, 0.0F));
		PartDefinition armLeft = wingLeft.addOrReplaceChild("arm_left", CubeListBuilder.create()
			.texOffs(229, 102).mirror().addBox(0.0F, -1.5F, -1.5F, 9.0F, 3.0F, 3.0F, new CubeDeformation(0.06F)).mirror(false)
			.texOffs(168, 111).mirror().addBox(0.0F, -2.0F, -1.0F, 9.0F, 1.0F, 4.0F).mirror(false),
			PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.4363F, 0.0F));
		PartDefinition foreLeft = armLeft.addOrReplaceChild("fore_left", CubeListBuilder.create()
			.texOffs(42, 118).mirror().addBox(0.0F, -1.0F, -1.0F, 11.0F, 2.0F, 2.0F, new CubeDeformation(0.06F)).mirror(false)
			.texOffs(86, 102).mirror().addBox(0.0F, -1.5F, -1.5F, 11.0F, 1.0F, 6.0F).mirror(false),
			PartPose.offsetAndRotation(9.0F, 0.0F, 0.0F, 0.0F, 2.4435F, 0.0F));
		PartDefinition handLeft = foreLeft.addOrReplaceChild("hand_left", CubeListBuilder.create()
			.texOffs(69, 118).mirror().addBox(0.0F, -1.0F, -1.0F, 6.0F, 2.0F, 2.0F).mirror(false)
			.texOffs(195, 111).mirror().addBox(0.0F, -1.5F, -0.5F, 6.0F, 1.0F, 4.0F, new CubeDeformation(0.06F)).mirror(false)
			.texOffs(86, 118).mirror().addBox(0.0F, 0.0F, -4.0F, 1.0F, 1.0F, 3.0F).mirror(false)
			.texOffs(123, 118).mirror().addBox(4.5F, 0.0F, -3.0F, 1.0F, 1.0F, 2.0F).mirror(false),
			PartPose.offsetAndRotation(11.0F, 0.0F, 0.0F, 0.0F, -2.7925F, 0.0F));
		handLeft.addOrReplaceChild("pri_1_left", CubeListBuilder.create()
			.texOffs(82, 22).mirror().addBox(-1.5F, 0.6F, 0.0F, 3.0F, 0.0F, 16.0F).mirror(false),
			PartPose.offsetAndRotation(0.5F, 0.0F, 0.5F, 0.0F, 1.6057F, 0.0F));
		handLeft.addOrReplaceChild("pri_2_left", CubeListBuilder.create()
			.texOffs(166, 0).mirror().addBox(-1.5F, 0.78F, 0.0F, 3.0F, 0.0F, 17.0F).mirror(false),
			PartPose.offsetAndRotation(2.0F, 0.0F, 0.5F, 0.0F, 1.6493F, 0.0F));
		handLeft.addOrReplaceChild("pri_3_left", CubeListBuilder.create()
			.texOffs(80, 0).mirror().addBox(-1.5F, 0.96F, 0.0F, 3.0F, 0.0F, 18.0F).mirror(false),
			PartPose.offsetAndRotation(3.5F, 0.0F, 0.5F, 0.0F, 1.693F, 0.0F));
		handLeft.addOrReplaceChild("pri_4_left", CubeListBuilder.create()
			.texOffs(123, 0).mirror().addBox(-1.5F, 1.14F, 0.0F, 3.0F, 0.0F, 18.0F).mirror(false),
			PartPose.offsetAndRotation(5.0F, 0.0F, 0.5F, 0.0F, 1.7366F, 0.0F));
		handLeft.addOrReplaceChild("pri_5_left", CubeListBuilder.create()
			.texOffs(207, 0).mirror().addBox(-1.5F, 1.32F, 0.0F, 3.0F, 0.0F, 17.0F).mirror(false),
			PartPose.offsetAndRotation(6.0F, 0.0F, 0.5F, 0.0F, 1.7802F, 0.0F));
		foreLeft.addOrReplaceChild("sec_1_left", CubeListBuilder.create()
			.texOffs(19, 39).mirror().addBox(-2.0F, -0.2F, 0.0F, 4.0F, 0.0F, 14.0F).mirror(false),
			PartPose.offsetAndRotation(1.5F, 0.0F, 1.0F, 0.0F, -1.0123F, 0.0F));
		foreLeft.addOrReplaceChild("sec_2_left", CubeListBuilder.create()
			.texOffs(144, 22).mirror().addBox(-2.0F, -0.02F, 0.0F, 4.0F, 0.0F, 15.0F).mirror(false),
			PartPose.offsetAndRotation(4.0F, 0.0F, 1.0F, 0.0F, -1.0647F, 0.0F));
		foreLeft.addOrReplaceChild("sec_3_left", CubeListBuilder.create()
			.texOffs(0, 22).mirror().addBox(-2.0F, 0.16F, 0.0F, 4.0F, 0.0F, 16.0F).mirror(false),
			PartPose.offsetAndRotation(6.5F, 0.0F, 1.0F, 0.0F, -1.117F, 0.0F));
		foreLeft.addOrReplaceChild("sec_4_left", CubeListBuilder.create()
			.texOffs(41, 22).mirror().addBox(-2.0F, 0.34F, 0.0F, 4.0F, 0.0F, 16.0F).mirror(false),
			PartPose.offsetAndRotation(9.0F, 0.0F, 1.0F, 0.0F, -1.1694F, 0.0F));
		armLeft.addOrReplaceChild("ter_1_left", CubeListBuilder.create()
			.texOffs(115, 68).mirror().addBox(-2.0F, -0.9F, 0.0F, 4.0F, 0.0F, 11.0F).mirror(false),
			PartPose.offsetAndRotation(2.0F, 0.0F, 1.0F, 0.0F, 1.1519F, 0.0F));
		armLeft.addOrReplaceChild("ter_2_left", CubeListBuilder.create()
			.texOffs(35, 55).mirror().addBox(-2.0F, -0.72F, 0.0F, 4.0F, 0.0F, 12.0F).mirror(false),
			PartPose.offsetAndRotation(5.0F, 0.0F, 1.0F, 0.0F, 1.2217F, 0.0F));
		armLeft.addOrReplaceChild("ter_3_left", CubeListBuilder.create()
			.texOffs(68, 55).mirror().addBox(-2.0F, -0.54F, 0.0F, 4.0F, 0.0F, 12.0F).mirror(false),
			PartPose.offsetAndRotation(8.0F, 0.0F, 1.0F, 0.0F, 1.2915F, 0.0F));
		PartDefinition tail1 = body.addOrReplaceChild("tail_1", CubeListBuilder.create()
			.texOffs(175, 39).addBox(-2.5F, -2.5F, 0.0F, 5.0F, 5.0F, 8.0F)
			.texOffs(136, 92).addBox(-3.0F, -3.0F, 0.5F, 6.0F, 1.0F, 7.0F, new CubeDeformation(0.06F)),
			PartPose.offsetAndRotation(0.0F, -1.0F, 8.0F, 0.1745F, 0.0F, 0.0F));
		PartDefinition tail2 = tail1.addOrReplaceChild("tail_2", CubeListBuilder.create()
			.texOffs(157, 55).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 4.0F, 8.0F)
			.texOffs(0, 92).addBox(-5.0F, 0.0F, -0.5F, 3.0F, 0.0F, 9.0F)
			.texOffs(0, 92).mirror().addBox(2.0F, 0.0F, -0.5F, 3.0F, 0.0F, 9.0F).mirror(false),
			PartPose.offsetAndRotation(0.0F, 0.0F, 7.5F, -0.0698F, 0.0F, 0.0F));
		PartDefinition tail3 = tail2.addOrReplaceChild("tail_3", CubeListBuilder.create()
			.texOffs(225, 68).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 8.0F)
			.texOffs(49, 80).addBox(-6.5F, -1.2F, -0.5F, 5.0F, 0.0F, 10.0F)
			.texOffs(49, 80).mirror().addBox(1.5F, -1.2F, -0.5F, 5.0F, 0.0F, 10.0F).mirror(false),
			PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, -0.0873F, 0.0F, 0.0F));
		PartDefinition tail4 = tail3.addOrReplaceChild("tail_4", CubeListBuilder.create()
			.texOffs(34, 102).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 6.0F)
			.texOffs(146, 68).addBox(-2.0F, -1.3F, 2.5F, 4.0F, 0.0F, 11.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, -0.0873F, 0.0F, 0.0F));
		tail4.addOrReplaceChild("fan_right", CubeListBuilder.create()
			.texOffs(0, 55).addBox(-5.0F, 0.6F, 0.0F, 5.0F, 0.0F, 12.0F),
			PartPose.offsetAndRotation(-0.5F, -0.2F, 1.5F, 0.0F, 0.2443F, 0.0F));
		tail4.addOrReplaceChild("fan_left", CubeListBuilder.create()
			.texOffs(0, 55).mirror().addBox(0.0F, 0.8F, 0.0F, 5.0F, 0.0F, 12.0F).mirror(false),
			PartPose.offsetAndRotation(0.5F, -0.2F, 1.5F, 0.0F, -0.2443F, 0.0F));
		PartDefinition plume1Right = tail4.addOrReplaceChild("plume_1_right", CubeListBuilder.create()
			.texOffs(147, 80).addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 8.0F, new CubeDeformation(0.06F)),
			PartPose.offsetAndRotation(-1.0F, -1.0F, 3.5F, -0.1396F, 0.1047F, 0.0F));
		PartDefinition plume2Right = plume1Right.addOrReplaceChild("plume_2_right", CubeListBuilder.create()
			.texOffs(166, 80).addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 8.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 7.5F, 0.1047F, 0.0F, 0.0F));
		PartDefinition plume3Right = plume2Right.addOrReplaceChild("plume_3_right", CubeListBuilder.create()
			.texOffs(185, 80).addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 8.0F, new CubeDeformation(0.06F)),
			PartPose.offsetAndRotation(0.0F, 0.0F, 7.5F, 0.1047F, 0.0F, 0.0F));
		PartDefinition plume4Right = plume3Right.addOrReplaceChild("plume_4_right", CubeListBuilder.create()
			.texOffs(204, 80).addBox(-0.5F, -1.5F, 0.0F, 1.0F, 3.0F, 7.0F),
			PartPose.offsetAndRotation(0.0F, 0.0F, 7.5F, 0.0698F, 0.0F, 0.0F));
		plume4Right.addOrReplaceChild("plume_5_right", CubeListBuilder.create()
			.texOffs(105, 111).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F, new CubeDeformation(0.06F)),
			PartPose.offsetAndRotation(0.0F, 0.0F, 6.5F, -0.0698F, 0.0F, 0.0F));
		PartDefinition plume1Left = tail4.addOrReplaceChild("plume_1_left", CubeListBuilder.create()
			.texOffs(147, 80).mirror().addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 8.0F, new CubeDeformation(0.06F)).mirror(false),
			PartPose.offsetAndRotation(1.0F, -1.0F, 3.5F, -0.1396F, -0.1047F, 0.0F));
		PartDefinition plume2Left = plume1Left.addOrReplaceChild("plume_2_left", CubeListBuilder.create()
			.texOffs(166, 80).mirror().addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 8.0F, new CubeDeformation(-0.06F)).mirror(false),
			PartPose.offsetAndRotation(0.0F, 0.0F, 7.5F, 0.1047F, 0.0F, 0.0F));
		PartDefinition plume3Left = plume2Left.addOrReplaceChild("plume_3_left", CubeListBuilder.create()
			.texOffs(185, 80).mirror().addBox(-0.5F, -1.0F, 0.0F, 1.0F, 2.0F, 8.0F, new CubeDeformation(0.06F)).mirror(false),
			PartPose.offsetAndRotation(0.0F, 0.0F, 7.5F, 0.1047F, 0.0F, 0.0F));
		PartDefinition plume4Left = plume3Left.addOrReplaceChild("plume_4_left", CubeListBuilder.create()
			.texOffs(204, 80).mirror().addBox(-0.5F, -1.5F, 0.0F, 1.0F, 3.0F, 7.0F).mirror(false),
			PartPose.offsetAndRotation(0.0F, 0.0F, 7.5F, 0.0698F, 0.0F, 0.0F));
		plume4Left.addOrReplaceChild("plume_5_left", CubeListBuilder.create()
			.texOffs(105, 111).mirror().addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F, new CubeDeformation(0.06F)).mirror(false),
			PartPose.offsetAndRotation(0.0F, 0.0F, 6.5F, -0.0698F, 0.0F, 0.0F));
		PartDefinition saddle = body.addOrReplaceChild("saddle", CubeListBuilder.create()
			.texOffs(0, 68).addBox(-5.5F, -1.5F, -3.0F, 11.0F, 1.0F, 10.0F)
			.texOffs(0, 39).addBox(-6.0F, -1.5F, -2.0F, 1.0F, 7.0F, 8.0F, new CubeDeformation(0.06F))
			.texOffs(0, 39).mirror().addBox(5.0F, -1.5F, -2.0F, 1.0F, 7.0F, 8.0F, new CubeDeformation(0.06F)).mirror(false)
			.texOffs(228, 80).addBox(-3.5F, -3.5F, -2.0F, 7.0F, 2.0F, 7.0F)
			.texOffs(0, 111).addBox(-4.0F, -6.5F, 4.0F, 8.0F, 4.0F, 2.0F)
			.texOffs(229, 111).addBox(-2.0F, -5.5F, -4.0F, 4.0F, 3.0F, 2.0F)
			.texOffs(95, 118).addBox(-1.0F, -7.5F, -4.5F, 2.0F, 2.0F, 2.0F)
			.texOffs(56, 39).addBox(-5.5F, -0.5F, -3.5F, 11.0F, 12.0F, 2.0F)
			.texOffs(202, 102).addBox(-5.0F, -4.5F, 7.0F, 10.0F, 3.0F, 3.0F)
			.texOffs(66, 102).addBox(-3.5F, -5.0F, 6.5F, 1.0F, 4.0F, 4.0F)
			.texOffs(66, 102).mirror().addBox(2.5F, -5.0F, 6.5F, 1.0F, 4.0F, 4.0F).mirror(false),
			PartPose.offsetAndRotation(0.0F, -4.0F, -1.0F, 0.0F, 0.0F, 0.0F));
		saddle.addOrReplaceChild("stirrup_right", CubeListBuilder.create()
			.texOffs(221, 80).addBox(-1.0F, -0.5F, -1.0F, 1.0F, 8.0F, 2.0F)
			.texOffs(118, 111).addBox(-2.0F, 7.5F, -2.0F, 2.0F, 2.0F, 4.0F),
			PartPose.offsetAndRotation(-6.0F, 0.0F, 1.0F, 0.0F, 0.0F, -0.0698F));
		saddle.addOrReplaceChild("stirrup_left", CubeListBuilder.create()
			.texOffs(221, 80).mirror().addBox(0.0F, -0.5F, -1.0F, 1.0F, 8.0F, 2.0F).mirror(false)
			.texOffs(118, 111).mirror().addBox(0.0F, 7.5F, -2.0F, 2.0F, 2.0F, 4.0F).mirror(false),
			PartPose.offsetAndRotation(6.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0698F));
		saddle.addOrReplaceChild("bag_right", CubeListBuilder.create()
			.texOffs(182, 55).addBox(-3.5F, 0.5F, -3.0F, 4.0F, 6.0F, 6.0F)
			.texOffs(25, 92).addBox(-4.0F, 0.0F, -3.5F, 5.0F, 2.0F, 7.0F)
			.texOffs(118, 118).addBox(-4.5F, 1.5F, -0.5F, 1.0F, 3.0F, 1.0F),
			PartPose.offsetAndRotation(-5.5F, 0.0F, 9.0F, 0.0F, 0.0F, -0.1047F));
		saddle.addOrReplaceChild("bag_left", CubeListBuilder.create()
			.texOffs(182, 55).mirror().addBox(-0.5F, 0.5F, -3.0F, 4.0F, 6.0F, 6.0F).mirror(false)
			.texOffs(25, 92).mirror().addBox(-1.0F, 0.0F, -3.5F, 5.0F, 2.0F, 7.0F).mirror(false)
			.texOffs(118, 118).mirror().addBox(3.5F, 1.5F, -0.5F, 1.0F, 3.0F, 1.0F).mirror(false),
			PartPose.offsetAndRotation(5.5F, 0.0F, 9.0F, 0.0F, 0.0F, 0.1047F));
		saddle.addOrReplaceChild("rein_back_right", CubeListBuilder.create()
			.texOffs(202, 39).addBox(-0.5F, -0.5F, -12.0F, 1.0F, 1.0F, 12.0F, new CubeDeformation(-0.25F)),
			PartPose.offsetAndRotation(-2.0F, -4.5F, -3.0F, 0.0698F, 0.1745F, 0.0F));
		saddle.addOrReplaceChild("rein_fore_right", CubeListBuilder.create()
			.texOffs(183, 22).addBox(-0.5F, -0.5F, -14.0F, 1.0F, 1.0F, 14.0F, new CubeDeformation(-0.25F)),
			PartPose.offsetAndRotation(-4.0F, -4.0F, -15.0F, -0.6632F, -0.0524F, 0.0F));
		saddle.addOrReplaceChild("rein_back_left", CubeListBuilder.create()
			.texOffs(202, 39).mirror().addBox(-0.5F, -0.5F, -12.0F, 1.0F, 1.0F, 12.0F, new CubeDeformation(-0.25F)).mirror(false),
			PartPose.offsetAndRotation(2.0F, -4.5F, -3.0F, 0.0698F, -0.1745F, 0.0F));
		saddle.addOrReplaceChild("rein_fore_left", CubeListBuilder.create()
			.texOffs(183, 22).mirror().addBox(-0.5F, -0.5F, -14.0F, 1.0F, 1.0F, 14.0F, new CubeDeformation(-0.25F)).mirror(false),
			PartPose.offsetAndRotation(4.0F, -4.0F, -15.0F, -0.6632F, 0.0524F, 0.0F));
		PartDefinition thighRight = body.addOrReplaceChild("thigh_right", CubeListBuilder.create()
			.texOffs(121, 22).addBox(-2.5F, -1.5F, -3.0F, 5.0F, 10.0F, 6.0F)
			.texOffs(229, 39).addBox(-3.0F, 0.0F, -2.0F, 1.0F, 8.0F, 5.0F, new CubeDeformation(0.06F))
			.texOffs(228, 92).addBox(-2.0F, 8.5F, -2.0F, 4.0F, 3.0F, 5.0F),
			PartPose.offsetAndRotation(-4.0F, 0.0F, 0.0F, -0.6632F, 0.0F, 0.0F));
		PartDefinition shinRight = thighRight.addOrReplaceChild("shin_right", CubeListBuilder.create()
			.texOffs(102, 39).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F, new CubeDeformation(0.06F))
			.texOffs(77, 102).addBox(-1.0F, 0.0F, 1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.06F)),
			PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 1.3963F, 0.0F, 0.0F));
		PartDefinition tarsusRight = shinRight.addOrReplaceChild("tarsus_right", CubeListBuilder.create()
			.texOffs(131, 111).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F)
			.texOffs(40, 80).addBox(-1.0F, 1.0F, -1.0F, 2.0F, 9.0F, 2.0F)
			.texOffs(130, 118).addBox(-0.5F, 7.0F, 1.0F, 1.0F, 1.0F, 2.0F),
			PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.9774F, 0.0F, 0.0F));
		PartDefinition footRight = tarsusRight.addOrReplaceChild("foot_right", CubeListBuilder.create()
			.texOffs(242, 111).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 2.0F, 3.0F)
			.texOffs(51, 111).addBox(-1.0F, 1.0F, -7.0F, 2.0F, 1.0F, 5.0F)
			.texOffs(137, 118).addBox(-0.5F, 1.0F, -9.0F, 1.0F, 1.0F, 2.0F)
			.texOffs(104, 118).addBox(-0.5F, 1.0F, 1.0F, 1.0F, 1.0F, 3.0F),
			PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.2443F, 0.0F, 0.0F));
		footRight.addOrReplaceChild("toe_outer_right", CubeListBuilder.create()
			.texOffs(144, 111).addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 5.0F, new CubeDeformation(0.06F))
			.texOffs(144, 118).addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 2.0F),
			PartPose.offsetAndRotation(-1.0F, 1.5F, -1.0F, 0.0F, 0.4189F, 0.0F));
		footRight.addOrReplaceChild("toe_inner_right", CubeListBuilder.create()
			.texOffs(22, 118).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.06F))
			.texOffs(151, 118).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 2.0F),
			PartPose.offsetAndRotation(1.0F, 1.5F, -1.0F, 0.0F, -0.4189F, 0.0F));
		PartDefinition thighLeft = body.addOrReplaceChild("thigh_left", CubeListBuilder.create()
			.texOffs(121, 22).mirror().addBox(-2.5F, -1.5F, -3.0F, 5.0F, 10.0F, 6.0F).mirror(false)
			.texOffs(229, 39).mirror().addBox(2.0F, 0.0F, -2.0F, 1.0F, 8.0F, 5.0F, new CubeDeformation(0.06F)).mirror(false)
			.texOffs(228, 92).mirror().addBox(-2.0F, 8.5F, -2.0F, 4.0F, 3.0F, 5.0F).mirror(false),
			PartPose.offsetAndRotation(4.0F, 0.0F, 0.0F, -0.6632F, 0.0F, 0.0F));
		PartDefinition shinLeft = thighLeft.addOrReplaceChild("shin_left", CubeListBuilder.create()
			.texOffs(102, 39).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F, new CubeDeformation(0.06F)).mirror(false)
			.texOffs(77, 102).mirror().addBox(-1.0F, 0.0F, 1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.06F)).mirror(false),
			PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 1.3963F, 0.0F, 0.0F));
		PartDefinition tarsusLeft = shinLeft.addOrReplaceChild("tarsus_left", CubeListBuilder.create()
			.texOffs(131, 111).mirror().addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F).mirror(false)
			.texOffs(40, 80).mirror().addBox(-1.0F, 1.0F, -1.0F, 2.0F, 9.0F, 2.0F).mirror(false)
			.texOffs(130, 118).mirror().addBox(-0.5F, 7.0F, 1.0F, 1.0F, 1.0F, 2.0F).mirror(false),
			PartPose.offsetAndRotation(0.0F, 11.0F, 0.0F, -0.9774F, 0.0F, 0.0F));
		PartDefinition footLeft = tarsusLeft.addOrReplaceChild("foot_left", CubeListBuilder.create()
			.texOffs(242, 111).mirror().addBox(-1.5F, 0.0F, -2.0F, 3.0F, 2.0F, 3.0F).mirror(false)
			.texOffs(51, 111).mirror().addBox(-1.0F, 1.0F, -7.0F, 2.0F, 1.0F, 5.0F).mirror(false)
			.texOffs(137, 118).mirror().addBox(-0.5F, 1.0F, -9.0F, 1.0F, 1.0F, 2.0F).mirror(false)
			.texOffs(104, 118).mirror().addBox(-0.5F, 1.0F, 1.0F, 1.0F, 1.0F, 3.0F).mirror(false),
			PartPose.offsetAndRotation(0.0F, 10.0F, 0.0F, 0.2443F, 0.0F, 0.0F));
		footLeft.addOrReplaceChild("toe_outer_left", CubeListBuilder.create()
			.texOffs(144, 111).mirror().addBox(-0.5F, -0.5F, -5.0F, 1.0F, 1.0F, 5.0F, new CubeDeformation(0.06F)).mirror(false)
			.texOffs(144, 118).mirror().addBox(-0.5F, -0.5F, -7.0F, 1.0F, 1.0F, 2.0F).mirror(false),
			PartPose.offsetAndRotation(1.0F, 1.5F, -1.0F, 0.0F, -0.4189F, 0.0F));
		footLeft.addOrReplaceChild("toe_inner_left", CubeListBuilder.create()
			.texOffs(22, 118).mirror().addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.06F)).mirror(false)
			.texOffs(151, 118).mirror().addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 2.0F).mirror(false),
			PartPose.offsetAndRotation(-1.0F, 1.5F, -1.0F, 0.0F, 0.4189F, 0.0F));
		return LayerDefinition.create(mesh, 256, 128);
	}
}
