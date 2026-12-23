package life.shizune.mistinn.dev;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The hub's signposts, and the ground south of it for trying things on: marked distances, a dark room, a pool, a tower to fall from, steps and walls. */
final class DevProving {
	static final BlockPos DARK = new BlockPos(-27, DevGround.FLOOR + 1, 60);
	static final BlockPos POOL = new BlockPos(14, DevGround.FLOOR + 1, 60);
	static final BlockPos TOWER = new BlockPos(20, DevGround.FLOOR + 1, 100);
	static final int TOWER_TOP = 40;
	/** How wide the room and the pool are, how high the room and how deep the pool. */
	private static final int ROOM = 13;
	private static final int HIGH = 6;
	private static final int DEEP = 5;
	/** Where the distances are measured from, and to. */
	private static final int LINE = 30;
	private static final int FARTHEST = 90;

	/** One piece of it: about where, how many chunks round it, and the building of it. */
	record Piece(BlockPos at, int reach, Consumer<ServerLevel> work) {
	}

	private DevProving() {
	}

	static List<Piece> pieces() {
		List<Piece> pieces = new ArrayList<>();
		pieces.add(new Piece(new BlockPos(0, 0, 0), 1, DevProving::hub));
		for (int step = 0; step <= FARTHEST; step += 5) {
			int far = step;
			pieces.add(new Piece(new BlockPos(0, 0, LINE + far), 1, level -> {
				fill(level, -6, DevGround.FLOOR, LINE + far, 6, DevGround.FLOOR, LINE + far, far % 10 == 0 ? Blocks.GOLD_BLOCK : Blocks.CONCRETE.white());
				if (far % 10 == 0 && far > 0) {
					DevShow.label(level, 7.5, DevGround.FLOOR + 1.8, LINE + far + 0.5, Component.literal(Integer.toString(far)), 1.4F, 1.5F);
				}
			}));
		}
		pieces.add(new Piece(DARK.offset(ROOM / 2, 0, ROOM / 2), 1, DevProving::dark));
		pieces.add(new Piece(POOL.offset(ROOM / 2, 0, ROOM / 2), 1, DevProving::pool));
		pieces.add(new Piece(TOWER, 1, level -> {
			fill(level, TOWER.getX() - 1, TOWER.getY(), TOWER.getZ() - 1, TOWER.getX() + 1, DevGround.FLOOR + TOWER_TOP, TOWER.getZ() + 1, Blocks.POLISHED_ANDESITE);
			for (int height = 10; height <= TOWER_TOP; height += 10) {
				fill(level, TOWER.getX() - 2, DevGround.FLOOR + height, TOWER.getZ() - 2, TOWER.getX() + 2, DevGround.FLOOR + height, TOWER.getZ() + 2, Blocks.POLISHED_BLACKSTONE);
				DevShow.label(level, TOWER.getX() + 0.5, DevGround.FLOOR + height + 1.6, TOWER.getZ() - 2.0, Component.literal(Integer.toString(height)), 1.2F, 1.5F);
			}
		}));
		// walls of one to four, and a stair of single steps
		pieces.add(new Piece(new BlockPos(-20, 0, 96), 1, level -> {
			for (int height = 1; height <= 4; height++) {
				fill(level, -27, DevGround.FLOOR + 1, 84 + height * 5, -20, DevGround.FLOOR + height, 84 + height * 5, Blocks.STONE_BRICKS);
			}
			for (int step = 1; step <= 8; step++) {
				fill(level, -17, DevGround.FLOOR + 1, 88 + step, -13, DevGround.FLOOR + step, 88 + step, Blocks.STONE_BRICKS);
			}
		}));
		return pieces;
	}

	private static void hub(final ServerLevel level) {
		fill(level, -5, DevGround.FLOOR, -5, 5, DevGround.FLOOR, 5, Blocks.POLISHED_BLACKSTONE);
		fill(level, -4, DevGround.FLOOR, -4, 4, DevGround.FLOOR, 4, Blocks.POLISHED_ANDESITE);
		level.setBlock(new BlockPos(0, DevGround.FLOOR, 0), Blocks.GOLD_BLOCK.defaultBlockState(), DevGalleries.QUIETLY);
		double y = DevGround.FLOOR + 2.6;
		DevShow.label(level, 0.5, y + 2.2, -3.5, Component.translatable("generator.mistinn.developer"), 2.4F, 2.0F);
		DevShow.label(level, 0.5, y, -5.5, DevCatalog.words("place_items"), 1.6F, 2.0F);
		DevShow.label(level, 7.5, y, 0.5, DevCatalog.words("place_creatures"), 1.6F, 2.0F);
		DevShow.label(level, -6.5, y, 0.5, DevCatalog.words("place_blocks"), 1.6F, 2.0F);
		DevShow.label(level, 0.5, y, 13.5, DevCatalog.words("place_proving"), 1.6F, 2.0F);
	}

	/** A closed room no daylight gets into, open by a bent way in on its north side. */
	private static void dark(final ServerLevel level) {
		int x = DARK.getX();
		int y = DARK.getY();
		int z = DARK.getZ();
		int far = ROOM - 1;
		fill(level, x, y, z, x + far, y + HIGH, z + far, Blocks.DEEPSLATE_BRICKS);
		fill(level, x + 1, y, z + 3, x + far - 1, y + HIGH - 1, z + far - 1, Blocks.AIR);
		// in at the front, along behind the wall, and through at the side
		fill(level, x + 5, y, z, x + 6, y + 2, z, Blocks.AIR);
		fill(level, x + 1, y, z + 1, x + 6, y + 2, z + 1, Blocks.AIR);
		fill(level, x + 1, y, z + 2, x + 2, y + 2, z + 2, Blocks.AIR);
		DevShow.label(level, x + 6.5, y + HIGH + 1.6, z - 0.5, DevCatalog.words("place_dark_room"), 1.2F, 1.5F);
	}

	private static void pool(final ServerLevel level) {
		int x = POOL.getX();
		int z = POOL.getZ();
		int far = ROOM - 1;
		fill(level, x, DevGround.FLOOR - DEEP, z, x + far, DevGround.FLOOR, z + far, Blocks.PRISMARINE_BRICKS);
		fill(level, x + 1, DevGround.FLOOR - DEEP + 1, z + 1, x + far - 1, DevGround.FLOOR, z + far - 1, Blocks.WATER);
		DevShow.label(level, x + 6.5, DevGround.FLOOR + 2.6, z - 0.5, DevCatalog.words("place_pool"), 1.2F, 1.5F);
	}

	private static void fill(final ServerLevel level, final int x0, final int y0, final int z0, final int x1, final int y1, final int z1, final Block block) {
		for (BlockPos pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
			level.setBlock(pos, block.defaultBlockState(), DevGalleries.QUIETLY);
		}
	}
}
