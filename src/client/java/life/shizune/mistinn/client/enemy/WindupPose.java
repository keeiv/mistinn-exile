package life.shizune.mistinn.client.enemy;

import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.anim.PeopleArms;
import life.shizune.mistinn.enemy.WindupService;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * How far a creature is through the blow it winds up, and what is left in its limbs of one it did not throw: knocked out
 * of it, its hunter gone, or a feint turned into the real thing, the raised arms come down rather than be down.
 */
public final class WindupPose {
	/** Set on a creature still coming out of a windup that was cut off. */
	public static final RenderStateDataKey<Cut> KEY = RenderStateDataKey.create(() -> "mistinn:windup_cut");
	/** Ticks the arms take to come down. */
	private static final float DOWN = 6.0F;

	/** How far into the clip the windup was cut off, and how much of it is left in the limbs (1 all, 0 none). */
	public record Cut(float at, float left) {
	}

	/** The windup a creature was last seen in, and the one it was last cut off in. */
	private static final class Seen {
		private long start;
		private float progress = -1.0F;
		private float age;
		private float cutAt;
		private float cutAge = -100.0F;
	}

	private static final Map<Entity, Seen> SEEN = new WeakHashMap<>();

	private WindupPose() {
	}

	/** Progress through the windup clip, or -1 when the creature is not winding up. */
	static float progress(final LivingEntity entity, final float partialTicks) {
		WindupService.Windup windup = entity.getAttached(WindupService.WINDUP);
		if (windup == null) {
			return -1.0F;
		}
		float elapsed = entity.level().getGameTime() - windup.start() + partialTicks;
		if (!windup.released() && elapsed < windup.length()) {
			return EnemyMotion.RELEASE_KEY * Math.max(0.0F, elapsed) / windup.length();
		}
		return EnemyMotion.RELEASE_KEY + (1.0F - EnemyMotion.RELEASE_KEY) * Mth.clamp((elapsed - windup.length()) / WindupService.FOLLOW_THROUGH, 0.0F, 1.0F);
	}

	/** Where in its clip a windup is shown: a swing of the creature's own brings the weapon down, so it is held up until that does. */
	static float held(final LivingEntityRenderState state, final float progress) {
		return PeopleArms.raised(state) < 1.0F ? Math.min(progress, EnemyMotion.RELEASE_KEY) : progress;
	}

	/** How much of a windup is in the limbs, less what the creature's own swing has taken over. */
	static float weight(final LivingEntityRenderState state, final Clip clip, final float progress) {
		return clip.weight(held(state, progress)) * PeopleArms.raised(state);
	}

	/** Watches a creature's windup for the moment it is cut off. Returns how far through one it is now, as {@link #progress}. */
	static float follow(final LivingEntity entity, final LivingEntityRenderState state, final float partialTicks) {
		float now = progress(entity, partialTicks);
		Seen seen = SEEN.get(entity);
		if (seen == null) {
			if (now < 0.0F) {
				state.setData(KEY, null);
				return now;
			}
			seen = new Seen();
			SEEN.put(entity, seen);
		}
		float age = entity.tickCount + partialTicks;
		WindupService.Windup windup = entity.getAttached(WindupService.WINDUP);
		long start = windup == null ? 0L : windup.start();
		// the follow-through hands the pose back by itself
		if (seen.progress > 0.0F && seen.progress < 0.9F && (now < 0.0F || start != seen.start)) {
			seen.cutAt = seen.progress;
			seen.cutAge = seen.age;
		}
		seen.start = start;
		seen.progress = now;
		seen.age = age;
		float t = Math.max(0.0F, age - seen.cutAge) / DOWN;
		state.setData(KEY, t >= 1.0F ? null : new Cut(seen.cutAt, 1.0F - t * t * (3.0F - 2.0F * t)));
		return now;
	}

	/** What is left of a windup cut off; null when nothing is. */
	static @Nullable Cut cut(final LivingEntityRenderState state) {
		return state.getData(KEY);
	}
}
