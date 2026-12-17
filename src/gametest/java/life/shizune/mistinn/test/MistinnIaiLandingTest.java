package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleActs;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * 居合 carries 3412 through and past: onto open ground, up a step, short of a wall, and never out over a drop. Then
 * one drawn for real at a hunter with a wall at their back, shot from the side every other tick: it comes down
 * between them and the wall, and not in it.
 */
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
			againstTheWall(context, world);
		}
	}

	/** A real draw at a hunter two blocks from a wall behind them, seen from a still place to the side. */
	private static void againstTheWall(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("gamerule spawn_mobs false");
		world.getServer().runCommand("time set 6000");
		world.getServer().runCommand("gamerule advance_time false");
		int wall = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			BlockPos floor = new BlockPos(player.getBlockX(), 200, player.getBlockZ());
			for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-10, -1, -8), floor.offset(10, -1, 14))) {
				level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
			}
			// the wall at their back: they face the one who comes, south
			for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-3, 0, -2), floor.offset(3, 2, -2))) {
				level.setBlockAndUpdate(stone, Blocks.STONE_BRICKS.defaultBlockState());
			}
			player.teleportTo(level, floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			RustApostle apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
			apostle.snapTo(floor.getX() + 0.5, floor.getY(), floor.getZ() + 6.5, 180.0F, 0.0F);
			level.addFreshEntity(apostle);
			apostle.spar(player, 1.0F, 0.5F, Ferocity.MADE, null, false);
			apostle.rest(400);
			// a still eye to the side, level with them (the game draws its own hunter only to their own eye, so they are not in the pictures)
			net.minecraft.world.entity.decoration.ArmorStand eye = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.COMMAND);
			eye.setInvisible(true);
			eye.setNoGravity(true);
			eye.snapTo(floor.getX() + 9.5, floor.getY() - 0.4, floor.getZ() + 2.0, 90.0F, 8.0F);
			eye.setYHeadRot(90.0F);
			level.addFreshEntity(eye);
			return floor.getZ() - 2;
		});
		context.waitTicks(20);
		context.runOnClient(mc -> {
			for (net.minecraft.world.entity.Entity each : mc.level.entitiesForRendering()) {
				if (each instanceof net.minecraft.world.entity.decoration.ArmorStand) {
					mc.setCameraEntity(each);
				}
			}
			if (!mc.gui.hud.isHidden()) {
				mc.gui.hud.toggle();
			}
		});
		world.getServer().runOnServer(server -> apostle(server).perform(ApostleMove.IAI));
		for (int tick = 0; tick <= ApostleMove.IAI.length; tick += 2) {
			context.waitTicks(2);
			if (tick >= ApostleMove.IAI_THROUGH - 8) {
				context.takeScreenshot(TestScreenshotOptions.of(String.format(java.util.Locale.ROOT, "iai-wall-%02d", tick)).disableCounterPrefix()
					.withDestinationDir(Path.of("photos", "iai_wall")));
			}
		}
		world.getServer().runOnServer(server -> {
			RustApostle apostle = apostle(server);
			check(apostle.level().noCollision(apostle) && apostle.getZ() - 0.3 > wall + 1.0,
				"drawn at one with a wall at their back, it ends between them and the wall, out of it: " + String.format("%.2f", apostle.getZ() - (wall + 1.0)) + " from its face");
		});
		context.runOnClient(mc -> {
			mc.setCameraEntity(mc.player);
			if (mc.gui.hud.isHidden()) {
				mc.gui.hud.toggle();
			}
		});
	}

	private static RustApostle apostle(final net.minecraft.server.MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(RustApostle.class, server.getPlayerList().getPlayers().getFirst().getBoundingBox().inflate(32.0)).getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn iai] ok: " + what);
	}
}
