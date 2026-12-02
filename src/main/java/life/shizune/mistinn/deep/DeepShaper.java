package life.shizune.mistinn.deep;

import life.shizune.mistinn.registry.MistinnBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * How the two places take the ground they lie on, column by column and only where nature put things.
 *
 * <p>The Salt Embers: every face of the Nether's rock open to the air is crusted with salt cinder a block or two deep
 * (inside, the netherrack stays); soul sand and soul soil become white salt crust, magma the rust vents, and the
 * crimson and warped growth is gone. Salt stalks rise from the floor and salt drips hang from the roof, the floor near
 * the middle lies under crust, and rusted chains hang from the roof there.
 *
 * <p>The Rust Reef: the end stone becomes rust tide stone, its tops under verdigris moss where chain kelp grows, and
 * now and then a pillar of the anchor's iron stands on it. Round the anchor, islands of the reef hang in the void.
 */
final class DeepShaper {
	private static final int FLAGS = Block.UPDATE_CLIENTS;
	/** How deep under its open faces the Nether's rock is crusted. */
	private static final int CRUST = 2;
	/** The top of the Nether's open ground, under its roof of bedrock. */
	private static final int NETHER_TOP = 125;
	/** The heights the End's islands lie between. */
	private static final int END_LOW = 0;
	private static final int END_HIGH = 110;
	private static final double STALK = 0.05;
	private static final double DRIP = 0.045;
	private static final double CHAIN = 0.004;
	private static final double KELP = 0.08;
	/** How likely a chunk of a far reef is to hold a pillar of the anchor's iron. */
	private static final double PILLAR = 1.0 / 14.0;
	/** The islands round the anchor: how many, and how far out from the reef's middle. */
	private static final int ISLANDS = 9;
	private static final int ISLAND_NEAR = 14;
	private static final int ISLAND_FAR = 40;

	private DeepShaper() {
	}

	// ── The Salt Embers ───────────────────────────────────────────

	/** Crusts one column of the Salt Embers. */
	static void embers(final ServerLevel level, final LevelChunk chunk, final DeepPlaces.Place place, final long seed, final int x, final int z) {
		double reach = place.distance(x, z) / place.radius();
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int y = level.getMinY() + 1; y <= NETHER_TOP; y++) {
			at.set(x, y, z);
			BlockState state = chunk.getBlockState(at);
			BlockState into = embered(state);
			if (into == null) {
				continue;
			}
			if (into.isAir()) {
				level.setBlock(at, into, FLAGS);
				continue;
			}
			if (!open(chunk, x, y, z)) {
				continue;
			}
			boolean floor = chunk.getBlockState(at.setY(y + 1)).isAir();
			boolean roof = chunk.getBlockState(at.setY(y - 1)).isAir();
			at.setY(y);
			double r = roll(seed, x, y, z);
			if (floor && into.is(MistinnBlocks.SALT_CINDER) && reach < 0.6 && r > 0.55) {
				into = MistinnBlocks.SALT_CRUST.defaultBlockState();
			} else if (floor && into.is(MistinnBlocks.SALT_CINDER) && r > 0.97) {
				into = MistinnBlocks.RUST_VENT.defaultBlockState();
			}
			level.setBlock(at, into, FLAGS);
			if (floor && r < STALK) {
				level.setBlock(at.setY(y + 1), MistinnBlocks.SALT_STALK.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP), FLAGS);
			}
			if (roof && r > 1.0 - DRIP) {
				level.setBlock(at.setY(y - 1), MistinnBlocks.SALT_DRIP.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.DOWN), FLAGS);
			}
			if (roof && reach < 0.5 && roll(seed ^ 0x43, x, 0, z) < CHAIN) {
				chain(level, chunk, x, y - 1, z, 3 + (int) (roll(seed, x, 1, z) * 7));
			}
		}
	}

	/** What the salt makes of a block of the Nether: null where it stays. */
	private static BlockState embered(final BlockState state) {
		if (state.is(Blocks.NETHERRACK) || state.is(BlockTags.NYLIUM) || state.is(BlockTags.WART_BLOCKS)) {
			return MistinnBlocks.SALT_CINDER.defaultBlockState();
		}
		if (state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL)) {
			return MistinnBlocks.SALT_CRUST.defaultBlockState();
		}
		if (state.is(Blocks.MAGMA_BLOCK)) {
			return MistinnBlocks.RUST_VENT.defaultBlockState();
		}
		if (state.is(Blocks.CRIMSON_ROOTS) || state.is(Blocks.WARPED_ROOTS) || state.is(Blocks.NETHER_SPROUTS) || state.is(Blocks.CRIMSON_FUNGUS)
			|| state.is(Blocks.WARPED_FUNGUS) || state.is(Blocks.WEEPING_VINES) || state.is(Blocks.WEEPING_VINES_PLANT)
			|| state.is(Blocks.TWISTING_VINES) || state.is(Blocks.TWISTING_VINES_PLANT)) {
			return Blocks.AIR.defaultBlockState();
		}
		if (state.is(Blocks.CRIMSON_STEM) || state.is(Blocks.WARPED_STEM) || state.is(Blocks.CRIMSON_HYPHAE) || state.is(Blocks.WARPED_HYPHAE)) {
			// the great fungi stand dead, pale as bone
			return Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
		}
		return null;
	}

	/** Whether a block lies within the crust of an open face: air near it in the column, or beside it in this chunk. */
	private static boolean open(final LevelChunk chunk, final int x, final int y, final int z) {
		BlockPos.MutableBlockPos near = new BlockPos.MutableBlockPos();
		for (int dy = -CRUST; dy <= CRUST; dy++) {
			if (dy != 0 && chunk.getBlockState(near.set(x, y + dy, z)).isAir()) {
				return true;
			}
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			int nx = x + side.getStepX();
			int nz = z + side.getStepZ();
			if ((nx >> 4) == chunk.getPos().x() && (nz >> 4) == chunk.getPos().z() && chunk.getBlockState(near.set(nx, y, nz)).isAir()) {
				return true;
			}
		}
		return false;
	}

	/** A rusted chain hanging from the roof into the air below it. */
	private static void chain(final ServerLevel level, final LevelChunk chunk, final int x, final int from, final int z, final int length) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		BlockState link = Blocks.IRON_CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
		for (int y = from; y > from - length && chunk.getBlockState(at.set(x, y, z)).isAir(); y--) {
			level.setBlock(at, link, FLAGS);
		}
	}

	// ── The Rust Reef ─────────────────────────────────────────────

	/** Stains one column of a reef. */
	static void reef(final ServerLevel level, final LevelChunk chunk, final long seed, final int x, final int z) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int y = END_HIGH; y >= END_LOW; y--) {
			BlockState state = chunk.getBlockState(at.set(x, y, z));
			if (!state.is(Blocks.END_STONE)) {
				continue;
			}
			boolean top = chunk.getBlockState(at.setY(y + 1)).isAir();
			at.setY(y);
			// the moss lies in patches, thickest where the rust is oldest
			boolean moss = top && patch(seed, x, z) > 0.32;
			level.setBlock(at, moss ? MistinnBlocks.TIDE_MOSS.defaultBlockState() : MistinnBlocks.RUST_TIDE_STONE.defaultBlockState(), FLAGS);
			if (moss && roll(seed, x, y, z) < KELP && chunk.getBlockState(at.setY(y + 2)).isAir()) {
				level.setBlock(at.setY(y + 1), MistinnBlocks.CHAIN_KELP.defaultBlockState(), FLAGS);
			}
		}
	}

	/** Now and then a pillar of the anchor's iron stands on a far reef, a length of chain on top. */
	static void pillar(final ServerLevel level, final LevelChunk chunk, final long seed) {
		int x = chunk.getPos().getMinBlockX() + 4 + (int) (roll(seed, chunk.getPos().x(), 7, chunk.getPos().z()) * 8);
		int z = chunk.getPos().getMinBlockZ() + 4 + (int) (roll(seed, chunk.getPos().z(), 9, chunk.getPos().x()) * 8);
		if (roll(seed ^ 0x50, chunk.getPos().x(), 0, chunk.getPos().z()) >= PILLAR) {
			return;
		}
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int y = END_HIGH; y >= END_LOW; y--) {
			BlockState state = chunk.getBlockState(at.set(x, y, z));
			if (state.isAir() || state.is(MistinnBlocks.CHAIN_KELP)) {
				continue;
			}
			if (!state.is(MistinnBlocks.TIDE_MOSS) && !state.is(MistinnBlocks.RUST_TIDE_STONE)) {
				return;
			}
			int height = 3 + (int) (roll(seed, x, y, z) * 5);
			for (int dy = 1; dy <= height; dy++) {
				level.setBlock(at.set(x, y + dy, z), MistinnBlocks.ANCHOR_IRON.defaultBlockState(), FLAGS);
			}
			BlockState link = Blocks.IRON_CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
			level.setBlock(at.set(x, y + height + 1, z), link, FLAGS);
			level.setBlock(at.set(x, y + height + 2, z), link, FLAGS);
			return;
		}
	}

	/** The islands of the reef round the anchor, as much of each as lies in this chunk; they fill only the void. */
	static void islands(final ServerLevel level, final LevelChunk chunk, final DeepPlaces.Place reef, final long seed) {
		int x0 = chunk.getPos().getMinBlockX();
		int z0 = chunk.getPos().getMinBlockZ();
		for (int i = 0; i < ISLANDS; i++) {
			double angle = roll(seed, i, 11, 0) * Math.PI * 2.0;
			double far = ISLAND_NEAR + roll(seed, i, 13, 0) * (ISLAND_FAR - ISLAND_NEAR);
			int cx = reef.x() + (int) Math.round(Math.cos(angle) * far);
			int cz = reef.z() + (int) Math.round(Math.sin(angle) * far);
			// the way from the landing and the anchor's own platform stay clear
			if (cx < 122 && Math.abs(cz) < 7 || Math.hypot(cx - 124, cz) < 12) {
				continue;
			}
			int radius = 3 + (int) (roll(seed, i, 17, 0) * 4);
			int top = 40 + (int) (roll(seed, i, 19, 0) * 16);
			int depth = 3 + radius / 2;
			if (cx + radius < x0 || cx - radius > x0 + 15 || cz + radius < z0 || cz - radius > z0 + 15) {
				continue;
			}
			island(level, chunk, seed, cx, top, cz, radius, depth);
		}
	}

	private static void island(final ServerLevel level, final LevelChunk chunk, final long seed, final int cx, final int top, final int cz, final int radius,
		final int depth) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		int x0 = chunk.getPos().getMinBlockX();
		int z0 = chunk.getPos().getMinBlockZ();
		for (int x = Math.max(x0, cx - radius); x <= Math.min(x0 + 15, cx + radius); x++) {
			for (int z = Math.max(z0, cz - radius); z <= Math.min(z0 + 15, cz + radius); z++) {
				double d = Math.hypot(x - cx, z - cz) / (radius + 0.5);
				if (d > 1.0) {
					continue;
				}
				int under = (int) Math.round(depth * (1.0 - d * d)) + (roll(seed, x, top, z) < 0.3 ? 1 : 0);
				for (int y = top; y >= top - under; y--) {
					if (!chunk.getBlockState(at.set(x, y, z)).isAir()) {
						continue;
					}
					boolean moss = y == top && patch(seed, x, z) > 0.2;
					level.setBlock(at, moss ? MistinnBlocks.TIDE_MOSS.defaultBlockState() : MistinnBlocks.RUST_TIDE_STONE.defaultBlockState(), FLAGS);
				}
				if (roll(seed, x, top + 1, z) < KELP * 2.0 && chunk.getBlockState(at.set(x, top + 1, z)).isAir()) {
					level.setBlock(at, MistinnBlocks.CHAIN_KELP.defaultBlockState(), FLAGS);
				}
			}
		}
		// a chain hangs under each island, as if it had been torn from the anchor's
		if (cx >> 4 == chunk.getPos().x() && cz >> 4 == chunk.getPos().z()) {
			chain(level, chunk, cx, top - depth - 1, cz, 4 + (int) (roll(seed, cx, top, cz) * 8));
		}
	}

	// ── Chance, fixed by place ────────────────────────────────────

	/** A number in [0, 1) fixed by the world and the block, so a place comes out the same however its chunks load. */
	static double roll(final long seed, final int x, final int y, final int z) {
		long h = Mth.getSeed(x, y, z) ^ seed * 0x9E3779B97F4A7C15L;
		h ^= h >>> 33;
		h *= 0xFF51AFD7ED558CCDL;
		h ^= h >>> 33;
		return (h >>> 11) * 0x1.0p-53;
	}

	/** A soft patchiness across the ground, so moss and crust lie in patches and not in single blocks. */
	private static double patch(final long seed, final int x, final int z) {
		double total = 0.0;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				total += roll(seed ^ 0x70, (x >> 2) + dx, 0, (z >> 2) + dz);
			}
		}
		return total / 9.0;
	}
}
