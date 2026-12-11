package life.shizune.mistinn.board;

import life.shizune.mistinn.Mistinn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * 鹽棋: the game the people of the inn play by the hearth, on a board big enough to walk. Its pieces are pressed from
 * salt, and a piece that falls there only crumbles: it is pressed again a few breaths later, on its own side. The
 * board is its own place, with every world from the first day and empty until someone sits down to it.
 */
public final class Board {
	/** The board itself. */
	public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Mistinn.id("salt_board"));
	/** How many pieces a side has. */
	public static final int PIECES = 6;

	/** The two sides: the lamp's to the south, the bell's to the north. Neither is the wrong one. */
	public enum Side {
		LAMP("lamp", 0xE0A040, 1),
		BELL("bell", 0x4FB5A0, -1);

		public final String id;
		public final int colour;
		/** Which way along z this side's end of the board lies. */
		public final int z;

		Side(final String id, final int colour, final int z) {
			this.id = id;
			this.colour = colour;
			this.z = z;
		}

		public Side other() {
			return this == LAMP ? BELL : LAMP;
		}

		public MutableComponent title() {
			return Component.translatable("board.mistinn.side." + this.id).withColor(this.colour);
		}

		/** A place of the lamp's side as this side has it: the board is the same turned half round. */
		public BlockPos turn(final int x, final int y, final int z) {
			return this == LAMP ? new BlockPos(x, y, z) : new BlockPos(-x, y, -z);
		}

		public static Side byIndex(final int index) {
			return index == 1 ? BELL : LAMP;
		}
	}

	/** How a game is sat down to: alone against the board, everyone on one side of it, or across from one another. */
	public enum Mode {
		ALONE,
		TOGETHER,
		ACROSS;

		public static Mode byIndex(final int index) {
			return index >= 0 && index < values().length ? values()[index] : ALONE;
		}
	}

	private Board() {
	}

	/** Whether {@code level} is the board. */
	public static boolean is(final Level level) {
		return level.dimension() == KEY;
	}

	/** Nothing walks the board but what the board put there: whatever else the world would send after a hunter is turned away at the edge. */
	static void keepOthersOut() {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (is(level) && entity instanceof net.minecraft.world.entity.Mob && !(entity instanceof BoardUnit)) {
				entity.discard();
			}
		});
	}
}
