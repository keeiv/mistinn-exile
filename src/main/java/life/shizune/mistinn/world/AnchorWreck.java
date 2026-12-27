package life.shizune.mistinn.world;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A wrecked anchor driven into the ground, its parts laid along a tilted frame. */
public final class AnchorWreck {
	private AnchorWreck() {
	}

	/**
	 * 鏽錨殘骸: a great anchor, Rust Anchor's own sign, driven crown-first into the sand and leaning
	 * on one fluke. Its chain falls from the ring and runs off under the sand. Beside it lie the
	 * ribs of the boat it was lost from, a snapped mast and a rag of sail; and a salt cross marks
	 * where the chest is buried.
	 */
	public static void anchorWreck(final Builder start) {
		Builder b = start.anyTurn();
		// the lie of the beach, read before anything is built on it
		int[][] sand = new int[25][25];
		for (int x = -12; x <= 12; x++) {
			for (int z = -12; z <= 12; z++) {
				sand[x + 12][z + 12] = b.surface(x, z);
			}
		}
		double lean = Math.toRadians(14 + b.random().nextInt(10));
		double tip = Math.toRadians(8 + b.random().nextInt(8));
		// the shank's direction, and the arms' axis across it
		double[] up = normal(new double[] {Math.sin(tip), Math.cos(lean), Math.sin(lean)});
		double[] across = normal(cross(up, new double[] {0, 0, 1}));
		double[] side = cross(across, up);
		double[] crown = {0, -1.5, -1};
		Map<BlockPos, Integer> parts = new HashMap<>();
		final int shank = 0;
		final int stock = 1;
		final int ring = 2;
		final int arm = 3;
		final int fluke = 4;
		double length = 13.0;
		for (double v = 0; v <= length; v += 0.25) {
			mark(parts, crown, up, across, side, 0, v, 0, v < 1.5 ? 1.25 : 1.0, shank);
		}
		for (double w = -4.0; w <= 4.0; w += 0.25) {
			mark(parts, crown, up, across, side, 0, length - 2.0, w, Math.abs(w) > 3.4 ? 1.0 : 0.6, stock);
		}
		for (double a = 0; a < Math.PI * 2.0; a += 0.06) {
			mark(parts, crown, up, across, side, Math.sin(a) * 1.9, length + 1.7 + Math.cos(a) * 1.9, 0, 0.75, ring);
		}
		for (double p = -1.2; p <= 1.2; p += 0.03) {
			mark(parts, crown, up, across, side, Math.sin(p) * 6.0, 6.0 * (1.0 - Math.cos(p)), 0, 0.85, arm);
		}
		for (int s = -1; s <= 1; s += 2) {
			// the flukes: broad spade blades on the arms' ends, and their bills
			for (double k = 0; k <= 1.0; k += 0.08) {
				mark(parts, crown, up, across, side, s * (4.0 + k * 1.4), 1.6 + k * 2.4, 0, 1.6 - k * 0.9, fluke);
			}
			mark(parts, crown, up, across, side, s * 6.2, 5.0, 0, 0.5, fluke);
		}
		for (Map.Entry<BlockPos, Integer> e : parts.entrySet()) {
			BlockPos p = e.getKey();
			if (Math.abs(p.getX()) > 12 || Math.abs(p.getZ()) > 12) {
				continue;
			}
			int ground = sand[p.getX() + 12][p.getZ() + 12];
			b.set(p.getX(), p.getY(), p.getZ(), anchorMetal(b, e.getValue(), p.getY() - ground));
		}

		// the chain: down from the ring to the sand, then away under it
		double[] hook = place(crown, up, across, side, 1.9, length + 1.7, 0);
		// (it hangs from the ring's side, clear of the shank)
		int hx = (int) Math.round(hook[0]) + 1;
		int hz = (int) Math.round(hook[2]);
		Block chain = Blocks.COPPER_CHAIN.waxed().weathered();
		if (Math.abs(hx) <= 11 && Math.abs(hz) <= 11) {
			int ground = sand[hx + 12][hz + 12];
			for (int y = (int) Math.round(hook[1]); y > ground; y--) {
				if (b.get(hx, y, hz).isAir()) {
					b.axis(hx, y, hz, chain, Direction.Axis.Y);
				}
			}
			for (int x = hx + 1; x <= Math.min(12, hx + 8); x++) {
				int z = hz + (int) Math.round(Math.sin(x * 0.5) * 0.8);
				if (Math.abs(z) > 12 || b.chance(0.2F)) {
					continue; // under the sand here
				}
				int g = sand[x + 12][z + 12];
				if (!b.wet(x, z) && b.get(x, g + 1, z).isAir()) {
					b.axis(x, g + 1, z, chain, Direction.Axis.X);
				}
			}
		}

		// the boat: a keel, ribs half buried, a strip of planking, the mast and its sail
		int boatX = -9;
		for (int z = -4; z <= 4; z++) {
			int g = b.surface(boatX, z);
			if (Math.abs(g) > 3) {
				continue;
			}
			b.axis(boatX, g, z, Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Z);
			if (z % 2 == 0 && z != 4) {
				for (int s = -1; s <= 1; s += 2) {
					int rib = boatX + s * 2;
					int rg = b.surface(rib, z);
					if (Math.abs(rg - g) > 2) {
						continue;
					}
					int tall = (z == 0 || s < 0) ? 3 : 1 + b.random().nextInt(2);
					for (int h = 1; h <= tall; h++) {
						b.set(rib, rg + h, z, Blocks.DARK_OAK_FENCE);
					}
					// the rib curls in at its head
					b.stairs(rib - s, rg + tall, z, Blocks.DARK_OAK_STAIRS, s < 0 ? Direction.WEST : Direction.EAST, true);
				}
			} else if (b.chance(0.7F)) {
				int px = boatX - 2;
				int pg = b.surface(px, z);
				if (Math.abs(pg - g) <= 2) {
					b.slab(px, pg + 1, z, Blocks.DARK_OAK_SLAB, b.chance(0.5F));
				}
			}
		}
		for (int x = -4; x >= -10; x--) {
			int g = b.surface(x, 7);
			if (Math.abs(g) <= 3 && !b.wet(x, 7) && x != -7) {
				b.axis(x, g + 1, 7, Blocks.SPRUCE_LOG, Direction.Axis.X);
			}
		}
		for (int[] rag : new int[][] {{-5, 8}, {-6, 8}, {-6, 9}, {-7, 9}, {-5, 9}}) {
			if (b.chance(0.8F)) {
				b.onGround(rag[0], rag[1], (b.chance(0.5F) ? Blocks.CARPET.white() : Blocks.CARPET.lightGray()).defaultBlockState(), 3);
			}
		}
		b.onGround(-5, -3, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH), 3);
		b.onGround(-11, 1, Blocks.DRIED_KELP_BLOCK.defaultBlockState(), 3);

		// a salt cross on the sand, and the chest a block beneath it
		int cx = 4;
		int cz = 4;
		int floor = b.surface(cx, cz);
		for (int[] c : new int[][] {{0, 0}, {-1, -1}, {1, 1}, {-1, 1}, {1, -1}}) {
			b.cover(cx + c[0], cz + c[1], Blocks.CALCITE, 4);
		}
		b.container(cx, floor - 1, cz, Blocks.CHEST, Direction.NORTH, "chests/anchor_wreck");
		b.bury(4, 5, 11, "archaeology/anchor_wreck");
		b.settle();
	}

	/** What the anchor is made of at a point: rust and verdigris, salt-crusted at the sand. */
	private static Block anchorMetal(final Builder b, final int part, final int aboveGround) {
		if (aboveGround <= 0) {
			return b.chance(0.6F) ? Blocks.COPPER_BLOCK.waxed().oxidized() : Blocks.CUT_COPPER.waxed().oxidized();
		}
		if (aboveGround == 1 && b.chance(0.35F)) {
			return Blocks.CALCITE;
		}
		if (part == 2 || part == 4 && b.chance(0.3F)) {
			return b.chance(0.5F) ? Blocks.CHISELED_COPPER.waxed().weathered() : Blocks.COPPER_BLOCK.waxed().weathered();
		}
		float roll = b.random().nextFloat();
		if (aboveGround <= 3) {
			return roll < 0.45F ? Blocks.CUT_COPPER.waxed().oxidized() : roll < 0.8F ? Blocks.CUT_COPPER.waxed().weathered() : Blocks.CUT_COPPER.waxed().exposed();
		}
		return roll < 0.45F ? Blocks.CUT_COPPER.waxed().weathered() : roll < 0.8F ? Blocks.CUT_COPPER.waxed().exposed() : Blocks.COPPER_BLOCK.waxed().exposed();
	}

	private static double[] place(final double[] o, final double[] up, final double[] across, final double[] side, final double u, final double v, final double w) {
		return new double[] {
			o[0] + across[0] * u + up[0] * v + side[0] * w,
			o[1] + across[1] * u + up[1] * v + side[1] * w,
			o[2] + across[2] * u + up[2] * v + side[2] * w
		};
	}

	/** Marks every block within {@code radius} of a point on the anchor as part of it. */
	private static void mark(final Map<BlockPos, Integer> parts, final double[] o, final double[] up, final double[] across, final double[] side, final double u, final double v,
		final double w, final double radius, final int part) {
		double[] p = place(o, up, across, side, u, v, w);
		int r = (int) Math.ceil(radius);
		for (int x = -r; x <= r; x++) {
			for (int y = -r; y <= r; y++) {
				for (int z = -r; z <= r; z++) {
					BlockPos at = new BlockPos((int) Math.floor(p[0] + 0.5) + x, (int) Math.floor(p[1] + 0.5) + y, (int) Math.floor(p[2] + 0.5) + z);
					double dx = at.getX() - p[0];
					double dy = at.getY() - p[1];
					double dz = at.getZ() - p[2];
					if (dx * dx + dy * dy + dz * dz <= radius * radius) {
						parts.merge(at, part, Math::max);
					}
				}
			}
		}
	}

	private static double[] cross(final double[] a, final double[] c) {
		return new double[] {a[1] * c[2] - a[2] * c[1], a[2] * c[0] - a[0] * c[2], a[0] * c[1] - a[1] * c[0]};
	}

	private static double[] normal(final double[] a) {
		double l = Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
		return new double[] {a[0] / l, a[1] / l, a[2] / l};
	}
}
