package life.shizune.mistinn.client.terra;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.Ease;
import life.shizune.mistinn.client.anim.PoseCarry;
import life.shizune.mistinn.client.enemy.Dying;
import life.shizune.mistinn.terra.CrystalDrake;
import life.shizune.mistinn.terra.CrystalElder;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Draws a crystal drake, its eyes, core gem and seams of light glowing in the dark; the crown
 * elder is the same creature, drawn bigger in its own colours.
 */
public class CrystalDrakeRenderer<T extends CrystalDrake> extends MobRenderer<T, CrystalDrakeRenderState, CrystalDrakeModel> {
	private final Identifier texture;
	private final float size;

	public CrystalDrakeRenderer(final EntityRendererProvider.Context context, final String name, final float size) {
		super(context, new CrystalDrakeModel(context.bakeLayer(CrystalDrakeModel.LAYER)), 1.4F * size);
		this.texture = Mistinn.id("textures/entity/terra/" + name + ".png");
		this.size = size;
		RenderType glow = RenderTypes.eyes(Mistinn.id("textures/entity/terra/" + name + "_glow.png"));
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return glow;
			}

			@Override
			public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int light, final CrystalDrakeRenderState state, final float yRot, final float xRot) {
				if (Dying.lit(state, 30.0F)) {
					super.submit(poseStack, collector, light, state, yRot, xRot);
				}
			}
		});
	}

	public static CrystalDrakeRenderer<CrystalDrake> drake(final EntityRendererProvider.Context context) {
		return new CrystalDrakeRenderer<>(context, "crystal_drake", 1.0F);
	}

	public static CrystalDrakeRenderer<CrystalElder> elder(final EntityRendererProvider.Context context) {
		return new CrystalDrakeRenderer<>(context, "crystal_elder", 2.2F);
	}

	@Override
	protected void scale(final CrystalDrakeRenderState state, final PoseStack poseStack) {
		poseStack.scale(this.size, this.size, this.size);
	}

	@Override
	public CrystalDrakeRenderState createRenderState() {
		return new CrystalDrakeRenderState();
	}

	@Override
	public void extractRenderState(final T entity, final CrystalDrakeRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.aloft = entity.aloft(partialTicks);
		state.swoop = entity.swoop(partialTicks);
		state.bite = entity.bite(partialTicks);
		if (entity instanceof CrystalElder elder) {
			state.move = elder.shownMove();
			state.moveAge = elder.moveAge(partialTicks);
		} else {
			state.move = CrystalElder.Move.NONE;
			state.moveAge = 0.0F;
		}
		if (state.deathTime > 0.0F) {
			// dropped out of the air, it lies as a charge into stone leaves it, and worse
			state.move = CrystalElder.Move.STUNNED;
			state.moveAge = state.deathTime;
			state.swoop = 0.0F;
			state.bite = 0.0F;
			Dying.settle(state);
		}
		state.falling = Ease.toward(entity, 1, state.deathTime > 0.0F && !entity.onGround() ? 1.0F : 0.0F, partialTicks, 0.2F);
		state.aloft = Ease.toward(entity, 0, state.deathTime > 0.0F ? 0.0F : state.aloft, partialTicks, state.deathTime > 0.0F ? 0.12F : 1.0F);
		state.id = entity.getId();
		state.taken = PoseCarry.follow(state.id, state.move, null, state.ageInTicks, lasts(state.move));
		// pitched along its flight: nose down into a dive, up as it climbs
		double rise = entity.getDeltaMovement().y;
		double across = entity.getDeltaMovement().horizontalDistance();
		state.dive = state.aloft * Mth.clamp((float) -Math.atan2(rise, Math.max(0.05, across)), -0.6F, 0.9F);
	}

	/** Ticks the elder takes to go over into a move from the one before: hardly any into a blow, its time about getting up from a stun. */
	private static float lasts(final CrystalElder.Move move) {
		return switch (move) {
			case SWEEP -> 2.0F;
			case CHARGE, STUNNED -> 4.0F;
			case NONE -> 10.0F;
			default -> 8.0F;
		};
	}

	/** It does not tip over; its model goes down by itself. */
	@Override
	protected float getFlipDegrees() {
		return 0.0F;
	}

	@Override
	public Identifier getTextureLocation(final CrystalDrakeRenderState state) {
		return this.texture;
	}
}
