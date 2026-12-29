package life.shizune.mistinn.dragon;

import life.shizune.mistinn.registry.MistinnBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What there is to be found where the white dragon lay, once the mist has been over it: the shape of it, pressed into the
 * salt, and nothing in it.
 */
final class DragonShape {
	/** How it lay, row by row from its nose back: where its weight was, and where it only touched. Taken from its own hide in the pose it comes to rest in. */
	private static final String[] LAY = {
		"......oo.....", "......##o....", "......##.....", "......##.....", "......##.....", ".....ooo.....", "...##ooo##...", "..o##ooo##o..", ".##ooooooo#o.",
		".....o#o.....", ".....o#o.....", ".....o#o.....", "...o#####o...", "...o#####o...", "..#########..", "..#########..", "...oo####o...", ".....###.....", ".....###.....",
		".o....##...o.", ".o....##...oo", "......##.....", "......##.....", "......##.....", ".......#.....", ".......#o....", ".......##....", ".......##....", ".......o#....",
		"........o....", "........o....", "........o....", "........o....", "........oo..."};
	/** The place of the first of them from where it stood, to its left and ahead of it. */
	private static final int LEFT = -6;
	private static final int AHEAD = 11;
	/** How deep the salt is left where it only touched, in eighths. */
	private static final int SHALLOW = 4;

	private DragonShape() {
	}

	/** Presses it into the floor whose middle this is, for one that lay facing south from {@code south} of there. */
	static void press(final ServerLevel level, final BlockPos origin, final int south) {
		BlockState brushed = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, SHALLOW);
		for (int row = 0; row < LAY.length; row++) {
			for (int i = 0; i < LAY[row].length(); i++) {
				char lay = LAY[row].charAt(i);
				if (lay == '.') {
					continue;
				}
				BlockPos at = origin.offset(LEFT + i, 0, south + AHEAD - row);
				level.setBlock(at.below(), MistinnBlocks.SALT_CRUST.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				level.setBlock(at, lay == '#' ? Blocks.AIR.defaultBlockState() : brushed, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
	}
}
