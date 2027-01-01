package life.shizune.mistinn.client.hunt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.BeastAilment;
import life.shizune.mistinn.hunt.BeastKind;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.Grindmaw;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.Trap;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * Draws a great beast at half again its model's size (its boxes are drawn at 1.5x), with a layer that glows in the dark:
 * the cinderback's vents and the grindmaw's crystal and eyes. A rolling grindmaw turns end over end about its middle.
 */
public final class GreatBeastRenderer<T extends GreatBeast> extends MobRenderer<T, GreatBeastRenderState, EntityModel<GreatBeastRenderState>> {
	/** Every unit of the models is this much of a sixteenth of a block. */
	public static final float DRAWN = 1.5F;
	/** Where a curled grindmaw's middle is, in blocks above its feet at its ordinary size, and how fast it turns. */
	private static final float BALL_MIDDLE = 1.0F;
	private static final float ROLL_TURN = 28.0F;
	/** How far gone it is when its eyes shut. */
	private static final float SHUT = 0.6F;
	/** How far paralysis shakes it, in degrees. */
	private static final float SHAKES = 1.7F;
	/** How a mistbitten beast is tinted. */
	private static final int MISTBITTEN_TINT = 0xFF7E7890;

	private final Identifier texture;
	/** How large each unit of its model is drawn, against a sixteenth of a block. */
	private final float drawn;
	/** Whether its body is one that curls up and rolls. */
	private final boolean rolls;

	private GreatBeastRenderer(final EntityRendererProvider.Context context, final EntityModel<GreatBeastRenderState> model, final String kind,
		final float shadow) {
		this(context, model, kind, shadow, DRAWN);
	}

	private GreatBeastRenderer(final EntityRendererProvider.Context context, final EntityModel<GreatBeastRenderState> model, final String kind,
		final float shadow, final float drawn) {
		super(context, new DrowsyModel(model), shadow);
		this.drawn = drawn;
		this.rolls = model instanceof GrindmawModel;
		this.texture = Mistinn.id("textures/entity/hunt/" + kind + ".png");
		RenderType glow = RenderTypes.eyes(Mistinn.id("textures/entity/hunt/" + kind + "_glow.png"));
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int light, final GreatBeastRenderState state,
				final float yRot, final float xRot) {
				if (state.drowse < SHUT) {
					super.submit(poseStack, collector, light, state, yRot, xRot);
				}
			}

			@Override
			public RenderType renderType() {
				return glow;
			}
		});
	}

	public static GreatBeastRenderer<life.shizune.mistinn.hunt.Cinderback> cinderback(final EntityRendererProvider.Context context) {
		return new GreatBeastRenderer<>(context, new CinderbackModel(context.bakeLayer(CinderbackModel.LAYER)), "cinderback", 2.2F);
	}

	public static GreatBeastRenderer<Grindmaw> grindmaw(final EntityRendererProvider.Context context) {
		return new GreatBeastRenderer<>(context, new GrindmawModel(context.bakeLayer(GrindmawModel.LAYER)), "grindmaw", 2.0F);
	}

	/** A beast of the table, drawn on its body's model with its own kind's texture. */
	public static GreatBeastRenderer<HuntBeast> kind(final EntityRendererProvider.Context context, final BeastKind kind) {
		return switch (kind.skeleton) {
			case "heavyfoot" -> new GreatBeastRenderer<>(context, new HeavyfootModel(context.bakeLayer(HeavyfootModel.LAYER)), kind.id, 3.2F, 2.5F);
			case "furfang" -> new GreatBeastRenderer<>(context, new FurfangModel(context.bakeLayer(FurfangModel.LAYER)), kind.id, 3.0F, 2.5F);
			case "swiftfang" -> new GreatBeastRenderer<>(context, new SwiftfangModel(context.bakeLayer(SwiftfangModel.LAYER)), kind.id, 2.4F, 2.5F);
			case "longscale" -> new GreatBeastRenderer<>(context, new LongscaleModel(context.bakeLayer(LongscaleModel.LAYER)), kind.id, 2.6F, 2.5F);
			case "shellback" -> new GreatBeastRenderer<>(context, new ShellbackModel(context.bakeLayer(ShellbackModel.LAYER)), kind.id, 3.4F, 2.5F);
			case "jointleg" -> new GreatBeastRenderer<>(context, new JointlegModel(context.bakeLayer(JointlegModel.LAYER)), kind.id, 3.0F, 2.5F);
			case "leaper" -> new GreatBeastRenderer<>(context, new LeaperModel(context.bakeLayer(LeaperModel.LAYER)), kind.id, 3.4F, 2.5F);
			case "elder" -> new GreatBeastRenderer<>(context, new ElderModel(context.bakeLayer(ElderModel.LAYER)), kind.id, 5.0F, 2.5F);
			case "wingclaw" -> new GreatBeastRenderer<>(context, new WingclawModel(context.bakeLayer(WingclawModel.LAYER)), kind.id, 2.6F, 2.5F);
			default -> throw new IllegalStateException("no model for the body " + kind.skeleton);
		};
	}

	@Override
	public GreatBeastRenderState createRenderState() {
		return new GreatBeastRenderState();
	}

	@Override
	public void extractRenderState(final T entity, final GreatBeastRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.move = entity.move();
		state.moveAge = entity.moveAge(partialTicks);
		for (int i = 0; i < state.broken.length; i++) {
			state.broken[i] = entity.broken(i);
		}
		state.angry = entity.angry();
		BeastAilment held = BeastAilment.holding(entity);
		state.sleeping = entity.sleeping() || held == BeastAilment.SLEEP;
		state.drowse = DrowsyModel.gone(entity, state.sleeping, entity.tickCount + partialTicks);
		state.locked = held == BeastAilment.PARALYSIS || Trap.holding(entity) == Trap.STORMWIRE;
		state.limping = entity.limping();
		SunkenPose.extract(entity, state, entity.tickCount + partialTicks);
		ClimbPose.extract(entity, state, entity.tickCount + partialTicks);
		WearyPose.extract(entity, state, entity.tickCount + partialTicks);
		state.mistbitten = entity.mark() == life.shizune.mistinn.hunt.BeastMark.MISTBITTEN;
		life.shizune.mistinn.client.duel.DuelStage.Pose staged = life.shizune.mistinn.client.duel.DuelStage.sample(entity, partialTicks);
		state.entrance = staged;
		if (staged != null) {
			// staged by an opening, or standing on the list: its move (read at the whole tick, never blended between two),
			// how far into it, and its stride are the clip's
			float whole = (float) Math.floor(staged.tick());
			state.move = Math.round(staged.clip().at("beast.move", staged.length() <= 0.0F ? 0.0F : whole / staged.length()));
			state.moveAge = staged.clip().at("beast.age", staged.p());
			state.walkAnimationPos = staged.clip().at("beast.walk", staged.p());
			state.walkAnimationSpeed = staged.clip().at("beast.pace", staged.p());
			state.bodyRot = staged.yaw();
			// and what no move of its own gives it: where it looks, its whole body's lean, its temper
			state.yRot = staged.clip().at("beast.look_yaw", staged.p());
			state.xRot = staged.clip().at("beast.look_pitch", staged.p());
			state.stagePitch = staged.clip().at("beast.pitch", staged.p());
			state.stageRoll = staged.clip().at("beast.roll", staged.p());
			state.stagePivot = staged.clip().at("beast.pivot", staged.p());
			state.angry = staged.clip().at("beast.angry", staged.p()) > 0.5F;
			state.sleeping = staged.clip().at("beast.sleep", staged.p()) > 0.5F;
			state.drowse = state.sleeping ? 1.0F : 0.0F;
			state.locked = false;
			state.sunk = 0.0F;
			state.reared = 0.0F;
			state.weary = 0.0F;
			state.limping = false;
			state.hasRedOverlay = false;
		} else {
			state.stagePitch = 0.0F;
			state.stageRoll = 0.0F;
		}
	}

	@Override
	protected AABB getBoundingBoxForCulling(final T entity, final float partialTicks) {
		// its head, tail and wings reach well past the box it stands in
		double reach = entity.measured() * 0.6;
		return super.getBoundingBoxForCulling(entity, partialTicks).inflate(reach, reach * 0.5, reach);
	}

	@Override
	protected void scale(final GreatBeastRenderState state, final PoseStack poseStack) {
		poseStack.scale(this.drawn, this.drawn, this.drawn);
	}

	@Override
	protected void setupRotations(final GreatBeastRenderState state, final PoseStack poseStack, final float bodyRot, final float entityScale) {
		SunkenPose.lower(state, poseStack, entityScale);
		super.setupRotations(state, poseStack, bodyRot, entityScale);
		SunkenPose.heave(state, poseStack);
		ClimbPose.rear(state, poseStack);
		if (state.stagePitch != 0.0F || state.stageRoll != 0.0F) {
			// here its front is towards -z and its right towards +x
			poseStack.translate(0.0F, 0.0F, -state.stagePivot);
			poseStack.rotateDegrees(Axis.XP, state.stagePitch);
			poseStack.rotateDegrees(Axis.ZP, -state.stageRoll);
			poseStack.translate(0.0F, 0.0F, state.stagePivot);
		}
		if (state.locked) {
			// every limb of it pulling against itself, in fits
			float fit = SHAKES * (0.45F + 0.55F * Mth.abs(Mth.sin(state.ageInTicks * 0.31F)));
			poseStack.rotateDegrees(Axis.ZP, Mth.sin(state.ageInTicks * 2.9F) * fit);
			poseStack.rotateDegrees(Axis.YP, Mth.sin(state.ageInTicks * 2.3F + 1.0F) * fit);
		}
		if (this.rolls && state.move == Grindmaw.ROLL) {
			// curled into a ball, it turns end over end about its middle
			poseStack.translate(0.0F, BALL_MIDDLE, 0.0F);
			poseStack.rotateDegrees(Axis.XP, state.moveAge * ROLL_TURN);
			poseStack.translate(0.0F, -BALL_MIDDLE, 0.0F);
		}
	}

	@Override
	protected int getModelTint(final GreatBeastRenderState state) {
		// the mist that ate it has darkened it through
		return state.mistbitten ? MISTBITTEN_TINT : super.getModelTint(state);
	}

	@Override
	protected boolean isShaking(final GreatBeastRenderState state) {
		return super.isShaking(state) || state.limping;
	}

	@Override
	public Identifier getTextureLocation(final GreatBeastRenderState state) {
		return this.texture;
	}
}
