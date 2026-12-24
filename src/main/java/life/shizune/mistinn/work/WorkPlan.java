package life.shizune.mistinn.work;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * What one stage of a {@link Work} puts up. Laid out as seen from the stake's front, with the building behind it: across from
 * left to right with the stake at nought, up from the ground, and back from one, the row right behind the stake.
 */
public final class WorkPlan {
	private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();

	WorkPlan put(final int across, final int up, final int back, final BlockState state) {
		this.blocks.put(new BlockPos(across, up, -back), state);
		return this;
	}

	WorkPlan put(final int across, final int up, final int back, final Block block) {
		return this.put(across, up, back, block.defaultBlockState());
	}

	/** The same on either side of the middle, its face turned about for the other. */
	WorkPlan both(final int across, final int up, final int back, final BlockState state) {
		return this.put(across, up, back, state).put(-across, up, back,
			state.hasProperty(StairBlock.FACING) && state.getValue(StairBlock.FACING).getAxis() == Direction.Axis.X ? state.rotate(Rotation.CLOCKWISE_180) : state);
	}

	WorkPlan fill(final int left, final int right, final int low, final int high, final int near, final int far, final BlockState state) {
		for (int up = low; up <= high; up++) {
			for (int across = left; across <= right; across++) {
				for (int back = near; back <= far; back++) {
					this.put(across, up, back, state);
				}
			}
		}
		return this;
	}

	/** Every block of it in the world, for a stake at this place with its front this way. */
	public void each(final BlockPos stake, final Direction front, final BiConsumer<BlockPos, BlockState> to) {
		Rotation turn = turn(front);
		this.blocks.forEach((at, state) -> to.accept(stake.offset(at.rotate(turn)), state.rotate(turn)));
	}

	/** What of it is at this place in the world, for a stake there with its front this way, or null. */
	public @Nullable BlockState at(final BlockPos stake, final Direction front, final BlockPos place) {
		BlockState state = this.blocks.get(place.subtract(stake).rotate(turn(front.getAxis() == Direction.Axis.X ? front.getOpposite() : front)));
		return state == null ? null : state.rotate(turn(front));
	}

	private static Rotation turn(final Direction front) {
		return switch (front) {
			case NORTH -> Rotation.CLOCKWISE_180;
			case WEST -> Rotation.CLOCKWISE_90;
			case EAST -> Rotation.COUNTERCLOCKWISE_90;
			default -> Rotation.NONE;
		};
	}
}
