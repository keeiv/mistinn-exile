package life.shizune.mistinn.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.tier.Tier;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

/**
 * The worn mask, drawn over the face of any player wearing one. It is a head a little larger
 * than the helmet's, so the mask sits in front of the helmet's face opening and turns with the
 * head; its texture paints only the face and the straps. A detector worn in the mask's place is
 * drawn as what it is: tactical goggles on a head harness, the twin tubes over the eyes and
 * nothing over the nose and mouth. The night-vision goggles are drawn the same way but lighter,
 * on a thin band; while they are switched on their lenses glow.
 */
public class MaskLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("mask"), "main");
	/** The detector's goggles. */
	public static final ModelLayerLocation GOGGLES = new ModelLayerLocation(Mistinn.id("detector_goggles"), "main");
	/** What {@link #KEY} holds for a worn detector (any other value is a mask's tier). */
	public static final int DETECTOR = life.shizune.mistinn.gear.Detector.WORN;
	private static final Identifier GOGGLES_TEXTURE = Mistinn.id("textures/entity/mask/detector_goggles.png");
	/** The night-vision goggles, switched off and on. */
	public static final ModelLayerLocation NIGHT_VISION = new ModelLayerLocation(Mistinn.id("night_vision_goggles"), "main");
	public static final int NIGHT_VISION_OFF = life.shizune.mistinn.gear.NightVision.WORN;
	public static final int NIGHT_VISION_ON = life.shizune.mistinn.gear.NightVision.WORN_LIT;
	private static final Identifier NIGHT_VISION_TEXTURE = Mistinn.id("textures/entity/mask/night_vision_goggles.png");
	/** Only the lenses, drawn bright over them while they are on. */
	private static final Identifier NIGHT_VISION_LIT = Mistinn.id("textures/entity/mask/night_vision_goggles_lit.png");
	/** Which mask a player wears, by tier index; absent when none. */
	public static final RenderStateDataKey<Integer> KEY = RenderStateDataKey.create(() -> "mistinn:mask");

	private final HumanoidModel<AvatarRenderState> model;
	private final HumanoidModel<AvatarRenderState> goggles;
	private final HumanoidModel<AvatarRenderState> nightVision;

	public MaskLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent, final EntityRendererProvider.Context context) {
		super(parent);
		this.model = new HumanoidModel<>(context.bakeLayer(LAYER));
		this.goggles = new HumanoidModel<>(context.bakeLayer(GOGGLES));
		this.nightVision = new HumanoidModel<>(context.bakeLayer(NIGHT_VISION));
	}

	/**
	 * The night-vision goggles, in the head's own pixels (y down, the face toward -z), as modelled in Blockbench after a
	 * modern twin-tube set: a short tube before each eye from the face out, its blue lens in a bezel a little larger than
	 * the tube; the small thermal sensor between them and lower, its amber lens forward; the flat housing over both tubes,
	 * a knob at each end and a control knob in the middle of its front; the mount shoe on top; and a thin band round the
	 * head, kept just under a helmet's surface so a helmet hides it and the goggles hang from the helmet's brow.
	 */
	public static LayerDefinition nightVision() {
		net.minecraft.client.model.geom.builders.MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
		net.minecraft.client.model.geom.builders.PartDefinition root = mesh.getRoot();
		CubeDeformation band = new CubeDeformation(-0.05F);
		root.addOrReplaceChild("head", net.minecraft.client.model.geom.builders.CubeListBuilder.create()
			// the right tube
			.texOffs(38, 0).addBox(-4.0F, -6.0F, -7.0F, 3.0F, 3.0F, 3.0F, CubeDeformation.NONE)
			// the left tube
			.texOffs(51, 0).addBox(1.0F, -6.0F, -7.0F, 3.0F, 3.0F, 3.0F, CubeDeformation.NONE)
			// the right lens in its bezel
			.texOffs(11, 10).addBox(-4.0F, -6.0F, -8.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.25F))
			// the left lens in its bezel
			.texOffs(20, 10).addBox(1.0F, -6.0F, -8.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.25F))
			// the thermal sensor between them, lower
			.texOffs(0, 10).addBox(-1.0F, -5.0F, -7.0F, 2.0F, 2.0F, 3.0F, CubeDeformation.NONE)
			// its amber lens
			.texOffs(52, 10).addBox(-1.0F, -5.0F, -8.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.1F))
			// the housing over both tubes
			.texOffs(29, 10).addBox(-4.0F, -7.0F, -7.0F, 8.0F, 1.0F, 3.0F, CubeDeformation.NONE)
			// the knob at its right end
			.texOffs(59, 10).addBox(-5.0F, -7.0F, -6.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.1F))
			// the knob at its left end
			.texOffs(0, 16).addBox(4.0F, -7.0F, -6.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.1F))
			// the control knob on its front
			.texOffs(5, 16).addBox(-0.5F, -7.0F, -8.0F, 1.0F, 1.0F, 1.0F, CubeDeformation.NONE)
			// the mount shoe on top
			.texOffs(10, 16).addBox(-1.0F, -8.0F, -6.0F, 2.0F, 1.0F, 1.0F, CubeDeformation.NONE)
			// the band across the brow
			.texOffs(17, 16).addBox(-5.0F, -8.0F, -5.0F, 10.0F, 1.0F, 1.0F, band)
			// the band down the right side
			.texOffs(0, 0).addBox(-5.0F, -8.0F, -4.0F, 1.0F, 1.0F, 8.0F, band)
			// the band down the left side
			.texOffs(19, 0).addBox(4.0F, -8.0F, -4.0F, 1.0F, 1.0F, 8.0F, band)
			// the band across the back
			.texOffs(40, 16).addBox(-5.0F, -8.0F, 4.0F, 10.0F, 1.0F, 1.0F, band),
			net.minecraft.client.model.geom.PartPose.ZERO);
		root.addOrReplaceChild("hat", net.minecraft.client.model.geom.builders.CubeListBuilder.create(), net.minecraft.client.model.geom.PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 32);
	}

	/**
	 * The goggles, in the head's own pixels (y down, the face toward -z), worn over a helmet (whose surfaces are a pixel
	 * out from the head's), as modelled in Blockbench: a tube before each eye, reaching four pixels forward under its lens
	 * hood and no lower than the top of the nose; the bridge between them with the infrared illuminator on it, an arm up
	 * to the mount plate on the brow; the harness of webbing round the brow, the sides and the back and over the crown,
	 * with its buckles; and the battery on the back of the head, its cable running forward along the crown strap.
	 */
	public static LayerDefinition goggles() {
		net.minecraft.client.model.geom.builders.MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
		net.minecraft.client.model.geom.builders.PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("head", net.minecraft.client.model.geom.builders.CubeListBuilder.create()
			// the right tube
			.texOffs(48, 12).addBox(-4.0F, -6.0F, -9.0F, 3.0F, 3.0F, 4.0F, CubeDeformation.NONE)
			// the left tube
			.texOffs(0, 24).addBox(1.0F, -6.0F, -9.0F, 3.0F, 3.0F, 4.0F, CubeDeformation.NONE)
			// the right lens hood
			.texOffs(15, 24).addBox(-4.0F, -6.0F, -10.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.3F))
			// the left lens hood
			.texOffs(24, 24).addBox(1.0F, -6.0F, -10.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.3F))
			// the right focus knob
			.texOffs(25, 32).addBox(-3.0F, -7.0F, -8.0F, 1.0F, 1.0F, 1.0F, CubeDeformation.NONE)
			// the left focus knob
			.texOffs(30, 32).addBox(2.0F, -7.0F, -8.0F, 1.0F, 1.0F, 1.0F, CubeDeformation.NONE)
			// the bridge between the tubes
			.texOffs(33, 24).addBox(-1.0F, -6.0F, -8.0F, 2.0F, 2.0F, 2.0F, CubeDeformation.NONE)
			// the infrared illuminator on it
			.texOffs(55, 24).addBox(-0.5F, -7.0F, -9.0F, 1.0F, 1.0F, 2.0F, CubeDeformation.NONE)
			// the arm up from the bridge
			.texOffs(0, 32).addBox(-1.0F, -8.0F, -7.0F, 2.0F, 2.0F, 1.0F, CubeDeformation.NONE)
			// the mount plate on the brow
			.texOffs(7, 32).addBox(-2.0F, -9.0F, -6.0F, 4.0F, 2.0F, 1.0F, CubeDeformation.NONE)
			// its locking knob
			.texOffs(35, 32).addBox(-0.5F, -9.0F, -7.0F, 1.0F, 1.0F, 1.0F, CubeDeformation.NONE)
			// the brow band
			.texOffs(40, 32).addBox(-5.0F, -7.0F, -6.0F, 10.0F, 1.0F, 1.0F, CubeDeformation.NONE)
			// the right side band
			.texOffs(0, 0).addBox(-6.0F, -7.0F, -5.0F, 1.0F, 1.0F, 10.0F, CubeDeformation.NONE)
			// the left side band
			.texOffs(23, 0).addBox(5.0F, -7.0F, -5.0F, 1.0F, 1.0F, 10.0F, CubeDeformation.NONE)
			// the back band
			.texOffs(0, 36).addBox(-6.0F, -7.0F, 5.0F, 12.0F, 1.0F, 1.0F, CubeDeformation.NONE)
			// the strap over the crown
			.texOffs(0, 12).addBox(-1.0F, -10.0F, -5.0F, 2.0F, 1.0F, 10.0F, CubeDeformation.NONE)
			// where it comes down at the back
			.texOffs(18, 32).addBox(-1.0F, -9.0F, 5.0F, 2.0F, 2.0F, 1.0F, CubeDeformation.NONE)
			// the right buckle
			.texOffs(27, 36).addBox(-6.0F, -7.0F, 0.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.2F))
			// the left buckle
			.texOffs(32, 36).addBox(5.0F, -7.0F, 0.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.2F))
			// the battery on the back of the head
			.texOffs(42, 24).addBox(-2.0F, -9.0F, 6.0F, 4.0F, 2.0F, 2.0F, CubeDeformation.NONE)
			// its end cap
			.texOffs(37, 36).addBox(-1.0F, -8.5F, 8.0F, 2.0F, 1.0F, 1.0F, CubeDeformation.NONE)
			// the cable forward along the crown strap
			.texOffs(25, 12).addBox(-2.0F, -10.0F, -4.0F, 1.0F, 1.0F, 10.0F, CubeDeformation.NONE),
			net.minecraft.client.model.geom.PartPose.ZERO);
		root.addOrReplaceChild("hat", net.minecraft.client.model.geom.builders.CubeListBuilder.create(), net.minecraft.client.model.geom.PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 64);
	}

	/** Just outside the helmet (1.0) so the plate covers its face. */
	public static LayerDefinition definition() {
		return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(1.18F), 0.0F), 64, 32);
	}

	/** Only the head of a model is drawn: the rest of a head-sized model carries nothing. */
	private static void only(final HumanoidModel<AvatarRenderState> head) {
		head.head.visible = true;
		head.hat.visible = false;
		head.body.visible = false;
		head.rightArm.visible = false;
		head.leftArm.visible = false;
		head.rightLeg.visible = false;
		head.leftLeg.visible = false;
	}

	@Override
	public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int light, final AvatarRenderState state, final float yRot, final float xRot) {
		Integer tier = state.getData(KEY);
		if (tier != null && tier == DETECTOR) {
			only(this.goggles);
			coloredCutoutModelCopyLayerRender(this.goggles, GOGGLES_TEXTURE, poseStack, collector, light, state, -1, 2);
			return;
		}
		if (tier != null && (tier == NIGHT_VISION_OFF || tier == NIGHT_VISION_ON)) {
			only(this.nightVision);
			coloredCutoutModelCopyLayerRender(this.nightVision, NIGHT_VISION_TEXTURE, poseStack, collector, light, state, -1, 2);
			if (tier == NIGHT_VISION_ON) {
				// the lenses alight, as bright in the dark as by day
				collector.order(3).submitModel(this.nightVision, state, poseStack, net.minecraft.client.renderer.rendertype.RenderTypes.eyes(NIGHT_VISION_LIT),
					net.minecraft.util.LightCoordsUtil.FULL_BRIGHT, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, state.outlineColor);
			}
			return;
		}
		if (tier == null || tier < 0 || tier >= Tier.values().length) {
			return;
		}
		// only the head carries the mask
		this.model.head.visible = true;
		this.model.hat.visible = false;
		this.model.body.visible = false;
		this.model.rightArm.visible = false;
		this.model.leftArm.visible = false;
		this.model.rightLeg.visible = false;
		this.model.leftLeg.visible = false;
		Identifier texture = Mistinn.id("textures/entity/mask/mask_" + Tier.values()[tier].id() + ".png");
		coloredCutoutModelCopyLayerRender(this.model, texture, poseStack, collector, light, state, -1, 2);
	}
}
