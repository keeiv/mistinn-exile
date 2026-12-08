package life.shizune.mistinn.client.enemy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import life.shizune.mistinn.enemy.FallService;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * A creature on two legs struck down: it goes over the way the killing blow threw it ({@link FallService}), slowly at
 * first and then all at once, its arms flung and its head late, and gives once as it lands. In vanilla every body tips
 * over on the same side, arms still held out.
 */
public final class FallPose {
	/** A body going down: the way it falls (a yaw), how far into it in ticks, and a number of its own so no two lie alike. */
	public record Fall(float yaw, float ticks, float own) {
	}

	public static final RenderStateDataKey<Fall> KEY = RenderStateDataKey.create(() -> "mistinn:fall");
	/** Ticks until it lies, and that it gives after. */
	private static final float DOWN = 11.0F;
	private static final float GIVE = 5.0F;
	/** Half as thick as a body is, so it lies on the ground and not in it, in blocks; and how much more when it lies on its side. */
	private static final float LIE = 0.15F;
	private static final float SIDE = 0.1F;
	/** How long the red of the last blow stays on it, in ticks. */
	private static final float RED = 6.0F;

	private static final Map<Model<?>, @Nullable ModelPart[]> PARTS = new WeakHashMap<>();

	private FallPose() {
	}

	public static void extract(final LivingEntity entity, final LivingEntityRenderState state) {
		if (state.deathTime <= 0.0F || !FallService.falls(entity)) {
			state.setData(KEY, null);
			return;
		}
		Float way = entity.getAttached(FallService.FALL);
		state.setData(KEY, new Fall(way == null ? state.bodyRot + 180.0F : way, Math.max(0.0F, state.deathTime - 1.0F), (entity.getId() * 37 % 100) / 50.0F - 1.0F));
		state.hasRedOverlay &= state.deathTime < RED;
	}

	/** How far over it is, 0 standing to 1 lying. */
	private static float over(final float ticks) {
		if (ticks < DOWN) {
			float t = ticks / DOWN;
			return t * t * (0.55F + 0.45F * t);
		}
		return 1.0F - 0.05F * Mth.sin(Math.min(1.0F, (ticks - DOWN) / GIVE) * Mth.PI);
	}

	/** Tips the whole body over, in place of vanilla's flip; called with the stack already turned to {@code bodyRot}. */
	public static void tip(final PoseStack stack, final Fall fall, final float bodyRot) {
		float over = over(fall.ticks());
		float way = fall.yaw() * Mth.DEG_TO_RAD;
		stack.rotateDegrees(Axis.YP, bodyRot - 180.0F);
		stack.translate(0.0F, (LIE + SIDE * Math.abs(Mth.sin((fall.yaw() - bodyRot) * Mth.DEG_TO_RAD))) * over, 0.0F);
		// about the level line across its way
		stack.rotate(new Quaternionf().rotateAxis(over * Mth.HALF_PI, Mth.cos(way), 0.0F, Mth.sin(way)));
		stack.rotateDegrees(Axis.YP, 180.0F - bodyRot);
	}

	/** Lets the limbs go. Returns whether the body is dead, posed or not: nothing living moves it any more. */
	public static boolean apply(final Model<?> model, final LivingEntityRenderState state) {
		if (state.deathTime <= 0.0F) {
			return false;
		}
		Fall fall = state.getData(KEY);
		if (fall == null) {
			return true;
		}
		@Nullable ModelPart[] parts = PARTS.computeIfAbsent(model, FallPose::parts);
		float w = Mth.smoothstep(Math.min(1.0F, fall.ticks() / 7.0F));
		float landed = Mth.smoothstep(Mth.clamp((fall.ticks() - DOWN + 2.0F) / 4.0F, 0.0F, 1.0F));
		// 1 thrown onto its face, 0 onto its back
		float face = 0.5F + 0.5F * Mth.cos((fall.yaw() - state.bodyRot) * Mth.DEG_TO_RAD);
		float own = fall.own();
		// the arms trail behind the body as it goes, out to the sides, and lie flat once it is down
		float trail = Mth.lerp(face, -1.0F, 0.6F) * (1.0F - landed);
		float spread = Mth.lerp(face, 1.15F, 0.8F);
		set(parts[0], w, trail - 0.06F, 0.0F, spread + 0.45F * own);
		set(parts[1], w, trail - 0.06F, 0.0F, -spread + 0.45F * own);
		set(parts[2], w, 0.3F * own * (1.0F - landed), 0.0F, 0.14F + 0.08F * own);
		set(parts[3], w, -0.3F * own * (1.0F - landed), 0.0F, -0.14F + 0.08F * own);
		// the head is late: chin to chest going back, thrown up going forward; down, it lolls aside
		set(parts[4], w, Mth.lerp(face, 0.5F, -0.4F) * (1.0F - landed), 0.9F * own * landed, 0.0F);
		return true;
	}

	private static void set(final @Nullable ModelPart part, final float w, final float x, final float y, final float z) {
		if (part != null) {
			part.xRot = Mth.lerp(w, part.xRot, x);
			part.yRot = Mth.lerp(w, part.yRot, y);
			part.zRot = Mth.lerp(w, part.zRot, z);
		}
	}

	private static @Nullable ModelPart[] parts(final Model<?> model) {
		Function<String, @Nullable ModelPart> part = model.root().createPartLookup();
		return new ModelPart[] {part.apply("right_arm"), part.apply("left_arm"), part.apply("right_leg"), part.apply("left_leg"), part.apply("head")};
	}
}
