package life.shizune.mistinn.living;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A move that leaves the ground and comes down again: when it is at its highest, and when it is down. A move is drawn on
 * level ground; where the ground it comes down on is lower than what it left, it has further to come in the same time.
 */
record Leap(float top, float down) {
	/** How finely it is looked at, in seconds, and how far down it has to come to be one, in metres. */
	private static final float MOMENT = 0.01F;
	private static final float LEAST = 1.0F;
	/** Beyond this many blocks up it is simply high. */
	private static final int HIGHEST = 28;
	/** How much further down than it was drawn it can still come, in the body's own metres; what is over that it falls. */
	private static final double FURTHEST = 12.0;

	/** That of a move, or null for one that ends higher than it began, or that hardly leaves the ground. */
	static @Nullable Leap of(final Clip clip) {
		float end = clip.at(Channel.GO_UP, clip.length);
		float top = 0.0F;
		for (float t = 0.0F; t < clip.length; t += MOMENT) {
			top = clip.at(Channel.GO_UP, t) > clip.at(Channel.GO_UP, top) ? t : top;
		}
		if (end > 0.0F || clip.at(Channel.GO_UP, top) - end < LEAST) {
			return null;
		}
		float down = top;
		while (down < clip.length && clip.at(Channel.GO_UP, down) > end + 0.01F) {
			down += MOMENT;
		}
		return new Leap(top, down);
	}

	/**
	 * How much further down than it was drawn the body has to be at a moment, in its own metres, to be on the ground there
	 * is when it lands: it left from this height, comes down by this share of what was drawn, and goes this much of the way.
	 */
	double further(final LivingBeast body, final Clip clip, final float at, final double from, final float falls, final float goes) {
		if (at <= this.top) {
			return 0.0;
		}
		float scale = body.getScale();
		float highest = clip.at(Channel.GO_UP, this.top);
		float end = clip.at(Channel.GO_UP, this.down);
		double left = (clip.at(Channel.GO_AHEAD, this.down) - clip.at(Channel.GO_AHEAD, at)) * goes * scale;
		Vec3 lands = body.position().add(Vec3.directionFromRotation(0.0F, body.getYRot()).scale(left)).with(Direction.Axis.Y, from + end * falls * scale);
		return Math.min(FURTHEST, high(body.level(), lands, body.borne()) / scale) * (highest - clip.at(Channel.GO_UP, at)) / (highest - end);
	}

	/** How high a place is over whatever would bear somebody there, in blocks; water as well, as high up in that as they are {@code borne}. */
	static float high(final Level level, final Vec3 from, final float borne) {
		BlockPos.MutableBlockPos at = BlockPos.containing(from.x, from.y + 0.05, from.z).mutable();
		for (int down = 0; down < HIGHEST; down++) {
			VoxelShape shape = level.getBlockState(at).getCollisionShape(level, at);
			if (!shape.isEmpty()) {
				return (float) Math.max(0.0, from.y - at.getY() - shape.max(Direction.Axis.Y));
			}
			if (borne >= at.getY() && level.getFluidState(at).is(FluidTags.WATER)) {
				return (float) Math.max(0.0, from.y - Math.min(borne, at.getY() + BlockGround.SURFACE));
			}
			at.move(Direction.DOWN);
		}
		return HIGHEST;
	}
}
