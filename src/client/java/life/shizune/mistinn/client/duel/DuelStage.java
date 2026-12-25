package life.shizune.mistinn.client.duel;

import life.shizune.mistinn.client.anim.Clip;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * 上台: a body whose whole pose is a staged clip's, not its own: the hunter and the other through a fight's
 * opening, and the one standing on the list's right. The renderers ask here; a staged body takes its limbs, its
 * lean and its facing from the clip at full weight, and nothing else moves it.
 */
public final class DuelStage {
	/**
	 * A staged pose: the clip, how far into it in ticks, its length, which way the body faces (degrees, as the game
	 * turns bodies), and for a hunter which hand holds what: the blade once drawn, the oil until it is let go.
	 */
	public record Pose(Clip clip, float tick, float length, float yaw, boolean blade, boolean oil) {
		public float p() {
			return this.length <= 0.0F ? 0.0F : Math.clamp(this.tick / this.length, 0.0F, 1.0F);
		}
	}

	public static final RenderStateDataKey<Pose> KEY = RenderStateDataKey.create(() -> "mistinn:duel_staged");

	/** The one on the list's right: not in the world, so known by itself. */
	private static @Nullable Entity portrait;
	private static @Nullable Pose portraitPose;

	private DuelStage() {
	}

	/** The pose this body is staged in now, or null when it is its own. */
	public static @Nullable Pose sample(final Entity entity, final float partial) {
		if (entity == portrait) {
			return portraitPose;
		}
		if (life.shizune.mistinn.client.still.StillActor.is(entity)) {
			return life.shizune.mistinn.client.still.StillActor.staged(entity, partial);
		}
		DuelCutscene scene = DuelCutscene.current();
		return scene == null ? null : scene.pose(entity, partial);
	}

	/** Gives a body made only to be drawn what it comes to its fight in. */
	static void dress(final net.minecraft.world.entity.LivingEntity made) {
		if (made instanceof life.shizune.mistinn.path.RustApostle) {
			life.shizune.mistinn.path.ApostleArms.dress(made);
		}
	}

	/** Stands this body on the list's right in this pose; null takes it down. */
	public static void portrait(final @Nullable Entity entity, final @Nullable Pose pose) {
		portrait = entity;
		portraitPose = pose;
	}
}
