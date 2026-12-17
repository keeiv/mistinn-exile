package life.shizune.mistinn.rift;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What the Rift Herald makes of its quarry. It watches where they go: a ring is laid where they will be when it strikes,
 * not where they stood when it was called. It watches where they go when a ring is under them, and the next time one of
 * the rings round them is laid on that side. And it watches their hands: a hunter drinking, drawing a bow or behind a
 * shield is not ready to be hauled in, and is hauled in then; one behind a shield in its wrath finds it stepping round.
 * <p>
 * All of it is of one quarry: another taken up is watched from nothing. It is watched in every world, and acted on only
 * where the fight has no thought for fairness (Rust Anchor, and 歷戰): elsewhere the Herald fights as it was made.
 */
public final class HeraldMind {
	/** Ticks of the quarry's way kept to judge where they are going. */
	public static final int TRAIL = 10;
	/** How much of the way they are going a ring is laid ahead of them, and how far ahead at most. */
	public static final double LEAD = 0.8;
	public static final double LEAD_MOST = 6.0;
	/** How far from the middle ring the one laid on their side is. */
	public static final double SIDE_REACH = 3.5;
	/** Strikes seen before a side is believed, and the share of them that must have gone that way. */
	public static final int SEEN = 2;
	public static final double SHARE = 0.4;
	/** Ticks after one haul before a hunter caught with their hands full may be hauled again. */
	public static final int HAUL_GAP = 60;

	/** Where a hunter goes from a ring under them, seen from the Herald: aside to its left or right, away, towards, or not at all. */
	public enum Way {
		LEFT, RIGHT, AWAY, IN, STAY
	}

	private final Deque<Vec3> trail = new ArrayDeque<>();
	private final int[] ways = new int[Way.values().length];
	private @Nullable UUID quarry;

	/** Watches the quarry for a tick; a new one is watched from nothing. */
	public void watch(final LivingEntity target) {
		if (!target.getUUID().equals(this.quarry)) {
			this.quarry = target.getUUID();
			this.trail.clear();
			java.util.Arrays.fill(this.ways, 0);
		}
		this.watch(target.position());
	}

	/** Watches where the quarry stands this tick. */
	public void watch(final Vec3 at) {
		this.trail.addLast(at);
		while (this.trail.size() > TRAIL) {
			this.trail.removeFirst();
		}
	}

	/** Where the quarry, standing at {@code at}, will be in {@code ticks}: the way they have been going, not all of it, and not far. */
	public Vec3 lead(final Vec3 at, final int ticks) {
		if (this.trail.size() < 2) {
			return at;
		}
		Vec3 going = this.trail.getLast().subtract(this.trail.getFirst()).scale(1.0 / (this.trail.size() - 1)).multiply(1.0, 0.0, 1.0);
		Vec3 ahead = going.scale(ticks * LEAD);
		return at.add(ahead.length() > LEAD_MOST ? ahead.normalize().scale(LEAD_MOST) : ahead);
	}

	/**
	 * A ring has struck, laid when the quarry stood at {@code stood}, with the Herald at {@code herald} and the quarry now at
	 * {@code hunter}: where they went from where they stood is kept (not from the ring, which was laid ahead of them, or
	 * one who only stopped would be taken for one who dodged).
	 */
	public void struck(final Vec3 stood, final Vec3 herald, final Vec3 hunter) {
		this.ways[way(stood, herald, hunter).ordinal()]++;
	}

	/** Which way from {@code centre} a hunter now at {@code hunter} went, seen from the Herald at {@code herald}. */
	public static Way way(final Vec3 centre, final Vec3 herald, final Vec3 hunter) {
		Vec3 moved = hunter.subtract(centre).multiply(1.0, 0.0, 1.0);
		if (moved.length() < 1.0) {
			return Way.STAY;
		}
		Vec3 out = centre.subtract(herald).multiply(1.0, 0.0, 1.0);
		Vec3 ahead = out.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : out.normalize();
		double along = moved.dot(ahead);
		// the Herald's left, looking out along the line to the ring
		double aside = moved.x * ahead.z - moved.z * ahead.x;
		if (Math.abs(along) >= Math.abs(aside)) {
			return along > 0.0 ? Way.AWAY : Way.IN;
		}
		return aside > 0.0 ? Way.LEFT : Way.RIGHT;
	}

	/** The way the quarry most often goes from a ring under them, once it has been seen often enough to believe; null if not. */
	public @Nullable Way habit() {
		int seen = 0;
		Way most = null;
		for (Way way : Way.values()) {
			seen += this.ways[way.ordinal()];
			if (way != Way.STAY && (most == null || this.ways[way.ordinal()] > this.ways[most.ordinal()])) {
				most = way;
			}
		}
		return most == null || seen < SEEN || this.ways[most.ordinal()] < seen * SHARE ? null : most;
	}

	/** Where a ring round {@code centre} goes to meet the quarry's habit, the Herald at {@code herald}; null if it has none yet. */
	public @Nullable Vec3 meet(final Vec3 centre, final Vec3 herald) {
		Way habit = this.habit();
		if (habit == null) {
			return null;
		}
		Vec3 out = centre.subtract(herald).multiply(1.0, 0.0, 1.0);
		Vec3 ahead = out.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : out.normalize();
		Vec3 left = new Vec3(ahead.z, 0.0, -ahead.x);
		Vec3 to = switch (habit) {
			case LEFT -> left;
			case RIGHT -> left.scale(-1.0);
			case AWAY -> ahead;
			case IN, STAY -> ahead.scale(-1.0);
		};
		return centre.add(to.scale(SIDE_REACH));
	}

	/** Whether the quarry's hands are full (drinking, eating, drawing, behind a shield, treating a wound): the moment to haul them in. */
	public static boolean busy(final LivingEntity target) {
		return target.isUsingItem() || target.isBlocking()
			|| target instanceof net.minecraft.world.entity.player.Player player && life.shizune.mistinn.medical.TreatmentService.active(player);
	}

	/** Whether what it makes of its quarry is acted on in a fight this hard: Rust Anchor and past it, never as it was made. */
	public static boolean acts(final life.shizune.mistinn.hardship.Ferocity ferocity) {
		return ferocity.longHold();
	}
}
