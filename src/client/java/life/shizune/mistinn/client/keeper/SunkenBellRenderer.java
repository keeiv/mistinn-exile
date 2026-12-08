package life.shizune.mistinn.client.keeper;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.anim.PoseCarry;
import life.shizune.mistinn.client.anim.Poser;
import life.shizune.mistinn.client.enemy.Dying;
import life.shizune.mistinn.enemy.GreatDeath;
import life.shizune.mistinn.keeper.SunkenBell;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;

/** 沉鐘 drawn with its own model; the clapper is part of its arm, not a held item. */
public class SunkenBellRenderer extends HumanoidMobRenderer<SunkenBell, SunkenBellRenderState, SunkenBellModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/sunken_bell.png");

	public SunkenBellRenderer(final EntityRendererProvider.Context context) {
		super(context, new SunkenBellModel(context.bakeLayer(SunkenBellModel.LAYER)), 0.9F);
	}

	@Override
	public SunkenBellRenderState createRenderState() {
		return new SunkenBellRenderState();
	}

	@Override
	public void extractRenderState(final SunkenBell entity, final SunkenBellRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		life.shizune.mistinn.boss.BossMove move = entity.currentMove();
		state.move = move == null ? null : move.id();
		state.moveLength = move == null ? 0 : move.length();
		state.moveTicks = entity.moveTicks() + (entity.moveHeld() ? 0.0F : partialTicks * entity.moveRate());
		boolean still = move == null && state.walkAnimationSpeed < 0.05F;
		state.idle = still ? SunkenBellModel.idle(entity.getId(), state.ageInTicks) : null;
		state.idleTicks = SunkenBellModel.idleTicks(state.ageInTicks);
		state.cracked = entity.cracked();
		state.headItem.clear();
		if (state.deathTime > 0.0F) {
			state.move = "death";
			state.moveLength = 60;
			state.moveTicks = Math.min(state.deathTime, GreatDeath.KEEPER_POSED);
			state.idle = null;
			state.walkAnimationSpeed = 0.0F;
			Dying.settle(state);
		}
		// staged by a fight's opening or stood on the list's right, the clip is the whole of it
		life.shizune.mistinn.client.duel.DuelStage.Pose staged = life.shizune.mistinn.client.duel.DuelStage.sample(entity, partialTicks);
		state.setData(life.shizune.mistinn.client.duel.DuelStage.KEY, staged);
		state.id = entity.getId();
		state.taken = staged != null ? 1.0F : PoseCarry.follow(state.id, state.move != null ? state.move : state.idle,
			state.move != null ? state.moveTicks : state.idleTicks, state.move != null ? state.moveLength : SunkenBellModel.IDLE_LENGTH, state.ageInTicks);
		if (staged != null) {
			state.move = null;
			state.idle = null;
			state.walkAnimationSpeed = 0.0F;
			state.hasRedOverlay = false;
			state.bodyRot = staged.yaw();
			state.yRot = 0.0F;
			state.xRot = 0.0F;
		}
	}

	/** The whole body sinks into the toll's lift and the stagger's sag. */
	@Override
	protected void setupRotations(final SunkenBellRenderState state, final PoseStack poseStack, final float bodyRot, final float entityScale) {
		super.setupRotations(state, poseStack, bodyRot, entityScale);
		life.shizune.mistinn.client.duel.DuelStage.Pose staged = state.getData(life.shizune.mistinn.client.duel.DuelStage.KEY);
		if (staged != null) {
			Poser.root(staged.clip(), staged.p(), poseStack, 1, entityScale);
			return;
		}
		Clip clip = SunkenBellModel.clip(state);
		float[] r = PoseCarry.root(state.id, state.taken, clip, SunkenBellModel.progress(state));
		Poser.root(r[0], r[1], r[2], r[3], r[4], r[5], r[6], poseStack, 1, entityScale);
	}

	/** It does not tip over; its death is a clip. */
	@Override
	protected float getFlipDegrees() {
		return 0.0F;
	}

	@Override
	public Identifier getTextureLocation(final SunkenBellRenderState state) {
		return TEXTURE;
	}

	@Override
	protected void scale(final SunkenBellRenderState state, final PoseStack poseStack) {
		// a little under three blocks from the 44-pixel frame, bell and all
		poseStack.scale(1.05F, 1.05F, 1.05F);
	}
}
