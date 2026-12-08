package life.shizune.mistinn.client.keeper;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.PoseCarry;
import life.shizune.mistinn.client.enemy.Dying;
import life.shizune.mistinn.enemy.GreatDeath;
import life.shizune.mistinn.keeper.RustWheel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * 鏽輪 drawn with its own model. A move's clip leans and lifts the whole of it; stuck, it shudders against the stone.
 */
public class RustWheelRenderer extends MobRenderer<RustWheel, RustWheelRenderState, RustWheelModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/rust_wheel.png");

	public RustWheelRenderer(final EntityRendererProvider.Context context) {
		super(context, new RustWheelModel(context.bakeLayer(RustWheelModel.LAYER)), 1.4F);
	}

	@Override
	public RustWheelRenderState createRenderState() {
		return new RustWheelRenderState();
	}

	@Override
	public void extractRenderState(final RustWheel entity, final RustWheelRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.turned = entity.turned(partialTicks);
		life.shizune.mistinn.boss.BossMove move = entity.currentMove();
		state.move = move == null ? null : move.id();
		state.moveTicks = entity.moveTicks() + (entity.moveHeld() ? 0.0F : partialTicks * entity.moveRate());
		state.moveWindup = move == null ? 0 : move.windup();
		state.moveLength = move == null ? 0 : move.length();
		state.stuck = move != null && "stuck".equals(move.id());
		state.broken = entity.broken();
		state.momentum = entity.momentum();
		if (state.deathTime > 0.0F) {
			state.move = "death";
			state.moveLength = 60;
			state.moveTicks = Math.min(state.deathTime, GreatDeath.KEEPER_POSED);
			state.stuck = false;
			Dying.settle(state);
		}
		// staged by a fight's opening or stood on the list's right, the clip is the whole of it
		life.shizune.mistinn.client.duel.DuelStage.Pose staged = life.shizune.mistinn.client.duel.DuelStage.sample(entity, partialTicks);
		state.setData(life.shizune.mistinn.client.duel.DuelStage.KEY, staged);
		state.id = entity.getId();
		state.taken = staged != null ? 1.0F : PoseCarry.follow(state.id, state.move, state.moveTicks, state.moveLength, state.ageInTicks);
		if (staged != null) {
			state.move = null;
			state.stuck = false;
			state.broken = false;
			state.hasRedOverlay = false;
			state.turned = staged.clip().rad("wheel.turn", staged.p());
			state.bodyRot = staged.yaw();
			state.yRot = 0.0F;
			state.xRot = 0.0F;
		}
	}

	@Override
	protected void setupRotations(final RustWheelRenderState state, final PoseStack poseStack, final float bodyRot, final float entityScale) {
		super.setupRotations(state, poseStack, bodyRot, entityScale);
		life.shizune.mistinn.client.duel.DuelStage.Pose staged = state.getData(life.shizune.mistinn.client.duel.DuelStage.KEY);
		if (staged != null) {
			life.shizune.mistinn.client.anim.Poser.root(staged.clip(), staged.p(), poseStack, 1, entityScale);
			return;
		}
		life.shizune.mistinn.client.anim.Clip clip = RustWheelModel.clip(state);
		float[] r = PoseCarry.root(state.id, state.taken, clip, RustWheelModel.progress(state));
		life.shizune.mistinn.client.anim.Poser.root(r[0], r[1], r[2], r[3], r[4], r[5], r[6], poseStack, 1, entityScale);
		if (state.stuck) {
			poseStack.rotateDegrees(Axis.ZP, (2.5F * Mth.sin(state.ageInTicks * 2.3F)));
		}
	}

	/** It does not tip over; its death is a clip. */
	@Override
	protected float getFlipDegrees() {
		return 0.0F;
	}

	@Override
	public Identifier getTextureLocation(final RustWheelRenderState state) {
		return TEXTURE;
	}
}
