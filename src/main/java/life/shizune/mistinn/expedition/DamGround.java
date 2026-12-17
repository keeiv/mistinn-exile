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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.expedition.DamStone.canyon;
import static life.shizune.mistinn.expedition.DamStone.dam;
import static life.shizune.mistinn.expedition.DamStone.open;
import static life.shizune.mistinn.expedition.DamWorks.reservoir;
import static life.shizune.mistinn.expedition.DamWorks.vents;

/**
 * 泰拉水壩: the dam the forebears raised across a highland canyon to hold its water back and water the valley below.
 *
 * <p>The canyon runs north to south (x east, z south); the dam stands across it. North of it the reservoir, its floor
 * high and its water still; south of it the riverbed, dry but for a trickle, where the party comes in beside the
 * forebears' observation hut. The way goes up the riverbed to the spillway at the dam's foot (one way out, near but back
 * where they came from), in through its side and up the maintenance stairs to the three corridors inside, along them to
 * the sluice control room in the third, up to the crest, across it and over the bridge to the intake tower standing in
 * the reservoir (the other way out, on its roof). Everything is measured from one riverbed: the canyon widens the same
 * a quarter block for every block up, north of the dam or south, so the crest meets the walls on both sides.
 *
 * <p>No route has a door: the creatures and the hunters go the same ways.
 */
public final class DamGround implements Layout {
	/** Top of the riverbed. */
	public static final int BED = 40;
	/** Top of the reservoir's floor. */
	public static final int SHORE = 96;
	/** The reservoir's surface. */
	public static final int WATER = 100;
	/** The dam's top. */
	public static final int CREST = 108;
	/** Top of the canyon walls. */
	public static final int RIM = 150;
	/** The dam's upstream face. */
	public static final int FACE = -12;
	/** The foot of its downstream face. */
	public static final int TOE = 12;
	/** The reservoir's far end. */
	public static final int NORTH = -120;
	/** The riverbed's far end. */
	public static final int SOUTH = 149;
	/** How thick the canyon's walls are. */
	public static final int WALL = 6;

	/** The control room, on the third corridor. */
	public static final BlockPos CONTROL = new BlockPos(0, 88, -6);
	/** The safe in it. */
	public static final BlockPos SAFE = new BlockPos(0, 88, -9);
	/** The way out at the spillway: near the way in. */
	public static final Exit SPILLWAY = new Exit(new BlockPos(0, 41, 8), 3.0);
	/** The way out on the intake tower's roof: far, but where the way goes. */
	public static final Exit TOWER = new Exit(new BlockPos(0, 119, -44), 3.5);
	/** Where a party comes in, beside the observation hut. */
	public static final List<BlockPos> STARTS = List.of(new BlockPos(12, 41, 124), new BlockPos(12, 41, 127), new BlockPos(14, 41, 124),
		new BlockPos(14, 41, 127));
	/** The crates lying overturned on the riverbed. */
	public static final List<BlockPos> CRATES = List.of(new BlockPos(-14, 41, 118), new BlockPos(22, 41, 104), new BlockPos(-20, 41, 92),
		new BlockPos(6, 41, 80), new BlockPos(-8, 41, 66), new BlockPos(18, 41, 58), new BlockPos(-24, 41, 46), new BlockPos(10, 41, 34),
		new BlockPos(-4, 41, 24), new BlockPos(26, 41, 28));
	/** The tool lockers along the corridors. */
	public static final List<BlockPos> LOCKERS = List.of(new BlockPos(-24, 56, -4), new BlockPos(0, 56, -4), new BlockPos(22, 56, -4),
		new BlockPos(-20, 72, -8), new BlockPos(6, 72, -8), new BlockPos(26, 72, -8), new BlockPos(18, 88, -4));

	static final int FLAGS = Block.UPDATE_CLIENTS;
	/** The forebears' copper, waxed: it has gone green with the years, and goes no further. */
	static final Block OX_CUT = Blocks.CUT_COPPER.waxed().oxidized();
	static final Block OX_BLOCK = Blocks.COPPER_BLOCK.waxed().oxidized();
	static final Block OX_GRATE = Blocks.COPPER_GRATE.waxed().oxidized();
	static final Block WEATHERED = Blocks.COPPER_BLOCK.waxed().weathered();
	static final Block ROD = Blocks.LIGHTNING_ROD.waxed().oxidized();
	static final double FLARE = 0.25;

	@Override
	public BoundingBox bounds() {
		return new BoundingBox(-(open(0, RIM) + WALL + 12), BED - 8, NORTH - 8, open(0, RIM) + WALL + 12, RIM + 4, SOUTH + 8);
	}

	@Override
	public List<BlockPos> starts() {
		return STARTS;
	}

	@Override
	public List<Exit> exits() {
		return List.of(SPILLWAY, TOWER);
	}

	/** What the riverbed's crates hold. */
	public static final ResourceKey<LootTable> CRATE = loot("dam_crate");
	/** What the corridors' lockers hold. */
	public static final ResourceKey<LootTable> LOCKER = loot("dam_locker");
	/** What the control room's safe holds. */
	public static final ResourceKey<LootTable> STRONGBOX = loot("dam_safe");
	/** The hut's barrel. */
	public static final BlockPos HUT_BARREL = new BlockPos(25, BED + 1, 129);
	/** Where the lizards lie in wait, in threes on the riverbed and alone or in twos inside. */
	public static final List<BlockPos> LIZARDS = List.of(
		new BlockPos(-10, 41, 100), new BlockPos(-8, 41, 103), new BlockPos(-12, 41, 98),
		new BlockPos(16, 41, 70), new BlockPos(19, 41, 72), new BlockPos(14, 41, 67),
		new BlockPos(-14, 41, 40), new BlockPos(-11, 41, 37), new BlockPos(-17, 41, 42),
		new BlockPos(-3, 41, 6), new BlockPos(3, 41, 7),
		new BlockPos(-20, 56, -3), new BlockPos(10, 56, -3), new BlockPos(26, 56, 1), new BlockPos(-40, 64, -5),
		new BlockPos(-15, 72, -7), new BlockPos(5, 72, -7), new BlockPos(22, 72, -7), new BlockPos(40, 80, -5),
		new BlockPos(18, 88, -3), new BlockPos(26, 88, -3), new BlockPos(0, 88, -4),
		new BlockPos(-30, 109, -8), new BlockPos(30, 109, -8), new BlockPos(0, 109, -42), new BlockPos(-2, 119, -47));
	/** The control room's guards: elites. */
	public static final List<BlockPos> GUARDS = List.of(new BlockPos(-4, 88, -6), new BlockPos(4, 88, -6));
	/** The gate sentries' posts, kneeling: in the control room facing its east door, and in the intake tower facing the bridge. */
	public static final List<BlockPos> SENTRIES = List.of(new BlockPos(0, 88, -6), new BlockPos(-2, 109, -45));
	/** Which way each sentry faces at its post. */
	public static final List<Float> SENTRY_YAWS = List.of(-90.0F, 0.0F);
	/** The spillway's wave on which a sentry walks in. */
	public static final int SENTRY_WAVE = 3;
	/** The drakes keeping the crest, and where each comes back to. */
	public static final List<BlockPos> DRAKES = List.of(new BlockPos(-20, 114, -8), new BlockPos(20, 114, -8));

	private static ResourceKey<LootTable> loot(final String name) {
		return ResourceKey.create(Registries.LOOT_TABLE, life.shizune.mistinn.Mistinn.id("expedition/" + name));
	}

	@Override
	public void stock(final ServerLevel level, final RandomSource random) {
		this.calm();
		// a dam built before the vents were has none yet: they are set into its walls with every stocking
		vents(level);
		// every container here is searched, not just opened: a crate is six by four, the hut's barrel five by three,
		// a locker four by six, the safe four by four
		for (BlockPos crate : CRATES) {
			Cache.stock(level, crate, CRATE, 6, 4, random);
		}
		Cache.stock(level, HUT_BARREL, CRATE, 5, 3, random);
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
	 * A wave at a way out: two lizards and one more for every wave before (six at most) come up out of the ground a little
	 * way off, at whoever holds it; on the spillway's fourth wave a gate sentry walks in with them, and from the third wave
	 * at the tower, a drake.
	 */
	@Override
	public void wave(final ServerLevel level, final Exit exit, final int wave, final RandomSource random) {
		List<ServerPlayer> holding = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (exit.holds(player) && !player.isCreative() && !player.isSpectator()) {
				holding.add(player);
			}
		}
		int lizards = Math.min(6, 2 + wave);
		for (int i = 0; i < lizards; i++) {
			CrystalLizard lizard = MistinnEntities.CRYSTAL_LIZARD.create(level, EntitySpawnReason.EVENT);
			if (lizard != null) {
				// hardened first, so its way is reckoned as far as it will follow
				Expedition.harden(lizard);
			}
			BlockPos at = lizard == null ? null : ground(level, exit, random, lizard);
			if (at != null) {
				rise(level, lizard, holding);
				level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SMOOTH_STONE.defaultBlockState()),
					at.getX() + 0.5, at.getY() + 0.3, at.getZ() + 0.5, 18, 0.4, 0.3, 0.4, 0.15);
			}
		}
		if (exit.equals(SPILLWAY) && wave == SENTRY_WAVE) {
			// the spillway's sentry, walking in out of the outlet
			GateSentry sentry = MistinnEntities.GATE_SENTRY.create(level, EntitySpawnReason.EVENT);
			if (sentry != null) {
				Expedition.harden(sentry);
				if (ground(level, exit, random, sentry) != null) {
					rise(level, sentry, holding);
				}
			}
		}
		if (exit.equals(TOWER) && wave >= 2) {
			CrystalDrake drake = MistinnEntities.CRYSTAL_DRAKE.create(level, EntitySpawnReason.EVENT);
			if (drake != null) {
				BlockPos c = exit.centre();
				drake.snapTo(c.getX() + 12.5, c.getY() + 8.0, c.getZ() + 0.5, 0.0F, 0.0F);
				drake.home(c);
				rise(level, drake, holding);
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

	/**
	 * Somewhere for {@code lizard} to come up, seven to thirteen blocks from a way out, at its height or a little below, from
	 * where it can walk to the way out (not a ledge on the dam's face it could never get down from); it is set there.
	 */
	private static @Nullable BlockPos ground(final ServerLevel level, final Exit exit, final RandomSource random, final Mob lizard) {
		BlockPos c = exit.centre();
		// round the tower there is little but water and a narrow bridge to come up on: try a good many places,
		// enough that a wave comes up whole (at 48 the tower's third wave now and then came one short)
		for (int tries = 0; tries < 128; tries++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double reach = 7.0 + random.nextDouble() * 6.0;
			int x = c.getX() + (int) Math.round(Math.cos(angle) * reach);
			int z = c.getZ() + (int) Math.round(Math.sin(angle) * reach);
			// never above the way out: they come up from below, not out of the walls about it
			for (int y = c.getY(); y >= c.getY() - 12; y--) {
				BlockPos at = new BlockPos(x, y, z);
				if (level.getBlockState(at).getCollisionShape(level, at).isEmpty() && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
					&& level.getFluidState(at).isEmpty() && !level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()) {
					lizard.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
					// not yet in the world, it has never landed: a walker's path is only reckoned from the ground
					lizard.setOnGround(true);
					net.minecraft.world.level.pathfinder.Path path = lizard.getNavigation().createPath(exit.centre(), 1);
					if (path != null && path.canReach()) {
						return at;
					}
					break;
				}
			}
		}
		return null;
	}

	@Override
	public List<Consumer<ServerLevel>> plan() {
		List<Consumer<ServerLevel>> plan = new ArrayList<>();
		for (int z = NORTH - 5; z <= SOUTH + 5; z += 3) {
			int from = z;
			plan.add(level -> canyon(level, from, Math.min(from + 2, SOUTH + 5)));
		}
		int reach = open(0, CREST) + 10;
		for (int x = -reach; x <= reach; x += 8) {
			int from = x;
			plan.add(level -> dam(level, from, Math.min(from + 7, reach)));
		}
		plan.add(DamStone::buttresses);
		plan.add(DamStone::spillway);
		plan.add(DamStone::corridors);
		plan.add(DamWorks::control);
		plan.add(DamWorks::crest);
		plan.add(DamWorks::bridge);
		plan.add(DamWorks::tower);
		plan.add(DamWorks::hut);
		plan.add(DamWorks::riverbed);
		plan.add(DamWorks::vents);
		plan.add(DamWorks::lights);
		for (int z = NORTH; z < FACE; z += 10) {
			int from = z;
			plan.add(level -> reservoir(level, from, Math.min(from + 9, FACE - 1)));
		}
		plan.add(DamWorks::trickle);
		return plan;
	}

	// ── the vents ────────────────────────────────────────────────

	/**
	 * The steam vents in the corridors' north walls: the dam's pressure has nowhere to go since the sluices rusted shut, and
	 * now and then a vent lets it out across the corridor. Each is the vent block's place; the steam crosses the corridor
	 * south of it, from its floor up three blocks.
	 */
	public static final List<BlockPos> VENTS = List.of(new BlockPos(-12, 57, -5), new BlockPos(12, 57, -5), new BlockPos(-6, 73, -9),
		new BlockPos(16, 73, -9), new BlockPos(22, 89, -5));
	/** How wide each corridor is, south of its vent. */
	private static final int ACROSS = 3;
	private static final int VENT_EVERY = 240;
	public static final int VENT_WARN = 40;
	private static final int VENT_LIVE = 30;
	private static final float VENT_HARM = 3.0F;

	/** The vent letting off now (-1 none), when its warning began, and when the next begins. */
	private int venting = -1;
	private long ventFrom;
	private long nextVent;
	private final Set<java.util.UUID> scalded = new HashSet<>();

	/** For tests: vent {@code vent} begins its warning now. */
	public void ventNow(final int vent, final long now) {
		this.venting = vent;
		this.ventFrom = now;
		this.scalded.clear();
	}

	/** Whether a vent is letting off (in its warning or live). */
	public boolean venting() {
		return this.venting >= 0;
	}

	private void calm() {
		this.venting = -1;
		this.ventFrom = 0L;
		this.nextVent = 0L;
		this.scalded.clear();
	}

	/**
	 * Every so often one of the corridors' vents hisses and breathes out wisps for two seconds (the warning), then blasts
	 * steam across the corridor for a moment: whoever is in it, hunter or creature, is scalded and thrown along the
	 * corridor. Stepping back in the warning is always enough.
	 */
	@Override
	public void tick(final ServerLevel level, final long now) {
		// what is kept here was timed by another world's clock, or by this one before it was left: start afresh
		if (now < this.ventFrom || this.nextVent - now > 2L * VENT_EVERY) {
			this.calm();
		}
		if (this.venting < 0) {
			if (this.nextVent == 0L) {
				this.nextVent = now + VENT_EVERY / 2;
			}
			if (now >= this.nextVent) {
				this.ventNow(level.getRandom().nextInt(VENTS.size()), now);
			}
			return;
		}
		BlockPos vent = VENTS.get(this.venting);
		double x = vent.getX() + 0.5;
		double z = vent.getZ() + 1.0;
		long since = now - this.ventFrom;
		if (since < VENT_WARN) {
			if (since % 5 == 0) {
				level.sendParticles(ParticleTypes.WHITE_SMOKE, x, vent.getY() + 0.5, z, 3, 0.15, 0.15, 0.05, 0.01);
			}
			if (since % 12 == 0) {
				level.playSound(null, vent, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 0.6F + since / 80.0F);
			}
			return;
		}
		if (since == VENT_WARN) {
			level.playSound(null, vent, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.5F);
		}
		if (since < VENT_WARN + VENT_LIVE) {
			for (int d = 0; d < ACROSS; d++) {
				level.sendParticles(ParticleTypes.CLOUD, x, vent.getY() - 0.5 + level.getRandom().nextDouble() * 2.0, z + d, 3, 0.25, 0.5, 0.2, 0.02);
			}
			net.minecraft.world.phys.AABB jet = new net.minecraft.world.phys.AABB(vent.getX() - 0.3, vent.getY() - 1, vent.getZ() + 1,
				vent.getX() + 1.3, vent.getY() + 2, vent.getZ() + 1 + ACROSS);
			for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, jet, LivingEntity::isAlive)) {
				if (entity instanceof ServerPlayer player && (player.isCreative() || player.isSpectator())) {
					continue;
				}
				if (this.scalded.add(entity.getUUID())) {
					// steam, not flame: neither a fire-proof creature nor a draught against fire turns it
					entity.hurtServer(level, level.damageSources().generic(), VENT_HARM);
					double away = entity.getX() < x ? -1.0 : entity.getX() > x ? 1.0 : (level.getRandom().nextBoolean() ? 1.0 : -1.0);
					entity.push(away * 0.9, 0.2, 0.0);
					if (entity instanceof ServerPlayer player) {
						player.syncVelocity = true;
					} else {
						entity.needsSync = true;
					}
				}
			}
			return;
		}
		this.venting = -1;
		this.nextVent = now + VENT_EVERY + level.getRandom().nextInt(VENT_EVERY / 2);
	}
}
