package life.shizune.mistinn.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.skytow.FoxTail;
import life.shizune.mistinn.tier.Tier;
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
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * 背包與胸掛: the worn backpack on the back and the chest rig over the front of the chest,
 * drawn on every player. Both hang from the body part, so they lean, twist and crouch with it
 * (through swings, rolls and falls too), and sit just outside a chestplate (which stands one
 * pixel off the body). The backpack bounces with the stride. Each tier has its own shape:
 * the backpack grows and gains pockets, a bedroll and a frame; the rig goes from a bandolier and
 * a work belt through chest rigs with straps over the shoulders and round the sides, each with
 * its own pouches, to a full vest and a rig of bones. Each rig is built after its inventory
 * icon, on a 64x64 sheet of its own.
 */
public class GearLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("gear"), "main");
	public static final ModelLayerLocation RIG_LAYER = new ModelLayerLocation(Mistinn.id("gear"), "rig");
	public static final ModelLayerLocation CASE_LAYER = new ModelLayerLocation(Mistinn.id("gear"), "skytow_case");
	public static final ModelLayerLocation TAIL_LAYER = new ModelLayerLocation(Mistinn.id("gear"), "fox_tail");
	/** Which backpack and rig a player wears, by its index in Gear's lists; absent when none. */
	public static final RenderStateDataKey<Integer> BACKPACK = RenderStateDataKey.create(() -> "mistinn:backpack");
	public static final RenderStateDataKey<Integer> RIG = RenderStateDataKey.create(() -> "mistinn:rig");
	/** How many lights show through the case, or {@link FoxTail#WORN} for a tail; absent if neither is on the belt. */
	public static final RenderStateDataKey<Integer> CASE = RenderStateDataKey.create(() -> "mistinn:skytow_case");

	/** The standard issue's shapes, one per tier up to VI; the lines' come after them, from {@link GearLines}. */
	private static final int TIERS = Tier.VI.ordinal() + 1;
	private static final int BACKPACKS = life.shizune.mistinn.gear.Gear.BACKPACKS.size();
	private static final int RIGS = life.shizune.mistinn.gear.Gear.RIGS.size();

	private final GearModel backpack;
	private final GearModel rig;
	private final CaseModel belt;
	private final TailModel tail;
	/** How far back each backpack stands and how far to either side, in model pixels, read off its own shape. */
	private static final float[][] PACKS = new float[BACKPACKS][];

	public GearLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent, final EntityRendererProvider.Context context) {
		super(parent);
		this.backpack = new GearModel(context.bakeLayer(LAYER), "backpack_", BACKPACK, BACKPACKS, null);
		for (int t = 0; t < BACKPACKS; t++) {
			PACKS[t] = extent(this.backpack.own[t]);
		}
		RigFit fit = new RigFit(context.getEquipmentAssets());
		this.rig = new GearModel(context.bakeLayer(RIG_LAYER), "rig_", RIG, RIGS, fit);
		this.belt = new CaseModel(context.bakeLayer(CASE_LAYER), context);
		this.tail = new TailModel(context.bakeLayer(TAIL_LAYER));
	}

	private static float[] extent(final ModelPart pack) {
		float[] to = {0.0F, 0.0F};
		pack.visit(new PoseStack(), (pose, path, index, cube) -> {
			to[0] = Math.max(to[0], cube.maxZ);
			to[1] = Math.max(to[1], Math.max(cube.maxX, -cube.minX));
		});
		return to;
	}

	/** How far back the backpack a body wears stands and how far to either side, in model pixels; null for one without. */
	static float @Nullable [] pack(final AvatarRenderState state) {
		Integer worn = state.getData(BACKPACK);
		return worn == null || worn < 0 || worn >= BACKPACKS ? null : PACKS[worn];
	}

	/**
	 * Every tier of backpack in one mesh: the model shows only the tier the player wears. Texture
	 * layout per tier is the vanilla box layout on a 64x32 sheet.
	 */
	public static LayerDefinition definition() {
		MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
		for (int t = 0; t < BACKPACKS; t++) {
			body.addOrReplaceChild("backpack_" + t, t < TIERS ? backpack(t) : GearLines.backpack(t - TIERS), PartPose.ZERO);
		}
		return LayerDefinition.create(mesh, 64, 32);
	}

	/**
	 * Every chest rig in one mesh, each on a 64x64 sheet of its own in the vanilla box layout, each
	 * read from its model ({@link GearShapes}). They are modelled snug on the body; {@link RigFit}
	 * lets one out over a chestplate.
	 */
	public static LayerDefinition rigDefinition() {
		MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
		for (int t = 0; t < RIGS; t++) {
			com.google.gson.JsonObject shape = GearShapes.read("rig/" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(life.shizune.mistinn.registry.MistinnItems.RIGS.get(t)).getPath());
			PartDefinition rig = body.addOrReplaceChild("rig_" + t, CubeListBuilder.create(), PartPose.ZERO);
			if (shape != null) {
				GearShapes.build(rig, shape);
			}
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static LayerDefinition caseDefinition() {
		MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
		PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
		PartDefinition loop = body.addOrReplaceChild("loop", CubeListBuilder.create(), PartPose.ZERO);
		GearShapes.build(loop, java.util.Objects.requireNonNull(GearShapes.read("skytow_case")));
		return LayerDefinition.create(mesh, 128, 128);
	}

	/** Once the rest of a body's state is known: the tail it wears, if it wears one, moves with it. */
	public static void moveTail(final net.minecraft.world.entity.Avatar body, final AvatarRenderState state, final float partial) {
		Integer worn = state.getData(CASE);
		if (worn != null && worn == FoxTail.WORN) {
			TailMotion.follow(body, state, partial);
		} else {
			state.setData(TailMotion.KEY, null);
		}
	}

	public static LayerDefinition tailDefinition() {
		return TailShape.definition();
	}

	private static CubeListBuilder backpack(final int tier) {
		CubeListBuilder cubes = CubeListBuilder.create();
		switch (tier) {
			case 0 -> cubes.texOffs(0, 0).addBox(-2.5F, 2.0F, 3.0F, 5, 7, 3).texOffs(0, 16).addBox(-1.0F, 1.0F, 4.0F, 2, 1, 1);
			case 1 -> cubes.texOffs(0, 0).addBox(-3.0F, 1.5F, 3.0F, 6, 8, 3);
			case 2 -> cubes.texOffs(0, 0).addBox(-3.5F, 1.0F, 3.0F, 7, 9, 3).texOffs(0, 16).addBox(-2.5F, 5.0F, 6.0F, 5, 4, 1);
			case 3, 4 -> cubes.texOffs(0, 0).addBox(-4.0F, 0.5F, 3.0F, 8, 10, 4).texOffs(0, 16).addBox(-3.0F, 5.0F, 7.0F, 6, 4, 1);
			default -> cubes.texOffs(0, 0).addBox(-4.0F, 0.5F, 3.0F, 8, 11, 4).texOffs(0, 16).addBox(-3.0F, 6.0F, 7.0F, 6, 4, 1);
		}
		if (tier == 3) {
			// 錨衛: two issued field pockets, fitted to the side of the pack
			cubes.texOffs(32, 0).addBox(-5.5F, 4.0F, 3.5F, 2, 4, 3);
			cubes.texOffs(44, 0).addBox(3.5F, 4.0F, 3.5F, 2, 4, 3);
		} else if (tier == 4) {
			// 霧行: a bedroll strapped across the top
			cubes.texOffs(32, 0).addBox(-4.5F, -1.5F, 3.5F, 9, 2, 3);
		} else if (tier == 5) {
			// 鐘守: an even metal frame
			cubes.texOffs(32, 8).addBox(-5.0F, -2.0F, 3.5F, 1, 14, 1);
			cubes.texOffs(36, 8).addBox(4.0F, -2.0F, 3.5F, 1, 14, 1);
		} else if (tier == 6) {
			// 鏽神: an uneven frame held against the lid with a lashed crosspiece
			cubes.texOffs(32, 8).addBox(-5.0F, -3.0F, 5.5F, 1, 15, 1);
			cubes.texOffs(36, 8).addBox(4.0F, -1.0F, 5.5F, 1, 13, 1);
			cubes.texOffs(42, 22).addBox(-4.0F, 1.0F, 7.0F, 8, 1, 1);
		}
		return cubes;
	}

	@Override
	public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int light, final AvatarRenderState state, final float yRot, final float xRot) {
		Identifier pack = texture(life.shizune.mistinn.registry.MistinnItems.BACKPACKS, state.getData(BACKPACK));
		if (pack != null) {
			coloredCutoutModelCopyLayerRender(this.backpack, pack, poseStack, collector, light, state, -1, 2);
		}
		Identifier rig = texture(life.shizune.mistinn.registry.MistinnItems.RIGS, state.getData(RIG));
		if (rig != null) {
			coloredCutoutModelCopyLayerRender(this.rig, rig, poseStack, collector, light, state, -1, 2);
		}
		Integer bugs = state.getData(CASE);
		if (bugs != null) {
			boolean tail = bugs == FoxTail.WORN;
			coloredCutoutModelCopyLayerRender(tail ? this.tail : this.belt, tail ? TailShape.TEXTURE : CaseShape.TEXTURE, poseStack, collector, light, state, -1, 2);
		}
	}

	/** The worn sheet of the piece at that index: named for its item, as {@code backpack_3} or {@code backpack_heavy_3}. */
	private static @Nullable Identifier texture(final java.util.List<net.minecraft.world.item.Item> items, final @Nullable Integer index) {
		if (index == null || index < 0 || index >= items.size()) {
			return null;
		}
		return Mistinn.id("textures/entity/gear/" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(items.get(index)).getPath() + ".png");
	}

	private static void bodyOnly(final HumanoidModel<AvatarRenderState> model) {
		model.head.visible = false;
		model.hat.visible = false;
		model.rightArm.visible = false;
		model.leftArm.visible = false;
		model.rightLeg.visible = false;
		model.leftLeg.visible = false;
	}

	/** The body with the case hung on it. */
	private static final class CaseModel extends HumanoidModel<AvatarRenderState> {
		private final CaseShape shape;

		CaseModel(final ModelPart root, final EntityRendererProvider.Context context) {
			super(root);
			this.shape = new CaseShape(this.body, context);
		}

		@Override
		public void setupAnim(final AvatarRenderState state) {
			super.setupAnim(state);
			bodyOnly(this);
			Integer count = state.getData(CASE);
			this.shape.hang(state, state.getData(RIG), state.isCrouching ? this.body.xRot : 0.0F, count == null ? 0 : count,
				state.getData(life.shizune.mistinn.client.flow.ScabbardLayer.KEY));
		}
	}

	/** The body with the tail at the back of its belt. */
	private static final class TailModel extends HumanoidModel<AvatarRenderState> {
		private final TailShape shape;

		TailModel(final ModelPart root) {
			super(root);
			this.shape = new TailShape(this.body);
		}

		@Override
		public void setupAnim(final AvatarRenderState state) {
			super.setupAnim(state);
			bodyOnly(this);
			this.shape.hang(state, state.isCrouching ? this.body.xRot : 0.0F);
		}
	}

	/**
	 * The body with one kind of gear on it. Models are drawn after the frame is collected, from
	 * the render state, so which tier shows is decided here rather than when submitting.
	 */
	private static final class GearModel extends HumanoidModel<AvatarRenderState> {
		private final ModelPart[] own;
		/** What of each piece runs up over the shoulders; null for one that has nothing there. */
		private final @Nullable ModelPart[] over;
		private final RenderStateDataKey<Integer> key;
		/** How a rig sits on the body or over a chestplate; null for the backpack. */
		private final @Nullable RigFit fit;

		GearModel(final ModelPart root, final String kind, final RenderStateDataKey<Integer> key, final int count, final @Nullable RigFit fit) {
			super(root);
			this.key = key;
			this.fit = fit;
			this.own = new ModelPart[count];
			this.over = new ModelPart[count];
			for (int t = 0; t < count; t++) {
				this.own[t] = this.body.getChild(kind + t);
				this.over[t] = this.own[t].hasChild("over") ? this.own[t].getChild("over") : null;
			}
		}

		@Override
		public void setupAnim(final AvatarRenderState state) {
			super.setupAnim(state);
			Integer tier = state.getData(this.key);
			for (int t = 0; t < this.own.length; t++) {
				this.own[t].visible = tier != null && tier == t;
				ModelPart over = this.over[t];
				if (over != null) {
					// through the wearer's own eyes what runs up over the shoulders is right under the eye: it is left out
					over.visible = !Boolean.TRUE.equals(state.getData(life.shizune.mistinn.client.view.OwnBody.KEY));
				}
			}
			if (this.fit != null && tier != null && tier >= 0 && tier < this.own.length) {
				this.fit.fit(this.own[tier], state);
			}
			if (this.key == BACKPACK && tier != null && tier >= 0 && tier < this.own.length) {
				// 晃動: the pack is thrown up off the back with each footfall and lands again; it
				// only ever swings away from the back, never into it
				float speed = Math.min(state.walkAnimationSpeed, 1.0F);
				float step = Math.abs(net.minecraft.util.Mth.sin(state.walkAnimationPos * 0.6662F - 0.4F));
				this.own[tier].xRot = 0.06F * step * speed;
				this.own[tier].y = -0.6F * step * speed;
			}
			bodyOnly(this);
		}
	}
}
