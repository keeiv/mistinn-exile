package life.shizune.mistinn.test;

import life.shizune.mistinn.path.ApostleActs;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** 居合 carries 3412 through and past: onto open ground, up a step, short of a wall, and never out over a drop. */
public final class MistinnIaiLandingTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos floor = server.getPlayerList().getPlayers().getFirst().blockPosition().offset(12, 0, 0);
				int y = floor.getY();
				Mob self = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.EVENT);
				self.setNoAi(true);
				self.snapTo(floor.getX() + 0.5, y, floor.getZ() - 3.5, 0.0F, 0.0F);
				level.addFreshEntity(self);
				Vec3 at = new Vec3(floor.getX() + 0.5, y, floor.getZ() + 0.5);
				Vec3 south = new Vec3(0.0, 0.0, 1.0);
				// open ground
				Vec3 open = ApostleActs.through(level, self, at, south);
				check(Math.abs(open.z - at.z - 2.4) < 0.01 && open.y == y, "over open ground it comes down its whole length past them");
				// a wall close behind them
				for (int dx = -1; dx <= 1; dx++) {
					for (int dy = 0; dy < 3; dy++) {
						level.setBlockAndUpdate(floor.offset(dx, dy, 2), Blocks.STONE.defaultBlockState());
					}
				}
				Vec3 walled = ApostleActs.through(level, self, at, south);
				check(walled.z - at.z < 1.3 && level.noCollision(self, self.getBoundingBox().move(walled.subtract(self.position()))),
					"a wall behind them stops it short of the wall, not inside it: " + String.format("%.1f", walled.z - at.z) + " past");
				// a wall right at their back
				for (int dx = -1; dx <= 1; dx++) {
					for (int dy = 0; dy < 3; dy++) {
						level.setBlockAndUpdate(floor.offset(dx, dy, 1), Blocks.STONE.defaultBlockState());
					}
				}
				Vec3 back = ApostleActs.through(level, self, at, south);
				check(back.z < at.z, "with no room past them at all it stops in front of them");
				for (int dx = -1; dx <= 1; dx++) {
					for (int dy = 0; dy < 3; dy++) {
						level.setBlockAndUpdate(floor.offset(dx, dy, 1), Blocks.AIR.defaultBlockState());
						level.setBlockAndUpdate(floor.offset(dx, dy, 2), Blocks.AIR.defaultBlockState());
					}
				}
				// a step up behind them
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = 1; dz <= 4; dz++) {
						level.setBlockAndUpdate(floor.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
					}
				}
				Vec3 up = ApostleActs.through(level, self, at, south);
				check(up.y == y + 1 && up.z > at.z + 2.0, "a step up behind them is stepped up onto");
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = 1; dz <= 4; dz++) {
						level.setBlockAndUpdate(floor.offset(dx, 0, dz), Blocks.AIR.defaultBlockState());
					}
				}
				// a drop behind them
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = 1; dz <= 4; dz++) {
						for (int dy = 1; dy <= 8; dy++) {
							level.setBlockAndUpdate(floor.offset(dx, -dy, dz), Blocks.AIR.defaultBlockState());
						}
					}
				}
				Vec3 edge = ApostleActs.through(level, self, at, south);
				check(edge.z - at.z < 1.0, "over a drop it does not go: " + String.format("%.1f", edge.z - at.z) + " past");
				self.discard();
			});
		}
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn iai] ok: " + what);
	}
}
