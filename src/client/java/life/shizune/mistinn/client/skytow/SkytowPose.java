package life.shizune.mistinn.client.skytow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import life.shizune.mistinn.client.bow.BowLeapClient;
import life.shizune.mistinn.skytow.SkytowService;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The body on the line. Towed, the hand that holds the silk reaches straight along it, the other arm and both legs trail
 * and the body leans into the pull, all of it given up to the bug; caught in the air, the arm reaches up and the knees
 * come in; running up a wall, the legs drive in turn while the line hand stays up; when the line snaps, the body is
 * thrown back loose. The line is held in the favoured hand, or in the other when only that one can hold it.
 */
public final class SkytowPose {
	public static final RenderStateDataKey<State> KEY = RenderStateDataKey.create(() -> "mistinn:skytow");
	/** How far the body leans into a pull, in degrees. */
	private static final float LEAN = 38.0F;
	/** The height the body is tipped about, in blocks: about the hips. */
	public static final float PIVOT = 0.9F;

	/** What the renderer needs: which move, how far through it (ticks), where the line runs from the body, and how much of the pose shows. */
	public record State(SkytowService.Kind kind, float ticks, float yaw, float pitch, float weight, boolean wall, boolean right) {
	}

	private SkytowPose() {
	}

	/** Whether this body holds the line in its right hand. */
	public static boolean rightHand(final LivingEntity body) {
		return body instanceof Player player ? SkytowService.rightHand(player) : body.getMainArm() == HumanoidArm.RIGHT;
	}

	/** The pose for this body now, or null when no line is out. */
	public static @Nullable State sample(final LivingEntity player, final float partial) {
		boolean wall = player == Minecraft.getInstance().player && SkytowClient.wallTicks() >= 0;
		// up with a bow drawn the arms are the bow's, and the line is on the belt
		SkytowClient.Tow tow = BowLeapClient.sample(player) != null ? null : SkytowClient.sample(player.getId());
		if (tow == null) {
			return wall ? new State(SkytowService.Kind.PULL, SkytowClient.wallTicks() + partial, 0.0F, -60.0F, 1.0F, true, rightHand(player)) : null;
		}
		float t = tow.ticks();
		Vec3 shoulder = player.getPosition(partial).add(0.0, 1.38 * player.getScale(), 0.0);
		Vec3 along = tow.at().subtract(shoulder);
		float bodyYaw = Mth.lerp(partial, player.yBodyRotO, player.yBodyRot);
		// yaw as the game counts it (0 toward south, turning west), pitch down positive, both against the body
		float yaw = (float) Math.toDegrees(Math.atan2(-along.x, along.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(along.y, Math.sqrt(along.x * along.x + along.z * along.z)));
		float length = tow.length();
		// a snap takes the body at once and lets it go as the line flies off
		float weight = tow.kind() == SkytowService.Kind.SNAP ? Math.max(0.0F, 1.0F - t / length)
			: t < 1.5F ? t / 1.5F : t > length - 5.0F ? Math.max(0.0F, (length - t) / 5.0F) : 1.0F;
		return new State(tow.kind(), t, Mth.wrapDegrees(yaw - bodyYaw), Mth.clamp(pitch, -90.0F, 90.0F), weight, wall, rightHand(player));
	}

	/** Arms and legs, after the model has posed them its own way. */
	public static void limbs(final HumanoidModel<?> model, final HumanoidRenderState state, final State pose) {
		float w = pose.weight();
		boolean right = pose.right();
		ModelPart line = right ? model.rightArm : model.leftArm;
		ModelPart other = right ? model.leftArm : model.rightArm;
		int side = right ? 1 : -1;
		// the line hand along the silk: as a drawn bow's arm, straight out the way the eye would look, raised by as much
		// as the body leans so it still lies along the silk
		line.xRot = Mth.lerp(w, line.xRot, -Mth.HALF_PI + (pose.pitch() - lean(pose)) * Mth.DEG_TO_RAD);
		line.yRot = Mth.lerp(w, line.yRot, Mth.clamp(pose.yaw(), -70.0F, 70.0F) * Mth.DEG_TO_RAD);
		line.zRot = Mth.lerp(w, line.zRot, 0.0F);
		if (pose.wall()) {
			float stride = Mth.sin(pose.ticks() * 1.3F);
			model.rightLeg.xRot = -0.9F * stride - 0.3F;
			model.leftLeg.xRot = 0.9F * stride - 0.3F;
			other.xRot = 0.7F * stride;
			return;
		}
		if (pose.kind() == SkytowService.Kind.SNAP) {
			// the line gone: the hand that held it flung up and back, the rest thrown loose
			line.xRot = Mth.lerp(w, line.xRot, -2.7F);
			line.zRot = Mth.lerp(w, line.zRot, side * 0.5F);
			other.xRot = Mth.lerp(w, other.xRot, -1.2F);
			other.zRot = Mth.lerp(w, other.zRot, -side * 0.9F);
			model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, -0.7F);
			model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, 0.5F);
			return;
		}
		if (pose.kind() == SkytowService.Kind.CATCH) {
			// knees in, the free arm out for balance
			model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, -0.95F);
			model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, -0.55F);
			other.xRot = Mth.lerp(w, other.xRot, -0.4F);
			other.zRot = Mth.lerp(w, other.zRot, side * 1.1F);
			return;
		}
		if (pose.kind() == SkytowService.Kind.RESCUE) {
			// hauling a body in: both hands on the line, heels dug in, one foot braced ahead
			other.xRot = Mth.lerp(w, other.xRot, line.xRot);
			other.yRot = Mth.lerp(w, other.yRot, line.yRot - side * 0.25F);
			model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, right ? -0.55F : 0.35F);
			model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, right ? 0.35F : -0.55F);
			return;
		}
		// towed: everything else trails, the near leg tucked as if it last pushed off
		other.xRot = Mth.lerp(w, other.xRot, 0.85F);
		other.zRot = Mth.lerp(w, other.zRot, side * 0.35F);
		model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, right ? 0.75F : 0.25F);
		model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, right ? 0.25F : 0.75F);
		model.rightLeg.zRot = Mth.lerp(w, model.rightLeg.zRot, 0.06F);
		model.leftLeg.zRot = Mth.lerp(w, model.leftLeg.zRot, -0.06F);
	}

	/**
	 * How far the body is tipped into the pull, in degrees: level pulls lean the most, straight up hardly at all, and the
	 * moment the silk goes taut the body is yanked a little past where it settles.
	 */
	public static float lean(final State pose) {
		if (pose.kind() == SkytowService.Kind.SNAP) {
			// the pull gone from under it, the body snaps back the other way
			return -LEAN * 0.6F * pose.weight() * Mth.cos(pose.pitch() * Mth.DEG_TO_RAD);
		}
		if (pose.kind() == SkytowService.Kind.RESCUE) {
			// leaning back against the weight on the line
			return -LEAN * 0.5F * pose.weight();
		}
		if (pose.wall() || pose.kind() != SkytowService.Kind.PULL) {
			return 0.0F;
		}
		float t = pose.ticks();
		float jolt = t > 1.0F && t < 4.0F ? 0.22F * Mth.sin((t - 1.0F) / 3.0F * Mth.PI) : 0.0F;
		return LEAN * (pose.weight() + jolt) * Mth.cos(pose.pitch() * Mth.DEG_TO_RAD);
	}

	/** The whole body tipped into the pull about its middle. */
	public static void root(final State pose, final PoseStack stack, final float scale) {
		float lean = lean(pose);
		if (lean == 0.0F) {
			return;
		}
		stack.translate(0.0F, PIVOT * scale, 0.0F);
		stack.rotateDegrees(Axis.YP, -pose.yaw());
		stack.rotateDegrees(Axis.XP, -lean);
		stack.rotateDegrees(Axis.YP, pose.yaw());
		stack.translate(0.0F, -PIVOT * scale, 0.0F);
	}
}
