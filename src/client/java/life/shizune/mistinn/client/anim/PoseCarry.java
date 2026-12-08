package life.shizune.mistinn.client.anim;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * A keeper knocked out of what it was doing. A clip played to its end hands the body back by itself; one cut off (a
 * stagger, another move, its death) would have the body upright again in the next frame, the weight of the blow gone.
 * Where each body was last drawn is kept, and when its clip is cut off it goes on from there over a few ticks.
 */
public final class PoseCarry {
	/** Ticks to go over into another clip (long enough for that one to have got going, or the limbs would drop to rest on the way), and back to walking or standing. */
	private static final float OVER = 8.0F;
	private static final float BACK = 7.0F;
	/** A clip this near its end (ticks) was as good as done. */
	private static final float DONE = 3.0F;
	private static final int LIMB = 6;

	/** What is remembered of one body. */
	private static final class Seen {
		private @Nullable String doing;
		private float ticks;
		private float length;
		private float age;
		private float cutAt;
		private float lasts;
		private float @Nullable [] limbs;
		private float @Nullable [] limbsThen;
		private float @Nullable [] root;
		private float @Nullable [] rootThen;
		private float held;
		private float heldThen;
	}

	private static final Map<Integer, Seen> SEEN = new HashMap<>();

	private PoseCarry() {
	}

	/**
	 * Follows what a body is doing ({@code ticks} into a clip {@code length} long; null between them). Returns how far what
	 * it does now has taken over from what it was cut off in: 1 when nothing was.
	 */
	public static float follow(final int id, final @Nullable String doing, final float ticks, final float length, final float age) {
		if (SEEN.size() > 64 && !SEEN.containsKey(id)) {
			SEEN.clear();
		}
		Seen seen = SEEN.computeIfAbsent(id, i -> new Seen());
		if (age < seen.age - 2.0F || age - seen.age > 10.0F) {
			// not watched for a while: however it is now is how it is
			seen.doing = null;
			seen.lasts = 0.0F;
		}
		boolean changed = doing == null ? seen.doing != null : !doing.equals(seen.doing) || ticks < seen.ticks - 1.5F;
		if (seen.doing != null && changed) {
			seen.lasts = seen.ticks >= seen.length - DONE ? 0.0F : doing == null ? BACK : OVER;
			seen.cutAt = seen.age;
			seen.limbsThen = seen.limbs;
			seen.rootThen = seen.root;
			seen.heldThen = seen.held;
		}
		seen.doing = doing;
		seen.ticks = ticks;
		seen.length = length;
		seen.age = age;
		return taken(seen, age);
	}

	/**
	 * Follows a body whose moves are posed by hand rather than by clips. Each time it turns to something else it goes on from
	 * where it was over {@code lasts} ticks, but for a move that picks up where the one before ({@code after}) ends.
	 * Returns the same as the other.
	 */
	public static float follow(final int id, final Enum<?> move, final @Nullable Enum<?> after, final float age, final float lasts) {
		if (SEEN.size() > 64 && !SEEN.containsKey(id)) {
			SEEN.clear();
		}
		Seen seen = SEEN.computeIfAbsent(id, i -> new Seen());
		if (age < seen.age - 2.0F || age - seen.age > 10.0F) {
			seen.doing = null;
			seen.lasts = 0.0F;
		}
		if (seen.doing != null && !seen.doing.equals(move.name()) && !(after != null && seen.doing.equals(after.name()))) {
			seen.lasts = lasts;
			seen.cutAt = seen.age;
			seen.limbsThen = seen.limbs;
		}
		seen.doing = move.name();
		seen.age = age;
		return taken(seen, age);
	}

	private static float taken(final Seen seen, final float age) {
		if (seen.lasts <= 0.0F || age - seen.cutAt >= seen.lasts) {
			return 1.0F;
		}
		float t = Math.max(0.0F, age - seen.cutAt) / seen.lasts;
		return t * t * (3.0F - 2.0F * t);
	}

	/** Brings limbs just posed on from where they were when the clip was cut off. */
	public static void limbs(final int id, final float taken, final ModelPart... parts) {
		Seen seen = SEEN.get(id);
		if (seen == null) {
			return;
		}
		float[] then = seen.limbsThen;
		float[] now = new float[parts.length * LIMB];
		for (int i = 0; i < parts.length; i++) {
			ModelPart part = parts[i];
			int at = i * LIMB;
			if (taken < 1.0F && then != null) {
				part.setPos(Mth.lerp(taken, then[at], part.x), Mth.lerp(taken, then[at + 1], part.y), Mth.lerp(taken, then[at + 2], part.z));
				part.xRot = turn(taken, then[at + 3], part.xRot, Mth.TWO_PI);
				part.yRot = turn(taken, then[at + 4], part.yRot, Mth.TWO_PI);
				part.zRot = turn(taken, then[at + 5], part.zRot, Mth.TWO_PI);
			}
			now[at] = part.x;
			now[at + 1] = part.y;
			now[at + 2] = part.z;
			now[at + 3] = part.xRot;
			now[at + 4] = part.yRot;
			now[at + 5] = part.zRot;
		}
		seen.limbs = now;
	}

	/** Where a clip has the whole body ({@link Poser#root}): x, y, z, yaw, roll, pitch, pivot; standing as it is with no clip. */
	public static float[] root(final int id, final float taken, final @Nullable Clip clip, final float p) {
		float[] now = clip == null ? new float[] {0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.9F}
			: new float[] {clip.at("root.x", p), clip.at("root.y", p), clip.at("root.z", p), clip.at("root.yaw", p), clip.at("root.roll", p), clip.at("root.pitch", p),
				clip.number("pivot", 0.9F)};
		Seen seen = SEEN.get(id);
		if (seen == null) {
			return now;
		}
		float[] then = seen.rootThen;
		if (taken < 1.0F && then != null) {
			if (clip == null) {
				now[6] = then[6];
			}
			for (int i = 0; i < now.length; i++) {
				now[i] = i >= 3 && i < 6 ? turn(taken, then[i], now[i], 360.0F) : Mth.lerp(taken, then[i], now[i]);
			}
		}
		seen.root = now;
		return now;
	}

	/** How far what it holds is turned in the fist, in degrees. */
	public static float held(final int id, final float taken, final float now) {
		Seen seen = SEEN.get(id);
		if (seen == null) {
			return now;
		}
		seen.held = taken < 1.0F ? turn(taken, seen.heldThen, now, 360.0F) : now;
		return seen.held;
	}

	/** From one angle to another the short way round, {@code whole} being a full turn. */
	private static float turn(final float taken, final float from, final float to, final float whole) {
		float off = (to - from) % whole;
		off = off > whole / 2.0F ? off - whole : off < -whole / 2.0F ? off + whole : off;
		return to - off * (1.0F - taken);
	}
}
