package life.shizune.mistinn.client.gear;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/**
 * 項鍊: what hangs at a hunter's neck, a cord over the shoulders and a flat charm where it meets on the breast. It lies on
 * the shirt, on a chestplate or on a rig, whichever is outermost: over a rig the cord comes over the
 * shoulders and slants out to the front of the pouches. It swings a little with the stride.
 */
public final class NecklaceLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("gear"), "necklace");
	/** Which necklace is worn; absent when none. */
	public static final RenderStateDataKey<Integer> KEY = RenderStateDataKey.create(() -> "mistinn:necklace");
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/gear/mellow_wish_pendant.png");
	/** How far the cord stands off the body, on the shirt and on a chestplate, in model pixels. */
	private static final float[] OFF = {0.45F, 1.15F};
	/** What of a rig the necklace has to clear: its boxes this near the middle and this high on the breast. */
	private static final float WIDE = 3.0F;
	private static final float LOW = 8.0F;
	/** What stands higher than this on the breast is met at the shoulder; the cord ends this far down. */
	private static final float HIGH = 1.0F;
	private static final float CORD = 4.0F;
	/** Room between it and what it lies on. */
	private static final float CLEAR = 0.15F;
	private static final float DROP = 3.6F;
	private static final float SMALL = 0.75F;

	private final Worn worn;

	public NecklaceLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent, final EntityRendererProvider.Context context) {
		super(parent);
		this.worn = new Worn(context.bakeLayer(LAYER), new RigFit(context.getEquipmentAssets()));
	}

	/** Two pixels of the sheet to one of the body: a necklace is finer work than cloth. */
	public static LayerDefinition definition() {
		MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
		// round the neck, and the V down the breast apart from it: that one leans out over a rig
		body.addOrReplaceChild("cord", CubeListBuilder.create().texOffs(0, 0)
			.addBox(-4.0F, 0.0F, -2.0F, 8.0F, CORD, 4.0F, EnumSet.complementOf(EnumSet.of(Direction.NORTH))), PartPose.ZERO);
		body.addOrReplaceChild("fall", CubeListBuilder.create().texOffs(4, 4).addBox(-4.0F, 0.0F, 0.0F, 8.0F, CORD, 0.0F, Set.of(Direction.NORTH)), PartPose.ZERO);
		body.addOrReplaceChild("charm", CubeListBuilder.create()
			// its two faces a hair apart, so that neither shows through the other
			.texOffs(0, 10).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 6.0F, 0.0F, Set.of(Direction.NORTH))
			.texOffs(0, 10).addBox(-2.5F, 0.0F, 0.05F, 5.0F, 6.0F, 0.0F, Set.of(Direction.SOUTH)), PartPose.ZERO);
		return LayerDefinition.create(mesh, 32, 32);
	}

	@Override
	public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int light, final AvatarRenderState state, final float yRot, final float xRot) {
		if (state.getData(KEY) != null) {
			coloredCutoutModelCopyLayerRender(this.worn, TEXTURE, poseStack, collector, light, state, -1, 3);
		}
	}

	/**
	 * How far forward of the middle of the body each rig's model stands, at the shoulders and where the cord ends; nothing for
	 * one that leaves the breast bare. What stands out between the two is cleared as well, so far as that takes no more than a pixel.
	 */
	private static float[][] fronts() {
		float[][] fronts = new float[MistinnItems.RIGS.size()][2];
		for (int i = 0; i < fronts.length; i++) {
			JsonObject shape = GearShapes.read("rig/" + BuiltInRegistries.ITEM.getKey(MistinnItems.RIGS.get(i)).getPath());
			if (shape == null) {
				continue;
			}
			List<float[]> boxes = new ArrayList<>();
			for (Map.Entry<String, JsonElement> part : shape.getAsJsonObject("parts").entrySet()) {
				part.getValue().getAsJsonArray().forEach(box -> under(box.getAsJsonObject(), boxes));
			}
			float least = 0.0F;
			for (float[] box : boxes) {
				fronts[i][0] = Math.max(fronts[i][0], box[0] < HIGH ? box[1] : 0.0F);
				least = Math.max(least, box[1]);
			}
			float slant = least;
			for (float[] box : boxes) {
				if (box[0] >= HIGH && box[0] < CORD) {
					slant = Math.max(slant, fronts[i][0] + (box[1] - fronts[i][0]) * CORD / box[0]);
				}
			}
			fronts[i][1] = Math.min(slant, least + 1.0F);
		}
		return fronts;
	}

	/** The top and the front of a box the necklace lies on. */
	private static void under(final JsonObject box, final List<float[]> boxes) {
		JsonArray from = box.getAsJsonArray("from");
		JsonArray size = box.getAsJsonArray("size");
		float x = from.get(0).getAsFloat();
		float y = from.get(1).getAsFloat();
		if (x < WIDE && x + size.get(0).getAsFloat() > -WIDE && y < LOW && y + size.get(1).getAsFloat() > 0.0F) {
			boxes.add(new float[] {y, -from.get(2).getAsFloat()});
		}
	}

	/** The body with the necklace on it, and nothing else of it to be seen. */
	private static final class Worn extends HumanoidModel<AvatarRenderState> {
		private final ModelPart cord;
		private final ModelPart fall;
		private final ModelPart charm;
		private final RigFit fit;
		private final float[][] fronts = fronts();

		Worn(final ModelPart root, final RigFit fit) {
			super(root);
			this.fit = fit;
			this.cord = this.body.getChild("cord");
			this.fall = this.body.getChild("fall");
			this.charm = this.body.getChild("charm");
			this.charm.xScale = SMALL;
			this.charm.yScale = SMALL;
		}

		@Override
		public void setupAnim(final AvatarRenderState state) {
			super.setupAnim(state);
			for (ModelPart part : new ModelPart[] {this.head, this.hat, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg}) {
				part.visible = false;
			}
			// through the wearer's own eyes it would lie right under them
			boolean seen = !Boolean.TRUE.equals(state.getData(life.shizune.mistinn.client.view.OwnBody.KEY));
			this.cord.visible = seen;
			this.fall.visible = seen;
			this.charm.visible = seen;
			float off = OFF[this.fit.armoured(state.chestEquipment) ? 1 : 0];
			float own = 2.0F + off;
			float shoulder = own;
			float breast = own;
			Integer rig = state.getData(GearLayer.RIG);
			if (rig != null && rig >= 0 && rig < this.fronts.length) {
				float forward = this.fit.forward(state);
				shoulder = Math.max(own, this.fronts[rig][0] * forward + CLEAR);
				breast = Math.max(shoulder, this.fronts[rig][1] * forward + CLEAR);
			}
			float down = CORD + 2.0F * off;
			this.cord.y = -off;
			this.cord.xScale = (4.0F + off) / 4.0F;
			this.cord.yScale = down / CORD;
			// its back stays at the nape
			this.cord.zScale = (own + shoulder) / 4.0F;
			this.cord.z = (own - shoulder) / 2.0F;
			this.fall.y = -off;
			this.fall.z = -shoulder;
			this.fall.xScale = this.cord.xScale;
			this.fall.xRot = -(float) Math.atan2(breast - shoulder, down);
			this.fall.yScale = (float) Math.hypot(breast - shoulder, down) / CORD;
			this.charm.y = DROP + off;
			this.charm.z = -breast - 0.1F;
			// it hangs straight down when its wearer leans, and is thrown forward off the breast by each step
			float step = Math.abs(net.minecraft.util.Mth.sin(state.walkAnimationPos * 0.6662F)) * Math.min(state.walkAnimationSpeed, 1.0F);
			this.charm.xRot = -Math.max(0.0F, this.body.xRot) - 0.12F * step;
		}
	}
}
