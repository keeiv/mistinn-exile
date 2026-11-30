package life.shizune.mistinn.expedition;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.terra.CrystalDrake;
import life.shizune.mistinn.terra.CrystalLizard;
import life.shizune.mistinn.terra.GateSentry;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;

/**
 * 航天中轉站: where the forebears meant to go up from. It stands on the flat top of a mountain above the clouds, ringed by
 * a low wall at the cliff's edge.
 *
 * <p>x east, z south. The party comes in at the south end, by the cargo rail's terminus and an overturned wagon. The rail
 * runs north on its deck along the west side, a little above the ground, to the control building in the middle; the
 * three landing pads lie down the east side (the first of them a way out, near, out in the open); the control building's
 * upper floor holds the control room and its safe; north-west of it stands the broken lift shaft, its stairs climbing
 * inside to its roof (the other way out, far and high); and at the north end the lattice spire, the station's antenna,
 * with the drakes circling it. No route has a door.
 */
public final class StationGround implements Layout {
	/** The top of the mountain: the ground a hunter walks on is the block above. */
	public static final int PLAIN = 80;
	/** How far the top reaches east and west, and north and south, from the middle. */
	public static final int RX = 72;
	public static final int RZ = 118;
	/** How deep the mountain goes under the top at its middle, and at its edge. */
	private static final int DEEP = 26;
	private static final int SHALLOW = 8;

	/** The rail's deck: its walking height, and its west and east edges. */
	public static final int DECK = 87;
	private static final int RAIL_W = -31;
	private static final int RAIL_E = -29;
	/** The rail from the terminus north to where it turns east to the control building. */
	private static final int RAIL_SOUTH = 100;
	private static final int RAIL_NORTH = -18;

	/** The control building: its walls, and the walking heights of its two floors. */
	private static final int CB_W = -12;
	private static final int CB_E = 12;
	private static final int CB_N = -32;
	private static final int CB_S = -6;
	private static final int UPPER = 87;

	/** The lift shaft: its outer walls, and the walking heights of its floors, seven apart from the ground to its roof. */
	private static final int SH_W = -46;
	private static final int SH_E = -36;
	private static final int SH_N = -76;
	private static final int SH_S = -66;
	private static final int FLOORS = 7;
	private static final int STEP = 7;
	/** The shaft's roof, a way out. */
	public static final int ROOF = PLAIN + 1 + FLOORS * STEP;

	/** The spire's foot. */
	public static final BlockPos SPIRE = new BlockPos(0, PLAIN + 1, -100);

	/** The landing pads' centres, on the pad's top; the first is a way out. */
	public static final List<BlockPos> PADS = List.of(new BlockPos(36, PLAIN + 2, 44), new BlockPos(48, PLAIN + 2, 0), new BlockPos(36, PLAIN + 2, -46));
	private static final int PAD = 8;

	/** The control room, upstairs in the control building; the safe in it. */
	public static final BlockPos CONTROL = new BlockPos(0, UPPER, -20);
	public static final BlockPos SAFE = new BlockPos(0, UPPER, -30);
	/** The way out on the first landing pad: near, and in the open. */
	public static final Exit PAD_EXIT = new Exit(PADS.getFirst(), 3.5);
	/** The way out on the shaft's roof: far, and high. */
	public static final Exit ROOF_EXIT = new Exit(new BlockPos((SH_W + SH_E) / 2, ROOF, (SH_N + SH_S) / 2), 3.0);
	/** Where a party comes in, by the terminus. */
	public static final List<BlockPos> STARTS = List.of(new BlockPos(-14, PLAIN + 1, 96), new BlockPos(-11, PLAIN + 1, 96),
		new BlockPos(-14, PLAIN + 1, 99), new BlockPos(-11, PLAIN + 1, 99));

	/** The crates: on the pads, two each, and the wagon at the terminus. */
	public static final List<BlockPos> CRATES = List.of(new BlockPos(32, PLAIN + 2, 40), new BlockPos(40, PLAIN + 2, 48),
		new BlockPos(44, PLAIN + 2, -4), new BlockPos(52, PLAIN + 2, 4), new BlockPos(32, PLAIN + 2, -50), new BlockPos(40, PLAIN + 2, -42),
		new BlockPos(10, PLAIN + 2, 100));
	/** The wagons stopped on the rail: their loads are searched like crates. */
	public static final List<BlockPos> WAGONS = List.of(new BlockPos(RAIL_E, DECK, 70), new BlockPos(RAIL_E, DECK, 30), new BlockPos(RAIL_E, DECK, -6));
	/** The lockers: downstairs in the control building, and one on every other floor of the shaft. */
	public static final List<BlockPos> LOCKERS = List.of(new BlockPos(-10, PLAIN + 1, -30), new BlockPos(10, PLAIN + 1, -30),
		new BlockPos(-10, PLAIN + 1, -8), new BlockPos(5, PLAIN + 1, -8),
		new BlockPos(SH_E - 1, PLAIN + 1 + 2 * STEP, SH_S - 1), new BlockPos(SH_E - 1, PLAIN + 1 + 4 * STEP, SH_S - 1),
		new BlockPos(SH_E - 1, PLAIN + 1 + 6 * STEP, SH_S - 1));

	/** What the crates and wagons hold, the lockers, and the control room's safe. */
	public static final ResourceKey<LootTable> CRATE = loot("station_crate");
	public static final ResourceKey<LootTable> LOCKER = loot("station_locker");
	public static final ResourceKey<LootTable> STRONGBOX = loot("station_safe");

	/** Where the lizards lie in wait. */
	public static final List<BlockPos> LIZARDS = List.of(
		new BlockPos(-18, PLAIN + 1, 74), new BlockPos(-15, PLAIN + 1, 77), new BlockPos(-20, PLAIN + 1, 79),
		new BlockPos(20, PLAIN + 1, 24), new BlockPos(24, PLAIN + 1, 20), new BlockPos(18, PLAIN + 1, 18),
		new BlockPos(-4, PLAIN + 1, 6), new BlockPos(4, PLAIN + 1, 6), new BlockPos(0, PLAIN + 1, 10),
		new BlockPos(-6, PLAIN + 1, -18), new BlockPos(6, PLAIN + 1, -18),
		new BlockPos(-30, DECK, 50), new BlockPos(-30, DECK, 10),
		new BlockPos(-40, PLAIN + 1 + STEP, -72), new BlockPos(-40, PLAIN + 1 + 3 * STEP, -72), new BlockPos(-40, PLAIN + 1 + 5 * STEP, -72),
		new BlockPos(-8, PLAIN + 1, -92), new BlockPos(8, PLAIN + 1, -92), new BlockPos(0, PLAIN + 1, -86));
	/** The second pad's keepers: elites. */
	public static final List<BlockPos> GUARDS = List.of(new BlockPos(46, PLAIN + 2, -2), new BlockPos(50, PLAIN + 2, 2));
	/** The gate sentries' posts, kneeling: two in the control room facing its stairs, one at the shaft's door. */
	public static final List<BlockPos> SENTRIES = List.of(new BlockPos(-4, UPPER, -24), new BlockPos(4, UPPER, -24),
		new BlockPos(-41, PLAIN + 1, SH_S + 3));
	public static final List<Float> SENTRY_YAWS = List.of(0.0F, 0.0F, 0.0F);
	/** The drakes keeping the spire. */
	public static final List<BlockPos> DRAKES = List.of(new BlockPos(-12, 118, -100), new BlockPos(12, 118, -100), new BlockPos(0, 124, -88));
	/** The pad's waves on which a sentry walks in with the lizards. */
	public static final List<Integer> SENTRY_WAVES = List.of(2, 4);

	private static final int FLAGS = Block.UPDATE_CLIENTS;
	private static final Block OX_CUT = Blocks.CUT_COPPER.waxed().oxidized();
	private static final Block OX_BLOCK = Blocks.COPPER_BLOCK.waxed().oxidized();
	private static final Block OX_GRATE = Blocks.COPPER_GRATE.waxed().oxidized();
	private static final Block WEATHERED = Blocks.COPPER_BLOCK.waxed().weathered();
	private static final Block ROD = Blocks.LIGHTNING_ROD.waxed().oxidized();

	private static ResourceKey<LootTable> loot(final String name) {
		return ResourceKey.create(Registries.LOOT_TABLE, life.shizune.mistinn.Mistinn.id("expedition/" + name));
	}

	@Override
	public BoundingBox bounds() {
		return new BoundingBox(-RX - 8, PLAIN - DEEP - 4, -RZ - 8, RX + 8, ROOF + 40, RZ + 8);
	}

	@Override
	public List<BlockPos> starts() {
		return STARTS;
	}

	@Override
	public List<Exit> exits() {
		return List.of(PAD_EXIT, ROOF_EXIT);
	}

	// ── stocking ─────────────────────────────────────────────────

	@Override
	public void stock(final ServerLevel level, final RandomSource random) {
		this.calm();
		for (BlockPos crate : CRATES) {
			Cache.stock(level, crate, CRATE, 6, 4, random);
		}
		for (BlockPos wagon : WAGONS) {
			Cache.stock(level, wagon, CRATE, 6, 4, random);
		}
		for (BlockPos locker : LOCKERS) {
			Cache.stock(level, locker, LOCKER, 4, 6, random);
		}
		Cache.stock(level, SAFE, STRONGBOX, 4, 4, random);
		for (BlockPos at : LIZARDS) {
			lizard(level, at, random);
		}
		for (BlockPos at : GUARDS) {
			Mob guard = lizard(level, at, random);
			if (guard != null) {
				EliteService.make(guard, EliteService.pick(guard, random, 2));
				guard.setHealth(guard.getMaxHealth());
			}
		}
		for (int i = 0; i < SENTRIES.size(); i++) {
			GateSentry sentry = MistinnEntities.GATE_SENTRY.create(level, EntitySpawnReason.STRUCTURE);
			if (sentry != null) {
				BlockPos at = SENTRIES.get(i);
				sentry.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, SENTRY_YAWS.get(i), 0.0F);
				Expedition.harden(sentry);
				sentry.post(at, SENTRY_YAWS.get(i));
				level.addFreshEntity(sentry);
			}
		}
		for (BlockPos at : DRAKES) {
			CrystalDrake drake = MistinnEntities.CRYSTAL_DRAKE.create(level, EntitySpawnReason.STRUCTURE);
			if (drake != null) {
				drake.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
				drake.home(at);
				Expedition.harden(drake);
				level.addFreshEntity(drake);
			}
		}
	}

	private static @Nullable Mob lizard(final ServerLevel level, final BlockPos at, final RandomSource random) {
		CrystalLizard lizard = MistinnEntities.CRYSTAL_LIZARD.create(level, EntitySpawnReason.STRUCTURE);
		if (lizard == null) {
			return null;
		}
		lizard.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
		Expedition.harden(lizard);
		level.addFreshEntity(lizard);
		return lizard;
	}

	/**
	 * A wave at a way out. On the pad: three lizards and one more for every wave before (seven at most) come up out of the
	 * ground about it, and on the second and fourth waves a gate sentry walks in with them. On the shaft's roof, where
	 * nothing can come up from below: the drakes, one more each wave (three at most).
	 */
	@Override
	public void wave(final ServerLevel level, final Exit exit, final int wave, final RandomSource random) {
		List<ServerPlayer> holding = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (exit.holds(player) && !player.isCreative() && !player.isSpectator()) {
				holding.add(player);
			}
		}
		if (exit.equals(PAD_EXIT)) {
			int lizards = Math.min(7, 3 + wave);
			for (int i = 0; i < lizards; i++) {
				CrystalLizard lizard = MistinnEntities.CRYSTAL_LIZARD.create(level, EntitySpawnReason.EVENT);
				if (lizard != null) {
					Expedition.harden(lizard);
				}
				BlockPos at = lizard == null ? null : ground(level, exit, random, lizard);
				if (at != null) {
					rise(level, lizard, holding);
					level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SMOOTH_STONE.defaultBlockState()),
						at.getX() + 0.5, at.getY() + 0.3, at.getZ() + 0.5, 18, 0.4, 0.3, 0.4, 0.15);
				}
			}
			if (SENTRY_WAVES.contains(wave)) {
				GateSentry sentry = MistinnEntities.GATE_SENTRY.create(level, EntitySpawnReason.EVENT);
				if (sentry != null) {
					Expedition.harden(sentry);
					if (ground(level, exit, random, sentry) != null) {
						rise(level, sentry, holding);
					}
				}
			}
		} else {
			int drakes = Math.min(3, 1 + wave / 2);
			BlockPos c = exit.centre();
			for (int i = 0; i < drakes; i++) {
				CrystalDrake drake = MistinnEntities.CRYSTAL_DRAKE.create(level, EntitySpawnReason.EVENT);
				if (drake != null) {
					double angle = random.nextDouble() * Math.PI * 2.0;
					drake.snapTo(c.getX() + 0.5 + Math.cos(angle) * 14.0, c.getY() + 6.0, c.getZ() + 0.5 + Math.sin(angle) * 14.0, 0.0F, 0.0F);
					drake.home(c);
					rise(level, drake, holding);
				}
			}
		}
		level.playSound(null, exit.centre(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2.5F, 0.6F + 0.1F * Math.min(wave, 5));
	}

	private static void rise(final ServerLevel level, final Mob mob, final List<ServerPlayer> holding) {
		Expedition.harden(mob);
		ServerPlayer nearest = null;
		for (ServerPlayer player : holding) {
			if (nearest == null || player.distanceToSqr(mob) < nearest.distanceToSqr(mob)) {
				nearest = player;
			}
		}
		if (nearest != null) {
			mob.setTarget(nearest);
		}
		level.addFreshEntity(mob);
	}

	/** Somewhere for a walker to come up, seven to thirteen blocks from a way out, from where it can walk to it; it is set there. */
	private static @Nullable BlockPos ground(final ServerLevel level, final Exit exit, final RandomSource random, final Mob mob) {
		BlockPos c = exit.centre();
		for (int tries = 0; tries < 48; tries++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double reach = 7.0 + random.nextDouble() * 6.0;
			int x = c.getX() + (int) Math.round(Math.cos(angle) * reach);
			int z = c.getZ() + (int) Math.round(Math.sin(angle) * reach);
			for (int y = c.getY(); y >= c.getY() - 6; y--) {
				BlockPos at = new BlockPos(x, y, z);
				if (clear(level, at) && clear(level, at.above()) && level.getFluidState(at).isEmpty() && !clear(level, at.below())) {
					mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
					mob.setOnGround(true);
					net.minecraft.world.level.pathfinder.Path path = mob.getNavigation().createPath(exit.centre(), 1);
					if (path != null && path.canReach()) {
						return at;
					}
					break;
				}
			}
		}
		return null;
	}

	private static boolean clear(final ServerLevel level, final BlockPos at) {
		return level.getBlockState(at).getCollisionShape(level, at).isEmpty();
	}

	// ── building ─────────────────────────────────────────────────

	@Override
	public List<Consumer<ServerLevel>> plan() {
		List<Consumer<ServerLevel>> plan = new ArrayList<>();
		for (int z = -RZ - 2; z <= RZ + 2; z += 3) {
			int from = z;
			plan.add(level -> mountain(level, from, Math.min(from + 2, RZ + 2)));
		}
		plan.add(StationGround::paths);
		plan.add(StationGround::terminus);
		for (int z = RAIL_SOUTH; z >= RAIL_NORTH; z -= 20) {
			int from = z;
			plan.add(level -> rail(level, Math.max(from - 19, RAIL_NORTH), from));
		}
		plan.add(StationGround::railBridge);
		for (BlockPos pad : PADS) {
			plan.add(level -> pad(level, pad));
		}
		plan.add(StationGround::building);
		plan.add(StationGround::control);
		for (int floor = 0; floor <= FLOORS; floor++) {
			int f = floor;
			plan.add(level -> shaftFloor(level, f));
		}
		for (int floor = 0; floor < FLOORS; floor++) {
			int f = floor;
			plan.add(level -> shaftFlight(level, f));
		}
		plan.add(StationGround::shaftTop);
		plan.add(StationGround::spire);
		plan.add(StationGround::wrecks);
		plan.add(StationGround::containers);
		plan.add(StationGround::lights);
		return plan;
	}

	// ── the measures ─────────────────────────────────────────────

	/** How far out from the middle a column is, 0 at the middle and 1 at the top's edge. */
	public static double reach(final int x, final int z) {
		double nx = x / (double) RX;
		double nz = z / (double) RZ;
		return Math.sqrt(nx * nx + nz * nz);
	}

	/** Whether a column is on the mountain's top, the rim wall included. */
	public static boolean onTop(final int x, final int z) {
		return reach(x, z) <= 1.0;
	}

	/** Whether a column carries the rim wall: the outermost band of the top. */
	public static boolean rim(final int x, final int z) {
		if (!onTop(x, z)) {
			return false;
		}
		for (Direction way : Direction.Plane.HORIZONTAL) {
			if (!onTop(x + way.getStepX(), z + way.getStepZ())) {
				return true;
			}
		}
		return false;
	}

	private static double noise(final int x, final int y, final int z) {
		long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L;
		h ^= h >>> 13;
		h *= 0x5bd1e995L;
		h ^= h >>> 15;
		return (h & 0xFFFFL) / 65536.0;
	}

	private static void put(final ServerLevel level, final int x, final int y, final int z, final BlockState state) {
		level.setBlock(new BlockPos(x, y, z), state, FLAGS);
	}

	private static void put(final ServerLevel level, final int x, final int y, final int z, final Block block) {
		put(level, x, y, z, block.defaultBlockState());
	}

	private static void fill(final ServerLevel level, final int x0, final int y0, final int z0, final int x1, final int y1, final int z1, final Block block) {
		for (int x = x0; x <= x1; x++) {
			for (int y = y0; y <= y1; y++) {
				for (int z = z0; z <= z1; z++) {
					put(level, x, y, z, block);
				}
			}
		}
	}

	private static void air(final ServerLevel level, final int x0, final int y0, final int z0, final int x1, final int y1, final int z1) {
		fill(level, x0, y0, z0, x1, y1, z1, Blocks.AIR);
	}

	// ── the mountain ─────────────────────────────────────────────

	/**
	 * The mountain's top for a few rows: its rock, thinner towards the edge, worn tarmac on top, and the rim wall round the
	 * edge (two blocks high, never broken: what falls off this mountain falls through the clouds).
	 */
	private static void mountain(final ServerLevel level, final int z0, final int z1) {
		for (int z = z0; z <= z1; z++) {
			for (int x = -RX - 1; x <= RX + 1; x++) {
				if (!onTop(x, z)) {
					continue;
				}
				double r = reach(x, z);
				int depth = (int) Math.round(SHALLOW + (DEEP - SHALLOW) * (1.0 - r * r));
				for (int y = PLAIN - depth; y < PLAIN; y++) {
					double n = noise(x, y, z);
					put(level, x, y, z, y < PLAIN - depth + 3 ? Blocks.TUFF : n < 0.25 ? Blocks.DEEPSLATE : Blocks.STONE);
				}
				double n = noise(x, 7, z);
				put(level, x, PLAIN, z, n < 0.7 ? Blocks.SMOOTH_STONE : n < 0.85 ? Blocks.POLISHED_ANDESITE : n < 0.95 ? Blocks.GRAVEL : Blocks.COARSE_DIRT);
				air(level, x, PLAIN + 1, z, x, PLAIN + 6, z);
				if (rim(x, z)) {
					put(level, x, PLAIN + 1, z, Blocks.POLISHED_DEEPSLATE);
					put(level, x, PLAIN + 2, z, noise(x, 9, z) < 0.3 ? Blocks.POLISHED_DEEPSLATE_WALL : Blocks.POLISHED_DEEPSLATE);
				}
			}
		}
	}

	/** The paved ways between the places, polished andesite with copper edging. */
	private static void paths(final ServerLevel level) {
		// the spine, south to north through the middle
		for (int z = -96; z <= 100; z++) {
			for (int x = -2; x <= 2; x++) {
				put(level, x, PLAIN, z, Math.abs(x) == 2 ? OX_CUT : Blocks.POLISHED_ANDESITE);
			}
		}
		// across to the pads
		for (BlockPos pad : PADS) {
			for (int x = 3; x < pad.getX() - PAD; x++) {
				for (int dz = -1; dz <= 1; dz++) {
					put(level, x, PLAIN, pad.getZ() + dz, Blocks.POLISHED_ANDESITE);
				}
			}
		}
	}

	/** The terminus: the rail's buffers, the overturned wagon lying in the dust, and a signal post. */
	private static void terminus(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		// the buffer stop
		fill(level, RAIL_W, PLAIN + 1, RAIL_SOUTH + 1, RAIL_E, PLAIN + 2, RAIL_SOUTH + 1, OX_BLOCK);
		// the wagon on its side: a long copper box, open at one end where its load spilled
		fill(level, 6, PLAIN + 1, 98, 14, PLAIN + 3, 102, WEATHERED);
		air(level, 7, PLAIN + 2, 99, 13, PLAIN + 3, 101);
		air(level, 9, PLAIN + 2, 102, 11, PLAIN + 3, 102);
		for (int x = 6; x <= 14; x += 4) {
			put(level, x, PLAIN + 4, 98, OX_GRATE);
		}
		// the signal post, its lamp long dark
		fill(level, -18, PLAIN + 1, 104, -18, PLAIN + 6, 104, Blocks.POLISHED_BLACKSTONE_WALL);
		put(level, -18, PLAIN + 7, 104, Blocks.REDSTONE_LAMP);
		// the stairs up onto the deck, facing south
		for (int i = 0; i < DECK - PLAIN - 1; i++) {
			for (int x = RAIL_W; x <= RAIL_E; x++) {
				b.stairs(x, PLAIN + 1 + i, RAIL_SOUTH - 1 - i, Blocks.POLISHED_ANDESITE_STAIRS, Direction.NORTH, false);
				fill(level, x, PLAIN + 1, RAIL_SOUTH - 1 - i, x, PLAIN + i, RAIL_SOUTH - 1 - i, Blocks.POLISHED_ANDESITE);
			}
		}
		b.settle();
	}

	/** The rail's deck between two rows: copper pillars every eighth row, the deck, its rails and its low railings. */
	private static void rail(final ServerLevel level, final int z0, final int z1) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		int top = RAIL_SOUTH - (DECK - PLAIN - 1);
		for (int z = z0; z <= Math.min(z1, top); z++) {
			if (Math.floorMod(z, 8) == 0) {
				fill(level, RAIL_W, PLAIN + 1, z, RAIL_W, DECK - 2, z, OX_BLOCK);
				fill(level, RAIL_E, PLAIN + 1, z, RAIL_E, DECK - 2, z, OX_BLOCK);
			}
			for (int x = RAIL_W; x <= RAIL_E; x++) {
				put(level, x, DECK - 1, z, x == RAIL_W + 1 ? Blocks.POLISHED_ANDESITE : MistinnBlocks.FACILITY_DECK);
			}
			b.set(RAIL_W + 1, DECK, z, Blocks.RAIL);
			put(level, RAIL_W - 1, DECK - 1, z, OX_CUT);
			put(level, RAIL_E + 1, DECK - 1, z, OX_CUT);
			put(level, RAIL_W - 1, DECK, z, Blocks.IRON_BARS);
			put(level, RAIL_E + 1, DECK, z, Blocks.IRON_BARS);
		}
		b.settle();
	}

	/** Where the rail turns east: a bridge from the deck's end to the control building's west door upstairs. */
	private static void railBridge(final ServerLevel level) {
		for (int x = RAIL_W - 1; x <= CB_W; x++) {
			for (int z = RAIL_NORTH - 1; z <= RAIL_NORTH + 1; z++) {
				put(level, x, DECK - 1, z, MistinnBlocks.FACILITY_DECK);
				air(level, x, DECK, z, x, DECK + 3, z);
			}
			if (x > RAIL_E + 1) {
				put(level, x, DECK, RAIL_NORTH - 2, Blocks.IRON_BARS);
				put(level, x, DECK, RAIL_NORTH + 2, Blocks.IRON_BARS);
				put(level, x, DECK - 1, RAIL_NORTH - 2, OX_CUT);
				put(level, x, DECK - 1, RAIL_NORTH + 2, OX_CUT);
			}
		}
		// the deck's north end
		for (int x = RAIL_W - 1; x <= RAIL_E + 1; x++) {
			put(level, x, DECK, RAIL_NORTH - 2, Blocks.IRON_BARS);
		}
	}

	/** A landing pad: raised a block, hazard stripes round it, scorched rings, a light at its heart. */
	private static void pad(final ServerLevel level, final BlockPos pad) {
		int cx = pad.getX();
		int cz = pad.getZ();
		for (int x = cx - PAD - 1; x <= cx + PAD + 1; x++) {
			for (int z = cz - PAD - 1; z <= cz + PAD + 1; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d > PAD + 0.5) {
					continue;
				}
				Block top = d > PAD - 0.8 ? MistinnBlocks.HAZARD_STRIPE : Math.abs(d - 4.5) < 0.6 ? Blocks.POLISHED_BLACKSTONE : MistinnBlocks.FACILITY_DECK;
				put(level, x, PLAIN + 1, z, top);
				air(level, x, PLAIN + 2, z, x, PLAIN + 7, z);
			}
		}
		put(level, cx, PLAIN + 1, cz, MistinnBlocks.FACILITY_LAMP);
	}

	/** The control building: two floors, open doorways, windows of copper grate, stairs up inside, a flat roof. */
	private static void building(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		int roof = UPPER + 6;
		for (int x = CB_W; x <= CB_E; x++) {
			for (int z = CB_N; z <= CB_S; z++) {
				boolean wall = x == CB_W || x == CB_E || z == CB_N || z == CB_S;
				put(level, x, PLAIN, z, Blocks.POLISHED_DEEPSLATE);
				for (int y = PLAIN + 1; y < roof; y++) {
					if (y == UPPER - 1) {
						put(level, x, y, z, MistinnBlocks.FACILITY_DECK);
					} else if (wall) {
						boolean window = (y == PLAIN + 3 || y == UPPER + 2) && (x + z) % 3 != 0;
						put(level, x, y, z, window ? OX_GRATE : (x == CB_W || x == CB_E) && (z == CB_N || z == CB_S) ? OX_BLOCK : Blocks.POLISHED_ANDESITE);
					} else {
						put(level, x, y, z, Blocks.AIR);
					}
				}
				put(level, x, roof, z, x == CB_W || x == CB_E || z == CB_N || z == CB_S ? OX_CUT : Blocks.SMOOTH_STONE);
			}
		}
		// doorways: south downstairs (the spine), west upstairs (the rail's bridge), north downstairs (to the shaft and spire)
		air(level, -1, PLAIN + 1, CB_S, 1, PLAIN + 3, CB_S);
		air(level, CB_W, UPPER, RAIL_NORTH - 1, CB_W, UPPER + 2, RAIL_NORTH + 1);
		air(level, -1, PLAIN + 1, CB_N, 1, PLAIN + 3, CB_N);
		// the stairs up, along the east wall, rising north
		for (int i = 0; i < UPPER - PLAIN - 1; i++) {
			int z = CB_S - 2 - i;
			for (int x = CB_E - 3; x <= CB_E - 1; x++) {
				b.stairs(x, PLAIN + 1 + i, z, Blocks.POLISHED_DEEPSLATE_STAIRS, Direction.NORTH, false);
				if (i < UPPER - PLAIN - 2) {
					air(level, x, UPPER - 1, z, x, UPPER - 1, z);
				}
			}
		}
		b.settle();
	}

	/** The control room upstairs: consoles along the north wall under a long window towards the spire, the safe. */
	private static void control(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		for (int x = -8; x <= 8; x++) {
			put(level, x, UPPER, CB_N + 1, Blocks.POLISHED_BLACKSTONE);
			put(level, x, UPPER + 1, CB_N + 1, x % 3 == 0 ? MistinnBlocks.FACILITY_LAMP : OX_GRATE);
			for (int y = UPPER + 2; y <= UPPER + 4; y++) {
				put(level, x, y, CB_N, Blocks.GLASS);
			}
		}
		b.facing(SAFE.getX(), SAFE.getY(), SAFE.getZ(), Blocks.CHEST, Direction.SOUTH);
		// a map table and the long bench
		fill(level, -3, UPPER, -16, 3, UPPER, -14, Blocks.POLISHED_DEEPSLATE_SLAB);
		put(level, 0, UPPER + 1, -15, MistinnBlocks.FACILITY_LAMP);
		b.settle();
	}

	/** The lift shaft's floor {@code f} (0 the ground, the last the roof's) and its walls up to the next. */
	private static void shaftFloor(final ServerLevel level, final int f) {
		int feet = PLAIN + 1 + f * STEP;
		int floor = feet - 1;
		int wallTop = f == FLOORS ? feet + 1 : feet + STEP - 1;
		for (int x = SH_W; x <= SH_E; x++) {
			for (int z = SH_N; z <= SH_S; z++) {
				boolean wall = x == SH_W || x == SH_E || z == SH_N || z == SH_S;
				put(level, x, floor, z, wall ? OX_BLOCK : f == 0 ? Blocks.POLISHED_DEEPSLATE : MistinnBlocks.FACILITY_DECK);
				for (int y = feet; y <= wallTop; y++) {
					if (wall) {
						boolean slit = y == feet + 2 && (x + z) % 4 == 0;
						put(level, x, y, z, slit ? OX_GRATE : (x == SH_W || x == SH_E) && (z == SH_N || z == SH_S) ? OX_BLOCK : OX_CUT);
					} else {
						put(level, x, y, z, Blocks.AIR);
					}
				}
			}
		}
		if (f == 0) {
			air(level, -42, feet, SH_S, -40, feet + 2, SH_S);
		}
	}

	/** The flight of stairs from the shaft's floor {@code f} up to the next, through an opening in that floor. */
	private static void shaftFlight(final ServerLevel level, final int f) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		int feet = PLAIN + 1 + f * STEP;
		int floor = feet - 1;
		// the flight up: along the north row going east on even floors, the south row going west on odd ones
		boolean east = f % 2 == 0;
		int row = east ? SH_N + 2 : SH_S - 2;
		for (int i = 0; i < STEP; i++) {
			int x = east ? SH_W + 2 + i : SH_E - 2 - i;
			for (int z = row - 1; z <= row; z++) {
				int rz = east ? z : z + 1;
				b.stairs(x, feet + i, rz, Blocks.POLISHED_ANDESITE_STAIRS, east ? Direction.EAST : Direction.WEST, false);
				// the floor above opens over the flight, and nothing hangs low over it
				if (i < STEP - 1) {
					air(level, x, floor + STEP, rz, x, floor + STEP, rz);
				}
			}
		}
		b.settle();
	}

	/** The roof: a parapet all round, the broken housing of the lift's winding gear, the way out. */
	private static void shaftTop(final ServerLevel level) {
		int feet = ROOF;
		for (int x = SH_W; x <= SH_E; x++) {
			for (int z = SH_N; z <= SH_S; z++) {
				if (x == SH_W || x == SH_E || z == SH_N || z == SH_S) {
					put(level, x, feet, z, Blocks.POLISHED_DEEPSLATE_WALL);
				}
			}
		}
		// the winding gear's housing, broken open on one side
		fill(level, SH_W + 1, feet, SH_N + 1, SH_W + 3, feet + 3, SH_N + 3, WEATHERED);
		air(level, SH_W + 2, feet + 1, SH_N + 2, SH_W + 3, feet + 3, SH_N + 3);
		put(level, SH_W + 2, feet + 4, SH_N + 2, ROD);
		put(level, ROOF_EXIT.centre().getX(), feet - 1, ROOF_EXIT.centre().getZ(), MistinnBlocks.FACILITY_LAMP);
	}

	/** The lattice spire: a copper foot, a tapering lattice above it, lightning rods and a crystal lamp at its head. */
	private static void spire(final ServerLevel level) {
		int x0 = SPIRE.getX();
		int z0 = SPIRE.getZ();
		fill(level, x0 - 3, PLAIN + 1, z0 - 3, x0 + 3, PLAIN + 9, z0 + 3, OX_BLOCK);
		int top = 150;
		for (int y = PLAIN + 10; y <= top; y++) {
			int half = Math.max(0, 3 - (y - PLAIN - 10) / 18);
			for (int x = x0 - half; x <= x0 + half; x++) {
				for (int z = z0 - half; z <= z0 + half; z++) {
					boolean edge = Math.abs(x - x0) == half || Math.abs(z - z0) == half;
					if (edge && ((x + z + y) % 2 == 0 || half == 0)) {
						put(level, x, y, z, OX_GRATE);
					}
				}
			}
			if (y % 12 == 0) {
				put(level, x0, y, z0, MistinnBlocks.FACILITY_LAMP);
			}
		}
		put(level, x0, top + 1, z0, ROD);
	}

	/** The air above the clouds is thin: a hunter gets their breath (stamina) back at this share of the rate. */
	public static final float THIN_AIR = 0.75F;

	/** The power lines, flush in the ground from the control building's east wall out to each pad's rim: their cells. */
	public static final List<List<BlockPos>> CABLES = cables();
	/** A surge: every so long a line crackles and sparks (the warning), then runs live for a moment. */
	private static final int SURGE_EVERY = 360;
	public static final int SURGE_WARN = 40;
	private static final int SURGE_LIVE = 30;
	/** What a live line does to whoever stands on it, hunter or creature. */
	private static final float SURGE_HARM = 4.0F;
	/** How much harder a surge strikes a hunter in heavy plate. */
	public static final float METAL = 1.5F;

	private static List<List<BlockPos>> cables() {
		List<List<BlockPos>> lines = new ArrayList<>();
		for (BlockPos pad : PADS) {
			int x0 = CB_E + 1;
			int z0 = (CB_N + CB_S) / 2;
			int x1 = pad.getX() - PAD - 1;
			int z1 = pad.getZ() + 3;
			int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
			List<BlockPos> line = new ArrayList<>();
			for (int i = 0; i <= steps; i++) {
				int x = x0 + Math.round((float) (x1 - x0) * i / steps);
				int z = z0 + Math.round((float) (z1 - z0) * i / steps);
				// under the paved ways the line runs below the paving, out of reach
				if (!paved(x, z)) {
					line.add(new BlockPos(x, PLAIN, z));
				}
			}
			lines.add(List.copyOf(line));
		}
		return List.copyOf(lines);
	}

	/** Whether {@code (x, z)} is on one of the paved ways (the spine, or a way across to a pad). */
	private static boolean paved(final int x, final int z) {
		if (Math.abs(x) <= 2 && z >= -96 && z <= 100) {
			return true;
		}
		for (BlockPos pad : PADS) {
			if (x >= 3 && x < pad.getX() - PAD && Math.abs(z - pad.getZ()) <= 1) {
				return true;
			}
		}
		return false;
	}

	/** The line surging now (-1 none), when its warning began, and when the next begins. */
	private int surging = -1;
	private long surgeFrom;
	private long nextSurge;
	private final Set<java.util.UUID> struck = new HashSet<>();

	/** No surge going, and the next one counted afresh from the next tick. */
	private void calm() {
		this.surging = -1;
		this.surgeFrom = 0L;
		this.nextSurge = 0L;
		this.struck.clear();
	}

	/** Whether a line is surging (in its warning or live). */
	public boolean surging() {
		return this.surging >= 0;
	}

	/** For tests: the line {@code line} begins its warning now. */
	public void surgeNow(final int line, final long now) {
		this.surging = line;
		this.surgeFrom = now;
		this.struck.clear();
	}

	/**
	 * The station's last power is not steady: every so often one of the lines in the ground crackles and throws sparks
	 * along its length for two seconds, then runs live for a moment and hurts and slows whoever stands on it, a creature as
	 * much as a hunter (a lizard led over one is struck too). Stepping off in the warning is always enough.
	 */
	@Override
	public void tick(final ServerLevel level, final long now) {
		// what is kept here was timed by another world's clock, or by this one before it was left: start afresh
		if (now < this.surgeFrom || this.nextSurge - now > 2L * SURGE_EVERY) {
			this.calm();
		}
		if (this.surging < 0) {
			if (this.nextSurge == 0L) {
				this.nextSurge = now + SURGE_EVERY / 2;
			}
			if (now >= this.nextSurge) {
				this.surgeNow(level.getRandom().nextInt(CABLES.size()), now);
			}
			return;
		}
		List<BlockPos> line = CABLES.get(this.surging);
		long since = now - this.surgeFrom;
		if (since < SURGE_WARN) {
			if (since % 4 == 0) {
				for (int i = (int) (since / 4) % 3; i < line.size(); i += 3) {
					BlockPos at = line.get(i);
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.getX() + 0.5, at.getY() + 1.05, at.getZ() + 0.5, 2, 0.3, 0.05, 0.3, 0.05);
				}
			}
			if (since % 10 == 0) {
				for (int i = 0; i < line.size(); i += 8) {
					BlockPos at = line.get(i);
					level.playSound(null, at.above(), SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.BLOCKS, 0.35F, 1.6F + level.getRandom().nextFloat() * 0.3F);
				}
			}
			return;
		}
		if (since == SURGE_WARN) {
			for (int i = 0; i < line.size(); i += 8) {
				level.playSound(null, line.get(i).above(), SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.6F, 1.9F);
			}
		}
		if (since < SURGE_WARN + SURGE_LIVE) {
			if (since % 2 == 0) {
				for (int i = (int) (since / 2) % 2; i < line.size(); i += 2) {
					BlockPos at = line.get(i);
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.getX() + 0.5, at.getY() + 1.1, at.getZ() + 0.5, 3, 0.35, 0.15, 0.35, 0.08);
				}
			}
			Set<BlockPos> cells = new HashSet<>(line);
			int minX = line.stream().mapToInt(BlockPos::getX).min().orElse(0);
			int maxX = line.stream().mapToInt(BlockPos::getX).max().orElse(0);
			int minZ = line.stream().mapToInt(BlockPos::getZ).min().orElse(0);
			int maxZ = line.stream().mapToInt(BlockPos::getZ).max().orElse(0);
			net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(minX, PLAIN, minZ, maxX + 1, PLAIN + 3, maxZ + 1);
			for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e.getY() < PLAIN + 1.5)) {
				if (entity instanceof ServerPlayer player && (player.isCreative() || player.isSpectator())) {
					continue;
				}
				BlockPos under = BlockPos.containing(entity.getX(), entity.getY() - 0.2, entity.getZ());
				if (cells.contains(under) && this.struck.add(entity.getUUID())) {
					if (entity instanceof ServerPlayer player) {
						// the current comes up through the feet
						life.shizune.mistinn.body.BodyService.aim(player, life.shizune.mistinn.body.BodyService.Hit.LEGS);
					}
					// heavy plate carries the current the further in
					float harm = entity instanceof ServerPlayer metal && life.shizune.mistinn.gear.GearBurden.metal(metal) ? SURGE_HARM * METAL : SURGE_HARM;
					entity.hurtServer(level, level.damageSources().lightningBolt(), harm);
					entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1));
					level.playSound(null, entity.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.HOSTILE, 0.6F, 1.8F);
				}
			}
			return;
		}
		this.surging = -1;
		this.nextSurge = now + SURGE_EVERY + level.getRandom().nextInt(SURGE_EVERY / 2);
	}

	/** Where the wreckage of the last days lies about the top: low piles, never enough to wall a way. */
	private static final List<BlockPos> DEBRIS = List.of(new BlockPos(20, PLAIN + 1, -60), new BlockPos(25, PLAIN + 1, -72),
		new BlockPos(52, PLAIN + 1, 26), new BlockPos(58, PLAIN + 1, -24), new BlockPos(-20, PLAIN + 1, 30), new BlockPos(-52, PLAIN + 1, -22),
		new BlockPos(30, PLAIN + 1, 80), new BlockPos(-46, PLAIN + 1, 60), new BlockPos(15, PLAIN + 1, 62), new BlockPos(60, PLAIN + 1, 18));

	/**
	 * What went wrong here, left lying: on the third pad a craft that never rose, fallen on its side among the scorch of its
	 * engines; the power lines run flush in the ground from the control building out to every pad, past their junction
	 * boxes; and low piles of copper plating and chain scattered over the top.
	 */
	private static void wrecks(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		BlockPos third = PADS.get(2);
		int cx = third.getX();
		int cz = third.getZ();
		int deck = PLAIN + 1;
		// the scorch, ringed out from where the engines burned
		for (int x = cx - PAD + 1; x <= cx + PAD - 1; x++) {
			for (int z = cz - PAD + 1; z <= cz + PAD - 1; z++) {
				double d = Math.hypot(x - (cx - 6), z - (cz + 2));
				double n = noise(x, 11, z);
				if (d < 5.5 && n < 0.75 && Math.hypot(x - cx, z - cz) < PAD - 0.8) {
					put(level, x, deck, z, d < 2.5 ? Blocks.BASALT : n < 0.4 ? Blocks.POLISHED_BLACKSTONE : Blocks.BLACKSTONE);
				}
			}
		}
		// the hull, on its side along the pad: three high, three wide, hollow where it split open
		for (int x = cx - 6; x <= cx + 2; x++) {
			for (int y = deck + 1; y <= deck + 3; y++) {
				for (int z = cz + 1; z <= cz + 3; z++) {
					boolean skin = y != deck + 2 || z != cz + 2;
					boolean split = x >= cx - 2 && x <= cx - 1 && y == deck + 3;
					if (skin && !split) {
						put(level, x, y, z, (x + y + z) % 5 == 0 ? OX_BLOCK : WEATHERED);
					} else {
						put(level, x, y, z, Blocks.AIR);
					}
				}
			}
			// the windows along its flank, the crystal canopy cracked
			if (x >= cx - 4 && x <= cx && x % 2 == 0) {
				put(level, x, deck + 2, cz + 1, Blocks.STAINED_GLASS_PANE.lightBlue());
			}
		}
		// the nose, tapering east, and the tail's fins west, bent
		b.stairs(cx + 3, deck + 1, cz + 2, Blocks.CUT_COPPER_STAIRS.waxed().weathered(), Direction.WEST, false);
		b.stairs(cx + 3, deck + 3, cz + 2, Blocks.CUT_COPPER_STAIRS.waxed().weathered(), Direction.WEST, true);
		put(level, cx + 3, deck + 2, cz + 2, Blocks.STAINED_GLASS.lightBlue());
		for (int y = deck + 1; y <= deck + 5; y++) {
			put(level, cx - 7, y, cz + 2, y == deck + 5 ? ROD : OX_GRATE);
		}
		put(level, cx - 7, deck + 1, cz + 4, OX_GRATE);
		put(level, cx - 8, deck + 1, cz + 4, OX_GRATE);
		// what fell out of the split
		put(level, cx - 1, deck + 1, cz + 4, Blocks.IRON_CHAIN);
		put(level, cx - 2, deck + 1, cz + 5, OX_GRATE);
		// the power lines: from the building's east wall out to each pad's rim, flush in the ground, a junction box halfway
		for (List<BlockPos> line : CABLES) {
			for (int i = 0; i < line.size(); i++) {
				BlockPos at = line.get(i);
				put(level, at.getX(), PLAIN, at.getZ(), Blocks.POLISHED_BLACKSTONE);
				if (i == (line.size() - 1) / 2) {
					put(level, at.getX(), PLAIN + 1, at.getZ() + 2, OX_BLOCK);
					put(level, at.getX(), PLAIN + 2, at.getZ() + 2, ROD);
				}
			}
		}
		// the scattered plating and chain
		for (BlockPos at : DEBRIS) {
			int x = at.getX();
			int z = at.getZ();
			b.slab(x, at.getY(), z, Blocks.CUT_COPPER_SLAB.waxed().oxidized(), false);
			b.slab(x + 1, at.getY(), z, Blocks.CUT_COPPER_SLAB.waxed().weathered(), false);
			put(level, x, at.getY(), z + 1, noise(x, 13, z) < 0.5 ? Blocks.IRON_CHAIN : OX_GRATE);
			if (noise(x, 17, z) < 0.5) {
				b.slab(x - 1, at.getY(), z - 1, Blocks.CUT_COPPER_SLAB.waxed().oxidized(), false);
			}
		}
		b.settle();
	}

	/** The crates, the wagons' loads and the lockers: barrels, and every one searched rather than opened. */
	private static void containers(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
		for (int i = 0; i < CRATES.size(); i++) {
			BlockPos at = CRATES.get(i);
			b.facing(at.getX(), at.getY(), at.getZ(), Blocks.BARREL, sides[i % sides.length]);
		}
		for (BlockPos at : WAGONS) {
			b.facing(at.getX(), at.getY(), at.getZ(), Blocks.BARREL, Direction.UP);
			// the wagon round its load
			for (int dz = -2; dz <= 2; dz++) {
				put(level, RAIL_W, DECK, at.getZ() + dz, WEATHERED);
				if (dz != 0) {
					put(level, RAIL_E, DECK, at.getZ() + dz, WEATHERED);
				}
			}
		}
		for (BlockPos at : LOCKERS) {
			b.facing(at.getX(), at.getY(), at.getZ(), Blocks.BARREL, Direction.SOUTH);
		}
		b.settle();
	}

	/** Lamps along the spine and the rail, and in the shaft: the station still has some power. */
	private static void lights(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		for (int z = -90; z <= 96; z += 12) {
			for (int x : new int[] {-4, 4}) {
				fill(level, x, PLAIN + 1, z, x, PLAIN + 3, z, Blocks.POLISHED_BLACKSTONE_WALL);
				b.set(x, PLAIN + 4, z, Blocks.LANTERN);
			}
		}
		for (int z = RAIL_SOUTH - 8; z >= RAIL_NORTH; z -= 10) {
			b.set(RAIL_W - 1, DECK + 1, z, Blocks.LANTERN);
		}
		for (int f = 0; f < FLOORS; f++) {
			int feet = PLAIN + 1 + f * STEP;
			b.hanging(SH_E - 2, feet + STEP - 2, (SH_N + SH_S) / 2, Blocks.LANTERN);
			b.hanging(SH_W + 2, feet + STEP - 2, (SH_N + SH_S) / 2, Blocks.LANTERN);
		}
		for (int x = CB_W + 3; x <= CB_E - 3; x += 6) {
			b.hanging(x, UPPER - 2, -19, Blocks.LANTERN);
			b.hanging(x, UPPER + 4, -22, Blocks.LANTERN);
		}
		b.settle();
	}
}
