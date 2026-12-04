package life.shizune.mistinn.client.cunning;

import life.shizune.mistinn.cunning.Tell;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * The poses of a cunning creature's tricks, laid over whatever else it is doing so each trick reads from across a
 * field: the shield brought up across the chest, a blow drawn back high over the head for a charge, the rod lifted
 * over the shoulder before a cast, an arm across the eyes against a flash, and the crouch and tumble of a roll. Only humanoid bodies are posed; the rest show
 * their tricks by sound and stance alone.
 */
public final class CunningPose {
	/** What a creature shows now: a tell's kind and how far into it, which way a roll goes, and whether its shield is up. */
	private record Shown(int kind, float into, int length, float side, boolean shield, boolean leftOff) {
	}

	private static final RenderStateDataKey<Shown> KEY = RenderStateDataKey.create(() -> "mistinn:cunning_pose");
	/** No tell at all. */
	private static final int NONE = -1;
	/** Ticks a pose takes to come on. */
	private static final float EASE = 4.0F;
	/** Shield arm, as the game holds a raised shield. */
	private static final float SHIELD_PITCH = 0.9424779F;
	private static final float SHIELD_YAW = 0.5235988F;
	/** Arms raised over the head for a charge, and the rod arm for a cast. */
	private static final float CHARGE_PITCH = -2.8F;
	private static final float CAST_PITCH = -2.9F;
	/** The arm across the eyes against a flash. */
	private static final float COVER_PITCH = -2.2F;
	private static final float COVER_YAW = 0.7F;
	/** Half the body's height in model units: the roll turns about the middle of the body. */
	private static final float MIDDLE = 12.0F;

	private CunningPose() {
	}

	public static void extract(final LivingEntity entity, final LivingEntityRenderState state, final float partialTicks) {
		if (!(entity instanceof Mob mob)) {
			state.setData(KEY, null);
			return;
		}
		boolean shield = mob.isUsingItem() && mob.getUsedItemHand() == InteractionHand.OFF_HAND && mob.getUseItem().is(Items.SHIELD);
		Tell tell = mob.getAttached(Tell.TELL);
		boolean leftOff = mob.getMainArm() == HumanoidArm.RIGHT;
		if (tell == null) {
			state.setData(KEY, shield ? new Shown(NONE, 0.0F, 0, 0.0F, true, leftOff) : null);
			return;
		}
		float into = mob.level().getGameTime() - tell.start() + partialTicks;
		if (into < 0.0F || into > tell.length() + 1.0F) {
			state.setData(KEY, shield ? new Shown(NONE, 0.0F, 0, 0.0F, true, leftOff) : null);
			return;
		}
		state.setData(KEY, new Shown(tell.kind(), into, tell.length(), tell.side(), shield, leftOff));
	}

	public static void apply(final Model<?> model, final Object renderState) {
		if (!(model instanceof HumanoidModel<?> body) || !(renderState instanceof LivingEntityRenderState state)) {
			return;
		}
		Shown shown = state.getData(KEY);
		if (shown == null || state.deathTime > 0.0F) {
			return;
		}
		ModelPart off = shown.leftOff() ? body.leftArm : body.rightArm;
		ModelPart main = shown.leftOff() ? body.rightArm : body.leftArm;
		if (shown.shield()) {
			off.xRot = off.xRot * 0.5F - SHIELD_PITCH;
			off.yRot = shown.leftOff() ? SHIELD_YAW : -SHIELD_YAW;
		}
		float ease = Mth.clamp(shown.into() / EASE, 0.0F, 1.0F);
		switch (shown.kind()) {
			case Tell.CHARGE -> {
				// the blow drawn back high, the body leaning away from it
				main.xRot = Mth.lerp(ease, main.xRot, CHARGE_PITCH);
				main.zRot = 0.0F;
				if (!shown.shield()) {
					off.xRot = Mth.lerp(ease, off.xRot, CHARGE_PITCH + 0.3F);
				}
				body.body.xRot -= 0.2F * ease;
				body.head.xRot -= 0.15F * ease;
			}
			case Tell.CAST -> {
				// the rod lifted back over the shoulder
				off.xRot = Mth.lerp(ease, off.xRot, CAST_PITCH);
				off.yRot = 0.0F;
				off.zRot = shown.leftOff() ? 0.25F * ease : -0.25F * ease;
			}
			case Tell.ROLL -> roll(body, shown);
			case Tell.COVER -> {
				// an arm thrown across the eyes, the head turned down and away from the flash
				ModelPart cover = shown.shield() ? main : off;
				cover.xRot = Mth.lerp(ease, cover.xRot, COVER_PITCH);
				cover.yRot = Mth.lerp(ease, cover.yRot, cover == body.rightArm ? -COVER_YAW : COVER_YAW);
				cover.zRot = 0.0F;
				body.head.xRot = Mth.lerp(ease, body.head.xRot, 0.5F);
				body.head.yRot = Mth.lerp(ease, body.head.yRot, cover == body.rightArm ? -0.4F : 0.4F);
			}
			default -> {
			}
		}
	}

	/** The crouch, then a tumble to one side about the middle of the body with the limbs tucked in. */
	private static void roll(final HumanoidModel<?> body, final Shown shown) {
		ModelPart root = body.root();
		if (shown.into() < Tell.CROUCH) {
			float crouch = Mth.sin(shown.into() / Tell.CROUCH * Mth.HALF_PI);
			body.body.xRot += 0.45F * crouch;
			body.head.xRot += 0.2F * crouch;
			body.rightLeg.xRot -= 0.6F * crouch;
			body.leftLeg.xRot -= 0.6F * crouch;
			root.y += 3.0F * crouch;
			return;
		}
		float t = Mth.clamp((shown.into() - Tell.CROUCH) / Math.max(1, shown.length() - Tell.CROUCH), 0.0F, 1.0F);
		// quick through the turn, slowing as it comes up
		float spin = (1.0F - (1.0F - t) * (1.0F - t)) * Mth.TWO_PI * Math.signum(shown.side() == 0.0F ? 1.0F : shown.side());
		float tuck = Mth.sin(t * Mth.PI);
		root.zRot += spin;
		root.x += MIDDLE * Mth.sin(spin);
		root.y += MIDDLE - MIDDLE * Mth.cos(spin) + 4.0F * tuck;
		body.body.xRot += 0.5F * tuck;
		body.head.xRot += 0.4F * tuck;
		body.rightArm.xRot = Mth.lerp(tuck, body.rightArm.xRot, -1.2F);
		body.leftArm.xRot = Mth.lerp(tuck, body.leftArm.xRot, -1.2F);
		body.rightLeg.xRot = Mth.lerp(tuck, body.rightLeg.xRot, -1.4F);
		body.leftLeg.xRot = Mth.lerp(tuck, body.leftLeg.xRot, -1.4F);
	}

	/** Test hook: the pose a creature shows now, as a kind (or -1), for checking that a tell reached the client. */
	public static int shownKind(final @Nullable Object renderState) {
		if (renderState instanceof LivingEntityRenderState state) {
			Shown shown = state.getData(KEY);
			return shown == null ? NONE : shown.kind();
		}
		return NONE;
	}
}
