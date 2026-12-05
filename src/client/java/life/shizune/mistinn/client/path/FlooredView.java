package life.shizune.mistinn.client.path;

import life.shizune.mistinn.path.Floored;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Put on their back, the hunter's eye goes where their head went: back from their feet and down onto the ground, so
 * that looking along themselves they see their own chest and legs, and whoever is standing on them. They may still
 * look about; they are not turned.
 */
public final class FlooredView {
	/** How far behind the feet the eye of one lying on their back is, and how high off the ground, in blocks. */
	public static final float HEAD = 1.45F;
	public static final float HEIGHT = 0.72F;
	private static final float STANDING = 1.62F;
	/** How far the head is lifted toward the chest, and how far a neck turns to either side, in degrees. */
	public static final float CHIN = 16.0F;
	public static final float NECK = 70.0F;
	/** How long the back is from the hips to the eye: what the eye rides up on when they lift themself off the ground. */
	private static final float BACK = 0.7F;

	private FlooredView() {
	}

	/** Whether the local hunter lies on their back now, seen through their own eyes. */
	public static boolean active() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		return player != null && mc.getCameraEntity() == player && mc.options.getCameraType().isFirstPerson() && player.isAlive()
			&& Floored.is(player) && !life.shizune.mistinn.team.DownService.isDown(player);
	}

	/** Where the eye is now, null while the hunter is on their feet or not looking through their own eyes. */
	public static @Nullable Vec3 eye(final Minecraft mc, final float partial) {
		LocalPlayer player = mc.player;
		if (!active() || mc.level == null) {
			return null;
		}
		Floored.State state = Floored.get(player);
		float at = Math.max(0.0F, player.level().getGameTime() - state.since() + partial);
		float lying = Floored.lying(at, state.ticks());
		// over and up again along the same arc the head makes
		float eased = lying * lying * (3.0F - 2.0F * lying);
		Vec3 feet = player.getPosition(partial);
		float angle = state.yaw() * Mth.DEG_TO_RAD;
		// heaving up against what holds them, the eye goes up and forward with their shoulders: it is not left in the ground behind them
		float heaved = FlooredPose.heaved(player, state, partial) * Mth.DEG_TO_RAD;
		double back = Mth.sin(eased * Mth.HALF_PI) * HEAD - BACK * (1.0F - Mth.cos(heaved));
		double up = Mth.lerp(Mth.sin(eased * Mth.HALF_PI), STANDING, HEIGHT) + BACK * Mth.sin(heaved);
		Vec3 from = feet.add(0.0, Math.max(up, HEIGHT), 0.0);
		Vec3 eye = feet.add(Mth.sin(angle) * back, up, -Mth.cos(angle) * back);
		HitResult wall = mc.level.clip(new ClipContext(from, eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		return wall.getType() == HitResult.Type.MISS ? eye : wall.getLocation().lerp(from, 0.2);
	}

	/**
	 * Which way the eye looks now (yaw, pitch), null with {@link #eye}: lying, the head is lifted off the ground, chin
	 * toward the chest, so that looking as they were they look down their own body; and a neck only turns so far.
	 */
	public static float @Nullable [] look(final Minecraft mc, final float partial) {
		LocalPlayer player = mc.player;
		if (!active()) {
			return null;
		}
		Floored.State state = Floored.get(player);
		float lying = Floored.lying(Math.max(0.0F, player.level().getGameTime() - state.since() + partial), state.ticks());
		float eased = lying * lying * (3.0F - 2.0F * lying);
		float turned = Mth.wrapDegrees(player.getViewYRot(partial) - state.yaw());
		float pitch = player.getViewXRot(partial);
		return new float[] {state.yaw() + Mth.lerp(eased, turned, Mth.clamp(turned, -NECK, NECK)),
			Mth.lerp(eased, pitch, Mth.clamp(pitch, -30.0F, 40.0F) * 0.6F + CHIN) + FlooredPose.heaved(player, state, partial) * 0.5F};
	}
}
