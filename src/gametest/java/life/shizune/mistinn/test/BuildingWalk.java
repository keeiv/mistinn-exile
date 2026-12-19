package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Trace both ways over the finished collision shapes, including the edge of each tread. No jumping. */
final class BuildingWalk {
	private final ServerLevel level;
	private final Builder site;
	private final List<BlockPos> marks = new ArrayList<>();

	BuildingWalk(final ServerLevel level, final Builder site) {
		this.level = level;
		this.site = site;
	}

	BuildingWalk to(final int x, final int z) {
		this.marks.add(this.site.at(x, 0, z));
		return this;
	}

	void both(final int from, final int deck) {
		this.walk(from, deck);
		Collections.reverse(this.marks);
		this.walk(deck, from);
	}

	static void ladder(final Builder b, final int x, final int z, final int deck) {
		for (int y = 1; y <= deck; y++) {
			BlockState state = b.get(x, y, z);
			if (!state.is(Blocks.LADDER) || !state.canSurvive(b.level(), b.at(x, y, z))) {
				throw new AssertionError("Missing or unsupported ladder at " + b.at(x, y, z) + " height " + y + " of " + deck + " " + state);
			}
		}
		if (!b.get(x, deck + 1, z).isAir() || !b.get(x, deck + 2, z).isAir()) {
			throw new AssertionError("Blocked ladder exit at " + b.at(x, deck, z));
		}
	}

	static void watch(final Builder b) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (b.get(d.getStepX(), 1, d.getStepZ()).is(Blocks.LADDER)) {
				ladder(b, d.getStepX(), d.getStepZ(), 10);
				return;
			}
		}
		throw new AssertionError("Watchpost ladder missing");
	}

	static void slope(final ServerLevel level, final Builder b, final int rise) {
		b.fill(-1, -4, 0, 1, 0, 0, Blocks.STONE);
		b.fill(-1, -4, 7, 1, rise, 7, Blocks.STONE);
		b.approach(0, 1, Direction.SOUTH, 6, Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS);
		new BuildingWalk(level, b).to(0, 0).to(0, 7).both(0, rise);
	}

	private void walk(final int floor, final int deck) {
		BlockPos last = this.marks.getFirst();
		double y = last.getY() + floor + 1;
		for (BlockPos end : this.marks) {
			int dx = end.getX() - last.getX();
			int dz = end.getZ() - last.getZ();
			int n = Math.max(1, 8 * Math.max(Math.abs(dx), Math.abs(dz)));
			for (int k = 1; k <= n; k++) {
				double x = last.getX() + 0.5 + (double) dx * k / n;
				double z = last.getZ() + 0.5 + (double) dz * k / n;
				AABB body = new AABB(x - 0.3, y, z - 0.3, x + 0.3, y + 1.8, z + 0.3);
				boolean found = false;
				for (double step : new double[] {0, 0.5, -0.5}) {
					AABB next = body.move(0, step, 0);
					if (!this.hits(next) && this.hits(next.move(0, -0.01, 0)) && (step <= 0 || !this.hits(next.move(-(double) dx / n, 0, -(double) dz / n)))) {
						y += step;
						found = true;
						break;
					}
				}
				if (!found) {
					BlockPos base = this.site.at(0, 0, 0);
					throw new AssertionError("Blocked route near " + (x - base.getX()) + ", " + (y - base.getY()) + ", " + (z - base.getZ()) + " towards " + end.subtract(base));
				}
			}
			last = end;
		}
		if (y != last.getY() + deck + 1) {
			throw new AssertionError("Missed landing at " + deck + ", feet " + (y - last.getY()));
		}
	}

	private boolean hits(final AABB box) {
		return this.level.getBlockCollisions(null, box).iterator().hasNext();
	}

	static void coast(final ServerLevel level, final Builder site) {
		BuildingWalk path = new BuildingWalk(level, site).to(0, 6).to(0, 2);
		for (int turn = 0; turn < 2; turn++) {
			path.to(-2, 2).to(-2, -2).to(2, -2).to(2, 2).to(0, 2);
			if (turn == 0) {
				path.to(0, 5).to(0, 2);
			}
		}
		path.to(-2, 2).to(-2, 4).both(0, 21);
	}

	static void bell(final ServerLevel level, final Builder site) {
		new BuildingWalk(level, site).to(0, 9).to(0, 3).to(3, 3).to(3, -3)
			.to(-3, -3).to(-3, 3).to(3, 3).to(3, -3).to(0, -3).both(0, 15);
	}

	static void spiral(final ServerLevel level, final Builder site, final int radius, final int floor, final int deck, final Direction side) {
		int x = side.getStepX() * radius;
		int z = side.getStepZ() * radius;
		Direction up = side.getCounterClockWise();
		BuildingWalk path = new BuildingWalk(level, site).to(0, side == Direction.NORTH ? -8 : radius);
		if (side == Direction.EAST) {
			path.to(0, 0);
		}
		path.to(x, z);
		for (int y = floor; y < deck;) {
			x += up.getStepX();
			z += up.getStepZ();
			if (Math.abs(x) == radius && Math.abs(z) == radius) {
				up = up.getCounterClockWise();
			} else {
				y++;
			}
			path.to(x, z);
		}
		path.to(x + up.getStepX(), z + up.getStepZ()).both(floor, deck);
	}
}
