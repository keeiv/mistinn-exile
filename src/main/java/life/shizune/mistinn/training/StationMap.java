package life.shizune.mistinn.training;

import static life.shizune.mistinn.training.StationParts.BOARD;
import static life.shizune.mistinn.training.StationParts.FRAME;
import static life.shizune.mistinn.training.StationParts.GRATE;
import static life.shizune.mistinn.training.StationParts.PLANK;
import static life.shizune.mistinn.training.StationParts.POST;
import static life.shizune.mistinn.training.StationParts.RAIL;
import static life.shizune.mistinn.training.StationParts.RUST;
import static life.shizune.mistinn.training.StationParts.STONE;
import static life.shizune.mistinn.training.StationParts.TEAL_SLAB;
import static life.shizune.mistinn.training.StationParts.WARM_STAIRS;

import life.shizune.mistinn.world.Builder;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Rust Anchor Station, built round the great anchor in its basin. Three heights, warm to cold:
 * the docks and barracks at the waterline (y 64), two arms of departments on the middle deck
 * (y 76), and the drop crane alone at the top (y 90). Coordinates are world x and z; heights are
 * above y 64. The buildings are told apart by their roofs: steep dark gables at the docks, a
 * two-storey hall with a hip roof at the market, shallow copper pitches on the east arm.
 */
final class StationMap {
	static final int LOW = 0;
	static final int MID = 12;
	static final int HIGH = 26;
	static final Block COPPER = Blocks.CUT_COPPER.waxed().oxidized();
	static final Block WEATHERED = Blocks.CUT_COPPER.waxed().weathered();
	private static final Block WEATHERED_SLAB = Blocks.CUT_COPPER_SLAB.waxed().weathered();

	private StationMap() {
	}

	static void build(final Builder b) {
		docks(b);
		barracks(b);
		store(b);
		warehouse(b);
		jetty(b);
		harbour(b);
		climb(b);
		mess(b);
		forge(b);
		drillYard(b);
		pen(b);
		infirmary(b);
		RiggingPier.build(b);
		workshop(b);
		archive(b);
		StationHeights.bellCourt(b);
		StationHeights.radioRoom(b);
		StationHeights.lampHall(b);
		StationHeights.launch(b);
		StationHeights.reefs(b);
		GreatAnchor.build(b);
		wayfinding(b);
		b.settle();
	}

	/** Small amber inlays show the way out of each court. Keep the cold stair and lamp hall dark. */
	private static void wayfinding(final Builder b) {
		arrow(b, -5, 4, LOW, Direction.NORTH);
		arrow(b, -6, -5, LOW, Direction.WEST);
		arrow(b, -27, -10, MID, Direction.NORTH);
		arrow(b, -31, -31, MID, Direction.WEST);
		arrow(b, -42, -34, MID, Direction.NORTH);
		arrow(b, -32, -53, MID, Direction.NORTH);
		arrow(b, -27, -56, MID, Direction.EAST);
		arrow(b, 15, -63, MID, Direction.EAST);
		arrow(b, 20, -58, MID, Direction.SOUTH);
		arrow(b, 23, -13, MID, Direction.EAST);
		arrow(b, 43, -18, MID, Direction.NORTH);
		arrow(b, 42, -48, MID, Direction.NORTH);
		arrow(b, 37, -71, MID, Direction.WEST);
		arrow(b, 31, -76, MID, Direction.NORTH);
		arrow(b, 28, -84, MID, Direction.WEST);
		arrow(b, 4, -88, MID, Direction.WEST);
		arrow(b, -22, -82, MID, Direction.WEST);
		arrow(b, -48, -92, MID, Direction.NORTH);
		arrow(b, -41, -113, HIGH, Direction.EAST);
		arrow(b, -27, -116, HIGH, Direction.NORTH);
	}

	private static void arrow(final Builder b, final int x, final int z, final int y, final Direction way) {
		Block tip = z < -90 ? Blocks.CUT_SANDSTONE : Blocks.OCHRE_FROGLIGHT;
		StationParts.chevron(b, x, z, y, way, tip, Blocks.DYED_TERRACOTTA.yellow());
	}

	/**
	 * Undoes the bridges the second station got wrong, before it is built again: rails left across
	 * the ends of five walkways, and the bell court's bridge that led out over the water.
	 */
	static void repairBridges(final Builder b) {
		int[][] walkways = {{-44, -36, -40, -33}, {-8, -62, -6, -58}, {43, -28, 47, -25}, {-3, -90, -1, -86}, {-33, -84, -29, -80}};
		for (int[] w : walkways) {
			b.clear(w[0], MID + 1, w[1], w[2], MID + 2, w[3]);
		}
		b.fill(25, StationParts.SEA_FLOOR, -92, 31, StationParts.SEA_FLOOR, -88, Blocks.GRAVEL);
		b.fill(25, StationParts.SEA_FLOOR + 1, -92, 31, StationParts.WATERLINE, -88, Blocks.WATER);
		b.clear(25, StationParts.WATERLINE + 1, -92, 31, MID + 2, -88);
	}

	// ---- the waterline: docks, barracks, the quartermaster's store, the warehouse ----

	private static void docks(final Builder b) {
		StationParts.deck(b, -32, 0, 20, 28, LOW, BOARD, false);
		// dark plank lanes where the carts run
		for (int z : new int[] {9, 10, 18, 19}) {
			b.fill(-31, LOW, z, 19, LOW, z, PLANK);
		}
		// the landing under the stair up to the market
		StationParts.deck(b, -8, -9, -2, -1, LOW, PLANK, true);
		StationParts.rail(b, -2, -9, -2, -1, LOW);
		StationParts.rail(b, -8, -9, -2, -9, LOW);
		StationParts.gap(b, -7, 0, -3, 0, LOW);
		// a string of lanterns over the loading space, and the barracks' washing
		StationParts.lanternString(b, -10, 6, 12, LOW + 5, new int[] {-8, -5, -1, 2});
		b.fill(-28, LOW + 1, 4, -28, LOW + 5, 4, POST);
		b.fill(-15, LOW + 1, 4, -15, LOW + 5, 4, POST);
		for (int x = -27; x <= -16; x++) {
			b.axis(x, LOW + 5, 4, Blocks.IRON_CHAIN, Direction.Axis.X);
		}
		b.fill(-26, LOW + 4, 4, -25, LOW + 4, 4, Blocks.WOOL.white());
		b.fill(-22, LOW + 4, 4, -21, LOW + 4, 4, Blocks.WOOL.red());
		b.fill(-18, LOW + 4, 4, -17, LOW + 4, 4, Blocks.WOOL.brown());
		b.set(-22, LOW + 3, 4, Blocks.WOOL.red());
		for (int x : new int[] {-30, 14}) {
			StationParts.lampPost(b, x, 27, LOW, false);
		}
		// cargo in small stacks with room to pass, one tall
		StationParts.crates(b, -5, 21, LOW, 4);
		StationParts.crates(b, -2, 23, LOW, 3);
		StationParts.crates(b, 1, 23, LOW, 8);
		StationParts.crates(b, -9, 3, LOW, 4);
		StationParts.crates(b, 16, 2, LOW, 5);
		b.set(19, LOW + 1, 13, Blocks.GRINDSTONE);
		b.facing(19, LOW + 1, 15, Blocks.SPRUCE_TRAPDOOR, Direction.WEST);
		// the davit over the east edge, its load hanging over the freight skiff
		b.fill(20, LOW + 1, 14, 20, LOW + 6, 14, POST);
		b.fill(21, LOW + 6, 14, 25, LOW + 6, 14, POST);
		for (int y = LOW + 2; y <= LOW + 5; y++) {
			b.axis(25, y, 14, Blocks.IRON_CHAIN, Direction.Axis.Y);
		}
		b.set(25, LOW + 1, 14, Blocks.BARREL);
		for (int z : new int[] {9, 13, 17}) {
			b.fill(21, StationParts.WATERLINE, z, 21, LOW, z, Blocks.DARK_OAK_LOG);
		}
	}

	/** Boats at their moorings and buoys out in the water: the harbour is in use. */
	private static void harbour(final Builder b) {
		StationParts.skiff(b, 24, 8, 16);
		b.set(25, StationParts.WATERLINE + 1, 13, Blocks.BARREL);
		b.set(26, StationParts.WATERLINE + 1, 13, Blocks.BARREL);
		for (int x = 21; x <= 23; x++) {
			b.axis(x, LOW, 11, Blocks.IRON_CHAIN, Direction.Axis.X);
		}
		StationParts.skiff(b, -31, 31, 37);
		b.slab(-30, StationParts.WATERLINE + 1, 34, Blocks.SPRUCE_SLAB, false);
		b.slab(-29, StationParts.WATERLINE + 1, 34, Blocks.SPRUCE_SLAB, false);
		b.axis(-30, LOW, 29, Blocks.IRON_CHAIN, Direction.Axis.Z);
		b.axis(-30, LOW, 30, Blocks.IRON_CHAIN, Direction.Axis.Z);
		StationParts.buoy(b, -22, 35, false);
		StationParts.buoy(b, 11, 38, false);
		StationParts.buoy(b, 30, -19, true);
	}

	private static void barracks(final Builder b) {
		StationParts.hall(b, -30, 6, -12, 26, LOW, 5, BOARD, Blocks.STAINED_GLASS.orange(), WARM_STAIRS, PLANK, false);
		StationParts.gate(b, -12, 16, LOW, false);
		// bunks along both long walls, heads to the wall, lockers between them
		for (int x = -28; x <= -16; x += 3) {
			b.bed(x, LOW + 1, 7, Blocks.BED.gray(), Direction.NORTH);
			b.bed(x, LOW + 1, 25, Blocks.BED.gray(), Direction.SOUTH);
			b.set(x + 1, LOW + 1, 7, Blocks.BARREL);
			b.set(x + 1, LOW + 1, 25, Blocks.BARREL);
		}
		// keep the long table and its candles off the line from the bunks to the gate
		for (int x = -26; x <= -17; x++) {
			b.slab(x, LOW + 1, 12, Blocks.SPRUCE_SLAB, true);
			if (x % 3 == 0) {
				b.candles(x, LOW + 2, 12, Blocks.CANDLE, 2, true);
			}
		}
		b.facing(-29, LOW + 1, 16, Blocks.SMOKER, Direction.EAST);
		StationParts.chimney(b, -29, 16, LOW + 2, LOW + 11);
	}

	/** The quartermaster's store: walls on three sides under a small gable, a counter across the open front. */
	private static void store(final Builder b) {
		StationParts.hall(b, 0, 0, 11, 6, LOW, 4, BOARD, Blocks.STAINED_GLASS.orange(), WARM_STAIRS, PLANK, true);
		b.clear(1, LOW + 1, 6, 10, LOW + 3, 6);
		for (int x = 1; x <= 10; x++) {
			if (x != 7) {
				b.set(x, LOW + 1, 6, x == 3 ? BOARD : Blocks.BARREL);
			}
		}
		b.facing(7, LOW + 1, 6, Blocks.CHEST, Direction.SOUTH);
		// shelves behind the counter
		for (int x = 1; x <= 10; x++) {
			b.set(x, LOW + 1, 1, Blocks.BARREL);
			if (x % 2 == 0) {
				b.set(x, LOW + 2, 1, Blocks.BARREL);
			} else {
				bookshelf(b, x, LOW + 2, 1);
			}
		}
		b.facing(1, LOW + 1, 3, Blocks.SMITHING_TABLE, Direction.EAST);
		b.set(10, LOW + 1, 3, Blocks.CRAFTING_TABLE);
	}

	private static void warehouse(final Builder b) {
		StationParts.hall(b, 6, 12, 19, 27, LOW, 7, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.STAINED_GLASS.yellow(), WARM_STAIRS, PLANK, false);
		// the cargo front: three loading bays under a copper hood
		b.clear(6, LOW + 1, 13, 6, LOW + 6, 26);
		for (int z : new int[] {17, 22}) {
			b.fill(6, LOW + 1, z, 6, LOW + 6, z, Blocks.STRIPPED_SPRUCE_LOG);
		}
		b.fill(5, LOW + 7, 13, 5, LOW + 7, 26, WEATHERED);
		for (int z : new int[] {15, 20, 24}) {
			b.set(7, LOW + 6, z, BOARD);
			b.hanging(7, LOW + 5, z, Blocks.LANTERN);
		}
		for (int z = 14; z <= 25; z += 4) {
			StationParts.crates(b, 10, z, LOW, 8);
			StationParts.crates(b, 15, z, LOW, 6);
		}
	}

	/** A jetty north into the basin, the first place the anchor can be seen whole. */
	private static void jetty(final Builder b) {
		StationParts.deck(b, 13, -13, 17, -1, LOW, PLANK, false);
		StationParts.gap(b, 13, -1, 17, 0, LOW);
		StationParts.lampPost(b, 15, -13, LOW, true);
		b.set(13, LOW + 1, -10, Blocks.BARREL);
	}

	/** The stair from the landing up to the market, twelve steps west. */
	private static void climb(final Builder b) {
		StationParts.flight(b, -7, -3, LOW, Direction.WEST, 5, 12);
	}

	// ---- the middle deck, west arm: market and mess, forge, drill yard ----

	private static void mess(final Builder b) {
		StationParts.deck(b, -46, -34, -20, -1, MID, BOARD, false);
		StationParts.deck(b, -20, -34, -18, -10, MID, BOARD, false);
		StationParts.gap(b, -20, -33, -20, -11, MID);
		StationParts.gap(b, -20, -7, -20, -3, MID);
		// two storeys: the hall below, rooms above, a hip roof over both
		StationParts.walls(b, -44, -28, -30, -14, MID, 5, BOARD, Blocks.STAINED_GLASS.orange(), true);
		StationParts.walls(b, -44, -28, -30, -14, MID + 6, 5, BOARD, Blocks.STAINED_GLASS.orange(), true);
		StationParts.hipRoof(b, -45, -29, -29, -13, MID + 12, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB);
		StationParts.door(b, -30, -21, MID, false);
		StationParts.door(b, -37, -14, MID, true);
		// the balcony on the east face, on brackets, lanterns hung beneath it
		b.fill(-29, MID + 6, -26, -27, MID + 6, -16, Blocks.DARK_OAK_PLANKS);
		StationParts.rail(b, -27, -26, -27, -16, MID + 6, false);
		StationParts.rail(b, -29, -26, -27, -26, MID + 6, false);
		StationParts.rail(b, -29, -16, -27, -16, MID + 6, false);
		for (int z : new int[] {-25, -21, -17}) {
			for (int x = -29; x <= -27; x++) {
				b.stairs(x, MID + 5, z, WARM_STAIRS, Direction.WEST, true);
			}
		}
		for (int z : new int[] {-24, -20}) {
			b.hanging(-28, MID + 5, z, Blocks.LANTERN);
		}
		b.clear(-30, MID + 7, -22, -30, MID + 9, -20);
		// the stair up inside, along the north wall
		for (int i = 0; i < 6; i++) {
			int x = -37 + i;
			b.stairs(x, MID + 1 + i, -27, Blocks.SPRUCE_STAIRS, Direction.EAST, false);
			b.fill(x, MID + 1, -27, x, MID + i, -27, Blocks.SPRUCE_PLANKS);
			if (i < 5) {
				b.clear(x, MID + 6, -27, x, MID + 6, -27);
			}
		}
		// tables and benches in the hall
		for (int z = -25; z <= -17; z += 4) {
			for (int x = -41; x <= -33; x++) {
				b.slab(x, MID + 1, z, Blocks.SPRUCE_SLAB, true);
			}
			for (int x = -41; x <= -33; x += 2) {
				b.stairs(x, MID + 1, z - 1, Blocks.SPRUCE_STAIRS, Direction.NORTH, false);
				b.stairs(x, MID + 1, z + 1, Blocks.SPRUCE_STAIRS, Direction.SOUTH, false);
			}
		}
		b.facing(-43, MID + 1, -20, Blocks.SMOKER, Direction.EAST);
		b.facing(-43, MID + 1, -22, Blocks.SMOKER, Direction.EAST);
		b.set(-43, MID + 1, -24, Blocks.CAULDRON);
		StationParts.chimney(b, -42, -26, MID + 1, MID + 29);
		// beds upstairs
		for (int x = -42; x <= -34; x += 4) {
			b.bed(x, MID + 7, -15, Blocks.BED.brown(), Direction.SOUTH);
		}
		// market stalls under coloured canopies along the east side, a string of lanterns between them
		stall(b, -24, -28, Blocks.WOOL.red());
		stall(b, -24, -20, Blocks.WOOL.yellow());
		stall(b, -24, -12, Blocks.WOOL.brown());
		StationParts.lanternString(b, -30, -20, -15, MID + 5, new int[] {-27, -24, -22});
		// the notice board faces the stair landing from the south
		b.fill(-27, MID + 1, -1, -24, MID + 3, -1, BOARD);
		b.fill(-27, MID + 4, -1, -24, MID + 4, -1, Blocks.SPRUCE_SLAB);
		for (int x = -27; x <= -24; x++) {
			b.facing(x, MID + 2, -2, Blocks.SPRUCE_TRAPDOOR, Direction.NORTH);
		}
		StationParts.lampPost(b, -33, -6, MID, false);
		StationParts.lampPost(b, -45, -10, MID, false);
	}

	private static void stall(final Builder b, final int x, final int z, final Block canopy) {
		for (int dx : new int[] {0, 4}) {
			for (int dz : new int[] {0, 4}) {
				b.fill(x + dx, MID + 1, z + dz, x + dx, MID + 3, z + dz, Blocks.SPRUCE_FENCE);
			}
		}
		b.fill(x, MID + 4, z, x + 4, MID + 4, z + 4, canopy);
		b.fill(x + 1, MID + 1, z, x + 3, MID + 1, z, Blocks.BARREL);
		b.set(x + 2, MID + 2, z, Blocks.LANTERN);
		b.hanging(x + 2, MID + 3, z + 2, Blocks.LANTERN);
	}

	private static void forge(final Builder b) {
		StationParts.deck(b, -62, -60, -38, -37, MID, Blocks.POLISHED_DEEPSLATE, false);
		StationParts.gap(b, -38, -48, -38, -42, MID);
		StationParts.northSpan(b, -42, -37, -34);
		StationParts.hall(b, -60, -58, -46, -42, MID, 6, STONE, Blocks.STAINED_GLASS.orange(), Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILES, false);
		StationParts.door(b, -46, -50, MID, false);
		StationParts.door(b, -53, -42, MID, true);
		// the hearth: blast furnaces round a lava cauldron, the chimney straight up through the roof
		b.fill(-58, MID + 1, -52, -56, MID + 1, -48, Blocks.BLAST_FURNACE);
		b.set(-57, MID + 1, -50, Blocks.LAVA_CAULDRON);
		b.fill(-58, MID + 2, -52, -56, MID + 3, -48, Blocks.BRICKS);
		b.set(-57, MID + 2, -50, Blocks.AIR);
		StationParts.chimney(b, -57, -50, MID + 4, MID + 16);
		// a hay bale under the fire on top: the one tall plume over the station
		b.set(-57, MID + 16, -50, Blocks.HAY_BLOCK);
		b.set(-52, MID + 1, -46, Blocks.ANVIL);
		b.set(-52, MID + 1, -54, Blocks.ANVIL);
		b.set(-49, MID + 1, -55, Blocks.GRINDSTONE);
		b.set(-49, MID + 1, -45, Blocks.SMITHING_TABLE);
		// the weapon wall
		for (int x = -59; x <= -47; x += 2) {
			b.facing(x, MID + 3, -57, Blocks.SPRUCE_TRAPDOOR, Direction.SOUTH);
		}
	}

	private static void drillYard(final Builder b) {
		StationParts.deck(b, -37, -68, -9, -38, MID, Blocks.SMOOTH_STONE, false);
		StationParts.gap(b, -37, -48, -37, -42, MID);
		// a side path back to the market
		StationParts.walk(b, -28, -37, -24, -35, MID, true);
		StationParts.gap(b, -27, -38, -25, -38, MID);
		StationParts.gap(b, -27, -34, -25, -34, MID);
		// the run lane, marked in rust
		for (int z = -66; z <= -40; z++) {
			b.set(-34, MID, z, Blocks.POLISHED_TUFF);
			b.set(-30, MID, z, Blocks.POLISHED_TUFF);
			if (z % 4 == 0) {
				b.fill(-33, MID, z, -31, MID, z, RUST);
			}
		}
		// the sparring ring
		ringFloor(b, -21, -56, 7, RUST, Blocks.POLISHED_TUFF, MID);
		ringFloor(b, -21, -56, 2, Blocks.CHISELED_TUFF, Blocks.SMOOTH_STONE, MID);
		// the stand on the north side, under a copper awning
		for (int step = 0; step < 3; step++) {
			int z = -67 + step;
			for (int x = -27; x <= -15; x++) {
				b.stairs(x, MID + 1 + (2 - step), z, Blocks.SPRUCE_STAIRS, Direction.NORTH, false);
				b.fill(x, MID + 1, z, x, MID + (2 - step), z, Blocks.SPRUCE_PLANKS);
			}
		}
		for (int x : new int[] {-27, -21, -15}) {
			b.fill(x, MID + 4, -68, x, MID + 7, -68, POST);
		}
		b.fill(-27, MID + 8, -68, -15, MID + 8, -65, TEAL_SLAB);
		for (int z : new int[] {-65, -49}) {
			StationParts.lampPost(b, -10, z, MID, true);
			StationParts.lampPost(b, -36, z, MID, true);
		}
	}

	static void ringFloor(final Builder b, final int cx, final int cz, final int radius, final Block band, final Block inner, final int y) {
		for (int dz = -radius; dz <= radius; dz++) {
			for (int dx = -radius; dx <= radius; dx++) {
				int d = dx * dx + dz * dz;
				if (d <= radius * radius) {
					b.set(cx + dx, y, cz + dz, d > (radius - 1) * (radius - 1) ? band : inner);
				}
			}
		}
	}

	// ---- the north span: the listening pen ----

	private static void pen(final Builder b) {
		StationParts.deck(b, -5, -76, 25, -50, MID, Blocks.DEEPSLATE_TILES, false);
		StationParts.westSpan(b, -9, -5, -60);
		StationParts.gap(b, 25, -53, 25, -50, MID);
		// grates in the floor: the anchor's fluke lies just under them
		b.fill(1, MID, -64, 9, MID, -56, GRATE);
		// three cages along the north wall
		for (int x0 : new int[] {-2, 6, 14}) {
			b.fill(x0, MID + 1, -75, x0 + 6, MID + 4, -75, STONE);
			for (int x = x0; x <= x0 + 6; x++) {
				b.fill(x, MID + 1, -70, x, MID + 4, -70, RAIL);
			}
			for (int z = -75; z <= -70; z++) {
				b.fill(x0, MID + 1, z, x0, MID + 4, z, RAIL);
				b.fill(x0 + 6, MID + 1, z, x0 + 6, MID + 4, z, RAIL);
			}
			b.fill(x0, MID + 5, -75, x0 + 6, MID + 5, -70, FRAME);
			b.set(x0 + 3, MID + 4, -70, FRAME);
		}
		// the scout's lamp on its pedestal in front of the cages: fetch it without being heard
		b.set(10, MID + 1, -66, Blocks.CHISELED_TUFF);
		b.set(10, MID + 2, -66, Blocks.SOUL_LANTERN);
		// only two lamps: the pen is kept dim
		StationParts.lampPost(b, -4, -51, MID, false);
		StationParts.lampPost(b, 24, -75, MID, false);
	}

	// ---- the middle deck, east arm: infirmary, workshop, archive ----

	private static void infirmary(final Builder b) {
		StationParts.deck(b, 26, -53, 50, -29, MID, Blocks.SMOOTH_QUARTZ, false);
		StationParts.gap(b, 26, -53, 26, -30, MID);
		StationParts.walls(b, 28, -51, 48, -31, MID, 5, Blocks.CALCITE, Blocks.STAINED_GLASS.lightBlue(), true);
		// a white fascia under a weathered copper pitch, clerestory panes in the gables
		for (int x = 27; x <= 49; x++) {
			b.set(x, MID + 5, -52, Blocks.SMOOTH_QUARTZ);
			b.set(x, MID + 5, -30, Blocks.SMOOTH_QUARTZ);
		}
		for (int z = -52; z <= -30; z++) {
			b.set(27, MID + 5, z, Blocks.SMOOTH_QUARTZ);
			b.set(49, MID + 5, z, Blocks.SMOOTH_QUARTZ);
		}
		StationParts.shallowRoof(b, 27, -52, 49, -30, MID + 6, true, WEATHERED, WEATHERED_SLAB, Blocks.CALCITE);
		b.fill(36, MID + 7, -51, 40, MID + 7, -51, Blocks.STAINED_GLASS.lightBlue());
		b.fill(36, MID + 7, -31, 40, MID + 7, -31, Blocks.STAINED_GLASS.lightBlue());
		StationParts.gate(b, 28, -41, MID, false);
		StationParts.gate(b, 43, -31, MID, true);
		StationParts.gate(b, 42, -51, MID, true);
		b.fill(36, MID, -43, 40, MID, -39, Blocks.DYED_TERRACOTTA.cyan());
		b.fill(38, MID, -47, 38, MID, -35, Blocks.DYED_TERRACOTTA.cyan());
		for (int z : new int[] {-49, -46, -36, -33}) {
			b.bed(47, MID + 1, z, Blocks.BED.white(), Direction.EAST);
			b.bed(29, MID + 1, z, Blocks.BED.white(), Direction.WEST);
		}
		b.set(32, MID + 1, -50, Blocks.BREWING_STAND);
		b.fill(34, MID + 1, -50, 37, MID + 1, -50, Blocks.BARREL);
		b.fill(34, MID + 2, -50, 37, MID + 2, -50, Blocks.SMOOTH_QUARTZ_SLAB);
	}

	private static void workshop(final Builder b) {
		StationParts.deck(b, 38, -24, 56, 3, MID, Blocks.POLISHED_ANDESITE, false);
		RiggingPier.snareDeck(b);
		StationParts.walls(b, 40, -22, 54, -4, MID, 5, Blocks.TUFF_BRICKS, Blocks.STAINED_GLASS.yellow(), true);
		StationParts.shallowRoof(b, 39, -23, 55, -3, MID + 6, true, COPPER, TEAL_SLAB, Blocks.TUFF_BRICKS);
		// louvres in both gables
		for (int z : new int[] {-22, -4}) {
			for (int x = 46; x <= 48; x++) {
				b.facing(x, MID + 6, z, Blocks.SPRUCE_TRAPDOOR, z < -10 ? Direction.NORTH : Direction.SOUTH);
				b.facing(x, MID + 7, z, Blocks.SPRUCE_TRAPDOOR, z < -10 ? Direction.NORTH : Direction.SOUTH);
			}
		}
		StationParts.gate(b, 43, -22, MID, true);
		StationParts.gate(b, 40, -13, MID, false);
		StationParts.gap(b, 38, -15, 38, -11, MID);
		b.set(48, MID + 1, -13, Blocks.CRAFTING_TABLE);
		b.facing(48, MID + 1, -15, Blocks.SMITHING_TABLE, Direction.WEST);
		b.set(48, MID + 1, -11, Blocks.LOOM);
		b.fill(51, MID + 1, -20, 52, MID + 1, -6, Blocks.BARREL);
		b.fill(51, MID + 2, -20, 52, MID + 2, -6, Blocks.SPRUCE_SLAB);
		// the service stair down to the docks
		StationParts.deck(b, 21, 1, 25, 5, LOW, PLANK, true);
		StationParts.rail(b, 21, 5, 25, 5, LOW);
		StationParts.gap(b, 20, 1, 20, 3, LOW);
		StationParts.flight(b, 25, 1, LOW, Direction.EAST, 3, 12);
		StationParts.gap(b, 38, 1, 38, 3, MID);
	}

	private static void bookshelf(final Builder b, final int x, final int y, final int z) {
		if (!b.get(x, y, z).is(Blocks.CHISELED_BOOKSHELF)) {
			b.set(x, y, z, Blocks.CHISELED_BOOKSHELF);
		}
	}

	private static void archive(final Builder b) {
		StationParts.deck(b, 28, -87, 54, -60, MID, Blocks.DARK_OAK_PLANKS, false);
		StationParts.northSpan(b, 42, -60, -53);
		StationParts.hall(b, 34, -80, 52, -62, MID, 7, STONE, Blocks.STAINED_GLASS.brown(), WARM_STAIRS, PLANK, true);
		StationParts.gate(b, 42, -62, MID, true);
		StationParts.gate(b, 34, -71, MID, false);
		for (int z : new int[] {-78, -75, -67, -64}) {
			b.fill(36, MID + 1, z, 39, MID + 4, z, Blocks.BOOKSHELF);
		}
		// only the plain west shelves move for the aisle, the book slots on the east stay put
		for (int z = -78; z <= -66; z += 3) {
			for (int x = 47; x <= 50; x++) {
				for (int y = MID + 1; y <= MID + 4; y++) {
					bookshelf(b, x, y, z);
				}
			}
		}
		b.facing(43, MID + 1, -74, Blocks.LECTERN, Direction.SOUTH);
		b.set(46, MID + 1, -74, Blocks.CARTOGRAPHY_TABLE);
		b.candles(46, MID + 2, -74, Blocks.CANDLE, 3, true);
	}
}
