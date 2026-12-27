package life.shizune.mistinn.wendrake;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * The way a wendrake has come with its hunter, a step kept every so many blocks. It is what the creature goes home by:
 * backwards along ground it has already walked, through the doors it came in by, and off across country only where that
 * is plainly shorter. A loop in it is cut as it closes, so the way back is never longer than the way out.
 */
public final class Trail {
	/** How far apart the steps are, how near an old one a new one closes a loop, and the most of them kept. */
	public static final double GAP = 14.0;
	public static final double CLOSES = 9.0;
	public static final int MOST = 3000;
	/** How much worse a block of unknown ground is than a block of the way already walked. */
	public static final double UNKNOWN = 1.3;

	/** A stretch of the way in one world, oldest step first. */
	private record Leg(ResourceKey<Level> dimension, List<Long> steps) {
		private static final Codec<Leg> CODEC = RecordCodecBuilder.create(i -> i.group(
			ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(Leg::dimension),
			Codec.LONG_STREAM.fieldOf("steps").forGetter(leg -> leg.steps.stream().mapToLong(Long::longValue))
		).apply(i, (dimension, steps) -> new Leg(dimension, unpack(steps))));

		private static List<Long> unpack(final LongStream steps) {
			return new ArrayList<>(steps.boxed().toList());
		}
	}

	public static final Codec<Trail> CODEC = Leg.CODEC.listOf().xmap(Trail::new, trail -> trail.legs);

	private final List<Leg> legs;

	public Trail() {
		this(List.of());
	}

	private Trail(final List<Leg> legs) {
		this.legs = new ArrayList<>(legs);
	}

	/** Keeps {@code at} as the newest step if it is far enough from the last, and cuts off any loop it closes. */
	public void tread(final ResourceKey<Level> dimension, final BlockPos at) {
		Leg leg = this.last();
		if (leg == null || !leg.dimension.equals(dimension)) {
			if (this.legs.size() >= 2 && this.legs.get(this.legs.size() - 2).dimension.equals(dimension)
				&& near(this.end(this.legs.size() - 2), at, 48.0)) {
				// back out by the door it went in by: the far side of it is behind them now
				this.legs.removeLast();
				this.tread(dimension, at);
				return;
			}
			this.legs.add(new Leg(dimension, new ArrayList<>(List.of(at.asLong()))));
			return;
		}
		List<Long> steps = leg.steps;
		if (near(BlockPos.of(steps.getLast()), at, GAP)) {
			return;
		}
		for (int i = 0; i < steps.size() - 2; i++) {
			if (near(BlockPos.of(steps.get(i)), at, CLOSES)) {
				steps.subList(i + 1, steps.size()).clear();
				return;
			}
		}
		steps.add(at.asLong());
		if (this.size() > MOST) {
			this.legs.getFirst().steps.removeFirst();
			if (this.legs.getFirst().steps.isEmpty()) {
				this.legs.removeFirst();
			}
		}
	}

	/**
	 * The next step back from {@code from} towards {@code home} in the same world, or null where straight across country is
	 * the shorter way. Steps already reached are let go of, but for the one by the door it has to go out by.
	 */
	public @Nullable BlockPos back(final ResourceKey<Level> dimension, final BlockPos from, final BlockPos home) {
		Leg leg = this.last();
		if (leg == null || !leg.dimension.equals(dimension)) {
			return null;
		}
		List<Long> steps = leg.steps;
		while (steps.size() > this.doors() && near(BlockPos.of(steps.getLast()), from, 5.0)) {
			steps.removeLast();
		}
		if (steps.isEmpty()) {
			this.legs.removeLast();
			return null;
		}
		double walked = flat(from, BlockPos.of(steps.getLast()));
		double best = flat(from, home) * UNKNOWN;
		int leaves = -1;
		for (int i = steps.size() - 1; i >= 0; i--) {
			BlockPos step = BlockPos.of(steps.get(i));
			double whole = walked + flat(step, home) * UNKNOWN;
			if (whole < best) {
				best = whole;
				leaves = i;
			}
			if (i > 0) {
				walked += flat(step, BlockPos.of(steps.get(i - 1)));
			}
		}
		return leaves < 0 ? null : BlockPos.of(steps.getLast());
	}

	/** The step in this world nearest the door it came in by from {@code beyond}, or null if it never came from there. */
	public @Nullable BlockPos door(final ResourceKey<Level> dimension, final ResourceKey<Level> beyond) {
		Leg leg = this.last();
		if (leg == null || this.legs.size() < 2 || !leg.dimension.equals(dimension)) {
			return null;
		}
		return this.legs.stream().limit(this.legs.size() - 1L).anyMatch(l -> l.dimension.equals(beyond)) ? BlockPos.of(leg.steps.getFirst()) : null;
	}

	/** Goes back out by the door: this world's stretch is let go of, and the last step on the other side is given back. */
	public net.minecraft.core.@Nullable GlobalPos through() {
		if (this.legs.size() < 2) {
			return null;
		}
		this.legs.removeLast();
		Leg leg = this.last();
		return new net.minecraft.core.GlobalPos(leg.dimension, BlockPos.of(leg.steps.getLast()));
	}

	/** How many steps of the newest stretch are to be kept whatever comes: the first, by the door, where it came in by one. */
	private int doors() {
		return this.legs.size() > 1 ? 1 : 0;
	}

	/** Lets go of the newest step: one there is no way to any more. */
	public void skip() {
		Leg leg = this.last();
		if (leg != null && leg.steps.size() > this.doors()) {
			leg.steps.removeLast();
			if (leg.steps.isEmpty()) {
				this.legs.removeLast();
			}
		}
	}

	public void clear() {
		this.legs.clear();
	}

	/** How many steps are kept in all. */
	public int size() {
		return this.legs.stream().mapToInt(leg -> leg.steps.size()).sum();
	}

	private @Nullable Leg last() {
		return this.legs.isEmpty() ? null : this.legs.getLast();
	}

	private BlockPos end(final int leg) {
		return BlockPos.of(this.legs.get(leg).steps.getLast());
	}

	private static boolean near(final BlockPos one, final BlockPos other, final double reach) {
		return one.distSqr(other) < reach * reach;
	}

	static double flat(final BlockPos one, final BlockPos other) {
		return Math.hypot(one.getX() - other.getX(), one.getZ() - other.getZ());
	}
}
