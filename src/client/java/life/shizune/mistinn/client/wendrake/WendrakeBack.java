package life.shizune.mistinn.client.wendrake;

import static life.shizune.mistinn.client.wendrake.WendrakeMotion.smooth;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 曳風龍的背: how a wendrake's body lies over its legs, and so where whoever sits on it has got to. It dips as each foot takes
 * it, and leans into a start, a turn and the wind of its own going.
 */
public final class WendrakeBack {
	/** Its body off its rest: in texels (y down, z back) and radians. */
	public record State(float x, float y, float z, float pitch, float yaw, float roll) {
	}

	/** How a rider goes with the back under them, over and above where the game has them: blocks in the world, and degrees. */
	public record Sway(float x, float y, float z, float pitch, float roll) {
	}

	public static final RenderStateDataKey<Sway> KEY = RenderStateDataKey.create(() -> "mistinn:wendrake_sway");
	/** Where the saddle is, from the joint the body turns about, in texels. */
	private static final Vector3f SADDLE = new Vector3f(0.0F, -2.6F, -3.0F);
	/** How far down its body is as it lies beaten, in texels. */
	private static final float LIES = 18.3F;
	/** How far up a rider their seat is, in blocks. */
	public static final float SEAT = 0.6F;

	private WendrakeBack() {
	}

	static float breath(final float[] b) {
		return Mth.sin(b[WendrakeMotion.AGE] * Mth.lerp(smooth(0.0F, 1.0F, b[WendrakeMotion.SIT]), 0.085F, 0.05F));
	}

	static float pant(final float[] b) {
		return Mth.sin(b[WendrakeMotion.AGE] * 0.42F) * b[WendrakeMotion.REST];
	}

	/** Beaten, its legs give first, then it goes over, and last of all they lie slack. */
	static float buckles(final float[] b) {
		return smooth(0.0F, 0.5F, b[WendrakeMotion.FALLEN]);
	}

	static float over(final float[] b) {
		return smooth(0.35F, 1.0F, b[WendrakeMotion.FALLEN]);
	}

	/** How it lies; with {@code strides}, with every step of its going in it. */
	static State of(final float[] b, final boolean strides) {
		float pace = b[WendrakeMotion.PACE];
		float moves = b[WendrakeMotion.MOVES];
		float run = WendrakeMotion.run(pace) * moves;
		float fast = WendrakeMotion.fast(pace) * moves;
		float off = Math.max(b[WendrakeMotion.AIR], Math.max(b[WendrakeMotion.SWIM], b[WendrakeMotion.CLIMB]));
		float gait = moves * (1.0F - off);
		float steps = strides ? gait : 0.0F;
		float sit = smooth(0.0F, 1.0F, b[WendrakeMotion.SIT]);
		float fallen = over(b);
		float climb = smooth(0.0F, 1.0F, b[WendrakeMotion.CLIMB]);
		float glide = b[WendrakeMotion.GLIDE] * (1.0F - climb);
		float phase = b[WendrakeMotion.PHASE] * Mth.TWO_PI;
		float mid = WendrakeMotion.duty(pace) * Mth.PI;
		float deep = Mth.lerp(fast, Mth.lerp(run, 0.7F, 1.6F), 2.1F) * steps;
		float bob = -deep * Mth.cos(2.0F * (phase - mid)) - 1.3F * run - 1.4F * fast;
		float up = bob - b[WendrakeMotion.DIP] - 16.4F * Math.max(sit, buckles(b));
		if (strides) {
			up += (breath(b) * 0.12F + pant(b) * 0.35F) * (1.0F - gait);
		}
		float side = Mth.cos(phase - mid);
		float nose = 2.0F * run + 5.0F * fast + b[WendrakeMotion.LEAN] + Mth.sin(2.0F * (phase - mid) + 0.6F) * 1.7F * run * steps;
		nose += glide * (4.0F - Mth.clamp(b[WendrakeMotion.RISE] * 22.0F, -8.0F, 8.0F));
		nose -= Mth.clamp(b[WendrakeMotion.RISE] * 30.0F, -14.0F, 16.0F) * b[WendrakeMotion.AIR] * (1.0F - glide) * (1.0F - climb);
		nose -= 68.0F * climb + 7.0F * b[WendrakeMotion.SWIM];
		nose += 2.0F * sit;
		float roll = side * Mth.lerp(run, 2.6F, 1.6F) * steps + b[WendrakeMotion.BANK];
		// beaten, it is down on its right side
		return new State(Mth.lerp(fallen, side * Mth.lerp(run, 0.9F, 0.35F) * steps, -3.0F), Mth.lerp(fallen, -up - climb, LIES + breath(b) * 0.15F), 5.0F * climb, rad(nose * (1.0F - fallen * 0.8F)),
			rad(Mth.sin(phase - mid) * Mth.lerp(run, 2.2F, 3.4F) * steps), Mth.lerp(fallen, rad(roll), -1.36F));
	}

	/** Where the saddle has got to from its rest, as the animal has it: aside, up and ahead, in blocks. */
	private static float[] seat(final State lies, final float[] out) {
		Vector3f at = new Quaternionf().rotationZYX(lies.roll, lies.yaw, lies.pitch).transform(new Vector3f(SADDLE)).sub(SADDLE).add(lies.x, lies.y, lies.z);
		out[0] = at.x / WendrakeMotion.TEXELS;
		out[1] = -at.y / WendrakeMotion.TEXELS;
		out[2] = -at.z / WendrakeMotion.TEXELS;
		return out;
	}

	/** The part of it the rider's own eye goes with: a climb, a landing, a leap, and not each step. */
	static void carry(final float[] b, final float[] seat) {
		seat(of(b, false), seat);
	}

	/** How one who rides a wendrake is drawn off from where the game has them, so that they keep their seat; null for anyone else. */
	public static @org.jspecify.annotations.Nullable Sway sample(final Avatar rider, final HumanoidRenderState state, final float partial) {
		if (!(rider.getVehicle() instanceof life.shizune.mistinn.wendrake.Wendrake self)) {
			return null;
		}
		float[] b = WendrakeRenderer.body(self, partial);
		if (b == null) {
			return null;
		}
		State lies = of(b, true);
		float[] whole = seat(lies, new float[3]);
		float[] slow = seat(of(b, false), new float[3]);
		Vec3 off = new Vec3(whole[0] - slow[0], whole[1] - slow[1], whole[2] - slow[2]).yRot(-self.getPreciseBodyRotation(partial) * Mth.DEG_TO_RAD);
		float climb = smooth(0.0F, 1.0F, b[WendrakeMotion.CLIMB]);
		return new Sway((float) off.x, (float) off.y, (float) off.z, lies.pitch * Mth.RAD_TO_DEG * Mth.lerp(climb, 0.55F, 1.0F), lies.roll * Mth.RAD_TO_DEG * 0.8F);
	}

	private static float rad(final float degrees) {
		return degrees * Mth.DEG_TO_RAD;
	}
}
