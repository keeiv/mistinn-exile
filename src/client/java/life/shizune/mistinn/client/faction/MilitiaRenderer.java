package life.shizune.mistinn.client.faction;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.faction.FactionFighter;
import life.shizune.mistinn.faction.FactionLook;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.monster.illager.IllagerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.IllagerRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.monster.illager.AbstractIllager.IllagerArmPose;
import net.minecraft.world.entity.npc.villager.VillagerType;

/**
 * Draws the village's militia as the villagers they are: the villager's own head, nose and robe in the clothes of the
 * village they stand in, with the militia's gear laid over them, and arms that come free of the robe to hold a weapon.
 * At rest the arms stay folded as a villager's do and the weapon is put away; a fight brings them out.
 */
public class MilitiaRenderer extends MobRenderer<FactionFighter, MilitiaRenderer.State, IllagerModel<MilitiaRenderer.State>> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Mistinn.id("militia"), "main");
	/** The villager's body and face, as every villager wears it under their clothes. */
	private static final Identifier BODY = Identifier.withDefaultNamespace("textures/entity/villager/villager.png");
	/** Each one's village clothes, settled the first time they are drawn so a walk across a biome's edge does not change them. */
	private final Map<FactionFighter, Identifier> clothes = new WeakHashMap<>();

	public MilitiaRenderer(final EntityRendererProvider.Context context) {
		super(context, model(context), 0.5F);
		this.addLayer(new Clothes(this));
		this.addLayer(new ItemInHandLayer<>(this));
	}

	private static IllagerModel<State> model(final EntityRendererProvider.Context context) {
		IllagerModel<State> model = new IllagerModel<>(context.bakeLayer(LAYER));
		// a villager's hat layer carries their village's headwear and the militia's helmet
		model.getHat().visible = true;
		return model;
	}

	/**
	 * A villager's body, cube for cube on the villager's own texture, and two free arms made of the same sleeve and hand the
	 * folded arms are painted with, so every village's clothes dress them without a texture of their own.
	 */
	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -10.0F, -4.0F, 8.0F, 10.0F, 8.0F), PartPose.ZERO);
		head.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -10.0F, -4.0F, 8.0F, 10.0F, 8.0F, new CubeDeformation(0.51F)),
			PartPose.ZERO);
		head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(24, 0).addBox(-1.0F, -1.0F, -6.0F, 2.0F, 4.0F, 2.0F), PartPose.offset(0.0F, -2.0F, 0.0F));
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 20).addBox(-4.0F, 0.0F, -3.0F, 8.0F, 12.0F, 6.0F).texOffs(0, 38)
			.addBox(-4.0F, 0.0F, -3.0F, 8.0F, 20.0F, 6.0F, new CubeDeformation(0.5F)), PartPose.ZERO);
		root.addOrReplaceChild("arms", CubeListBuilder.create().texOffs(44, 22).addBox(-8.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F).texOffs(44, 22)
			.addBox(4.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F, true).texOffs(40, 38).addBox(-4.0F, 2.0F, -2.0F, 8.0F, 4.0F, 4.0F),
			PartPose.offsetAndRotation(0.0F, 3.0F, -1.0F, -0.75F, 0.0F, 0.0F));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-2.0F, 12.0F, 0.0F));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 22).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
			PartPose.offset(2.0F, 12.0F, 0.0F));
		// the sleeve of a folded arm, and the hand at the end of its forearm
		root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(44, 22).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F).texOffs(40, 38)
			.addBox(-3.0F, 6.0F, -2.0F, 4.0F, 4.0F, 4.0F), PartPose.offset(-5.0F, 2.0F, 0.0F));
		root.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror().texOffs(44, 22).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 8.0F, 4.0F).texOffs(40, 38)
			.addBox(-1.0F, 6.0F, -2.0F, 4.0F, 4.0F, 4.0F), PartPose.offset(5.0F, 2.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 64).apply(MeshTransformer.scaling(0.9375F));
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final FactionFighter entity, final State state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		ArmedEntityRenderState.extractArmedEntityRenderState(entity, state, this.itemModelResolver, partialTicks);
		state.isRiding = entity.isPassenger();
		state.mainArm = entity.getMainArm();
		state.isAggressive = entity.isAggressive();
		FactionLook look = entity.look();
		if (entity.aiming()) {
			state.armPose = look.arms == FactionLook.Arms.BOW ? IllagerArmPose.BOW_AND_ARROW : IllagerArmPose.CROSSBOW_HOLD;
		} else if (entity.isAggressive()) {
			state.armPose = look.arms == FactionLook.Arms.BLADE ? IllagerArmPose.ATTACKING : IllagerArmPose.NEUTRAL;
		} else {
			// arms folded, the weapon put away
			state.armPose = IllagerArmPose.CROSSED;
			state.rightHandItemState.clear();
			state.leftHandItemState.clear();
		}
		state.look = look;
		state.clothes = this.clothes.computeIfAbsent(entity, MilitiaRenderer::clothes);
	}

	/** The clothes a villager of the biome they stand in wears. */
	private static Identifier clothes(final FactionFighter entity) {
		ResourceKey<VillagerType> type = VillagerType.byBiome(entity.level().getBiome(entity.blockPosition()));
		return type.identifier().withPath(path -> "textures/entity/villager/type/" + path + ".png");
	}

	@Override
	public Identifier getTextureLocation(final State state) {
		return BODY;
	}

	/** A villager's state, and which village clothes and militia gear go over the body. */
	public static final class State extends IllagerRenderState {
		public FactionLook look = FactionLook.MILITIA_1;
		public Identifier clothes = BODY;
	}

	/** The village's clothes, then the militia's gear over them, as a villager's profession is laid over theirs. */
	private static final class Clothes extends RenderLayer<State, IllagerModel<State>> {
		Clothes(final RenderLayerParent<State, IllagerModel<State>> parent) {
			super(parent);
		}

		@Override
		public void submit(final PoseStack pose, final SubmitNodeCollector collector, final int light, final State state, final float yRot, final float xRot) {
			if (state.isInvisible) {
				return;
			}
			renderColoredCutoutModel(this.getParentModel(), state.clothes, pose, collector, light, state, -1, 1);
			renderColoredCutoutModel(this.getParentModel(), state.look.texture(), pose, collector, light, state, -1, 2);
		}
	}
}
