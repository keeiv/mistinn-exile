package life.shizune.mistinn.expedition;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.terra.CrystalDrake;
import life.shizune.mistinn.terra.CrystalLizard;
import life.shizune.mistinn.terra.GateSentry;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.expedition.StationStone.mountain;
import static life.shizune.mistinn.expedition.StationStone.pad;
import static life.shizune.mistinn.expedition.StationStone.rail;
import static life.shizune.mistinn.expedition.StationWorks.shaftFlight;
import static life.shizune.mistinn.expedition.StationWorks.shaftFloor;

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
	static final int DEEP = 26;
	static final int SHALLOW = 8;

	/** The rail's deck: its walking height, and its west and east edges. */
	public static final int DECK = 87;
	static final int RAIL_W = -31;
	static final int RAIL_E = -29;
	/** The rail from the terminus north to where it turns east to the control building. */
	static final int RAIL_SOUTH = 100;
	static final int RAIL_NORTH = -18;

	/** The control building: its walls, and the walking heights of its two floors. */
	static final int CB_W = -12;
	static final int CB_E = 12;
	static final int CB_N = -32;
	static final int CB_S = -6;
	static final int UPPER = 87;

	/** The lift shaft: its outer walls, and the walking heights of its floors, seven apart from the ground to its roof. */
	static final int SH_W = -46;
	static final int SH_E = -36;
	static final int SH_N = -76;
	static final int SH_S = -66;
	static final int FLOORS = 7;
	static final int STEP = 7;
	/** The shaft's roof, a way out. */
	public static final int ROOF = PLAIN + 1 + FLOORS * STEP;

	/** The spire's foot. */
	public static final BlockPos SPIRE = new BlockPos(0, PLAIN + 1, -100);

	/** The landing pads' centres, on the pad's top; the first is a way out. */
	public static final List<BlockPos> PADS = List.of(new BlockPos(36, PLAIN + 2, 44), new BlockPos(48, PLAIN + 2, 0), new BlockPos(36, PLAIN + 2, -46));
	static final int PAD = 8;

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

	static final int FLAGS = Block.UPDATE_CLIENTS;
	static final Block OX_CUT = Blocks.CUT_COPPER.waxed().oxidized();
	static final Block OX_BLOCK = Blocks.COPPER_BLOCK.waxed().oxidized();
	static final Block OX_GRATE = Blocks.COPPER_GRATE.waxed().oxidized();
	static final Block WEATHERED = Blocks.COPPER_BLOCK.waxed().weathered();
	static final Block ROD = Blocks.LIGHTNING_ROD.waxed().oxidized();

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
		plan.add(StationStone::paths);
		plan.add(StationStone::terminus);
		for (int z = RAIL_SOUTH; z >= RAIL_NORTH; z -= 20) {
			int from = z;
			plan.add(level -> rail(level, Math.max(from - 19, RAIL_NORTH), from));
		}
		plan.add(StationStone::railBridge);
		for (BlockPos pad : PADS) {
			plan.add(level -> pad(level, pad));
		}
		plan.add(StationWorks::building);
		plan.add(StationWorks::control);
		for (int floor = 0; floor <= FLOORS; floor++) {
			int f = floor;
			plan.add(level -> shaftFloor(level, f));
		}
		for (int floor = 0; floor < FLOORS; floor++) {
			int f = floor;
			plan.add(level -> shaftFlight(level, f));
		}
		plan.add(StationWorks::shaftTop);
		plan.add(StationWorks::spire);
		plan.add(StationWorks::wrecks);
		plan.add(StationWorks::containers);
		plan.add(StationWorks::lights);
		return plan;
	}

	// ── thin air and surges ──────────────────────────────────────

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
}
