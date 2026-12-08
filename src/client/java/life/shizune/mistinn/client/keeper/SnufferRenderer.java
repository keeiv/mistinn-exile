package life.shizune.mistinn.client.keeper;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.anim.PoseCarry;
import life.shizune.mistinn.client.anim.Poser;
import life.shizune.mistinn.client.enemy.Dying;
import life.shizune.mistinn.enemy.GreatDeath;
import life.shizune.mistinn.keeper.Snuffer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

/**
 * 熄燈人 drawn with its own model: the lantern is its head. The lantern in the head slot is not
 * drawn; it only says which flame burns (a lantern while lit, a soul lantern once the room goes
 * dark), and the glow layer lights the flame in that colour. The hook is its held item.
 */
public class SnufferRenderer extends HumanoidMobRenderer<Snuffer, SnufferRenderState, SnufferModel> {
	private static final Identifier TEXTURE = Mistinn.id("textures/entity/snuffer.png");
	private static final RenderType FLAME = RenderTypes.eyes(Mistinn.id("textures/entity/snuffer_glow.png"));
	private static final RenderType SOUL_FLAME = RenderTypes.eyes(Mistinn.id("textures/entity/snuffer_glow_soul.png"));

	public SnufferRenderer(final EntityRendererProvider.Context context) {
		super(context, new SnufferModel(context.bakeLayer(SnufferModel.LAYER)), 0.7F);
		this.addLayer(new FlameLayer(this));
	}

	@Override
	public SnufferRenderState createRenderState() {
		return new SnufferRenderState();
	}

	@Override
	public void extractRenderState(final Snuffer entity, final SnufferRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.soulFlame = entity.getItemBySlot(EquipmentSlot.HEAD).is(Items.SOUL_LANTERN);
		life.shizune.mistinn.boss.BossMove move = entity.currentMove();
		state.move = move == null ? null : move.id();
		state.moveLength = move == null ? 0 : move.length();
		// a held move (in the air, waiting to land) keeps its pose instead of creeping on between ticks
		state.moveTicks = entity.moveTicks() + (entity.moveHeld() ? 0.0F : partialTicks * entity.moveRate());
		// standing with nothing to do, it now and then tilts its lantern, shifts its weight or heaves a breath
		boolean still = move == null && state.walkAnimationSpeed < 0.05F;
		state.idle = still ? SnufferModel.idle(entity.getId(), state.ageInTicks) : null;
		state.idleTicks = SnufferModel.idleTicks(state.ageInTicks);
		state.turnSpeed = net.minecraft.util.Mth.wrapDegrees(entity.yBodyRot - entity.yBodyRotO);
		// the model already is the lantern
		state.headItem.clear();
		// the one time it looks back: in the silence it turns its back on the view; then its head alone comes round
		// to the view (not to the hunter), all the way
		float away = life.shizune.mistinn.client.ledger.SnufferScare.away(entity.getId(), partialTicks);
		state.watch = life.shizune.mistinn.client.ledger.SnufferScare.turned(entity.getId(), partialTicks);
		net.minecraft.world.phys.Vec3 eye = away > 0.0F || state.watch > 0.0F ? life.shizune.mistinn.client.ledger.SnufferScare.eye(partialTicks) : null;
		if (eye != null) {
			net.minecraft.world.phys.Vec3 from = entity.getEyePosition(partialTicks);
			double dx = eye.x - from.x;
			double dy = eye.y - from.y;
			double dz = eye.z - from.z;
			float toView = (float) Math.toDegrees(Math.atan2(-dx, dz));
			if (away > 0.0F) {
				state.bodyRot = net.minecraft.util.Mth.rotLerp(away, state.bodyRot, toView + 180.0F);
				state.yRot = net.minecraft.util.Mth.rotLerp(away, state.yRot, 0.0F);
				// all the way round, over the left shoulder
				state.watchYaw = 180.0F - Math.abs(net.minecraft.util.Mth.wrapDegrees(toView + 180.0F - state.bodyRot));
			} else {
				// to a kind hunter, the short way round
				state.watchYaw = net.minecraft.util.Mth.wrapDegrees(toView - state.bodyRot);
			}
			state.watchPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		} else {
			state.watch = 0.0F;
		}
		if (state.deathTime > 0.0F) {
			state.move = "death";
			state.moveLength = 64;
			state.moveTicks = Math.min(state.deathTime, GreatDeath.SNUFFER_POSED);
			state.idle = null;
			state.walkAnimationSpeed = 0.0F;
			Dying.settle(state);
		}
		// staged by a fight's opening or stood on the list's right, the clip is the whole of it
		life.shizune.mistinn.client.duel.DuelStage.Pose staged = life.shizune.mistinn.client.duel.DuelStage.sample(entity, partialTicks);
		state.setData(life.shizune.mistinn.client.duel.DuelStage.KEY, staged);
		state.id = entity.getId();
		state.taken = staged != null ? 1.0F : PoseCarry.follow(state.id, state.move != null ? state.move : state.idle,
			state.move != null ? state.moveTicks : state.idleTicks, state.move != null ? state.moveLength : SnufferModel.IDLE_LENGTH, state.ageInTicks);
		if (staged != null) {
			state.move = null;
			state.idle = null;
			state.watch = 0.0F;
			state.turnSpeed = 0.0F;
			state.walkAnimationSpeed = 0.0F;
			state.hasRedOverlay = false;
			state.bodyRot = staged.yaw();
			state.yRot = 0.0F;
			state.xRot = 0.0F;
		}
	}

	/** The whole body sinks into the slam's crouch and the stagger's hunch. */
	@Override
	protected void setupRotations(final SnufferRenderState state, final PoseStack poseStack, final float bodyRot, final float entityScale) {
		super.setupRotations(state, poseStack, bodyRot, entityScale);
		life.shizune.mistinn.client.duel.DuelStage.Pose staged = state.getData(life.shizune.mistinn.client.duel.DuelStage.KEY);
		if (staged != null) {
			Poser.root(staged.clip(), staged.p(), poseStack, 1, entityScale);
			return;
		}
		Clip clip = SnufferModel.clip(state);
		float[] r = PoseCarry.root(state.id, state.taken, clip, SnufferModel.progress(state));
		Poser.root(r[0], r[1], r[2], r[3], r[4], r[5], r[6], poseStack, 1, entityScale);
	}

	/** It does not tip over; its death is a clip. */
	@Override
	protected float getFlipDegrees() {
		return 0.0F;
	}

	@Override
	public Identifier getTextureLocation(final SnufferRenderState state) {
		return TEXTURE;
	}

	@Override
	protected void scale(final SnufferRenderState state, final PoseStack poseStack) {
		// about three blocks from the 39-pixel frame (ring to soles), bent to a little under, and narrower than tall
		poseStack.scale(1.12F, 1.22F, 1.12F);
	}

	/** 燈焰: the flame and the light on the lantern floor, full bright, warm or cold. */
	private static final class FlameLayer extends RenderLayer<SnufferRenderState, SnufferModel> {
		FlameLayer(final RenderLayerParent<SnufferRenderState, SnufferModel> parent) {
			super(parent);
		}

		@Override
		public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int light, final SnufferRenderState state, final float yRot, final float xRot) {
			if (!Dying.lit(state, GreatDeath.SNUFFER_OUT)) {
				return;
			}
			collector.order(1).submitModel(this.getParentModel(), state, poseStack, state.soulFlame ? SOUL_FLAME : FLAME, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
		}
	}
}
