package life.shizune.mistinn.duel;

import life.shizune.mistinn.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;

/**
 * The corners of 神火村 a hunter finds only by walking it: the yard where the young train, the pegs of everyone who
 * came by, the bones of the first beast turned back, the stone for those who did not come back, and the seat at the
 * pond on the terrace.
 */
final class VillageNooks {
	private VillageNooks() {
	}

	static void build(final Builder b) {
		yard(b);
		pegs(b);
		bones(b);
		stone(b);
		seat(b);
		tribute(b);
	}

	/** The training yard, south-east of the square: sand, straw men and a rack of practice blades. */
	private static void yard(final Builder b) {
		b.fill(17, 0, 8, 27, 0, 17, Blocks.SAND);
		for (int x = 16; x <= 28; x++) {
			if (x != 16 && x != 17) {
				b.set(x, 1, 7, Blocks.SPRUCE_FENCE);
			}
			b.set(x, 1, 18, Blocks.SPRUCE_FENCE);
		}
		for (int z = 8; z <= 17; z++) {
			b.set(28, 1, z, Blocks.SPRUCE_FENCE);
		}
		for (int[] man : new int[][] {{20, 10}, {24, 12}, {21, 15}}) {
			b.set(man[0], 1, man[1], Blocks.SPRUCE_FENCE);
			b.set(man[0], 2, man[1], Blocks.HAY_BLOCK);
			// a faceless head: a bale bound in cloth
			b.set(man[0], 3, man[1], Blocks.WOOL.white());
		}
		b.set(26, 1, 9, Blocks.TARGET);
		b.set(26, 2, 9, Blocks.TARGET);
		b.set(27, 1, 16, Blocks.BARREL);
		b.sign(27, 2, 16, Blocks.SPRUCE_WALL_SIGN, Direction.WEST, DuelVillage.words("yard", DyeColor.BLACK, false));
	}

	/**
	 * The pegs behind the hall: one for every hunter the village has sent out, by number. Four are known to anyone
	 * who has walked the road of rust; the fifth has nothing hung on it yet.
	 */
	private static void pegs(final Builder b) {
		for (int i = 0; i < 6; i++) {
			int z = -6 + i * 2;
			b.set(-29, 1, z, Blocks.SPRUCE_FENCE);
			b.set(-29, 2, z, Blocks.SPRUCE_FENCE);
		}
		String[] numbers = {"peg_3388", "peg_3401", "peg_3409", "peg_3411", "peg_3412"};
		for (int i = 0; i < numbers.length; i++) {
			int z = -6 + i * 2;
			b.sign(-28, 2, z, Blocks.SPRUCE_WALL_SIGN, Direction.WEST, DuelVillage.words(numbers[i], i == 4 ? DyeColor.ORANGE : DyeColor.BLACK, i == 4));
			if (i < 4) {
				b.set(-29, 3, z, Blocks.LANTERN);
			}
		}
		b.set(-29, 3, 4, Blocks.SPRUCE_FENCE);
	}

	/** The jaw of the first beast the village turned back, set up as an arch on the way to the steps; the drum's hide was its too. */
	private static void bones(final Builder b) {
		for (int side : new int[] {-6, 6}) {
			b.fill(side, 1, -10, side, 4, -10, Blocks.BONE_BLOCK);
			b.axis(side - Integer.signum(side), 5, -10, Blocks.BONE_BLOCK, Direction.Axis.X);
			b.axis(side - 2 * Integer.signum(side), 6, -10, Blocks.BONE_BLOCK, Direction.Axis.X);
		}
		for (int x = -3; x <= 3; x++) {
			b.axis(x, 6, -10, Blocks.BONE_BLOCK, Direction.Axis.X);
			if ((x & 1) != 0) {
				b.set(x, 5, -10, Blocks.POINTED_DRIPSTONE.defaultBlockState()
					.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.VERTICAL_DIRECTION, Direction.DOWN));
			}
		}
		b.sign(-6, 2, -9, Blocks.SPRUCE_WALL_SIGN, Direction.SOUTH, DuelVillage.words("bones", DyeColor.BLACK, false));
	}

	/** The stone on the north-west of the terrace, for the ones who went out and were not brought back; a light is kept by it. */
	private static void stone(final Builder b) {
		int y = DuelVillage.TERRACE;
		b.fill(-14, y + 1, -30, -14, y + 3, -30, Blocks.POLISHED_DEEPSLATE);
		b.set(-14, y + 4, -30, Blocks.POLISHED_DEEPSLATE_SLAB);
		b.candles(-13, y + 1, -29, Blocks.DYED_CANDLE.orange(), 3, true);
		b.candles(-15, y + 1, -29, Blocks.DYED_CANDLE.white(), 2, true);
		b.set(-14, y + 1, -28, Blocks.DECORATED_POT);
		b.set(-12, y + 1, -30, Blocks.AZALEA);
		b.sign(-14, y + 2, -29, Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH, DuelVillage.words("stone", DyeColor.GRAY, false));
	}

	/** A bench by the pond on the terrace, where somebody has left a rod and never said whose. */
	private static void seat(final Builder b) {
		int y = DuelVillage.TERRACE;
		b.stairs(33, y + 1, -21, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
		b.stairs(33, y + 1, -22, Blocks.SPRUCE_STAIRS, Direction.WEST, false);
		VillageKit.lamp(b, 33, y + 1, -17);
		b.set(33, y + 1, -24, Blocks.BARREL);
		b.set(33, y + 2, -24, Blocks.BARREL);
		b.sign(32, y + 2, -24, Blocks.SPRUCE_WALL_SIGN, Direction.WEST, DuelVillage.words("seat", DyeColor.BLACK, false));
	}

	/** By the gate, low down where only someone looking finds it: the village's thanks to another village of fire, far away. */
	private static void tribute(final Builder b) {
		b.set(12, 1, 35, Blocks.MOSSY_COBBLESTONE);
		b.set(12, 2, 35, Blocks.LANTERN);
		b.sign(12, 1, 36, Blocks.SPRUCE_WALL_SIGN, Direction.SOUTH, DuelVillage.words("tribute", DyeColor.ORANGE, false));
	}
}
