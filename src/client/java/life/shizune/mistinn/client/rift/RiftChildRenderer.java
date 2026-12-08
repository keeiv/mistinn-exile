package life.shizune.mistinn.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.PoseCarry;
import life.shizune.mistinn.client.enemy.Dying;
import life.shizune.mistinn.enemy.GreatDeath;
import life.shizune.mistinn.rift.RiftChild;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Draws the rift's child, half again as large as its model, the rift's light burning in its cracks, its core and its tether. */
public class RiftChildRenderer extends MobRenderer<RiftChild, RiftChildRenderState, RiftChildModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/rift/rift_child.png");
	private static final Identifier GLOW = Mistinn.id("textures/entity/rift/rift_child_glow.png");
	/** How much larger than its model it is drawn. */
	private static final float SCALE = 1.5F;

	public RiftChildRenderer(final EntityRendererProvider.Context context) {
		super(context, new RiftChildModel(context.bakeLayer(RiftChildModel.LAYER)), 0.0F);
		this.addLayer(new RiftGlowLayer<>(this, state -> GLOW));
	}

	@Override
	public RiftChildRenderState createRenderState() {
		return new RiftChildRenderState();
	}

	@Override
	public void extractRenderState(final RiftChild entity, final RiftChildRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.move = state.deathTime > 0.0F ? RiftChild.Move.NONE : entity.shownMove();
		Dying.settle(state);
		state.moveAge = entity.moveAge() + partialTicks;
		state.id = entity.getId();
		state.taken = PoseCarry.follow(state.id, state.move, after(state.move), state.ageInTicks, lasts(state.move));
	}

	/** The move this one goes straight on from. */
	private static RiftChild.@Nullable Move after(final RiftChild.Move move) {
		return switch (move) {
			case PULL -> RiftChild.Move.PULL_WINDUP;
			case SWEEP -> RiftChild.Move.SWEEP_WINDUP;
			default -> null;
		};
	}

	/** Ticks it takes to go over into a move from the one before. */
	private static float lasts(final RiftChild.Move move) {
		return switch (move) {
			case SPENT, NONE -> 8.0F;
			default -> 6.0F;
		};
	}

	@Override
	protected void scale(final RiftChildRenderState state, final PoseStack poseStack) {
		poseStack.scale(SCALE, SCALE, SCALE);
		// dead, the rift draws it back in by what it hung from, thinner the faster it goes
		float taken = Dying.drop(state, GreatDeath.CHILD_TAKEN, GreatDeath.CHILD - GreatDeath.CHILD_TAKEN);
		if (taken > 0.0F) {
			poseStack.translate(0.0F, -7.0F * taken * taken, 0.0F);
			poseStack.scale(1.0F - 0.9F * taken, 1.0F + 1.2F * taken, 1.0F - 0.9F * taken);
		}
	}

	/** It does not tip over; its model goes down by itself. */
	@Override
	protected float getFlipDegrees() {
		return 0.0F;
	}

	@Override
	public Identifier getTextureLocation(final RiftChildRenderState state) {
		return TEXTURE;
	}
}
