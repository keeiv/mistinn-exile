package life.shizune.mistinn.world;

import life.shizune.mistinn.registry.PotterySherds;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A salt cairn: stones heaped over what the salt took. */
public final class SaltCairn {
	private SaltCairn() {
	}

	/**
	 * 鹽塚: a cairn of salt-crusted stone over the salt of someone who did not come back, with an
	 * offering chest under a capstone at its crown. A ring of standing stones (some fallen, two
	 * with candle stubs) keeps it; offerings lie at its foot; and a line of salt footprints walks
	 * up to it from the south. None walk away.
	 */
	public static void saltCairn(final Builder start) {
		Builder b = start.anyTurn();
		int height = 4 + b.random().nextInt(2);
		double lean = (b.random().nextDouble() - 0.5) * 0.5;
		b.clear(-4, 1, -4, 4, height + 3, 4);

		// the ground around it is crusted white
		for (int x = -6; x <= 6; x++) {
			for (int z = -6; z <= 6; z++) {
				if (x * x + z * z <= 40 && b.chance(0.4F)) {
					b.cover(x, z, b.pick(Blocks.CALCITE, Blocks.CALCITE, Blocks.DIORITE), 3);
				}
			}
		}

		// the mound: courses of rough stone at the foot, salt above, each course stepped in
		double base = 3.6 + b.random().nextDouble() * 0.5;
		int[][] crest = new int[9][9];
		for (int y = 0; y <= height; y++) {
			double t = y / (height + 0.6);
			double radius = base * (1.0 - Math.pow(t, 1.4)) + 0.4;
			double cx = lean * y;
			for (int x = -4; x <= 4; x++) {
				for (int z = -4; z <= 4; z++) {
					double d = Math.sqrt((x - cx) * (x - cx) + z * z) + b.random().nextDouble() * 0.5;
					if (d > radius) {
						continue;
					}
					crest[x + 4][z + 4] = y;
					boolean rim = d > radius - 1.0 && y > 0;
					Block block;
					if (y == 0) {
						block = b.pick(Blocks.TUFF, Blocks.COBBLESTONE, Blocks.CALCITE, Blocks.ANDESITE, Blocks.MOSSY_COBBLESTONE);
					} else if (y == 1) {
						block = b.pick(Blocks.CALCITE, Blocks.DIORITE, Blocks.CALCITE, Blocks.TUFF);
					} else {
						block = b.pick(Blocks.CALCITE, Blocks.SMOOTH_QUARTZ, Blocks.CALCITE, Blocks.QUARTZ_BRICKS);
					}
					if (rim && b.chance(0.6F)) {
						if ((y & 1) == 0) {
							// a flat stone laid on the course below
							b.slab(x, y, z, y <= 1 ? Blocks.COBBLESTONE_SLAB : b.pick(Blocks.SMOOTH_QUARTZ_SLAB, Blocks.DIORITE_SLAB), false);
						} else {
							Direction in = Math.abs(x - cx) > Math.abs(z)
								? (x > cx ? Direction.WEST : Direction.EAST)
								: (z > 0 ? Direction.NORTH : Direction.SOUTH);
							b.stairs(x, y, z, y <= 1 ? Blocks.COBBLESTONE_STAIRS : Blocks.SMOOTH_QUARTZ_STAIRS, in, false);
						}
					} else {
						b.set(x, y, z, block);
					}
					if (y == 0) {
						b.footing(x, z, Blocks.CALCITE, 5);
					}
				}
			}
		}
		// salt crystals grown out of its flanks
		for (int i = 0; i < 4; i++) {
			int x = b.random().nextInt(7) - 3;
			int z = b.random().nextInt(7) - 3;
			int y = crest[x + 4][z + 4];
			BlockState under = b.get(x, y, z);
			boolean stone = under.is(Blocks.CALCITE) || under.is(Blocks.SMOOTH_QUARTZ) || under.is(Blocks.QUARTZ_BRICKS) || under.is(Blocks.DIORITE);
			if (stone && y >= 1 && y < height - 1 && b.get(x, y + 1, z).isAir()) {
				int tall = 1 + b.random().nextInt(2);
				for (int h = 1; h <= tall; h++) {
					b.set(x, y + h, z, Blocks.QUARTZ_PILLAR);
				}
			}
		}

		// the crown: a chest under a capstone between two salt stones, candle stubs on top
		int ox = (int) Math.round(lean * height);
		int top = height + 1;
		b.set(ox, height, 0, Blocks.CALCITE);
		b.set(ox - 1, height, 0, Blocks.CALCITE);
		b.set(ox + 1, height, 0, Blocks.CALCITE);
		b.set(ox, height, -1, Blocks.CALCITE);
		b.container(ox, top, 0, Blocks.CHEST, Direction.SOUTH, "chests/salt_cairn");
		b.set(ox - 1, top, 0, Blocks.QUARTZ_PILLAR);
		b.set(ox + 1, top, 0, Blocks.QUARTZ_PILLAR);
		b.set(ox, top, -1, Blocks.CALCITE);
		b.slab(ox, top + 1, 0, Blocks.SMOOTH_QUARTZ_SLAB, false);
		b.slab(ox, top + 1, -1, Blocks.SMOOTH_QUARTZ_SLAB, false);
		b.candles(ox - 1, top + 1, 0, Blocks.CANDLE, 1 + b.random().nextInt(3), false);
		b.candles(ox + 1, top + 1, 0, Blocks.DYED_CANDLE.white(), 1 + b.random().nextInt(2), false);

		// standing stones round it; some have fallen outward
		int stones = 6 + b.random().nextInt(2);
		double turn = b.random().nextDouble() * Math.PI * 2.0;
		int lit = b.chance(0.25F) ? b.random().nextInt(stones) : -1;
		for (int i = 0; i < stones; i++) {
			double a = turn + i * Math.PI * 2.0 / stones + (b.random().nextDouble() - 0.5) * 0.4;
			int sx = (int) Math.round(Math.cos(a) * 6.2);
			int sz = (int) Math.round(Math.sin(a) * 6.2);
			if (sz >= 5 && Math.abs(sx) <= 1) {
				continue; // the footprints' way in
			}
			if (b.chance(0.25F)) {
				int dx = (int) Math.signum(Math.round(Math.cos(a)));
				int dz = (int) Math.signum(Math.round(Math.sin(a)));
				BlockState lying = Blocks.QUARTZ_PILLAR.defaultBlockState().setValue(BlockStateProperties.AXIS, dx != 0 ? Direction.Axis.X : Direction.Axis.Z);
				b.onGround(sx, sz, lying, 3);
				b.onGround(sx + dx, sz + dz, lying, 3);
				continue;
			}
			int tall = 1 + b.random().nextInt(3);
			int y = b.onGround(sx, sz, Blocks.TUFF.defaultBlockState(), 3);
			if (y == Integer.MIN_VALUE) {
				continue;
			}
			for (int h = 1; h < tall; h++) {
				b.set(sx, y + h, sz, b.pick(Blocks.CALCITE, Blocks.DIORITE, Blocks.CALCITE));
			}
			if (i == lit) {
				b.candles(sx, y + tall, sz, Blocks.CANDLE, 2, true); // someone was here not long ago
			} else if (b.chance(0.35F)) {
				b.candles(sx, y + tall, sz, Blocks.CANDLE, 1 + b.random().nextInt(2), false);
			}
		}

		// offerings at its foot: an oil jar, a bone half in the salt, sometimes a skull
		int jar = b.onGround(2, 4, Blocks.DECORATED_POT.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), 3);
		if (jar != Integer.MIN_VALUE && b.level().getBlockEntity(b.at(2, jar, 4)) instanceof DecoratedPotBlockEntity pot) {
			pot.applyComponentsFromItemStack(PotterySherds.pot(PotterySherds.HERON));
		}
		int bone = b.surface(-3, 3);
		if (Math.abs(bone) <= 3) {
			b.set(-3, bone, 3, Blocks.BONE_BLOCK.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
		}
		if (b.chance(0.4F)) {
			b.onGround(-1, 4, Blocks.SKELETON_SKULL.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, b.random().nextInt(16)), 3);
		}

		// salt footprints, left foot and right, up to the cairn and no further
		for (int z = 11; z >= 4; z--) {
			b.cover((z & 1) == 0 ? 0 : 1, z, Blocks.CALCITE, 3);
		}
		b.bury(3, 4, 8, "archaeology/salt_cairn");
		b.settle();
	}
}
