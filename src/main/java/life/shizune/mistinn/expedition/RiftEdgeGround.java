package life.shizune.mistinn.expedition;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.rift.RiftChild;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import static life.shizune.mistinn.expedition.RiftEdgeBuild.bridge;
import static life.shizune.mistinn.expedition.RiftEdgeBuild.rock;
import static life.shizune.mistinn.expedition.RiftEdgeBuild.tear;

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
	static final int TEAR_RX = 48;
	static final int TEAR_RZ = 18;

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
	static final Block OX_CUT = Blocks.CUT_COPPER.waxed().oxidized();
	static final Block OX_GRATE = Blocks.COPPER_GRATE.waxed().oxidized();
	static final Block OX_BLOCK = Blocks.COPPER_BLOCK.waxed().oxidized();
	static final Block WEATHERED = Blocks.COPPER_BLOCK.waxed().weathered();
	static final Block DECK = Blocks.POLISHED_BLACKSTONE_BRICKS;
	static final Block PARAPET = Blocks.POLISHED_BLACKSTONE_BRICKS;
	static final Block PARAPET_TOP = Blocks.POLISHED_BLACKSTONE_BRICK_WALL;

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
		plan.add(RiftEdgeBuild::ringWalk);
		plan.add(level -> bridge(level, FOUNDATION, -14, 34, WEST_LOW, -34, 18, false));
		plan.add(level -> bridge(level, WEST_LOW, -36, 10, WEST_HIGH, -36, -18, false));
		plan.add(level -> bridge(level, WEST_HIGH, -34, -24, HUB, -6, -38, true));
		plan.add(level -> bridge(level, FOUNDATION, 14, 34, EAST_LOW, 34, 18, false));
		plan.add(level -> bridge(level, EAST_LOW, 36, 10, EAST_HIGH, 36, -18, false));
		plan.add(level -> bridge(level, EAST_HIGH, 34, -24, HUB, 6, -38, false));
		plan.add(level -> bridge(level, HUB, 0, -44, OBSERVATORY, 0, -76, false));
		plan.add(RiftEdgeBuild::ruins);
		plan.add(RiftEdgeBuild::observatory);
		plan.add(RiftEdgeBuild::lens);
		for (int x = TEAR.getX() - TEAR_RX - 3; x <= TEAR.getX() + TEAR_RX + 3; x += 12) {
			int from = x;
			plan.add(level -> tear(level, from, Math.min(from + 11, TEAR.getX() + TEAR_RX + 3)));
		}
		plan.add(RiftEdgeBuild::debris);
		plan.add(RiftEdgeBuild::lights);
		plan.add(RiftEdgeBuild::containers);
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

	static double noise(final int x, final int y, final int z) {
		long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L;
		h ^= h >>> 13;
		h *= 0x5bd1e995L;
		h ^= h >>> 15;
		return (h & 0xFFFFL) / 65536.0;
	}

	static void put(final ServerLevel level, final int x, final int y, final int z, final BlockState state) {
		level.setBlock(new BlockPos(x, y, z), state, FLAGS);
	}

	static void put(final ServerLevel level, final int x, final int y, final int z, final Block block) {
		put(level, x, y, z, block.defaultBlockState());
	}

	static void air(final ServerLevel level, final int x, final int y0, final int z, final int y1) {
		for (int y = y0; y <= y1; y++) {
			put(level, x, y, z, Blocks.AIR);
		}
	}
}
