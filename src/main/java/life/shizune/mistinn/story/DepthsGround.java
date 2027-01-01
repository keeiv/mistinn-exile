package life.shizune.mistinn.story;

import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.world.SaltWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Builds the places of chapters 6 and 7: the shaft beside the salt works, the salt vein in the Nether, the anchor in the End. */
final class DepthsGround {
	/** How far beyond the salt works' wall the shaft opens. */
	private static final int SHAFT_OUT = SaltWorks.YARD + 6;
	/** How many steps the shaft goes down. */
	private static final int SHAFT_STEPS = 12;
	/** How far the tunnel out of the vein runs toward where the hunter came in. */
	private static final int TUNNEL = 48;
	/** How far from its middle the vein reaches, with the tunnel out of it. */
	static final int VEIN_GROUND = TUNNEL + 4;
	/** The vein's cavern: its half width and half height. */
	private static final int VEIN_R = 14;
	private static final int VEIN_H = 9;
	/** Where the End's landing platform stands: the anchor's platform is out past it along +x. */
	private static final BlockPos LANDING = new BlockPos(100, 48, 0);
	/** The middle of the anchor's platform, and where the anchor itself stands on it. */
	static final BlockPos ANCHOR_PLATFORM = new BlockPos(122, 48, 0);
	static final BlockPos ANCHOR = new BlockPos(124, 49, 0);
	/** How far down the anchor's chain hangs: into the void when it holds, a short broken end when it gave way. */
	private static final int CHAIN_TAUT = 40;
	private static final int CHAIN_BROKEN = 6;

	private static final BlockState RUST = MistinnBlocks.ANCHOR_IRON.defaultBlockState();
	private static final BlockState RUST_EDGE = Blocks.DYED_TERRACOTTA.orange().defaultBlockState();

	private DepthsGround() {
	}

	/**
	 * The shaft: steps down beside the salt works' wall to a chamber with an unlit obsidian gate, a flint and steel in a
	 * chest by it. Returns the middle of the gate, where the objective points.
	 */
	static BlockPos shaft(final ServerLevel level, final BlockPos works, final RandomSource random) {
		int x = works.getX() + SHAFT_OUT;
		int z = works.getZ();
		// the works lie far out, so its chunk may not be loaded yet; an unloaded chunk reports the world's floor
		level.getChunk(x >> 4, z >> 4);
		int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
		// a shallow world (a flat one) keeps the chamber above its floor: under it the gate would stand in nothing
		int steps = Math.clamp(top - (level.getMinY() + 2), 1, SHAFT_STEPS);
		BlockState wall = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
		BlockState step = Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST);
		for (int i = 0; i < steps; i++) {
			int y = top - i;
			for (int dz = -2; dz <= 2; dz++) {
				boolean side = Math.abs(dz) == 2;
				put(level, x + i, y - 1, z + dz, wall);
				put(level, x + i, y, z + dz, side ? wall : step);
				for (int dy = 1; dy <= 4; dy++) {
					// the sides rise as walls under ground; at the top they stay open to the air
					put(level, x + i, y + dy, z + dz, side && y + dy <= top - 1 ? salted(wall, random) : Blocks.AIR.defaultBlockState());
				}
				if (y + 5 < top) {
					put(level, x + i, y + 5, z + dz, wall);
				}
			}
		}
		int x0 = x + steps;
		int floor = top - steps;
		for (int dx = 0; dx <= 6; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				for (int dy = 0; dy <= 6; dy++) {
					boolean shell = dx == 6 || Math.abs(dz) == 3 || dy == 0 || dy == 6;
					BlockState state = !shell ? Blocks.AIR.defaultBlockState() : dy == 0 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : salted(wall, random);
					put(level, x0 + dx, floor + dy, z + dz, state);
				}
			}
		}
		// the gate across the chamber's far end: four wide, five high, its middle open
		int gx = x0 + 5;
		for (int dz = -2; dz <= 1; dz++) {
			for (int dy = 0; dy <= 4; dy++) {
				boolean frame = dz == -2 || dz == 1 || dy == 0 || dy == 4;
				put(level, gx, floor + dy, z + dz, frame ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.AIR.defaultBlockState());
			}
		}
		put(level, x0 + 1, floor + 1, z - 2, Blocks.LANTERN.defaultBlockState());
		put(level, x0 + 1, floor + 1, z + 2, Blocks.LANTERN.defaultBlockState());
		chest(level, new BlockPos(x0 + 3, floor + 1, z + 2), new ItemStack(Items.FLINT_AND_STEEL));
		return new BlockPos(gx, floor + 1, z);
	}

	/**
	 * The salt vein: a cavern in the Nether under {@code centre} (the heart of the Salt Embers), ribs of salt through its
	 * salt-cinder walls, rusted chains hanging from its roof, the glowing heart on a pedestal in its middle, an earlier
	 * hunter's pack by it, and a tunnel out toward {@code from}, where the hunter came in. Returns the heart.
	 */
	static BlockPos vein(final ServerLevel level, final BlockPos centre, final BlockPos from, final RandomSource random) {
		int cx = centre.getX();
		int cz = centre.getZ();
		int cy = Math.clamp(centre.getY(), 52, 92);
		int floor = cy - VEIN_H + 3;
		for (int dx = -VEIN_R - 3; dx <= VEIN_R + 3; dx++) {
			for (int dz = -VEIN_R - 3; dz <= VEIN_R + 3; dz++) {
				for (int dy = -VEIN_H - 3; dy <= VEIN_H + 3; dy++) {
					double d = sq(dx / (double) VEIN_R) + sq(dy / (double) VEIN_H) + sq(dz / (double) VEIN_R);
					int y = cy + dy;
					BlockPos at = new BlockPos(cx + dx, y, cz + dz);
					if (y <= floor && d < 1.35) {
						put(level, at, y == floor ? MistinnBlocks.SALT_CRUST.defaultBlockState() : MistinnBlocks.SALT_CINDER.defaultBlockState());
					} else if (d < 1.0) {
						put(level, at, Blocks.AIR.defaultBlockState());
					} else if (d < 1.35) {
						double around = Math.atan2(dz, dx);
						boolean rib = Math.abs(Math.sin(around * 5.0 + dy * 0.28)) < 0.24;
						put(level, at, rib ? MistinnBlocks.SALT_CRUST.defaultBlockState() : MistinnBlocks.SALT_CINDER.defaultBlockState());
					}
				}
			}
		}
		// chains from the roof: the salt goes up these
		for (int i = 0; i < 12; i++) {
			int dx = random.nextIntBetweenInclusive(-VEIN_R + 4, VEIN_R - 4);
			int dz = random.nextIntBetweenInclusive(-VEIN_R + 4, VEIN_R - 4);
			double left = 1.0 - sq(dx / (double) VEIN_R) - sq(dz / (double) VEIN_R);
			if (left <= 0.1) {
				continue;
			}
			int roof = cy + (int) Math.floor(VEIN_H * Math.sqrt(left));
			int length = random.nextIntBetweenInclusive(3, Math.max(3, roof - floor - 4));
			for (int y = roof + 3; y > roof - length; y--) {
				put(level, cx + dx, y, cz + dz, Blocks.IRON_CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y));
			}
		}
		// the heart on its pedestal
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				put(level, cx + dx, floor + 1, cz + dz, MistinnBlocks.SALT_CRUST.defaultBlockState());
			}
		}
		BlockPos heart = new BlockPos(cx, floor + 2, cz);
		put(level, heart, Blocks.SEA_LANTERN.defaultBlockState());
		chest(level, new BlockPos(cx + 5, floor + 1, cz + 3), new ItemStack(Items.ENDER_EYE, 12), new ItemStack(Items.BREAD, 4));
		tunnel(level, new BlockPos(cx, floor, cz), from);
		return heart;
	}

	/** A way from the vein's floor out toward where the hunter came in, at most {@link #TUNNEL} long: three wide and high, its floor solid, lava kept out. */
	private static void tunnel(final ServerLevel level, final BlockPos vein, final BlockPos to) {
		double dx = to.getX() - vein.getX();
		double dz = to.getZ() - vein.getZ();
		double full = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
		double length = Math.min(TUNNEL, full);
		int start = VEIN_R - 2;
		for (int t = start; t <= length; t++) {
			double along = (t - start) / Math.max(1.0, length - start);
			int x = (int) Math.round(vein.getX() + dx / full * t);
			int z = (int) Math.round(vein.getZ() + dz / full * t);
			int y = (int) Math.round(vein.getY() + (to.getY() - 1 - vein.getY()) * along);
			for (int ox = -2; ox <= 2; ox++) {
				for (int oz = -2; oz <= 2; oz++) {
					for (int oy = -1; oy <= 4; oy++) {
						BlockPos at = new BlockPos(x + ox, y + oy, z + oz);
						boolean inside = Math.abs(ox) <= 1 && Math.abs(oz) <= 1 && oy >= 1 && oy <= 3;
						if (inside) {
							put(level, at, Blocks.AIR.defaultBlockState());
						} else if (oy <= 0 && Math.abs(ox) <= 1 && Math.abs(oz) <= 1 || level.getFluidState(at).is(FluidTags.LAVA)) {
							put(level, at, MistinnBlocks.SALT_CINDER.defaultBlockState());
						}
					}
				}
			}
		}
	}

	/**
	 * The anchor beside the End's landing, amid the Rust Reef: a platform of rust tide stone out past it, a bridge to it with chains for rails, and
	 * the great rusted anchor standing on it, its chain over the edge: down into the void while it holds, a short broken
	 * end where it gave way. Returns where the anchor stands.
	 */
	static BlockPos anchor(final ServerLevel level, final boolean broken) {
		BlockPos p = ANCHOR_PLATFORM;
		for (int dx = -7; dx <= 7; dx++) {
			for (int dz = -7; dz <= 7; dz++) {
				double d = Math.sqrt(dx * dx + dz * dz);
				if (d <= 6.5) {
					put(level, p.getX() + dx, p.getY(), p.getZ() + dz, MistinnBlocks.RUST_TIDE_BRICKS.defaultBlockState());
					for (int y = p.getY() + 1; y <= p.getY() + 20; y++) {
						put(level, p.getX() + dx, y, p.getZ() + dz, Blocks.AIR.defaultBlockState());
					}
				}
				if (d <= 5.0) {
					put(level, p.getX() + dx, p.getY() - 1, p.getZ() + dz, MistinnBlocks.RUST_TIDE_STONE.defaultBlockState());
				}
				if (d <= 3.0) {
					put(level, p.getX() + dx, p.getY() - 2, p.getZ() + dz, MistinnBlocks.RUST_TIDE_STONE.defaultBlockState());
				}
			}
		}
		BlockState railX = Blocks.IRON_CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.X);
		for (int x = LANDING.getX() + 3; x <= p.getX() - 6; x++) {
			for (int dz = -1; dz <= 1; dz++) {
				put(level, x, LANDING.getY(), dz, MistinnBlocks.RUST_TIDE_BRICKS.defaultBlockState());
				put(level, x, LANDING.getY() + 1, dz, Blocks.AIR.defaultBlockState());
				put(level, x, LANDING.getY() + 2, dz, Blocks.AIR.defaultBlockState());
			}
			put(level, x, LANDING.getY() + 1, -2, railX);
			put(level, x, LANDING.getY() + 1, 2, railX);
		}
		BlockPos a = ANCHOR;
		// the crown along the platform and the arms rising from its ends to the flukes
		for (int dx = -4; dx <= 4; dx++) {
			put(level, a.getX() + dx, a.getY(), a.getZ(), Math.abs(dx) == 4 ? RUST_EDGE : RUST);
		}
		for (int side = -1; side <= 1; side += 2) {
			for (int dy = 1; dy <= 3; dy++) {
				put(level, a.getX() + side * 4, a.getY() + dy, a.getZ(), RUST);
			}
			put(level, a.getX() + side * 5, a.getY() + 3, a.getZ(), RUST_EDGE);
			put(level, a.getX() + side * 4, a.getY() + 4, a.getZ(), RUST_EDGE);
		}
		// the shank, three thick, with its stock across near the top and the ring above
		for (int dy = 1; dy <= 13; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				put(level, a.getX() + dx, a.getY() + dy, a.getZ(), dx == 0 ? RUST : RUST_EDGE);
			}
		}
		for (int dz = -5; dz <= 5; dz++) {
			put(level, a.getX(), a.getY() + 11, a.getZ() + dz, Math.abs(dz) == 5 ? RUST_EDGE : RUST);
		}
		for (int i = 0; i < 12; i++) {
			double t = i / 12.0 * Math.PI * 2.0;
			put(level, a.getX() + (int) Math.round(Math.cos(t) * 2.0), a.getY() + 16 + (int) Math.round(Math.sin(t) * 2.0), a.getZ(), RUST_EDGE);
		}
		// its chain, along the platform and over the edge
		int edge = p.getX() + 7;
		for (int x = a.getX() + 1; x <= edge; x++) {
			put(level, x, p.getY() + 1, a.getZ() + 2, railX);
		}
		int hang = broken ? CHAIN_BROKEN : CHAIN_TAUT;
		for (int y = p.getY() + 1; y > p.getY() - hang; y--) {
			put(level, edge + 1, y, a.getZ() + 2, Blocks.IRON_CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y));
		}
		return a;
	}

	/** Whether this block is part of the anchor, where giving it salt counts. */
	static boolean onAnchor(final BlockPos pos) {
		return Math.abs(pos.getX() - ANCHOR.getX()) <= 6 && Math.abs(pos.getZ() - ANCHOR.getZ()) <= 6
			&& pos.getY() >= ANCHOR.getY() - 1 && pos.getY() <= ANCHOR.getY() + 19;
	}

	private static BlockState salted(final BlockState wall, final RandomSource random) {
		return random.nextFloat() < 0.18F ? MistinnBlocks.SALT_CRUST.defaultBlockState() : wall;
	}

	private static void chest(final ServerLevel level, final BlockPos at, final ItemStack... stacks) {
		put(level, at, Blocks.CHEST.defaultBlockState());
		if (level.getBlockEntity(at) instanceof ChestBlockEntity chest) {
			for (int i = 0; i < stacks.length; i++) {
				chest.setItem(i * 4 + 2, stacks[i]);
			}
		}
	}

	private static double sq(final double v) {
		return v * v;
	}

	private static void put(final ServerLevel level, final int x, final int y, final int z, final BlockState state) {
		put(level, new BlockPos(x, y, z), state);
	}

	private static void put(final ServerLevel level, final BlockPos at, final BlockState state) {
		level.setBlock(at, state, Block.UPDATE_CLIENTS);
	}
}
