package life.shizune.mistinn.client.anim;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Values that change at once in a creature (perched or not, holding or not) and should not in how it is drawn: each goes after its mark at its own pace. */
public final class Ease {
	private static final int SLOTS = 4;

	/** What each value is at and when it was last moved. */
	private static final class Seen {
		private final float[] at = new float[SLOTS];
		private final float[] age = new float[SLOTS];
		private final boolean[] known = new boolean[SLOTS];
	}

	private static final Map<Entity, Seen> SEEN = new WeakHashMap<>();

	private Ease() {
	}

	/** Moves one of a creature's values (0 to 3, the renderer's own count) toward its mark by at most {@code rate} a tick. First seen, or after a while unseen, it is at its mark. */
	public static float toward(final Entity entity, final int slot, final float mark, final float partialTicks, final float rate) {
		Seen seen = SEEN.computeIfAbsent(entity, e -> new Seen());
		float age = entity.tickCount + partialTicks;
		float gone = age - seen.age[slot];
		if (!seen.known[slot] || gone < -2.0F || gone > 10.0F) {
			seen.at[slot] = mark;
		} else {
			seen.at[slot] = Mth.approach(seen.at[slot], mark, rate * Math.max(0.0F, gone));
		}
		seen.known[slot] = true;
		seen.age[slot] = gone < -2.0F ? age : Math.max(age, seen.age[slot]);
		return seen.at[slot];
	}
}
