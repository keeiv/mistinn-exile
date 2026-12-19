package life.shizune.mistinn.world;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.story.RadioBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The buildings of the border world, drawn block by block. Origins are the centre of the floor
 * (the floor replaces the top layer of the ground).
 *
 * <p>Every building tells what happened to the people who used it: who waited, who fled, what
 * came out of the mist. The details are vanilla blocks, chosen so a player reads the story
 * without a word of text.
 */
public final class Structures {
	private Structures() {
	}

	/** How a drop station looks: as Rust Anchor built it, fallen apart, or faked by someone else. */
	public enum Station {
		/** 追獵者投放站: where hunters are dropped into the zone. Found across the world. */
		INTACT,
		/** 破損的追獵者投放站: one of the spawn-point stations; long abandoned. */
		BROKEN,
		/** 仿冒的追獵者投放站: the other spawn-point station; built by someone copying Rust Anchor. */
		COUNTERFEIT
	}

	/** Where an intact station keeps its radio, relative to the station's origin. */
	public static final BlockPos RADIO = new BlockPos(2, 1, -3);

	/** Where the barrel of supplies that rolled out of the answering pod stands, from the middle of its crater. */
	public static final BlockPos POD_SUPPLY = new BlockPos(-2, 1, -1);

	// ── 追獵者投放站 ──────────────────────────────────────────────

	/**
	 * A 9x9 landing pad on a stepped plinth, with a drop pod in the middle, a signal mast, a bell
	 * frame, the radio and a supply barrel. The ground around it is scorched where pods came down.
	 *
	 * <ul>
	 *   <li><b>Intact:</b> kept by Rust Anchor. A copper landing ring, a pod with its hatch thrown
	 *   open, a lit mast, the ore bell hung in its frame, and a worn path north: the way every
	 *   hunter dropped here walked off into the zone.</li>
	 *   <li><b>Broken:</b> no one came back for it. The pad has cracked and sunk at one corner,
	 *   moss and grass have taken it, the pod's nose lies where it fell, the mast is snapped and
	 *   the bell has been cut down; only its chain still hangs. A skull waits by the supplies.</li>
	 *   <li><b>Counterfeit:</b> someone built it from what they had seen: planks for deepslate,
	 *   painted clay for copper, a note block for a radio and a village bell in the frame. They
	 *   camped beside it, waiting for a drop that never came.</li>
	 * </ul>
	 *
	 * <p>Returns where a hunter can stand on the pad, relative to the origin (always clear).
	 */
	public static BlockPos station(final Builder b, final Station kind) {
		b.clear(-4, 1, -4, 4, 7, 4);
		stationGround(b, kind);
		stationPad(b, kind);
		stationPod(b, kind);
		stationMast(b, kind);
		stationBell(b, kind);
		stationRadio(b, kind);
		stationSupplies(b, kind);
		if (kind == Station.INTACT) {
			stationTrail(b);
		} else if (kind == Station.COUNTERFEIT) {
			counterfeitCamp(b);
		}
		// the broken corners left rough, but the walk from the north steps to the hatch unbroken
		for (int z = -4; z <= -2; z++) {
			b.footing(0, z, Blocks.COBBLED_DEEPSLATE, 8);
			b.set(0, 0, z, kind == Station.COUNTERFEIT ? Blocks.STRIPPED_OAK_LOG : Blocks.POLISHED_DEEPSLATE);
			b.clear(0, 1, z, 0, 2, z);
		}
		// the hunter's spot stays clear whatever fell around it
		b.clear(0, 1, -3, 0, 3, -3);
		b.settle();
		return new BlockPos(0, 1, -3);
	}

	/**
	 * The pod Rust Anchor sends down when the great bell is rung: come down hard on open ground with no station to
	 * land on, the earth burnt black round it and still smouldering, its hatch thrown open and nobody inside. A barrel of
	 * supplies has rolled out beside it. Built with its origin on the ground at the middle.
	 */
	public static void supplyPod(final Builder b) {
		b.clear(-5, 1, -5, 5, 8, 5);
		for (int x = -6; x <= 6; x++) {
			for (int z = -6; z <= 6; z++) {
				double r = Math.sqrt(x * x + z * z);
				if (r > 6.2 || (r > 4.5 && b.chance(0.5F))) {
					continue;
				}
				float roll = b.random().nextFloat();
				Block burnt = r < 2.5
					? (roll < 0.5F ? Blocks.BLACKSTONE : Blocks.COARSE_DIRT)
					: roll < 0.3F ? Blocks.COARSE_DIRT : roll < 0.5F ? Blocks.TUFF : roll < 0.65F ? Blocks.GRAVEL : roll < 0.75F ? Blocks.BLACKSTONE : Blocks.ROOTED_DIRT;
				b.set(x, 0, z, burnt);
				b.footing(x, z, Blocks.DIRT, 4);
			}
		}
		stationPod(b, Station.INTACT);
		b.container(POD_SUPPLY.getX(), POD_SUPPLY.getY(), POD_SUPPLY.getZ(), Blocks.BARREL, Direction.UP, "chests/drop_station");
		// where it struck the ground is still smouldering
		b.set(3, 0, -3, Blocks.CAMPFIRE);
		b.set(-3, 0, 3, Blocks.CAMPFIRE);
		b.settle();
	}

	/** The plinth's steps and the scorched ring of ground around the pad (within six blocks). */
	private static void stationGround(final Builder b, final Station kind) {
		boolean fake = kind == Station.COUNTERFEIT;
		Block step = fake ? Blocks.SPRUCE_STAIRS : Blocks.COBBLED_DEEPSLATE_STAIRS;
		Block plinth = fake ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.COBBLED_DEEPSLATE;
		for (int x = -6; x <= 6; x++) {
			for (int z = -6; z <= 6; z++) {
				int ring = Math.max(Math.abs(x), Math.abs(z));
				if (ring < 5 || (Math.abs(x) == 6 && Math.abs(z) == 6)) {
					continue;
				}
				int ground = b.surface(x, z);
				if (ground < -4 || ground > 3 || b.wet(x, z)) {
					continue;
				}
				// cut back rises so the pad is not walled in
				for (int y = ground; y >= 1; y--) {
					b.set(x, y, z, Blocks.AIR);
				}
				if (ring == 5 && ground < 0) {
					// a step up to the pad, on a footing down to the ground
					boolean corner = Math.abs(x) == 5 && Math.abs(z) == 5;
					if (corner) {
						b.set(x, 0, z, plinth);
					} else {
						Direction in = Math.abs(x) == 5 ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
						b.stairs(x, 0, z, step, in, false);
					}
					b.footing(x, z, plinth, 6);
					continue;
				}
				int top = Math.min(ground, 0);
				b.set(x, top, z, scorch(b, kind, Math.atan2(z, x)));
			}
		}
	}

	/**
	 * What the ground around a station has become: burnt by pods in streaks fanning out from the
	 * pad, overgrown, or trodden flat.
	 */
	private static Block scorch(final Builder b, final Station kind, final double angle) {
		float roll = b.random().nextFloat();
		boolean streak = Math.sin(angle * 7.0 + 1.3) > 0.15;
		return switch (kind) {
			case INTACT -> streak
				? (roll < 0.35F ? Blocks.COARSE_DIRT : roll < 0.6F ? Blocks.TUFF : roll < 0.75F ? Blocks.BLACKSTONE : Blocks.GRAVEL)
				: (roll < 0.25F ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK);
			case BROKEN -> roll < 0.25F ? Blocks.MOSS_BLOCK : roll < 0.4F ? Blocks.COARSE_DIRT : roll < 0.5F ? Blocks.ROOTED_DIRT : Blocks.GRASS_BLOCK;
			case COUNTERFEIT -> roll < 0.35F ? Blocks.DIRT_PATH : roll < 0.5F ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK;
		};
	}

	private static void stationPad(final Builder b, final Station kind) {
		boolean broken = kind == Station.BROKEN;
		boolean fake = kind == Station.COUNTERFEIT;
		for (int x = -4; x <= 4; x++) {
			for (int z = -4; z <= 4; z++) {
				boolean corner = Math.abs(x) == 4 && Math.abs(z) == 4;
				boolean edge = Math.abs(x) == 4 || Math.abs(z) == 4;
				// the landing ring painted round the pod, broken at the four doors
				boolean ring = Math.max(Math.abs(x), Math.abs(z)) == 2 && x != 0 && z != 0;
				BlockState block;
				if (fake) {
					block = (corner ? Blocks.SPRUCE_PLANKS
						: edge ? Blocks.STRIPPED_OAK_LOG
						: ring ? Blocks.DYED_TERRACOTTA.orange()
						: b.chance(0.15F) ? Blocks.BIRCH_PLANKS : Blocks.OAK_PLANKS).defaultBlockState();
					if (edge && !corner) {
						block = block.setValue(BlockStateProperties.AXIS, Math.abs(x) == 4 ? Direction.Axis.Z : Direction.Axis.X);
					}
				} else {
					block = (corner ? Blocks.CHISELED_DEEPSLATE
						: edge ? Blocks.DEEPSLATE_TILES
						: ring ? Blocks.CUT_COPPER.waxed().exposed()
						: b.chance(0.08F) ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE).defaultBlockState();
				}
				int y = 0;
				if (broken) {
					float roll = b.random().nextFloat();
					if (roll < 0.12F && edge) {
						continue; // a gap where the pad has fallen away
					}
					if (ring) {
						block = (b.chance(0.5F) ? Blocks.CUT_COPPER.waxed().oxidized() : Blocks.CUT_COPPER.waxed().weathered()).defaultBlockState();
					} else if (roll < 0.22F) {
						block = Blocks.MOSS_BLOCK.defaultBlockState();
					} else if (roll < 0.42F) {
						block = (b.chance(0.5F) ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.COBBLED_DEEPSLATE).defaultBlockState();
					}
					// the south-east corner has sunk into the ground
					if (x >= 1 && z >= 1 && x + z >= 6) {
						y = -1;
						b.set(x, 0, z, Blocks.AIR);
					}
				}
				b.set(x, y, z, block);
				b.footing(x, y, z, fake ? Blocks.STRIPPED_OAK_LOG : Blocks.COBBLED_DEEPSLATE, 8);
				if (broken && !edge && block.is(Blocks.MOSS_BLOCK)) {
					b.set(x, y + 1, z, b.chance(0.6F) ? Blocks.SHORT_GRASS : Blocks.MOSS_CARPET);
				} else if (broken && !edge && b.chance(0.1F)) {
					b.set(x, y + 1, z, Blocks.MOSS_CARPET);
				}
			}
		}
	}

	/**
	 * The number plate by a spawn pod's hatch, on the north face where the pad looks at it. A
	 * spawn's pod is never a real one, yet its plate carries the number of the hunter who comes
	 * down beside it: faded on a broken pod; on a copy, on another wood, without the station's gold,
	 * the name not quite right. The block it hangs on is put back first, as a broken pod may have
	 * lost it.
	 */
	public static void plate(final Builder b, final Station kind) {
		boolean fake = kind == Station.COUNTERFEIT;
		if (b.get(1, 2, -1).isAir()) {
			b.set(1, 2, -1, fake ? Blocks.TERRACOTTA : Blocks.CUT_COPPER.waxed().oxidized());
		}
		b.sign(1, 2, -2, fake ? Blocks.SPRUCE_WALL_SIGN : Blocks.DARK_OAK_WALL_SIGN, Direction.NORTH,
			PodPlate.text(fake ? PodPlate.COPY_KEY : PodPlate.STATION_KEY, PodPlate.HUNTER,
				fake ? net.minecraft.world.item.DyeColor.ORANGE : net.minecraft.world.item.DyeColor.GRAY, false));
	}

	/** The drop pod: a 3x3 copper shell with a tapered nose, its hatch to the north. */
	private static void stationPod(final Builder b, final Station kind) {
		boolean broken = kind == Station.BROKEN;
		boolean fake = kind == Station.COUNTERFEIT;
		Block hull = fake ? Blocks.TERRACOTTA : broken ? Blocks.CUT_COPPER.waxed().oxidized() : Blocks.CUT_COPPER.waxed().weathered();
		Block worn = fake ? Blocks.DYED_TERRACOTTA.orange() : broken ? Blocks.CUT_COPPER.waxed().weathered() : Blocks.CUT_COPPER.waxed().exposed();
		Block vent = fake ? Blocks.SPRUCE_TRAPDOOR : broken ? Blocks.COPPER_GRATE.waxed().oxidized() : Blocks.COPPER_GRATE.waxed().weathered();
		Block nose = fake ? Blocks.DYED_TERRACOTTA.orange() : broken ? Blocks.CUT_COPPER_STAIRS.waxed().oxidized() : Blocks.CUT_COPPER_STAIRS.waxed().weathered();
		Block crown = fake ? Blocks.TERRACOTTA : broken ? Blocks.CHISELED_COPPER.waxed().oxidized() : Blocks.CHISELED_COPPER.waxed().weathered();
		for (int y = 1; y <= 3; y++) {
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					boolean shell = Math.abs(x) == 1 || Math.abs(z) == 1;
					boolean door = z == -1 && x == 0 && y <= 2;
					if (!shell || door) {
						continue;
					}
					if (broken && b.chance(0.25F)) {
						continue;
					}
					boolean side = (x == 0) != (z == 0);
					if (side && y == 2 && !fake) {
						b.set(x, y, z, vent);
					} else if (!side && !fake && y != 2) {
						// heavier plate at the foot and a riveted band at the shoulder
						b.set(x, y, z, y == 1 ? (broken ? Blocks.COPPER_BLOCK.waxed().oxidized() : Blocks.COPPER_BLOCK.waxed().weathered()) : crown);
					} else {
						// scorch and worn paint in streaks down the hull
						b.set(x, y, z, b.chance(0.3F) ? worn : hull);
					}
				}
			}
		}
		// landing feet braced out at the four corners (two have broken off a broken pod)
		for (int x = -2; x <= 2; x += 4) {
			for (int z = -2; z <= 2; z += 4) {
				if (broken && x + z != 0) {
					continue;
				}
				b.stairs(x, 1, z, fake ? Blocks.OAK_STAIRS : nose, x > 0 ? Direction.WEST : Direction.EAST, false);
			}
		}
		if (fake) {
			// painted-on vents, nailed to the outside
			b.set(2, 2, 0, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST).setValue(BlockStateProperties.OPEN, true));
			b.set(-2, 2, 0, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST).setValue(BlockStateProperties.OPEN, true));
		}

		// the nose: stairs sloping up to a crown, and the beacon rod on top
		if (broken) {
			// it came off: one stair still clings on, the rest lies on the pad
			b.stairs(-1, 4, 0, nose, Direction.EAST, false);
			b.set(2, 1, 1, Blocks.COPPER_BLOCK.waxed().oxidized());
			b.stairs(2, 1, 0, nose, Direction.WEST, false);
			b.stairs(1, 1, 2, nose, Direction.SOUTH, true);
			b.set(-2, 1, 1, Blocks.LIGHTNING_ROD.waxed().oxidized().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
			b.set(0, 1, 0, Blocks.COBWEB);
			b.set(0, 3, 0, Blocks.COBWEB);
			// the torn hatch lies in front of the pod
			b.set(0, 1, -2, Blocks.COPPER_TRAPDOOR.waxed().oxidized());
			// ivy up the back of the shell
			for (int y = 1; y <= 3; y++) {
				if (!b.get(0, y, 1).isAir() && b.chance(0.8F)) {
					b.set(0, y, 2, Blocks.VINE.defaultBlockState().setValue(BlockStateProperties.NORTH, true));
				}
			}
			return;
		}
		if (fake) {
			b.fill(-1, 4, -1, 1, 4, 1, Blocks.TERRACOTTA);
			b.set(0, 4, 0, nose);
			b.slab(-1, 5, 0, Blocks.SPRUCE_SLAB, false);
			b.slab(1, 5, 0, Blocks.SPRUCE_SLAB, false);
			b.set(0, 5, 0, Blocks.OAK_FENCE);
			b.set(0, 6, 0, Blocks.OAK_FENCE);
		} else {
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					if (x == 0 && z == 0) {
						b.set(0, 4, 0, crown);
					} else if (x == 0 || z == 0) {
						Direction in = x == 0 ? (z < 0 ? Direction.SOUTH : Direction.NORTH) : (x < 0 ? Direction.EAST : Direction.WEST);
						b.stairs(x, 4, z, nose, in, false);
					} else {
						b.slab(x, 4, z, fake ? Blocks.SPRUCE_SLAB : Blocks.CUT_COPPER_SLAB.waxed().weathered(), false);
					}
				}
			}
			b.set(0, 5, 0, vent);
			b.set(0, 6, 0, Blocks.LIGHTNING_ROD.waxed().weathered());
		}
		// the hatch, thrown open; a jump seat and its harness chain inside
		b.door(0, 1, -1, fake ? Blocks.SPRUCE_DOOR : Blocks.COPPER_DOOR.waxed().weathered(), Direction.NORTH, true);
		b.stairs(0, 1, 0, fake ? Blocks.OAK_STAIRS : Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false);
		b.axis(0, 3, 0, fake ? Blocks.IRON_CHAIN : Blocks.COPPER_CHAIN.waxed().weathered(), Direction.Axis.Y);
	}

	/** The signal mast in the south-east corner, with its yardarm and lanterns. */
	private static void stationMast(final Builder b, final Station kind) {
		switch (kind) {
			case INTACT -> {
				b.set(3, 1, 3, Blocks.DEEPSLATE_TILE_WALL);
				for (int y = 2; y <= 7; y++) {
					b.set(3, y, 3, Blocks.IRON_BARS);
				}
				b.set(2, 6, 3, Blocks.IRON_BARS);
				b.set(3, 6, 2, Blocks.IRON_BARS);
				b.hanging(2, 5, 3, Blocks.SOUL_LANTERN);
				b.hanging(3, 5, 2, Blocks.SOUL_LANTERN);
				b.set(3, 8, 3, Blocks.LIGHTNING_ROD.waxed().weathered());
			}
			case BROKEN -> {
				// snapped two blocks up (its corner of the pad has sunk); the rest lies across
				// the pad, the lantern beside it
				b.set(3, 0, 3, Blocks.COBBLED_DEEPSLATE_WALL);
				b.set(3, 1, 3, Blocks.IRON_BARS);
				for (int z = 2; z >= 0; z--) {
					b.set(3, 1, z, Blocks.LIGHTNING_ROD.waxed().oxidized().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
				}
				b.set(2, 1, 3, Blocks.SOUL_LANTERN);
			}
			case COUNTERFEIT -> {
				for (int y = 1; y <= 5; y++) {
					b.set(3, y, 3, Blocks.OAK_FENCE);
				}
				b.set(2, 5, 3, Blocks.OAK_FENCE);
				b.hanging(2, 4, 3, Blocks.LANTERN);
				b.set(3, 6, 3, Blocks.LANTERN);
			}
		}
	}

	/** The bell frame on the west side: the ore bell hangs in a real station; elsewhere, not. */
	private static void stationBell(final Builder b, final Station kind) {
		boolean fake = kind == Station.COUNTERFEIT;
		Block post = fake ? Blocks.SPRUCE_FENCE : Blocks.POLISHED_DEEPSLATE_WALL;
		Block beam = fake ? Blocks.SPRUCE_SLAB : Blocks.POLISHED_DEEPSLATE_SLAB;
		for (int y = 1; y <= 3; y++) {
			b.set(-3, y, -4, post);
			if (kind != Station.BROKEN || y < 3) {
				b.set(-3, y, -2, post);
			}
		}
		b.slab(-3, 4, -4, beam, false);
		b.slab(-3, 4, -3, beam, false);
		switch (kind) {
			case INTACT -> {
				b.slab(-3, 4, -2, beam, false);
				b.axis(-3, 3, -3, Blocks.IRON_CHAIN, Direction.Axis.Y);
				b.axis(-3, 2, -3, Blocks.IRON_CHAIN, Direction.Axis.Y);
				b.set(-3, 1, -3, MistinnBlocks.ORE_BELL);
				// burnt-out candles for the hunters who rang it
				b.candles(-4, 1, -3, Blocks.CANDLE, 2, false);
			}
			case BROKEN -> {
				// the bell has been cut down; its chain ends in the air, the beam's end on the pad
				b.axis(-3, 3, -3, Blocks.IRON_CHAIN, Direction.Axis.Y);
				b.slab(-2, 1, -3, beam, false);
				b.candles(-4, 1, -3, Blocks.CANDLE, 1, false);
			}
			case COUNTERFEIT -> {
				// a village bell where the golden one should be: it rings, but it will not call you back
				b.slab(-3, 4, -2, beam, false);
				b.set(-3, 3, -3, Blocks.BELL.defaultBlockState()
					.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST)
					.setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachType.CEILING));
			}
		}
	}

	private static void stationRadio(final Builder b, final Station kind) {
		switch (kind) {
			case INTACT -> {
				// the radio, burned out, facing the hunter's spot on the pad, its aerial behind it
				b.set(RADIO.getX(), RADIO.getY(), RADIO.getZ(), MistinnBlocks.RADIO.defaultBlockState().setValue(RadioBlock.FACING, Direction.WEST));
				b.set(3, 1, -3, Blocks.DEEPSLATE_TILE_WALL);
				b.set(3, 2, -3, Blocks.LIGHTNING_ROD.waxed().exposed());
			}
			case BROKEN -> {
				// only the aerial's stub is left, the rod knocked flat
				b.set(3, 1, -3, Blocks.COBBLED_DEEPSLATE_WALL);
				b.set(2, 1, -3, Blocks.LIGHTNING_ROD.waxed().oxidized().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
			}
			case COUNTERFEIT -> {
				// a box that only hums
				b.set(RADIO.getX(), RADIO.getY(), RADIO.getZ(), Blocks.NOTE_BLOCK);
				b.set(3, 1, -3, Blocks.OAK_FENCE);
				b.set(3, 2, -3, Blocks.OAK_FENCE);
			}
		}
	}

	private static void stationSupplies(final Builder b, final Station kind) {
		b.container(-3, 1, 3, Blocks.BARREL, Direction.UP, kind == Station.INTACT ? "chests/drop_station" : "chests/spawn_station");
		switch (kind) {
			case INTACT -> {
				// a crate under a tarp, and a coil of chain
				b.axis(-2, 1, 3, Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X);
				b.set(-2, 2, 3, Blocks.CARPET.brown());
				b.axis(-3, 1, 2, Blocks.IRON_CHAIN, Direction.Axis.X);
			}
			case BROKEN -> {
				// someone waited here for a pod that never came
				b.set(-2, 1, 3, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, 6));
				b.set(-3, 2, 3, Blocks.COBWEB);
			}
			case COUNTERFEIT -> {
				b.set(-2, 1, 3, Blocks.HAY_BLOCK);
				b.set(-3, 1, 2, Blocks.CRAFTING_TABLE);
			}
		}
	}

	/** The way out: a trodden path leading north from the pad, with a lantern post on it. */
	private static void stationTrail(final Builder b) {
		for (int z = -5; z >= -12; z--) {
			int x = (int) Math.round(Math.sin(z * 0.6) * 1.2);
			b.cover(x, z, b.chance(0.6F) ? Blocks.DIRT_PATH : Blocks.COARSE_DIRT, 3);
			if (b.chance(0.4F)) {
				b.cover(x + (b.chance(0.5F) ? 1 : -1), z, Blocks.COARSE_DIRT, 3);
			}
		}
		int y = b.onGround(2, -9, Blocks.DEEPSLATE_TILE_WALL.defaultBlockState(), 3);
		if (y != Integer.MIN_VALUE) {
			b.set(2, y + 1, -9, Blocks.DEEPSLATE_TILE_WALL);
			b.set(2, y + 2, -9, Blocks.COPPER_LANTERN.waxed().weathered());
		}
		// a shed panel from some earlier pod, half in the dirt
		b.onGround(-5, -7, Blocks.CUT_COPPER_SLAB.waxed().exposed().defaultBlockState(), 3);
	}

	/** Whoever built the fake camped beside it: a dead fire, a log to sit on, a bedroll. */
	private static void counterfeitCamp(final Builder b) {
		b.onGround(6, -1, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false), 2);
		b.onGround(6, 1, Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z), 2);
		b.onGround(5, -6, Blocks.CARPET.lightGray().defaultBlockState(), 2);
		b.onGround(6, -5, Blocks.CARPET.lightGray().defaultBlockState(), 2);
		b.onGround(-6, 2, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST), 2);
	}
}
