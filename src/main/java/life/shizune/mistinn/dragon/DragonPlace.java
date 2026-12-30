package life.shizune.mistinn.dragon;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.keeper.LampStandBlock;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.Vec3;

/**
 * The ground it is met on: a flat of white salt with nothing growing on it, a ring of lamps on low stones, long out, four
 * pillars a hunter may stand behind, each with a lamp at its foot, and the ribs of a ship standing out of the salt past
 * the wall nobody sees. Everything is measured from the middle of its floor.
 */
public final class DragonPlace {
	/** How far the ground a hunter can walk goes, and how far the salt goes on past the wall. */
	public static final int REACH = 38;
	private static final int SHORE = 60;
	private static final int DEPTH = 4;
	private static final int ROOF = 44;
	/** How high over the floor the last fight's leavings are cleared. */
	private static final int CLEAR = 18;
	/** How high a pillar stands, and how much of it is left once it is broken. */
	public static final int TALL = 7;
	public static final int STUMP = 3;
	/** How much light a lamp of the ring gives while it burns. */
	private static final int GLOWS = 7;

	/** The four pillars' middles, and which way out of each its lamp stands: toward the middle of the ground. */
	private static final int[][] PILLARS = {{21, 6, -1, 0}, {-6, 21, 0, -1}, {-21, -6, 1, 0}, {6, -21, 0, 1}};
	/** The lamps of the ring, in order round it from the south, where a hunter comes in. */
	public static final List<Vec3i> RING = ring();

	private DragonPlace() {
	}

	private static List<Vec3i> ring() {
		List<Vec3i> all = new ArrayList<>();
		RandomSource random = RandomSource.create(0x53414C54L);
		for (int i = 0; i < 30; i++) {
			double way = (i + 0.5 + (random.nextDouble() - 0.5) * 0.5) * Math.PI * 2.0 / 30.0;
			double out = 33.2 + random.nextDouble() * 3.4;
			// the last of them stands on the floor and not on a stone
			int low = random.nextFloat() < 0.35F ? 1 : 2;
			all.add(new Vec3i((int) Math.round(-Math.sin(way) * out), low, (int) Math.round(Math.cos(way) * out)));
		}
		return List.copyOf(all);
	}

	/** Where the lamp at a pillar's foot stands. */
	public static Vec3i lamp(final int pillar) {
		int[] at = PILLARS[pillar];
		return new Vec3i(at[0] + at[2] * 2, 2, at[1] + at[3] * 2);
	}

	/** Where a pillar stands. */
	public static Vec3i foot(final int pillar) {
		return new Vec3i(PILLARS[pillar][0], 1, PILLARS[pillar][1]);
	}

	public static int pillars() {
		return PILLARS.length;
	}

	/** Which pillar a lamp of this place, standing here from the middle of its floor, belongs to; -1 for none. */
	public static int pillarOf(final Vec3i at) {
		for (int i = 0; i < PILLARS.length; i++) {
			if (lamp(i).equals(at)) {
				return i;
			}
		}
		return -1;
	}

	/** The ground as it has to know it, for a place whose floor has its middle here. */
	static DragonField field(final Vec3 centre) {
		List<Vec3> stand = new ArrayList<>();
		for (int[] at : PILLARS) {
			stand.add(centre.add(at[0], 1.0, at[1]));
		}
		return new DragonField(centre.add(0.0, 1.0, 0.0), 28.0, REACH, List.copyOf(stand));
	}

	/** Builds it as new, about the block in the middle of its floor. */
	public static void build(final ServerLevel level, final BlockPos origin) {
		RandomSource random = RandomSource.create(0x4C414D50L);
		Builder b = new Builder(level, origin, random);
		for (int x = -SHORE; x <= SHORE; x++) {
			for (int z = -SHORE; z <= SHORE; z++) {
				double r = Math.sqrt(x * x + z * z);
				if (r > SHORE - 4.0 * rough(x * 0.13, z * 0.13)) {
					continue;
				}
				b.clear(x, 1, z, x, CLEAR, z);
				b.fill(x, -DEPTH, z, x, -1, z, Blocks.CALCITE);
				b.set(x, 0, z, salt(x, z, random));
				if (r > REACH + 1.5 && r <= REACH + 2.5) {
					b.fill(x, 1, z, x, ROOF, z, Blocks.BARRIER);
				} else if (r <= REACH + 1.5) {
					b.set(x, ROOF, z, Blocks.BARRIER);
				}
			}
		}
		hills(b);
		wreck(b);
		for (int i = 0; i < PILLARS.length; i++) {
			pillar(b, i);
		}
		for (Vec3i at : RING) {
			if (at.getY() == 2) {
				b.set(at.getX(), 1, at.getZ(), b.pick(Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS));
			}
			b.set(at.getX(), at.getY(), at.getZ(), MistinnBlocks.LAMP_STAND);
		}
		b.settle();
	}

	/** The floor: a crust of salt, harder and whiter in drifts. */
	private static Block salt(final int x, final int z, final RandomSource random) {
		double drift = rough(x * 0.09, z * 0.09) + (random.nextDouble() - 0.5) * 0.16;
		return drift > 0.6 ? Blocks.CALCITE : MistinnBlocks.SALT_CRUST;
	}

	/** A smooth unevenness, 0 to 1. */
	private static double rough(final double x, final double z) {
		int i = Mth.floor(x);
		int k = Mth.floor(z);
		double u = Mth.smoothstep((float) (x - i));
		double v = Mth.smoothstep((float) (z - k));
		return Mth.lerp(v, Mth.lerp(u, bit(i, k), bit(i + 1, k)), Mth.lerp(u, bit(i, k + 1), bit(i + 1, k + 1)));
	}

	private static double bit(final int i, final int k) {
		long mix = i * 0x9E3779B97F4A7C15L ^ k * 0xC2B2AE3D27D4EB4FL;
		mix = (mix ^ mix >>> 29) * 0xBF58476D1CE4E5B9L;
		return (mix >>> 40) / (double) (1L << 24);
	}

	// ── The pillars ────────────────────────────────────────────────

	private static void pillar(final Builder b, final int which) {
		int[] at = PILLARS[which];
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				boolean corner = x != 0 && z != 0;
				for (int y = 1; y <= TALL; y++) {
					boolean wide = y <= STUMP || y == TALL;
					if (corner && !wide) {
						continue;
					}
					b.set(at[0] + x, y, at[1] + z, y == 1 || y == TALL ? Blocks.POLISHED_DEEPSLATE
						: b.chance(0.2F) ? Blocks.CRACKED_DEEPSLATE_BRICKS : Blocks.DEEPSLATE_BRICKS);
				}
			}
		}
		Vec3i lamp = lamp(which);
		b.set(lamp.getX(), 1, lamp.getZ(), Blocks.CHISELED_DEEPSLATE);
		b.set(lamp.getX(), 2, lamp.getZ(), MistinnBlocks.LAMP_STAND);
	}

	/** Breaks a pillar down to its stump, its lamp out. What is left still stands between a hunter and the light. */
	public static void fell(final ServerLevel level, final BlockPos origin, final int which) {
		int[] at = PILLARS[which];
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				// broken off unevenly, and never lower than a hunter's head
				int left = STUMP + (x * 3 + z * 5 + which & 1);
				for (int y = TALL; y > left; y--) {
					BlockPos pos = origin.offset(at[0] + x, y, at[1] + z);
					if (!level.getBlockState(pos).isAir()) {
						level.destroyBlock(pos, false);
					}
				}
			}
		}
		lights(level, origin, which, false);
	}

	/** Whether a pillar has been broken. */
	public static boolean felled(final BlockGetter level, final BlockPos origin, final int which) {
		return level.getBlockState(origin.offset(PILLARS[which][0], TALL, PILLARS[which][1])).isAir();
	}

	/** Lights or puts out the lamp at a pillar's foot. */
	public static void lights(final ServerLevel level, final BlockPos origin, final int which, final boolean lit) {
		BlockPos pos = origin.offset(lamp(which));
		if (level.getBlockState(pos).is(MistinnBlocks.LAMP_STAND)) {
			level.setBlockAndUpdate(pos, MistinnBlocks.LAMP_STAND.defaultBlockState().setValue(LampStandBlock.LIT, lit));
		}
	}

	/** Has a lamp of the ring give light, or none. The flame itself is only seen. */
	public static void glows(final ServerLevel level, final BlockPos origin, final int which, final boolean lit) {
		BlockPos pos = origin.offset(RING.get(which)).above();
		boolean now = level.getBlockState(pos).is(Blocks.LIGHT);
		if (now != lit) {
			level.setBlockAndUpdate(pos, lit ? Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, GLOWS) : Blocks.AIR.defaultBlockState());
		}
	}

	// ── What stands past the wall ──────────────────────────────────

	/** Low hills of salt out on the flat, so that one white hill more is only that. */
	private static void hills(final Builder b) {
		int[][] all = {{-49, 12, 7, 3}, {-34, 41, 6, 2}, {30, 45, 8, 3}, {50, -4, 7, 4}, {-28, -47, 9, 4}, {12, -52, 6, 3}, {-51, -18, 5, 2}};
		for (int[] hill : all) {
			for (int x = -hill[2]; x <= hill[2]; x++) {
				for (int z = -hill[2]; z <= hill[2]; z++) {
					double away = Math.sqrt(x * x + z * z) / hill[2];
					int high = (int) Math.round(hill[3] * (1.0 - away * away) + rough((hill[0] + x) * 0.4, (hill[1] + z) * 0.4) - 0.4);
					double r = Math.hypot(hill[0] + x, hill[1] + z);
					if (away > 1.0 || r < REACH + 3.5 || r > SHORE - 5.0) {
						continue;
					}
					for (int y = 1; y <= high; y++) {
						b.set(hill[0] + x, y, hill[1] + z, b.chance(0.3F) ? Blocks.CALCITE : MistinnBlocks.SALT_CRUST);
					}
				}
			}
		}
	}

	/** What is left of a ship: her keel, and her ribs standing up out of the salt either side of it. */
	private static void wreck(final Builder b) {
		double yaw = 0.62;
		double sin = Math.sin(yaw);
		double cos = Math.cos(yaw);
		for (int k = -7; k <= 7; k++) {
			double along = k * 3.1;
			double x = 40.0 + along * sin;
			double z = -30.0 + along * cos;
			put(b, x, 1, z, Blocks.STRIPPED_DARK_OAK_WOOD);
			put(b, x + sin, 1, z + cos, Blocks.STRIPPED_DARK_OAK_WOOD);
			put(b, x + sin * 2.0, 1, z + cos * 2.0, Blocks.STRIPPED_DARK_OAK_WOOD);
			// fuller amidships, and some of them long gone
			double full = 1.0 - Math.abs(k) / 9.5;
			for (int side = -1; side <= 1; side += 2) {
				double kept = (k * 5 + side * 3 & 7) == 0 ? 0.35 : (k * 3 + side & 3) == 0 ? 0.7 : 1.0;
				for (double t = 0.0; t <= kept; t += 0.03) {
					double out = side * 7.5 * full * Math.sin(t * 2.2);
					double up = 1.0 + 13.0 * full * t * (0.55 + 0.45 * t);
					put(b, x + cos * out, (int) Math.round(up), z - sin * out, t < 0.25 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_WOOD);
				}
			}
		}
	}

	private static void put(final Builder b, final double x, final int y, final double z, final Block block) {
		double r = Math.hypot(x, z);
		if (r > REACH + 4.0 && r < SHORE - 1.0) {
			b.set((int) Math.round(x), y, (int) Math.round(z), block);
		}
	}
}
