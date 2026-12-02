package life.shizune.mistinn.expedition;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.rift.RiftChild;
import life.shizune.mistinn.world.Builder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 史大裂隙邊緣: where the ship did not come back from. When the launch key was turned at the station the ship went up and
 * the sky tore; Shida's observatory, the first to measure how thick the sky is, was dragged up after it and dropped back,
 * and hangs now in broken pieces over nothing, under the tear.
 *
 * <p>x east, z south, the void below everything. The party comes in at the south end of the foundation, the great lowest
 * island the observatory stood on; its broken ring walk runs round the east edge, where the near way out is. From the
 * foundation two ways climb north over the floating pieces: west by two islands, the second bridge broken a block wide
 * (a jump), and east by two more; both meet on the hub island under the observatory. From the hub the long stair climbs
 * north to the observatory itself, the highest piece, with Shida's sky lens and its safe; the far way out is on its deck.
 * Every edge a hunter can walk to has a parapet chest high; only the broken bridge's gap is open to the void. The first
 * time a hunter sets foot on the observatory, the rift's child comes down out of the tear ({@link RiftChild}).
 */
public final class RiftEdgeGround implements Layout {
	/** One floating piece: its middle, the height of its top (a hunter walks on the block above), and its reach. */
	public record Island(int x, int top, int z, int radius) {
		/** Where a hunter stands at its middle. */
		public BlockPos feet() {
			return new BlockPos(this.x, this.top + 1, this.z);
		}
	}

	/** The foundation, the lowest and greatest piece. */
	public static final Island FOUNDATION = new Island(0, 60, 44, 20);
	/** The west way: two islands, the second's bridge on to the hub broken. */
	public static final Island WEST_LOW = new Island(-34, 64, 14, 8);
	public static final Island WEST_HIGH = new Island(-38, 70, -22, 8);
	/** The east way: two islands. */
	public static final Island EAST_LOW = new Island(34, 64, 14, 8);
	public static final Island EAST_HIGH = new Island(38, 70, -22, 8);
	/** The hub, under the observatory, where both ways meet. */
	public static final Island HUB = new Island(0, 76, -38, 10);
	/** The observatory: the highest piece. */
	public static final Island OBSERVATORY = new Island(0, 94, -84, 13);
	/** Every piece, in the order they are built. */
	public static final List<Island> ISLANDS = List.of(FOUNDATION, WEST_LOW, WEST_HIGH, EAST_LOW, EAST_HIGH, HUB, OBSERVATORY);

	/** Where the west way's last bridge is broken: the one cell (across its width) that is gone. */
	public static final int GAP_Z = -27;
	/** The safe, by the sky lens on the observatory's deck. */
	public static final BlockPos SAFE = new BlockPos(0, OBSERVATORY.top() + 1, -93);
	/** The lens itself, pointed up at the tear. */
	public static final BlockPos LENS = new BlockPos(0, OBSERVATORY.top() + 1, -84);
	/** The tear in the sky: its middle, and how far it reaches east and west, and north and south. */
	public static final BlockPos TEAR = new BlockPos(0, 150, -70);
	private static final int TEAR_RX = 48;
	private static final int TEAR_RZ = 18;

	/** The near way out, on the ring walk at the foundation's east edge. */
	public static final Exit RING_EXIT = new Exit(new BlockPos(15, FOUNDATION.top() + 1, 44), 3.5);
	/** The far way out, on the observatory's deck behind the lens. */
	public static final Exit DECK_EXIT = new Exit(new BlockPos(0, OBSERVATORY.top() + 1, -76), 3.0);
	/** Where a party comes in, at the foundation's south end. */
	public static final List<BlockPos> STARTS = List.of(new BlockPos(-2, FOUNDATION.top() + 1, 58), new BlockPos(2, FOUNDATION.top() + 1, 58),
		new BlockPos(-2, FOUNDATION.top() + 1, 61), new BlockPos(2, FOUNDATION.top() + 1, 61));

	/** What the observatory's safe holds; the crates and lockers hold what the station's do. */
	public static final ResourceKey<LootTable> STRONGBOX = loot("rift_edge_safe");

	/** The crates (barrels) about the islands, and the lockers on the observatory's deck. */
	public static final List<BlockPos> CRATES = List.of(new BlockPos(-6, 61, 40), new BlockPos(6, 61, 48), new BlockPos(-37, 65, 16),
		new BlockPos(-40, 71, -24), new BlockPos(37, 65, 16), new BlockPos(38, 71, -26), new BlockPos(-3, 77, -43), new BlockPos(3, 77, -43));
	public static final List<BlockPos> LOCKERS = List.of(new BlockPos(-8, 95, -90), new BlockPos(8, 95, -90));
	/** Where the rift walkers stand about, one or two to an island. */
	public static final List<BlockPos> WALKERS = List.of(new BlockPos(-8, 61, 30), new BlockPos(8, 61, 30), new BlockPos(-34, 65, 14),
		new BlockPos(-33, 65, 9), new BlockPos(34, 65, 14), new BlockPos(33, 65, 9), new BlockPos(-38, 71, -22), new BlockPos(38, 71, -22),
		new BlockPos(-4, 77, -36), new BlockPos(4, 77, -36), new BlockPos(-6, 95, -80), new BlockPos(6, 95, -80));
	/** The hounds' packs, three to a pack: on the east way's high island, and on the hub. */
	public static final List<BlockPos> HOUNDS = List.of(new BlockPos(36, 71, -20), new BlockPos(40, 71, -20), new BlockPos(38, 71, -18),
		new BlockPos(-2, 77, -32), new BlockPos(2, 77, -32), new BlockPos(0, 77, -30));
	/** The herald keeping the observatory: an elite. */
	public static final BlockPos HERALD = new BlockPos(0, 95, -79);
	/** The ring walk's waves from which hounds run in with the walkers, and the deck's wave on which a herald comes down. */
	public static final int HOUNDS_FROM = 2;
	public static final int HERALD_WAVE = 3;

	private static final int FLAGS = Block.UPDATE_CLIENTS;

	/** Whether the rift's child has come down since the ground was last stocked: kept with the ground, through a restart. */
	public static final AttachmentType<Boolean> CHILD_COME = AttachmentRegistry.<Boolean>builder()
		.persistent(Codec.BOOL)
		.buildAndRegister(Mistinn.id("rift_child_come"));
	private static final Block OX_CUT = Blocks.CUT_COPPER.waxed().oxidized();
	private static final Block OX_GRATE = Blocks.COPPER_GRATE.waxed().oxidized();
	private static final Block OX_BLOCK = Blocks.COPPER_BLOCK.waxed().oxidized();
	private static final Block WEATHERED = Blocks.COPPER_BLOCK.waxed().weathered();
	private static final Block DECK = Blocks.POLISHED_BLACKSTONE_BRICKS;
	private static final Block PARAPET = Blocks.POLISHED_BLACKSTONE_BRICKS;
	private static final Block PARAPET_TOP = Blocks.POLISHED_BLACKSTONE_BRICK_WALL;

	private static ResourceKey<LootTable> loot(final String name) {
		return ResourceKey.create(Registries.LOOT_TABLE, Mistinn.id("expedition/" + name));
	}

	@Override
	public BoundingBox bounds() {
		return new BoundingBox(-64, 20, -110, 64, TEAR.getY() + 8, 76);
	}

	@Override
	public List<BlockPos> starts() {
		return STARTS;
	}

	@Override
	public List<Exit> exits() {
		return List.of(RING_EXIT, DECK_EXIT);
	}

	@Override
	public void stock(final ServerLevel level, final RandomSource random) {
		level.removeAttached(CHILD_COME);
		for (BlockPos crate : CRATES) {
			Cache.stock(level, crate, StationGround.CRATE, 6, 4, random);
		}
		for (BlockPos locker : LOCKERS) {
			Cache.stock(level, locker, StationGround.LOCKER, 4, 6, random);
		}
		Cache.stock(level, SAFE, STRONGBOX, 4, 4, random);
		for (BlockPos at : WALKERS) {
			place(level, MistinnEntities.RIFT_WALKER.create(level, EntitySpawnReason.STRUCTURE), at, random);
		}
		for (BlockPos at : HOUNDS) {
			place(level, MistinnEntities.RIFT_HOUND.create(level, EntitySpawnReason.STRUCTURE), at, random);
		}
		Mob herald = place(level, MistinnEntities.RIFT_HERALD.create(level, EntitySpawnReason.STRUCTURE), HERALD, random);
		if (herald != null) {
			EliteService.make(herald, EliteService.pick(herald, random, 2));
			herald.setHealth(herald.getMaxHealth());
		}
	}

	/**
	 * Each tick while hunters are in: the first time since the ground was stocked that one of them (playing, not
	 * watching) sets foot on the observatory, the rift's child comes down out of the tear over it.
	 */
	@Override
	public void tick(final ServerLevel level, final long now) {
		if (now % 10 != 0 || childCome(level)) {
			return;
		}
		Vec3 middle = Vec3.atBottomCenterOf(OBSERVATORY.feet());
		for (ServerPlayer player : level.players()) {
			if (!player.isSpectator() && !player.isCreative() && player.position().distanceTo(middle) <= OBSERVATORY.radius() + 2.0) {
				level.setAttached(CHILD_COME, true);
				if (level.getEntitiesOfClass(RiftChild.class, AABB.of(this.bounds())).isEmpty()) {
					summon(level, middle);
				}
				return;
			}
		}
	}

	/** The rift's child, come down out of the tear to hang over the observatory. */
	public static @Nullable RiftChild summon(final ServerLevel level, final Vec3 middle) {
		RiftChild child = MistinnEntities.RIFT_CHILD.create(level, EntitySpawnReason.EVENT);
		if (child == null) {
			return null;
		}
		child.snapTo(TEAR.getX() + 0.5, TEAR.getY() - 8.0, TEAR.getZ() + 0.5, 180.0F, 0.0F);
		child.post(middle);
		level.addFreshEntity(child);
		level.playSound(null, BlockPos.containing(middle), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 6.0F, 0.4F);
		level.sendParticles(ParticleTypes.CRIMSON_SPORE, TEAR.getX() + 0.5, TEAR.getY() - 4.0, TEAR.getZ() + 0.5, 120, 3.0, 2.0, 3.0, 0.05);
		return child;
	}

	/** Whether the rift's child has come since the ground was last stocked. */
	public static boolean childCome(final ServerLevel level) {
		return level.getAttachedOrElse(CHILD_COME, false);
	}

	private static @Nullable Mob place(final ServerLevel level, final @Nullable Mob mob, final BlockPos at, final RandomSource random) {
		if (mob == null) {
			return null;
		}
		mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
		Expedition.harden(mob);
		level.addFreshEntity(mob);
		return mob;
	}

	/**
	 * A wave at a way out. On the ring walk: rift walkers climb up over the foundation's edge about it, three and one more
	 * for every wave before (six at most), and from the third wave two hounds run in with them. On the observatory's deck:
	 * hounds come up the long stair, two and one more every other wave (four at most), and on the fourth wave a herald
	 * comes down out of the tear with them.
	 */
	@Override
	public void wave(final ServerLevel level, final Exit exit, final int wave, final RandomSource random) {
		List<ServerPlayer> holding = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (exit.holds(player) && !player.isCreative() && !player.isSpectator()) {
				holding.add(player);
			}
		}
		if (exit.equals(RING_EXIT)) {
			for (int i = 0; i < Math.min(6, 3 + wave); i++) {
				come(level, exit, MistinnEntities.RIFT_WALKER.create(level, EntitySpawnReason.EVENT), random, holding);
			}
			if (wave >= HOUNDS_FROM) {
				for (int i = 0; i < 2; i++) {
					come(level, exit, MistinnEntities.RIFT_HOUND.create(level, EntitySpawnReason.EVENT), random, holding);
				}
			}
		} else {
			for (int i = 0; i < Math.min(4, 2 + wave / 2); i++) {
				come(level, exit, MistinnEntities.RIFT_HOUND.create(level, EntitySpawnReason.EVENT), random, holding);
			}
			if (wave == HERALD_WAVE) {
				come(level, exit, MistinnEntities.RIFT_HERALD.create(level, EntitySpawnReason.EVENT), random, holding);
			}
		}
		level.playSound(null, exit.centre(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 2.5F, 0.5F + 0.08F * Math.min(wave, 5));
	}

	/** One of a wave, set somewhere it can walk to the way out from, marked on the nearest hunter holding it. */
	private static void come(final ServerLevel level, final Exit exit, final @Nullable Mob mob, final RandomSource random,
		final List<ServerPlayer> holding) {
		if (mob == null) {
			return;
		}
		Expedition.harden(mob);
		BlockPos at = ground(level, exit, random, mob);
		if (at == null) {
			return;
		}
		ServerPlayer nearest = null;
		for (ServerPlayer player : holding) {
			if (nearest == null || player.distanceToSqr(mob) < nearest.distanceToSqr(mob)) {
				nearest = player;
			}
		}
		if (nearest != null) {
			mob.setTarget(nearest);
		}
		level.sendParticles(ParticleTypes.CRIMSON_SPORE, at.getX() + 0.5, at.getY() + 0.8, at.getZ() + 0.5, 24, 0.4, 0.6, 0.4, 0.02);
		level.addFreshEntity(mob);
	}

	/** Somewhere for a creature to come up, seven to thirteen blocks from a way out, from where it can walk to it; it is set there. */
	private static @Nullable BlockPos ground(final ServerLevel level, final Exit exit, final RandomSource random, final Mob mob) {
		BlockPos c = exit.centre();
		for (int tries = 0; tries < 64; tries++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double reach = 7.0 + random.nextDouble() * 6.0;
			int x = c.getX() + (int) Math.round(Math.cos(angle) * reach);
			int z = c.getZ() + (int) Math.round(Math.sin(angle) * reach);
			for (int y = c.getY() + 2; y >= c.getY() - 6; y--) {
				BlockPos at = new BlockPos(x, y, z);
				if (clear(level, at) && clear(level, at.above()) && clear(level, at.above(2)) && !clear(level, at.below())) {
					mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
					mob.setOnGround(true);
					net.minecraft.world.level.pathfinder.Path path = mob.getNavigation().createPath(c, 1);
					if (path != null && path.canReach() && !exit.holds(mob)) {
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
		for (Island island : ISLANDS) {
			// the pieces two rows at a time, so no step runs long
			for (int z = island.z() - island.radius() - 1; z <= island.z() + island.radius() + 1; z += 2) {
				int from = z;
				plan.add(level -> rock(level, island, from, Math.min(from + 1, island.z() + island.radius() + 1)));
			}
		}
		plan.add(RiftEdgeGround::ringWalk);
		plan.add(level -> bridge(level, FOUNDATION, -14, 34, WEST_LOW, -34, 18, false));
		plan.add(level -> bridge(level, WEST_LOW, -36, 10, WEST_HIGH, -36, -18, false));
		plan.add(level -> bridge(level, WEST_HIGH, -34, -24, HUB, -6, -38, true));
		plan.add(level -> bridge(level, FOUNDATION, 14, 34, EAST_LOW, 34, 18, false));
		plan.add(level -> bridge(level, EAST_LOW, 36, 10, EAST_HIGH, 36, -18, false));
		plan.add(level -> bridge(level, EAST_HIGH, 34, -24, HUB, 6, -38, false));
		plan.add(level -> bridge(level, HUB, 0, -44, OBSERVATORY, 0, -76, false));
		plan.add(RiftEdgeGround::ruins);
		plan.add(RiftEdgeGround::observatory);
		plan.add(RiftEdgeGround::lens);
		for (int x = TEAR.getX() - TEAR_RX - 3; x <= TEAR.getX() + TEAR_RX + 3; x += 12) {
			int from = x;
			plan.add(level -> tear(level, from, Math.min(from + 11, TEAR.getX() + TEAR_RX + 3)));
		}
		plan.add(RiftEdgeGround::debris);
		plan.add(RiftEdgeGround::lights);
		plan.add(RiftEdgeGround::containers);
		return plan;
	}

	// ── the measures ─────────────────────────────────────────────

	/** How far out from an island's middle a column is, 1 at its wavering edge. */
	public static double reach(final Island island, final int x, final int z) {
		double dx = x - island.x();
		double dz = z - island.z();
		double angle = Math.atan2(dz, dx);
		double edge = island.radius() * (1.0 + 0.08 * Math.sin(3.0 * angle + island.x()) + 0.05 * Math.sin(5.0 * angle + island.z()));
		return Math.hypot(dx, dz) / edge;
	}

	/** Whether a column is on an island's top. */
	public static boolean on(final Island island, final int x, final int z) {
		return reach(island, x, z) <= 1.0;
	}

	/** Whether a column is the outermost band of an island's top, where its parapet stands. */
	public static boolean rim(final Island island, final int x, final int z) {
		if (!on(island, x, z)) {
			return false;
		}
		for (Direction way : Direction.Plane.HORIZONTAL) {
			if (!on(island, x + way.getStepX(), z + way.getStepZ())) {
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

	private static void air(final ServerLevel level, final int x, final int y0, final int z, final int y1) {
		for (int y = y0; y <= y1; y++) {
			put(level, x, y, z, Blocks.AIR);
		}
	}

	// ── the islands ──────────────────────────────────────────────

	/**
	 * A few rows of one island: its top of scorched stone and rift turf, its underside narrowing to a ragged point, rift
	 * crystal hanging from it here and there, the air above cleared, and a parapet round its edge.
	 */
	private static void rock(final ServerLevel level, final Island island, final int z0, final int z1) {
		int depth = (int) Math.round(island.radius() * 1.4) + 4;
		for (int z = z0; z <= z1; z++) {
			for (int x = island.x() - island.radius() - 2; x <= island.x() + island.radius() + 2; x++) {
				double r = reach(island, x, z);
				if (r > 1.0) {
					continue;
				}
				// deeper towards the middle, ragged at the bottom
				int down = (int) Math.round(depth * Math.pow(1.0 - r, 0.7) * (0.75 + 0.25 * noise(x, 0, z))) + 1;
				for (int y = island.top() - down; y < island.top(); y++) {
					double n = noise(x, y, z);
					Block rock = n < 0.12 ? Blocks.BLACKSTONE : n < 0.2 ? Blocks.TUFF : MistinnBlocks.SCORCHED_STONE;
					put(level, x, y, z, rock);
				}
				if (noise(x, 7, z) < 0.025 && down > 3) {
					put(level, x, island.top() - down - 1, z, MistinnBlocks.RIFT_CRYSTAL_BLOCK);
				}
				double n = noise(x, island.top(), z);
				Block top = r > 0.85 ? MistinnBlocks.SCORCHED_STONE : n < 0.45 ? MistinnBlocks.RIFT_TURF : n < 0.6 ? MistinnBlocks.CRIMSON_MOSS
					: MistinnBlocks.SCORCHED_STONE;
				put(level, x, island.top(), z, top);
				air(level, x, island.top() + 1, z, island.top() + 12);
				if (rim(island, x, z)) {
					put(level, x, island.top() + 1, z, PARAPET);
					put(level, x, island.top() + 2, z, PARAPET_TOP);
				} else if (top == MistinnBlocks.RIFT_TURF && noise(x, 3, z) < 0.08) {
					put(level, x, island.top() + 1, z, MistinnBlocks.CRIMSON_MOSS_CARPET);
				}
			}
		}
	}

	/**
	 * The ring walk: what is left of the walkway that ran round the foundation, a broad deck along its east edge with the
	 * near way out on it, its rails long gone and a parapet in their place.
	 */
	private static void ringWalk(final ServerLevel level) {
		int y = FOUNDATION.top();
		BlockPos c = RING_EXIT.centre();
		for (int x = c.getX() - 4; x <= c.getX() + 4; x++) {
			for (int z = c.getZ() - 6; z <= c.getZ() + 6; z++) {
				if (on(FOUNDATION, x, z) && !rim(FOUNDATION, x, z)) {
					put(level, x, y, z, Math.abs(z - c.getZ()) == 6 || Math.abs(x - c.getX()) == 4 ? OX_CUT : DECK);
				}
			}
		}
		put(level, c.getX(), y, c.getZ(), MistinnBlocks.RIFT_CRYSTAL_BLOCK);
		// stubs of the old rails along it
		for (int z = c.getZ() - 6; z <= c.getZ() + 6; z += 4) {
			put(level, c.getX() - 4, y + 1, z, OX_BLOCK);
			put(level, c.getX() - 4, y + 2, z, Blocks.LIGHTNING_ROD.waxed().oxidized());
		}
	}

	/**
	 * A bridge from one island to another, three wide with a parapet each side: straight from {@code (x0, z0)} on the first
	 * island along x to the corner, then along z to {@code (x1, z1)} on the second, climbing by stairs on its longer straight
	 * where the two stand at different heights; the corner is a square landing. Where it meets each island the parapet
	 * there is opened. A broken one has one cell gone, across its whole width, on its last straight: a jump.
	 */
	private static void bridge(final ServerLevel level, final Island from, final int x0, final int z0, final Island to, final int x1, final int z1,
		final boolean broken) {
		int stepX = Integer.signum(x1 - x0);
		int stepZ = Integer.signum(z1 - z0);
		int legX = Math.abs(x1 - x0);
		int legZ = Math.abs(z1 - z0);
		int n = legX + legZ + 1;
		int rise = to.top() - from.top();
		int climb = Math.abs(rise);
		// the climb goes in the middle of the longer straight, clear of the corner
		boolean climbOnX = legX >= legZ;
		int legStart = climbOnX ? 0 : legX + 1;
		int legLength = climbOnX ? legX : legZ;
		int startClimb = legStart + Math.max(1, (legLength - climb) / 2);
		for (int i = 0; i < n; i++) {
			boolean alongX = i < legX || legZ == 0;
			int cx = i <= legX ? x0 + stepX * i : x1;
			int cz = i <= legX ? z0 : z0 + stepZ * (i - legX);
			int done = Math.max(0, Math.min(climb, i - startClimb + 1));
			int floor = from.top() + Integer.signum(rise) * done;
			boolean climbing = rise != 0 && i >= startClimb && i < startClimb + climb;
			Direction up = alongX ? (stepX * Integer.signum(rise) > 0 ? Direction.EAST : Direction.WEST)
				: (stepZ * Integer.signum(rise) > 0 ? Direction.SOUTH : Direction.NORTH);
			boolean corner = i == legX && legX > 0 && legZ > 0;
			boolean gap = broken && !alongX && cz == GAP_Z;
			for (int u = -2; u <= 2; u++) {
				for (int v = corner ? -2 : 0; v <= (corner ? 2 : 0); v++) {
					int bx = corner ? cx + u : alongX ? cx : cx + u;
					int bz = corner ? cz + v : alongX ? cz + u : cz;
					if (on(from, bx, bz) && !rim(from, bx, bz) || on(to, bx, bz) && !rim(to, bx, bz)) {
						continue;
					}
					if (gap) {
						for (int y = floor - 1; y <= floor + 3; y++) {
							put(level, bx, y, bz, Blocks.AIR);
						}
						continue;
					}
					boolean edge;
					if (corner) {
						// the landing's outer sides keep their parapet; the sides the two straights come in by are open
						boolean backX = u == -2 * stepX && Math.abs(v) < 2;
						boolean onZ = v == 2 * stepZ && Math.abs(u) < 2;
						edge = (Math.abs(u) == 2 || Math.abs(v) == 2) && !backX && !onZ;
					} else {
						edge = Math.abs(u) == 2;
					}
					air(level, bx, floor + 1, bz, floor + 4);
					// the sides keep their parapet right on to the islands, where it meets theirs
					if (edge) {
						put(level, bx, floor, bz, DECK);
						put(level, bx, floor + 1, bz, PARAPET);
						put(level, bx, floor + 2, bz, PARAPET_TOP);
					} else {
						BlockState step = climbing ? Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up)
							: (noise(bx, floor, bz) < 0.15 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : DECK).defaultBlockState();
						put(level, bx, floor, bz, step);
						put(level, bx, floor - 1, bz, Blocks.BLACKSTONE);
					}
				}
			}
			// copper ribs under it every few blocks, hanging down into the void
			if (i % 5 == 2 && !corner && !gap) {
				for (int u = -2; u <= 2; u += 4) {
					int bx = alongX ? cx : cx + u;
					int bz = alongX ? cz + u : cz;
					if (!on(from, bx, bz) && !on(to, bx, bz)) {
						put(level, bx, floor - 2, bz, OX_GRATE);
						put(level, bx, floor - 3, bz, Blocks.LIGHTNING_ROD.waxed().oxidized().defaultBlockState()
							.setValue(net.minecraft.world.level.block.LightningRodBlock.FACING, Direction.DOWN));
					}
				}
			}
		}
	}

	/** On the islands: broken copper arches, toppled instrument housings, the stumps of the old frame. */
	private static void ruins(final ServerLevel level) {
		for (Island island : List.of(WEST_LOW, WEST_HIGH, EAST_LOW, EAST_HIGH, HUB)) {
			int y = island.top() + 1;
			// a broken arch across the middle
			int x = island.x() - 3;
			int z = island.z() + (island.radius() > 8 ? 3 : 1);
			for (int h = 0; h < 5; h++) {
				put(level, x, y + h, z, h == 4 ? OX_CUT : OX_BLOCK);
			}
			put(level, x + 1, y + 4, z, OX_CUT);
			put(level, x + 2, y + 4, z, OX_GRATE);
			put(level, x + 6, y, z, OX_BLOCK);
			put(level, x + 6, y + 1, z, OX_GRATE);
			// a fallen housing
			put(level, island.x() + 2, y, island.z() - 3, WEATHERED);
			put(level, island.x() + 3, y, island.z() - 3, OX_GRATE);
			put(level, island.x() + 2, y, island.z() - 2, Blocks.TINTED_GLASS);
		}
		// the foundation: the old floor of the observatory's base, cracked, with the stumps of its frame
		int y = FOUNDATION.top();
		for (int x = -9; x <= 9; x++) {
			for (int z = 36; z <= 52; z++) {
				if (noise(x, y, z) < 0.7) {
					put(level, x, y, z, noise(x, 1, z) < 0.2 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : DECK);
				}
			}
		}
		for (int[] stump : new int[][] {{-9, 36}, {9, 36}, {-9, 52}, {9, 52}}) {
			int height = 3 + (int) (noise(stump[0], 0, stump[1]) * 5);
			for (int h = 1; h <= height; h++) {
				put(level, stump[0], y + h, stump[1], h == height ? OX_GRATE : OX_BLOCK);
			}
		}
	}

	/** The observatory's deck: an inlaid ring round the lens, and its dome's ribs, broken, curving up over it. */
	private static void observatory(final ServerLevel level) {
		Island o = OBSERVATORY;
		int y = o.top();
		for (int x = o.x() - o.radius(); x <= o.x() + o.radius(); x++) {
			for (int z = o.z() - o.radius(); z <= o.z() + o.radius(); z++) {
				if (!on(o, x, z) || rim(o, x, z)) {
					continue;
				}
				double d = Math.hypot(x - o.x(), z - o.z());
				put(level, x, y, z, Math.abs(d - 6.0) < 0.6 ? OX_CUT : Math.abs(d - 9.5) < 0.6 ? Blocks.POLISHED_BLACKSTONE : DECK);
			}
		}
		// eight ribs of the dome, each standing up from the deck's edge and bending in over it; four broken off short
		int ribs = 8;
		for (int i = 0; i < ribs; i++) {
			double angle = i * Math.PI * 2.0 / ribs + Math.PI / ribs;
			int length = i % 2 == 0 ? 14 : 6;
			for (int s = 0; s < length; s++) {
				double t = s / 14.0;
				double r = 10.0 * Math.cos(t * Math.PI / 2.0);
				int h = (int) Math.round(14.0 * Math.sin(t * Math.PI / 2.0));
				int rx = o.x() + (int) Math.round(Math.cos(angle) * r);
				int rz = o.z() + (int) Math.round(Math.sin(angle) * r);
				put(level, rx, y + 1 + h, rz, s % 3 == 0 ? OX_BLOCK : OX_GRATE);
			}
		}
	}

	/** Shida's sky lens: a great copper ring on a pillar, tilted up at the tear, its glass dark. */
	private static void lens(final ServerLevel level) {
		int x0 = LENS.getX();
		int y0 = LENS.getY();
		int z0 = LENS.getZ();
		for (int h = 0; h < 5; h++) {
			put(level, x0, y0 + h, z0, h == 0 ? OX_BLOCK : Blocks.POLISHED_BLACKSTONE_WALL);
		}
		// the ring, in the x-y plane leaning back to the north: four blocks out
		for (int a = 0; a < 32; a++) {
			double angle = a * Math.PI * 2.0 / 32;
			int dx = (int) Math.round(Math.cos(angle) * 4.0);
			int dy = (int) Math.round(Math.sin(angle) * 4.0);
			put(level, x0 + dx, y0 + 9 + dy, z0 - Math.max(0, dy) / 2, OX_CUT);
		}
		for (int dx = -3; dx <= 3; dx++) {
			for (int dy = -3; dy <= 3; dy++) {
				if (dx * dx + dy * dy <= 9) {
					put(level, x0 + dx, y0 + 9 + dy, z0 - Math.max(0, dy) / 2, Blocks.TINTED_GLASS);
				}
			}
		}
	}

	/**
	 * The tear: a broad ragged band of rift crystal and weeping obsidian hung in the sky over the observatory, three deep,
	 * open in the middle, with crystal hanging from its underside.
	 */
	private static void tear(final ServerLevel level, final int x0, final int x1) {
		for (int x = x0; x <= x1; x++) {
			for (int z = TEAR.getZ() - TEAR_RZ - 3; z <= TEAR.getZ() + TEAR_RZ + 3; z++) {
				double nx = (x - TEAR.getX()) / (double) TEAR_RX;
				double nz = (z - TEAR.getZ()) / (double) TEAR_RZ;
				double r = Math.sqrt(nx * nx + nz * nz) + 0.18 * (noise(x, 0, z) - 0.5);
				if (r < 0.62 || r > 1.08) {
					continue;
				}
				// thickest in the middle of the band, ragged at both its edges
				int thick = r > 0.72 && r < 0.98 ? 3 : 1;
				for (int dy = 0; dy < thick; dy++) {
					double n = noise(x, dy, z);
					put(level, x, TEAR.getY() + dy, z, r < 0.72 ? Blocks.CRYING_OBSIDIAN : n < 0.25 ? Blocks.CRYING_OBSIDIAN
						: MistinnBlocks.RIFT_CRYSTAL_BLOCK);
				}
				if (noise(x, 1, z) < 0.35) {
					put(level, x, TEAR.getY() - 1, z, MistinnBlocks.RIFT_CRYSTAL_CLUSTER.defaultBlockState()
						.setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, Direction.DOWN));
				}
			}
		}
	}

	/** Loose pieces of rock and copper drifting about the islands, out of reach. */
	private static void debris(final ServerLevel level) {
		int[][] pieces = {{-52, 74, 40}, {50, 82, 48}, {-56, 88, -50}, {54, 90, -60}, {-20, 104, -40}, {24, 100, 0}, {-46, 58, -8}, {46, 60, -2},
			{0, 70, 8}, {-24, 112, -96}, {26, 108, -100}};
		for (int[] p : pieces) {
			int size = 1 + (int) (noise(p[0], p[1], p[2]) * 3);
			for (int dx = -size; dx <= size; dx++) {
				for (int dy = -size; dy <= 0; dy++) {
					for (int dz = -size; dz <= size; dz++) {
						if (dx * dx + dy * dy * 2 + dz * dz <= size * size + 1) {
							put(level, p[0] + dx, p[1] + dy, p[2] + dz, noise(dx, dy, dz) < 0.2 ? OX_BLOCK : MistinnBlocks.SCORCHED_STONE);
						}
					}
				}
			}
		}
	}

	/** Soul lanterns on posts along the bridges' landings and about the islands; the tear gives the rest. */
	private static void lights(final ServerLevel level) {
		for (Island island : ISLANDS) {
			for (int i = 0; i < 4; i++) {
				double angle = i * Math.PI / 2.0 + Math.PI / 4.0;
				int x = island.x() + (int) Math.round(Math.cos(angle) * island.radius() * 0.6);
				int z = island.z() + (int) Math.round(Math.sin(angle) * island.radius() * 0.6);
				put(level, x, island.top() + 1, z, Blocks.POLISHED_BLACKSTONE_WALL);
				put(level, x, island.top() + 2, z, Blocks.POLISHED_BLACKSTONE_WALL);
				put(level, x, island.top() + 3, z, Blocks.SOUL_LANTERN);
			}
		}
	}

	/** The crates about the islands, the lockers on the deck, and the safe by the lens. */
	private static void containers(final ServerLevel level) {
		Builder b = new Builder(level, BlockPos.ZERO, level.getRandom());
		Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
		for (int i = 0; i < CRATES.size(); i++) {
			BlockPos at = CRATES.get(i);
			b.facing(at.getX(), at.getY(), at.getZ(), Blocks.BARREL, sides[i % sides.length]);
		}
		for (BlockPos at : LOCKERS) {
			b.facing(at.getX(), at.getY(), at.getZ(), Blocks.BARREL, Direction.SOUTH);
		}
		b.facing(SAFE.getX(), SAFE.getY(), SAFE.getZ(), Blocks.CHEST, Direction.SOUTH);
		b.settle();
	}
}
