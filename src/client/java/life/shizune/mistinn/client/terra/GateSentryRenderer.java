package life.shizune.mistinn.client.terra;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.PoseCarry;
import life.shizune.mistinn.client.enemy.Dying;
import life.shizune.mistinn.enemy.GreatDeath;
import life.shizune.mistinn.terra.GateSentry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Draws a gate sentry: its visor and its crystal lit while it is awake, dark while it kneels, flickering as it rises. */
public class GateSentryRenderer extends MobRenderer<GateSentry, GateSentryRenderState, GateSentryModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/terra/gate_sentry.png");
	private static final RenderType GLOW = RenderTypes.eyes(Mistinn.id("textures/entity/terra/gate_sentry_glow.png"));

	public GateSentryRenderer(final EntityRendererProvider.Context context) {
		super(context, new GateSentryModel(context.bakeLayer(GateSentryModel.LAYER)), 0.9F);
		this.addLayer(new LightLayer(this));
	}

	@Override
	public GateSentryRenderState createRenderState() {
		return new GateSentryRenderState();
	}

	@Override
	public void extractRenderState(final GateSentry entity, final GateSentryRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		// its power gone, it goes down on its knees
		state.kneel = Math.max(entity.kneel(partialTicks), Dying.drop(state, 6.0F, GreatDeath.SENTRY_DOWN - 6.0F));
		state.move = state.deathTime > 0.0F ? GateSentry.Move.NONE : entity.shownMove();
		Dying.settle(state);
		state.moveAge = entity.moveAge(partialTicks);
		state.id = entity.getId();
		state.taken = PoseCarry.follow(state.id, state.move, after(state.move), state.ageInTicks, lasts(state.move));
	}

	/** The move this one goes straight on from. */
	private static GateSentry.@Nullable Move after(final GateSentry.Move move) {
		return switch (move) {
			case SLAM -> GateSentry.Move.SLAM_WINDUP;
			case RECOVER -> GateSentry.Move.SLAM;
			default -> null;
		};
	}

	/** Ticks it takes to go over into a move from the one before. A wall stops it dead. */
	private static float lasts(final GateSentry.Move move) {
		return switch (move) {
			case SLAM, RUSH, STUCK -> 3.0F;
			default -> 8.0F;
		};
	}

	/** It does not tip over; its model goes down by itself. */
	@Override
	protected float getFlipDegrees() {
		return 0.0F;
	}

	@Override
	public Identifier getTextureLocation(final GateSentryRenderState state) {
		return TEXTURE;
	}

	/** Its lights: dark while it kneels; as it rises they catch, flickering, then hold. */
	private static final class LightLayer extends RenderLayer<GateSentryRenderState, GateSentryModel> {
		LightLayer(final RenderLayerParent<GateSentryRenderState, GateSentryModel> parent) {
			super(parent);
		}

		@Override
		public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int light, final GateSentryRenderState state,
			final float yRot, final float xRot) {
			if (state.kneel > 0.95F) {
				return;
			}
			if (state.kneel > 0.25F && ((int) (state.ageInTicks * 2.0F)) % 3 == 0) {
				return;
			}
			collector.order(1).submitModel(this.getParentModel(), state, poseStack, GLOW, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
	}
}
