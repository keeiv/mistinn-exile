package life.shizune.mistinn.training;

import life.shizune.mistinn.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static life.shizune.mistinn.training.StationMap.MID;
import static life.shizune.mistinn.training.StationParts.BEAM;
import static life.shizune.mistinn.training.StationParts.FRAME;
import static life.shizune.mistinn.training.StationParts.GRATE;
import static life.shizune.mistinn.training.StationParts.POST;
import static life.shizune.mistinn.training.StationParts.RUST;

/** The rigger's runway along the east side of the basin, between the listening pen and the workshop. */
final class RiggingPier {
	private RiggingPier() {
	}

	static void build(final Builder b) {
		// leave the jetty and its view of the anchor open below the bend
		StationParts.floor(b, 14, -49, 25, -18, MID, StationParts.BOARD);
		StationParts.floor(b, 17, -17, 25, -8, MID, StationParts.BOARD);
		for (int z : new int[] {-49, -41, -33, -25, -18, -9}) {
			StationParts.pile(b, 24, z, MID - 2);
			for (int i = 1; i <= (z == -9 ? 6 : 9); i++) {
				int height = MID - 2 - ((z == -9 ? 7 : 10) - i) / 2;
				b.fill(24 - i, height, z, 24 - i, height + 1, z, BEAM);
			}
		}
		StationParts.rail(b, 14, -49, 14, -18, MID);
		StationParts.rail(b, 14, -18, 17, -18, MID);
		StationParts.rail(b, 17, -18, 17, -8, MID);
		StationParts.rail(b, 17, -8, 25, -8, MID);
		StationParts.rail(b, 25, -28, 25, -16, MID);
		StationParts.rail(b, 25, -10, 25, -8, MID);
		StationParts.gap(b, 15, -50, 25, -50, MID);
		StationParts.westSpan(b, 25, 38, -13);
		// a rack of brass cases and a canvas hood at the head of the pier
		for (int x : new int[] {15, 16, 17}) {
			b.set(x, MID + 1, -55, Blocks.BARREL);
			b.set(x, MID + 2, -55, x == 16 ? Blocks.SOUL_LANTERN : Blocks.CHISELED_COPPER.waxed().exposed());
			b.fill(x, MID + 4, -56, x, MID + 4, -54, Blocks.WOOL.cyan());
		}
		for (int z : new int[] {-56, -54}) {
			b.fill(15, MID + 1, z, 15, MID + 3, z, POST);
		}
		// the paired lines frame the take-off and the landing even at night
		for (int x : new int[] {17, 23}) {
			for (int z = -49; z <= -30; z++) {
				b.set(x, MID, z, z % 5 == 0 ? Blocks.SEA_LANTERN : GRATE);
			}
		}
		for (int z : new int[] {-47, -43, -39, -35, -31}) {
			StationParts.chevron(b, 20, z, MID, Direction.SOUTH, Blocks.SMOOTH_QUARTZ, FRAME);
		}
		gantry(b, -49);
		gantry(b, -30);
		StationMap.ringFloor(b, 20, -23, 5, RUST, Blocks.POLISHED_TUFF, MID);
		StationMap.ringFloor(b, 20, -23, 2, GRATE, Blocks.SMOOTH_STONE, MID);
		StationParts.lampPost(b, 17, -9, MID, true);
		StationParts.lampPost(b, 25, -9, MID, true);
	}

	/** A high beam with two split pennants. Keep the entire flight between the beams open. */
	private static void gantry(final Builder b, final int z) {
		for (int side : new int[] {-1, 1}) {
			int x = 20 + side * 6;
			b.fill(x, MID + 1, z, x, MID + 9, z, POST);
			b.fill(x, MID + 1, z, x, MID + 2, z, BEAM);
			b.set(x, MID + 8, z, RUST);
			b.set(x, MID + 11, z, FRAME);
			b.set(x, MID + 12, z, StationParts.BULB.defaultBlockState().setValue(BlockStateProperties.LIT, true));
			for (int i = 1; i <= 2; i++) {
				int inner = x - side * i;
				b.fill(inner, MID + 6 + i, z, inner, MID + 9, z, Blocks.WOOL.cyan());
				b.set(inner, MID + 6 + i, z, Blocks.WOOL.white());
			}
			b.hanging(x - side * 3, MID + 9, z, Blocks.SOUL_LANTERN);
		}
		for (int x = 13; x <= 27; x++) {
			b.axis(x, MID + 10, z, POST, Direction.Axis.X);
		}
		b.set(20, MID + 10, z, RUST);
	}

	/** The two brass shoes across the span show how far to aim while tying a line. */
	static void snareDeck(final Builder b) {
		StationParts.deck(b, 38, -28, 49, -25, MID, StationParts.PLANK, true);
		StationParts.rail(b, 38, -28, 38, -25, MID);
		StationParts.rail(b, 49, -28, 49, -25, MID);
		StationParts.gap(b, 39, -29, 48, -29, MID);
		StationParts.gap(b, 39, -24, 48, -24, MID);
		int z = TrainingLesson.SNARE.target.getZ();
		int west = TrainingLesson.WEST_PAD.getX();
		int east = TrainingLesson.EAST_PAD.getX();
		b.fill(west, MID, z, east, MID, z, GRATE);
		for (int x : new int[] {west, east}) {
			StationMap.ringFloor(b, x, z, 1, RUST, Blocks.SEA_LANTERN, MID);
		}
	}
}
