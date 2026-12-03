package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.rift.BloodPools;
import life.shizune.mistinn.rift.RiftService;
import life.shizune.mistinn.rift.RiftWalker;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The blood pools of a scar. Two walkers brought low on a scar, one standing in a pool and one on the dry ground beside
 * it: the one in the pool mends, the other does not. Picture: the pool lighting red round the walker (wild-blood-pool.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBloodPoolsTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("time set 18000");
			context.waitTicks(20);

			// a rift torn and sealed a little way off
			BlockPos[] centre = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				centre[0] = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition().offset(0, 0, 60));
				RiftService.seal(level, RiftService.tearAt(level, centre[0]));
				player.setGameMode(GameType.CREATIVE);
				player.teleportTo(level, centre[0].getX() + 0.5, centre[0].getY() + 2.0, centre[0].getZ() + 0.5, Set.of(), 0.0F, 30.0F, true);
			});
			context.waitTicks(200);
			world.getConnection().waitForChunksRender();

			// a pool in a stone floor, a walker in it and another on the stone beside it, both brought low
			int[] walkers = new int[2];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos floor = centre[0].atY(centre[0].getY() + 6);
				for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-8, -2, -8), floor.offset(8, 4, 8))) {
					level.setBlock(pos, pos.getY() < floor.getY() ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
				}
				for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-1, -1, -1), floor.offset(1, -1, 1))) {
					level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
				}
				walkers[0] = walker(level, floor.getX() + 0.5, floor.getY() - 1.0, floor.getZ() + 0.5);
				walkers[1] = walker(level, floor.getX() + 4.5, floor.getY(), floor.getZ() + 0.5);
				ServerPlayer player = player(server);
				player.teleportTo(level, floor.getX() + 0.5, floor.getY() + 2.0, floor.getZ() - 5.5, Set.of(), 0.0F, 25.0F, true);
			});
			context.waitTicks(5);
			check(world.getServer().computeOnServer(server -> mob(server, walkers[0]).isInWater()), "one walker stands in the pool");
			check(world.getServer().computeOnServer(server -> !mob(server, walkers[1]).isInWater()), "the other on dry ground");
			float[] low = world.getServer().computeOnServer(server -> new float[] {mob(server, walkers[0]).getHealth(), mob(server, walkers[1]).getHealth()});

			context.waitTicks(30);
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.takeScreenshot(TestScreenshotOptions.of("wild-blood-pool").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.waitTicks(70);
			float[] later = world.getServer().computeOnServer(server -> new float[] {mob(server, walkers[0]).getHealth(), mob(server, walkers[1]).getHealth()});
			check(later[0] >= low[0] + 3.0F * BloodPools.MENDS, "the walker in the pool mends: " + low[0] + " to " + later[0]);
			check(later[1] <= low[1] + 0.5F, "the walker on dry ground does not: " + low[1] + " to " + later[1]);
		}
	}

	/** A walker standing still here, brought down to a third of its strength. */
	private static int walker(final ServerLevel level, final double x, final double y, final double z) {
		RiftWalker walker = MistinnEntities.RIFT_WALKER.create(level, EntitySpawnReason.COMMAND);
		walker.snapTo(x, y, z, 180.0F, 0.0F);
		walker.setNoAi(true);
		walker.setPersistenceRequired();
		level.addFreshEntity(walker);
		walker.setHealth(walker.getMaxHealth() / 3.0F);
		return walker.getId();
	}

	private static net.minecraft.world.entity.Mob mob(final MinecraftServer server, final int id) {
		return (net.minecraft.world.entity.Mob) server.overworld().getEntity(id);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn blood pools] ok: " + what);
	}
}
