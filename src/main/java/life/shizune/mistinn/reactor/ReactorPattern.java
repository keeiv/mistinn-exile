package life.shizune.mistinn.reactor;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The reactor's frame, as the old pocket worlds built it: three layers of three by three around the core. Below, gold at
 * the four corners and cobblestone between; level with the core, cobblestone at the four corners and nothing between;
 * above, cobblestone in a cross and nothing at the corners. Fourteen cobblestone and four gold blocks in all.
 */
public final class ReactorPattern {
	/** What a place in the frame must hold. */
	public enum Part {
		GOLD,
		COBBLE,
		EMPTY
	}

	private ReactorPattern() {
	}

	/** What the frame wants at this offset from the core, or null for the core itself. */
	public static Part at(final int dx, final int dy, final int dz) {
		boolean corner = dx != 0 && dz != 0;
		boolean centre = dx == 0 && dz == 0;
		return switch (dy) {
			case -1 -> corner ? Part.GOLD : Part.COBBLE;
			case 0 -> centre ? null : corner ? Part.COBBLE : Part.EMPTY;
			default -> corner ? Part.EMPTY : Part.COBBLE;
		};
	}

	/** Whether the frame stands around this core as it must. */
	public static boolean holds(final Level level, final BlockPos core) {
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					Part part = at(dx, dy, dz);
					if (part != null && !fits(part, level.getBlockState(core.offset(dx, dy, dz)))) {
						return false;
					}
				}
			}
		}
		return true;
	}

	private static boolean fits(final Part part, final BlockState state) {
		return switch (part) {
			case GOLD -> state.is(Blocks.GOLD_BLOCK);
			case COBBLE -> state.is(Blocks.COBBLESTONE);
			case EMPTY -> state.isAir();
		};
	}

	/** Every place of the frame that holds a block of this part. */
	public static List<BlockPos> parts(final BlockPos core, final Part wanted) {
		List<BlockPos> out = new ArrayList<>();
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (at(dx, dy, dz) == wanted) {
						out.add(core.offset(dx, dy, dz));
					}
				}
			}
		}
		return out;
	}

	/** Turns what stands at these places, where it is still {@code from}, into {@code to}. */
	public static void turn(final Level level, final List<BlockPos> places, final Block from, final Block to) {
		for (BlockPos at : places) {
			if (level.getBlockState(at).is(from)) {
				level.setBlockAndUpdate(at, to.defaultBlockState());
			}
		}
	}
}
