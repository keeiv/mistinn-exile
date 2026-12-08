package life.shizune.mistinn.client.enemy;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/** What the great creatures' deaths have in common as drawn ({@link life.shizune.mistinn.enemy.GreatDeath}): the red of the last blow fades, and the light in them gutters and goes out. */
public final class Dying {
	private static final float RED = 6.0F;

	private Dying() {
	}

	public static void settle(final LivingEntityRenderState state) {
		if (state.deathTime >= RED) {
			state.hasRedOverlay = false;
		}
	}

	/** Whether its lights show: alive, or flickering until {@code out} ticks into its death. */
	public static boolean lit(final LivingEntityRenderState state, final float out) {
		float t = state.deathTime;
		return t <= 0.0F || t < out && Mth.sin(t * 1.9F) + Mth.sin(t * 0.73F) > -1.1F + 1.9F * t / out;
	}

	/** Eased share of a stretch of its death: 0 before {@code from}, 1 from {@code from + lasts}. */
	public static float share(final LivingEntityRenderState state, final float from, final float lasts) {
		return Mth.smoothstep(Mth.clamp((state.deathTime - from) / lasts, 0.0F, 1.0F));
	}

	/** {@link #share} for something that drops: slow to start, fast at the end. */
	public static float drop(final LivingEntityRenderState state, final float from, final float lasts) {
		float t = Mth.clamp((state.deathTime - from) / lasts, 0.0F, 1.0F);
		return t * t;
	}
}
