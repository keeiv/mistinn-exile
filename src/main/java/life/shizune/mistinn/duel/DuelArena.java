package life.shizune.mistinn.duel;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.world.BellTower;
import life.shizune.mistinn.world.Builder;
import life.shizune.mistinn.world.Land;
import life.shizune.mistinn.world.SaltWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * The places head-on fights are fought in, each built in the duel ground at its fight's origin and built again,
 * whole, before every fight: whatever the last one broke, lit or left is gone. A place keeps what its great one
 * needs of its room in the story (the lamp room its four lamp stands and the dead lamp in the middle), so the
 * fight is the fight a hunter will meet there.
 */
public final class DuelArena {
	/** How far the lamp room's floor reaches from its middle, as the story's does. */
	public static final double LAMP_ROOM_REACH = 7.4;
	/** The sea, below the lamp room's floor. */
	private static final int SEA = -38;
	/** The great lamp's bulb, above the floor's middle. */
	private static final BlockPos BULB = new BlockPos(0, 3, 0);

	/** How far past where a fight goes its place is built. */
	private static final int ROUND = 4;

	private DuelArena() {
	}

	/** Builds the fight's place as new. */
	public static void build(final ServerLevel level, final Duel duel) {
		RandomSource random = RandomSource.create(0x4455454CL + duel.ordinal());
		if (duel == Duel.WHITE_DRAGON) {
			Land.bring(level, duel.origin, life.shizune.mistinn.dragon.DragonPlace.SHORE);
		} else if (duel.stage != null) {
			// a keeper's room stands on a chunk or two, and is up sooner without
			Land.bring(level, duel.origin, (int) duel.reach() + ROUND);
		}
		switch (duel) {
			case SNUFFER -> lampRoom(new Builder(level, duel.origin, random));
			case SUNKEN_BELL -> belfry(new Builder(level, duel.origin.below(BellTower.DECK), random));
			case RUST_WHEEL -> saltYard(new Builder(level, duel.origin, random));
			case RUST_APOSTLE -> innerFloor(new Builder(level, duel.origin, random));
			case WHITE_DRAGON -> life.shizune.mistinn.dragon.DragonPlace.build(level, duel.origin);
			default -> BeastArena.build(level, java.util.Objects.requireNonNull(duel.stage, duel.id));
		}
	}

	/** What hangs in a place's air, tick by tick: behind closed eyes, slow motes of light rising past the floor. */
	public static void air(final ServerLevel level, final Duel duel, final long now) {
		if (duel.stage != null) {
			BeastArena.air(level, duel.stage, now);
		}
		if (duel == Duel.RUST_APOSTLE && now % 3L == 0L) {
			level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, duel.origin.getX() + 0.5, duel.origin.getY() + 3.0,
				duel.origin.getZ() + 0.5, 2, 9.0, 3.5, 9.0, 0.004);
		}
	}

	/** What a great beast's opening does to its ground on this tick of it: a pillar broken, a furrow opened, a crater. */
	public static void scar(final ServerLevel level, final Duel duel, final long tick) {
		if (duel.stage != null) {
			BeastSet.of(duel.stage).scar(level, duel.stage, tick);
		}
	}

	/** The place changes as its opening turns: the great lamp dies, the hatch falls shut, the grate comes down. */
	public static void turn(final ServerLevel level, final Duel duel) {
		switch (duel) {
			case SNUFFER -> {
				BlockPos bulb = duel.origin.offset(BULB);
				BlockState state = level.getBlockState(bulb);
				if (state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT)) {
					level.setBlockAndUpdate(bulb, state.setValue(BlockStateProperties.LIT, false));
				}
			}
			case SUNKEN_BELL -> {
				for (int z = -1; z <= 1; z++) {
					BlockPos leaf = duel.origin.offset(HATCH_X, 0, z);
					BlockState state = level.getBlockState(leaf);
					if (state.hasProperty(TrapDoorBlock.OPEN) && state.getValue(TrapDoorBlock.OPEN)) {
						level.setBlockAndUpdate(leaf, state.setValue(TrapDoorBlock.OPEN, false));
					}
				}
			}
			case RUST_WHEEL -> {
				BlockState bars = Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true);
				for (int x = -SaltWorks.GATE; x <= SaltWorks.GATE; x++) {
					for (int y = 1; y <= GRATE; y++) {
						level.setBlockAndUpdate(duel.origin.offset(x, y, SaltWorks.YARD + 1), bars);
					}
				}
			}
			case RUST_APOSTLE -> {
				for (int[] chain : CHAINS) {
					level.setBlockAndUpdate(duel.origin.offset(chain[0], CHAIN_END - 1, chain[1]),
						Blocks.SOUL_LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
				}
			}
			case WHITE_DRAGON -> {
			}
			default -> {
				// a great beast's place is left as its coming leaves it, every scar of it
				BeastStage stage = java.util.Objects.requireNonNull(duel.stage, duel.id);
				BeastSet.of(stage).scarAll(level, stage);
			}
		}
	}

	/** How high the rail nobody sees stands: past anywhere two bugs and a run up it could carry a hunter. */
	private static final int RAIL = 26;

	/**
	 * A rail that cannot be seen round a place with an open edge, from {@code from} up, in the ring past {@code inner}
	 * blocks out: a skytow line carries a hunter eight blocks, further than any rail of iron is high. Only air is filled.
	 */
	private static void rail(final Builder b, final double inner, final int from) {
		int reach = (int) Math.ceil(inner + 1.0);
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				double r = Math.sqrt(x * x + z * z);
				if (r <= inner || r > inner + 1.1) {
					continue;
				}
				for (int y = from; y <= from + RAIL; y++) {
					if (b.get(x, y, z).isAir()) {
						b.set(x, y, z, Blocks.BARRIER);
					}
				}
			}
		}
	}

	// ── 裡面: the floor behind closed eyes ───────────────────────────

	/** How far the floor inside reaches, where the chains hang over its rim, and how low they come. */
	private static final int INNER = 11;
	private static final int[][] CHAINS = {{0, 10}, {7, 7}, {10, 0}, {7, -7}, {0, -10}, {-7, -7}, {-10, 0}, {-7, 7}};
	private static final int CHAIN_END = 6;

	/**
	 * Nowhere that stands in the world: a round floor of salt hanging in the dark, a ring of black stone set into
	 * it, a golden bell on a plinth at its north edge, and eight chains coming down out of nothing round its
	 * rim. The chains carry no light until both blades are out; then a lantern burns at the end of each. Nothing
	 * shows at the edge, but nobody is pushed over it: a rail that cannot be seen stands round the rim.
	 */
	private static void innerFloor(final Builder b) {
		b.clear(-INNER - 2, -2, -INNER - 2, INNER + 2, 24, INNER + 2);
		for (int x = -INNER; x <= INNER; x++) {
			for (int z = -INNER; z <= INNER; z++) {
				double r = Math.sqrt(x * x + z * z);
				if (r > INNER + 0.5) {
					continue;
				}
				boolean ring = Math.abs(r - 7.0) < 0.5 || r > INNER - 0.5;
				b.set(x, 0, z, ring ? Blocks.POLISHED_BLACKSTONE : life.shizune.mistinn.registry.MistinnBlocks.SALT_CRUST);
				if (r <= INNER - 1.5) {
					b.set(x, -1, z, Blocks.CALCITE);
				}
			}
		}
		b.set(0, 1, -9, Blocks.POLISHED_BLACKSTONE);
		b.set(0, 2, -9, Blocks.POLISHED_BLACKSTONE);
		b.set(0, 3, -9, b.bell());
		for (int[] chain : CHAINS) {
			for (int y = CHAIN_END; y <= 22; y++) {
				b.set(chain[0], y, chain[1], Blocks.IRON_CHAIN);
			}
		}
		rail(b, INNER - 0.5, 1);
		b.settle();
	}

	// ── 鹽場: the dead salt works' yard ──────────────────────────────

	/** How high the grate in the gate stands. */
	private static final int GRATE = 3;

	/**
	 * The story's salt works as they stand, without the dead: the round yard inside its wall, the four pillars a
	 * rolling wheel is made to run into, the gate to the south standing open. A grate comes down in the gate as the
	 * wheel wakes, and the yard is shut for the fight. Lanterns hang on the gate posts and on two pillars.
	 */
	private static void saltYard(final Builder b) {
		SaltWorks.shell(b);
		for (int x = -SaltWorks.GATE; x <= SaltWorks.GATE; x++) {
			for (int y = 1; y <= GRATE; y++) {
				b.set(x, y, SaltWorks.YARD + 1, Blocks.AIR);
			}
		}
		b.set(-SaltWorks.GATE - 1, 5, SaltWorks.YARD + 1, Blocks.LANTERN);
		b.set(SaltWorks.GATE + 1, 5, SaltWorks.YARD + 1, Blocks.LANTERN);
		b.set(7, 5, -7, Blocks.LANTERN);
		b.set(-7, 5, 7, Blocks.LANTERN);
		// from the wall's own top: the gate below stays open until the grate comes down in it
		rail(b, SaltWorks.YARD + 0.5, GRATE + 1);
		b.settle();
	}

	// ── 鐘樓: the fog-bell station's belfry ─────────────────────────

	/** Where the stair's hatch lies in the belfry's deck, east of its middle. */
	private static final int HATCH_X = 3;

	/**
	 * The story's fog-bell station as it stands, without its stores or its dead: the round deck under the green roof,
	 * the great bell over the middle. The hatch the hunter came up by has its leaves standing open; they fall shut
	 * as the bell tolls, and the deck is whole for the fight.
	 */
	private static void belfry(final Builder b) {
		BellTower.shell(b);
		BlockState leaf = Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP)
			.setValue(TrapDoorBlock.FACING, Direction.EAST).setValue(TrapDoorBlock.OPEN, true);
		for (int z = -1; z <= 1; z++) {
			b.set(HATCH_X, BellTower.DECK, z, leaf);
		}
		// lanterns on two of the posts: the deck is seen by
		b.hanging(-5, BellTower.DECK + 6, 4, Blocks.LANTERN);
		b.hanging(5, BellTower.DECK + 6, -4, Blocks.LANTERN);
		rail(b, BellTower.DECK_RADIUS, BellTower.DECK);
		// the open air between the eaves and the rail is shut as well: the roof is out of the keeper's reach
		for (int x = -9; x <= 9; x++) {
			for (int z = -9; z <= 9; z++) {
				if (x * x + z * z <= BellTower.DECK_RADIUS * BellTower.DECK_RADIUS && b.get(x, BellTower.ROOF, z).isAir()) {
					b.set(x, BellTower.ROOF, z, Blocks.BARRIER);
				}
			}
		}
		b.settle();
	}

	// ── 燈室: the head of a lighthouse standing alone in the sea ─────

	/**
	 * The lamp room of the story's lighthouse on a tower of its own: the same round floor under the open sky, the same
	 * rail, the four lamp stands at its corners and the great lamp's housing in the middle, here still burning. The
	 * hatch the hunter came up by lies shut in the floor to the south.
	 */
	private static void lampRoom(final Builder b) {
		b.clear(-9, 1, -9, 9, 9, 9);
		// the rock it stands on, and the tower up from the water
		for (int x = -9; x <= 9; x++) {
			for (int z = -9; z <= 9; z++) {
				double r = Math.sqrt(x * x + z * z);
				double rough = 7.6 + ((x * 7 + z * 13 & 7) - 3.5) * 0.25;
				if (r <= rough) {
					int top = SEA + (r < 5.5 ? 2 : r < 6.8 ? 1 : 0) + ((x * 5 + z * 3 & 3) == 0 ? 1 : 0);
					for (int y = SEA - 9; y <= top; y++) {
						b.set(x, y, z, y >= SEA && b.chance(0.3F) ? Blocks.MOSSY_COBBLESTONE : b.chance(0.4F) ? Blocks.TUFF : Blocks.STONE);
					}
				}
				for (int y = SEA + 1; y <= -3; y++) {
					double wall = 5.4 - 0.9 * (y - SEA) / (double) -SEA;
					if (r <= wall && r > wall - 1.2) {
						float roll = b.random().nextFloat();
						b.set(x, y, z, roll < 0.12F ? Blocks.CRACKED_STONE_BRICKS : roll < 0.2F && y < SEA + 8 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS);
					}
				}
				// corbels flaring out under the gallery
				Direction in = Math.abs(x) >= Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
				if (r <= 4.6) {
					b.set(x, -2, z, Blocks.STONE_BRICKS);
				} else if (r <= 5.6) {
					b.stairs(x, -2, z, Blocks.STONE_BRICK_STAIRS, in, true);
				}
				if (r <= 5.6) {
					b.set(x, -1, z, Blocks.STONE_BRICKS);
				} else if (r <= 6.6) {
					b.stairs(x, -1, z, Blocks.STONE_BRICK_STAIRS, in, true);
				}
			}
		}
		// the floor: soot round the lamp, salt crust at the rail
		for (int x = -7; x <= 7; x++) {
			for (int z = -7; z <= 7; z++) {
				double r = Math.sqrt(x * x + z * z);
				if (r > LAMP_ROOM_REACH) {
					continue;
				}
				Block floor;
				float roll = b.random().nextFloat();
				if (r <= 2.4) {
					floor = roll < 0.4F ? Blocks.DEEPSLATE_TILES : roll < 0.6F ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.POLISHED_DEEPSLATE;
				} else if (r <= 4.2 && roll < 0.3F) {
					floor = roll < 0.12F ? Blocks.SMOOTH_BASALT : Blocks.TUFF_BRICKS;
				} else if (r > 6.0 && roll < 0.25F) {
					floor = Blocks.CALCITE;
				} else {
					floor = roll < 0.15F ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS;
				}
				b.set(x, 0, z, floor);
				if (r > 6.4) {
					b.set(x, 1, z, Blocks.IRON_BARS);
				}
			}
		}
		// the hatch, shut behind the hunter
		BlockState hatch = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP).setValue(TrapDoorBlock.FACING, Direction.NORTH);
		b.set(0, 0, 5, hatch);
		b.set(-1, 0, 5, hatch);
		b.set(0, -1, 5, Blocks.STONE_BRICKS);
		b.set(-1, -1, 5, Blocks.STONE_BRICKS);
		// rail posts at the eight points, with candle stubs burning
		for (int i = 0; i < 8; i++) {
			double a = i * Math.PI / 4.0;
			int x = (int) Math.round(Math.cos(a) * 6.9);
			int z = (int) Math.round(Math.sin(a) * 6.9);
			b.set(x, 1, z, Blocks.STONE_BRICK_WALL);
			if (i % 2 == 0) {
				b.candles(x, 2, z, Blocks.CANDLE, 1 + i % 3, true);
			}
		}
		for (int[] corner : new int[][] {{4, 4}, {-4, 4}, {4, -4}, {-4, -4}}) {
			b.set(corner[0], 1, corner[1], MistinnBlocks.LAMP_STAND);
		}
		// the great lamp in its housing, glass cracked out of it, still burning
		b.set(0, 1, 0, Blocks.COPPER_BLOCK.waxed().oxidized());
		b.set(0, 2, 0, Blocks.COPPER_GRATE.waxed().oxidized());
		b.set(BULB.getX(), BULB.getY(), BULB.getZ(), Blocks.COPPER_BULB.waxed().unaffected().defaultBlockState().setValue(BlockStateProperties.LIT, true));
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				if (x == 0 && z == 0) {
					continue;
				}
				boolean corner = x != 0 && z != 0;
				for (int y = 1; y <= 3; y++) {
					if (corner) {
						b.set(x, y, z, y == 2 ? Blocks.COPPER_BARS.waxed().weathered().defaultBlockState() : Blocks.CUT_COPPER.waxed().weathered().defaultBlockState());
					} else if (y == 1) {
						b.set(x, y, z, Blocks.COPPER_GRATE.waxed().weathered());
					} else if ((x * 3 + z * 5 + y & 3) != 0) {
						b.set(x, y, z, Blocks.GLASS_PANE);
					}
				}
				Direction in = Math.abs(x) >= Math.abs(z) && x != 0 ? (x > 0 ? Direction.WEST : Direction.EAST) : (z > 0 ? Direction.NORTH : Direction.SOUTH);
				if (corner) {
					b.slab(x, 4, z, Blocks.CUT_COPPER_SLAB.waxed().oxidized(), false);
				} else {
					b.stairs(x, 4, z, Blocks.CUT_COPPER_STAIRS.waxed().oxidized(), in, false);
				}
			}
		}
		b.set(0, 4, 0, Blocks.COPPER_BLOCK.waxed().oxidized());
		b.set(0, 5, 0, Blocks.LIGHTNING_ROD.waxed().oxidized());
		// spare oil jars and a coil of chain at the rail, out of the way
		b.set(5, 1, -2, Blocks.DECORATED_POT);
		b.set(5, 1, -3, Blocks.DECORATED_POT);
		b.axis(-6, 1, 1, Blocks.IRON_CHAIN, Direction.Axis.Z);
		rail(b, LAMP_ROOM_REACH, 0);
		b.settle();
	}
}
