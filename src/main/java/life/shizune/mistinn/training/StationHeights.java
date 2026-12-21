package life.shizune.mistinn.training;

import static life.shizune.mistinn.training.StationParts.BEAM;
import static life.shizune.mistinn.training.StationParts.FRAME;
import static life.shizune.mistinn.training.StationParts.GRATE;
import static life.shizune.mistinn.training.StationParts.HULL;
import static life.shizune.mistinn.training.StationParts.RAIL;
import static life.shizune.mistinn.training.StationParts.RUST;
import static life.shizune.mistinn.training.StationParts.STONE;
import static life.shizune.mistinn.training.StationParts.TEAL_SLAB;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.story.RadioBlock;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The higher and farther parts of Rust Anchor Station: the north span's bell court and radio room, the
 * lamp hall, the drop crane at the top, and the reefs round the basin. Kept apart from {@link StationMap}
 * only for length; the coordinates read the same way.
 */
final class StationHeights {
	private static final int[] SIDES = {-1, 1};

	private StationHeights() {
	}

	// ---- the north span: bell court and memorial wall, radio room ----

	static void bellCourt(final Builder b) {
		StationParts.deck(b, 0, -104, 24, -80, StationMap.MID, Blocks.POLISHED_DEEPSLATE, false);
		StationParts.westSpan(b, 24, 28, -84);
		StationMap.ringFloor(b, 12, -88, 5, Blocks.GOLD_BLOCK, Blocks.POLISHED_DEEPSLATE, StationMap.MID);
		StationMap.ringFloor(b, 12, -88, 2, RUST, Blocks.CHISELED_TUFF_BRICKS, StationMap.MID);
		b.set(12, StationMap.MID + 1, -88, b.bell());
		// the drill platform where a hunter falls on purpose
		StationMap.ringFloor(b, 12, -98, 3, Blocks.CUT_SANDSTONE, Blocks.POLISHED_TUFF, StationMap.MID);
		b.set(12, StationMap.MID, -98, Blocks.GOLD_BLOCK);
		for (int side : SIDES) {
			b.set(12 + side * 4, StationMap.MID + 1, -100, Blocks.SOUL_LANTERN);
		}
		// the memorial wall along the west edge: row on row of numbered plates, candles below
		b.fill(1, StationMap.MID + 1, -102, 2, StationMap.MID + 6, -82, STONE);
		for (int z = -101; z <= -83; z++) {
			for (int y = StationMap.MID + 2; y <= StationMap.MID + 5; y++) {
				b.set(3, y, z, (z + y) % 2 == 0 ? Blocks.CHISELED_DEEPSLATE : Blocks.POLISHED_DEEPSLATE);
			}
			if (z % 2 == 0) {
				b.candles(3, StationMap.MID + 1, z, Blocks.CANDLE, 1 + Math.floorMod(z, 3), true);
			}
		}
		b.fill(1, StationMap.MID + 7, -102, 3, StationMap.MID + 7, -82, Blocks.DEEPSLATE_TILE_SLAB);
		// the way to the radio room goes through the wall of numbers, under an arch
		b.clear(1, StationMap.MID + 1, -90, 3, StationMap.MID + 3, -86);
		for (int z : new int[] {-91, -85}) {
			b.fill(1, StationMap.MID + 1, z, 3, StationMap.MID + 4, z, Blocks.POLISHED_DEEPSLATE);
			b.set(3, StationMap.MID + 4, z, Blocks.SOUL_LANTERN);
		}
		b.fill(1, StationMap.MID + 4, -90, 3, StationMap.MID + 4, -86, Blocks.CHISELED_DEEPSLATE);
		belfry(b);
	}

	/** The open bell tower in the court's north-east corner: a closed shaft, an open chamber, a stepped copper cap. */
	private static void belfry(final Builder b) {
		b.fill(17, StationMap.MID + 1, -103, 23, StationMap.MID + 1, -97, STONE);
		for (int x : new int[] {17, 23}) {
			for (int z : new int[] {-103, -97}) {
				b.fill(x, StationMap.MID + 2, z, x, StationMap.MID + 24, z, BEAM);
			}
		}
		for (int y = StationMap.MID + 2; y <= StationMap.MID + 17; y++) {
			Block shell = (y - StationMap.MID) % 4 == 0 ? STONE : Blocks.TUFF_BRICKS;
			b.fill(18, y, -103, 22, y, -103, shell);
			b.fill(18, y, -97, 22, y, -97, shell);
			b.fill(17, y, -102, 17, y, -98, shell);
			b.fill(23, y, -102, 23, y, -98, shell);
		}
		for (int y : new int[] {StationMap.MID + 6, StationMap.MID + 7, StationMap.MID + 8, StationMap.MID + 12, StationMap.MID + 13, StationMap.MID + 14}) {
			b.set(20, y, -97, Blocks.STAINED_GLASS.cyan());
		}
		b.fill(17, StationMap.MID + 18, -103, 23, StationMap.MID + 18, -97, StationMap.WEATHERED);
		// the chamber: open on all four sides between the piers, the bell hung from a beam
		for (int y = StationMap.MID + 19; y <= StationMap.MID + 23; y++) {
			for (int i = 18; i <= 22; i++) {
				boolean open = y >= StationMap.MID + 20 && i >= 19 && i <= 21;
				Block shell = open ? Blocks.AIR : Blocks.TUFF_BRICKS;
				b.set(i, y, -103, shell);
				b.set(i, y, -97, shell);
				b.set(17, y, i - 120, shell);
				b.set(23, y, i - 120, shell);
			}
		}
		for (int x = 17; x <= 23; x++) {
			b.axis(x, StationMap.MID + 24, -100, Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X);
		}
		b.set(20, StationMap.MID + 23, -100, Blocks.BELL.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
			.setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachType.CEILING));
		// the stepped cap
		for (int k = 0; k < 4; k++) {
			b.fill(16 + k, StationMap.MID + 25 + k, -104 + k, 24 - k, StationMap.MID + 25 + k, -96 - k, k == 0 ? StationMap.WEATHERED : HULL);
		}
		// the station's lamp on top: the one light still burning on this coast
		b.fill(19, StationMap.MID + 29, -101, 21, StationMap.MID + 30, -99, Blocks.STAINED_GLASS.yellow());
		b.fill(20, StationMap.MID + 29, -100, 20, StationMap.MID + 30, -100, Blocks.SHROOMLIGHT);
		b.fill(19, StationMap.MID + 31, -101, 21, StationMap.MID + 31, -99, HULL);
		b.facing(20, StationMap.MID + 32, -100, Blocks.LIGHTNING_ROD.waxed().oxidized(), Direction.UP);
	}

	static void radioRoom(final Builder b) {
		StationParts.deck(b, -28, -96, -4, -72, StationMap.MID, Blocks.POLISHED_ANDESITE, false);
		StationParts.westSpan(b, -4, 0, -88);
		StationParts.walls(b, -26, -94, -8, -78, StationMap.MID, 5, Blocks.TUFF_BRICKS, Blocks.STAINED_GLASS.cyan(), true);
		StationParts.shallowRoof(b, -27, -95, -7, -77, StationMap.MID + 6, true, StationMap.COPPER, TEAL_SLAB, Blocks.TUFF_BRICKS);
		StationParts.gate(b, -8, -88, StationMap.MID, false);
		StationParts.gate(b, -26, -82, StationMap.MID, false);
		b.fill(-19, StationMap.MID, -87, -15, StationMap.MID, -85, RUST);
		b.set(-17, StationMap.MID + 1, -86, MistinnBlocks.RADIO.defaultBlockState().setValue(RadioBlock.FACING, Direction.SOUTH));
		for (int x = -24; x <= -10; x += 2) {
			b.set(x, StationMap.MID + 1, -93, Blocks.BARREL);
			b.set(x, StationMap.MID + 2, -93, GRATE);
		}
		// the antenna mast, through the ridge on a copper apron
		b.fill(-18, StationMap.MID + 11, -87, -16, StationMap.MID + 11, -85, StationMap.WEATHERED);
		b.fill(-17, StationMap.MID + 6, -86, -17, StationMap.MID + 22, -86, FRAME);
		for (int y : new int[] {StationMap.MID + 13, StationMap.MID + 17, StationMap.MID + 21}) {
			b.fill(-19, y, -86, -15, y, -86, RAIL);
			b.set(-20, y, -86, StationParts.BULB.defaultBlockState().setValue(BlockStateProperties.LIT, true));
			b.set(-14, y, -86, StationParts.BULB.defaultBlockState().setValue(BlockStateProperties.LIT, true));
		}
		b.facing(-17, StationMap.MID + 23, -86, Blocks.LIGHTNING_ROD.waxed().oxidized(), Direction.UP);
	}

	// ---- the lamp hall, the exam ----

	static void lampHall(final Builder b) {
		StationParts.deck(b, -62, -96, -34, -66, StationMap.MID, Blocks.POLISHED_BLACKSTONE_BRICKS, false);
		StationParts.westSpan(b, -34, -28, -82);
		StationParts.walls(b, -60, -94, -36, -68, StationMap.MID, 9, STONE, Blocks.STAINED_GLASS.gray(), false);
		StationParts.shallowRoof(b, -61, -95, -35, -67, StationMap.MID + 10, false, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_SLAB, STONE);
		StationParts.gate(b, -36, -82, StationMap.MID, false);
		// the light stays at the walls: crossbeams, six lanterns, the middle of the floor left dark
		for (int z : new int[] {-89, -84, -78, -72}) {
			for (int x = -59; x <= -37; x++) {
				b.axis(x, StationMap.MID + 8, z, Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.X);
			}
		}
		for (int x : new int[] {-56, -40}) {
			for (int z : new int[] {-89, -84, -78, -72}) {
				b.hanging(x, StationMap.MID + 7, z, Blocks.LANTERN);
			}
		}
		// a soul flame at each lamp stand's foot, so the stands read in the dark before they are lit
		for (int dx : SIDES) {
			for (int dz : SIDES) {
				b.set(-48 + dx * 8, StationMap.MID + 1, -81 + dz * 8, Blocks.SOUL_LANTERN);
			}
		}
		// the north gate onto the cold stair
		StationParts.gate(b, -48, -94, StationMap.MID, true);
		StationParts.gap(b, -50, -96, -46, -96, StationMap.MID);
		StationMap.ringFloor(b, -48, -81, 8, FRAME, Blocks.POLISHED_BLACKSTONE_BRICKS, StationMap.MID);
		b.set(-48, StationMap.MID, -81, Blocks.CHISELED_POLISHED_BLACKSTONE);
		for (int dx : SIDES) {
			for (int dz : SIDES) {
				b.set(-48 + dx * 7, StationMap.MID, -81 + dz * 7, Blocks.CHISELED_TUFF);
				b.set(-48 + dx * 7, StationMap.MID + 1, -81 + dz * 7, MistinnBlocks.LAMP_STAND);
			}
		}
	}

	// ---- the top: the drop crane and its pod ----

	static void launch(final Builder b) {
		StationParts.flight(b, -50, -96, StationMap.MID, Direction.NORTH, 5, 14);
		StationParts.deck(b, -51, -116, -45, -111, StationMap.HIGH, GRATE, true);
		StationParts.rail(b, -51, -116, -51, -111, StationMap.HIGH, false);
		StationParts.rail(b, -51, -116, -45, -116, StationMap.HIGH, false);
		StationParts.deck(b, -44, -124, -18, -104, StationMap.HIGH, HULL, true);
		StationParts.darkRailAround(b, -44, -124, -18, -104, StationMap.HIGH);
		b.fill(-43, StationMap.HIGH, -123, -19, StationMap.HIGH, -105, GRATE);
		StationParts.gap(b, -44, -115, -44, -111, StationMap.HIGH);
		StationParts.gap(b, -29, -124, -25, -124, StationMap.HIGH);
		// the report console, the last warm light, and a soul lantern at the gate
		b.fill(-34, StationMap.HIGH + 1, -109, -32, StationMap.HIGH + 1, -109, HULL);
		b.set(-33, StationMap.HIGH + 1, -110, MistinnBlocks.RADIO.defaultBlockState().setValue(RadioBlock.FACING, Direction.NORTH).setValue(RadioBlock.LIT, true));
		b.set(-30, StationMap.HIGH + 1, -123, StationMap.WEATHERED);
		b.set(-30, StationMap.HIGH + 2, -123, Blocks.SOUL_LANTERN);
		crane(b);
		pod(b, -27, StationMap.HIGH);
	}

	/** The mast, the boom out over the fog with an open truss above it, the counterweight behind. */
	private static void crane(final Builder b) {
		// the boom still stands over the pod, on two feet straddling the boarding lane
		for (int side : SIDES) {
			int foot = -27 + side * 4;
			b.fill(foot, StationMap.HIGH + 1, -119, foot, StationMap.HIGH + 6, -118, BEAM);
			b.fill(foot, StationMap.HIGH + 1, -119, foot, StationMap.HIGH + 2, -118, HULL);
			for (int i = 1; i <= 3; i++) {
				int x = foot - side * i;
				b.fill(x, StationMap.HIGH + 4 + i, -119, x, StationMap.HIGH + 6 + i, -118, BEAM);
			}
		}
		b.fill(-28, StationMap.HIGH + 7, -119, -27, StationMap.HIGH + 26, -118, BEAM);
		b.fill(-28, StationMap.HIGH + 24, -140, -26, StationMap.HIGH + 25, -113, BEAM);
		// the truss: two upper chords, verticals at the panel lines, one diagonal in each bay
		int[] panels = {-140, -134, -128, -122, -116, -113};
		for (int x : new int[] {-28, -26}) {
			b.fill(x, StationMap.HIGH + 30, -140, x, StationMap.HIGH + 30, -113, BEAM);
			for (int z : panels) {
				b.fill(x, StationMap.HIGH + 26, z, x, StationMap.HIGH + 29, z, BEAM);
			}
			for (int p = 0; p < panels.length - 1; p++) {
				int za = panels[p];
				int zb = panels[p + 1];
				for (int t = 0; t <= 4; t++) {
					int z = za + Math.round(t * (zb - za) / 4.0F);
					int y = p % 2 == 0 ? StationMap.HIGH + 26 + t : StationMap.HIGH + 30 - t;
					b.set(x, Math.min(y, StationMap.HIGH + 29), z, BEAM);
				}
			}
		}
		for (int z : panels) {
			b.set(-27, StationMap.HIGH + 30, z, BEAM);
		}
		b.fill(-29, StationMap.HIGH + 27, -120, -27, StationMap.HIGH + 29, -118, BEAM);
		// the counterweight, banded
		b.fill(-29, StationMap.HIGH + 20, -114, -25, StationMap.HIGH + 23, -111, STONE);
		b.fill(-29, StationMap.HIGH + 21, -114, -25, StationMap.HIGH + 21, -111, Blocks.POLISHED_BLACKSTONE);
		// the hoist saddle across the boom, where the pod's chains hang from
		b.fill(-30, StationMap.HIGH + 24, -130, -24, StationMap.HIGH + 24, -128, BEAM);
	}

	/**
	 * The drop pod, hanging from the hoist at the deck's edge: dark ribs and copper panels, a framed
	 * mouth facing the deck, one cold light recessed in its ceiling.
	 */
	private static void pod(final Builder b, final int cx, final int y) {
		b.fill(cx - 3, y, -133, cx + 3, y, -125, HULL);
		b.fill(cx - 2, y, -131, cx + 2, y, -125, GRATE);
		for (int side : SIDES) {
			int x = cx + side * 3;
			b.fill(x, y + 1, -132, x, y + 4, -126, HULL);
			for (int z : new int[] {-131, -129, -127}) {
				b.fill(x, y + 1, z, x, y + 4, z, Blocks.POLISHED_DEEPSLATE);
			}
			b.set(x, y + 2, -130, Blocks.STAINED_GLASS.cyan());
			b.fill(x, y + 1, -126, x, y + 4, -126, StationMap.WEATHERED);
			for (int h = y + 7; h < y + 24; h++) {
				b.axis(x, h, -129, Blocks.IRON_CHAIN, Direction.Axis.Y);
			}
		}
		b.fill(cx - 2, y + 1, -132, cx + 2, y + 4, -132, BEAM);
		b.set(cx, y + 2, -132, Blocks.GOLD_BLOCK);
		b.facing(cx, y + 2, -131, Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.SOUTH);
		b.fill(cx - 2, y + 4, -126, cx + 2, y + 4, -126, BEAM);
		b.fill(cx - 2, y + 4, -132, cx + 2, y + 4, -127, BEAM);
		b.facing(cx, y + 4, -129, Blocks.IRON_TRAPDOOR, Direction.NORTH);
		b.set(cx, y + 5, -129, Blocks.SEA_LANTERN);
		b.fill(cx - 3, y + 5, -132, cx + 3, y + 5, -126, HULL);
		b.set(cx, y + 5, -129, Blocks.SEA_LANTERN);
		b.fill(cx - 3, y + 6, -129, cx + 3, y + 6, -129, BEAM);
	}

	/** Rocks out in the water, dark against the fog. */
	static void reefs(final Builder b) {
		reef(b, -82, -40, 7, 16, 9);
		reef(b, 78, -60, 6, 14, 7);
		reef(b, -70, -140, 9, 18, 20);
		reef(b, 70, -130, 8, 14, 12);
		reef(b, -60, 40, 6, 10, 5);
		reef(b, 50, 40, 5, 9, 4);
	}

	private static void reef(final Builder b, final int x, final int z, final int width, final int length, final int height) {
		for (int dx = -width; dx <= width; dx++) {
			for (int dz = -length; dz <= length; dz++) {
				double d = Math.pow(dx / (double) width, 2) + Math.pow(dz / (double) length, 2);
				if (d >= 1) {
					continue;
				}
				int top = (int) Math.round(height * (1 - d)) - b.random().nextInt(3) + StationParts.WATERLINE;
				b.fill(x + dx, StationParts.SEA_FLOOR, z + dz, x + dx, top - 1, z + dz, b.pick(Blocks.TUFF, Blocks.BASALT, Blocks.DEEPSLATE));
				b.set(x + dx, top, z + dz, b.pick(Blocks.TUFF, Blocks.POLISHED_TUFF, Blocks.COBBLED_DEEPSLATE));
			}
		}
	}
}
