package life.shizune.mistinn.udasru;

import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * 錨冠: the head of the great anchor out of the southern sea. Its shank stands from the rock, seven blocks thick and
 * thirty tall, rusted red and crusted with salt; across its top lies the deck where the station once stood on it, railed
 * with what is left of the station's girders, and over the deck the anchor's ring. When the land's bells have rung, its
 * chain lies bare across the shallows to the shore.
 */
public final class UdasruCrown {
	/** How high the deck stands above the rock. */
	public static final int DECK = 30;
	/** How far the chain runs from the shore to the rock, along z. */
	public static final int CHAIN = UdasruPlaces.ANCHOR_CROWN.getZ() - UdasruPlaces.CHAIN_SHORE.getZ() - 8;

	private UdasruCrown() {
	}

	private static Block rust(final Builder b) {
		return b.pick(Blocks.RAW_IRON_BLOCK, Blocks.RAW_IRON_BLOCK, Blocks.DYED_TERRACOTTA.brown(), Blocks.DYED_TERRACOTTA.red(), Blocks.TERRACOTTA,
			Blocks.COPPER_BLOCK.waxed().exposed());
	}

	/** Raises the shank, the deck and the ring; origin on the rock at the shank's middle. */
	public static void build(final Builder b) {
		UdasruLandmarks.clearDown(b, -9, 1, -9, 9, DECK + 22, 9);
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				b.footing(x, z, Blocks.RAW_IRON_BLOCK, 40);
				for (int y = 0; y <= DECK; y++) {
					boolean corner = Math.abs(x) == 3 && Math.abs(z) == 3;
					boolean band = y % 7 == 0 || y % 7 == 1;
					Block panel = band ? Blocks.CUT_COPPER.waxed().exposed() : Blocks.DYED_TERRACOTTA.brown();
					b.set(x, y, z, corner ? Blocks.POLISHED_DEEPSLATE : b.chance(0.09F) ? rust(b) : panel);
				}
			}
		}
		// the stock: a crossbar under the deck
		for (int x = -9; x <= 9; x++) {
			for (int y = DECK - 4; y <= DECK - 2; y++) {
				b.set(x, y, 0, rust(b));
				b.set(x, y, 1, rust(b));
			}
		}
		// the deck, where the station stood, railed with its girders
		for (int x = -7; x <= 7; x++) {
			for (int z = -7; z <= 7; z++) {
				b.set(x, DECK + 1, z, (x + z & 3) == 0 ? Blocks.IRON_BLOCK : rust(b));
				if (Math.abs(x) == 7 || Math.abs(z) == 7) {
					// open where the chain comes up (north) and over the south stair
					if (!(Math.abs(z) == 7 && Math.abs(x) <= 2)) {
						b.set(x, DECK + 2, z, Blocks.IRON_BARS);
					}
				}
			}
		}
		for (int[] c : new int[][] {{-7, -7}, {7, -7}, {-7, 7}, {7, 7}}) {
			for (int y = DECK + 2; y <= DECK + 5; y++) {
				b.set(c[0], y, c[1], Blocks.IRON_BLOCK);
			}
			b.set(c[0], DECK + 6, c[1], Blocks.LANTERN);
		}
		// the ring, standing over the deck's north edge: an arch the chain's walkers pass under, its foot clear of the Helm's head too
		for (int a = 0; a < 64; a++) {
			double angle = a * Math.PI * 2.0 / 64.0;
			int x = (int) Math.round(Math.cos(angle) * 7.0);
			int y = (int) Math.round(Math.sin(angle) * 7.0) + DECK + 12;
			if (y > DECK + 1) {
				b.set(x, y, -6, Blocks.CUT_COPPER.waxed().exposed());
				b.set(x, y, -5, Blocks.RAW_IRON_BLOCK);
			}
		}
		// one unbroken stair round all four faces, with no gap from one face to the next
		for (int z = -8; z <= -4; z++) {
			for (int x = -1; x <= 1; x++) {
				b.footing(x, z, Blocks.RAW_IRON_BLOCK, 24);
				b.set(x, 0, z, Blocks.IRON_BLOCK);
			}
		}
		b.windingStair(4, 0, DECK + 1, Direction.NORTH, Blocks.STONE_BRICK_STAIRS, Blocks.RAW_IRON_BLOCK);
		// riveted ties on both sides of the eye, leaving the middle of the deck open
		for (int side : new int[] {-1, 1}) {
			b.fill(side * 4, DECK + 2, -6, side * 4, DECK + 6, -5, Blocks.POLISHED_DEEPSLATE);
			b.fill(side * 4, DECK + 4, -6, side * 4, DECK + 4, -5, Blocks.CUT_COPPER.waxed().weathered());
		}
		b.settle();
	}

	/**
	 * The chain, bare at last: links of rust laid across the shallows from the shore to the rock, wide enough to walk,
	 * each link's rim a little raised. Origin on the shore where it comes up, running south (+z).
	 */
	public static void chain(final Builder b) {
		// the deck's floor, as built on the rock (its height goes with the sea floor there): the chain's last links climb or
		// fall to it a block a link, so the walk runs on to the deck through the ring
		BlockPos crown = UdasruPlaces.ANCHOR_CROWN;
		int floor = b.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, crown.getX() + 3, crown.getZ() + 3) - 1;
		int end = floor - b.at(0, 0, 0).getY();
		int rise = Mth.clamp(end - 1, -CHAIN, CHAIN);
		int last = 1;
		for (int z = 0; z <= CHAIN; z++) {
			int steps = Math.max(0, z - (CHAIN - Math.abs(rise)));
			int walk = 1 + Integer.signum(rise) * steps;
			UdasruLandmarks.clearDown(b, -3, walk + 1, z, 3, walk + 4, z);
			// across the shallows it lies on the sea floor; where it climbs to the rock it hangs, held up every few links
			boolean hangs = walk != 1;
			for (int x = -2; x <= 2; x++) {
				if (!hangs || Math.abs(x) == 2 && z % 6 == 0) {
					b.footing(x, walk, z, Blocks.RAW_IRON_BLOCK, 60);
				}
				if (walk != last) {
					// a step: up toward the rock, or down to it
					b.stairs(x, walk, z, Blocks.CUT_COPPER_STAIRS.waxed().exposed(), walk > last ? Direction.SOUTH : Direction.NORTH, false);
				} else {
					b.set(x, walk, z, Math.abs(x) == 2 ? Blocks.DYED_TERRACOTTA.brown() : rust(b));
				}
			}
			if (hangs) {
				// a rail each side where it hangs over the drop
				b.set(-2, walk + 1, z, Blocks.IRON_BARS);
				b.set(2, walk + 1, z, Blocks.IRON_BARS);
			} else if (z % 7 == 0 && walk == last) {
				b.set(-2, walk + 1, z, Blocks.IRON_BARS);
				b.set(2, walk + 1, z, Blocks.IRON_BARS);
			}
			last = walk;
		}
		b.settle();
	}
}
