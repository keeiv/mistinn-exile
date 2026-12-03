package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.rift.RiftService;
import life.shizune.mistinn.rift.ScarCrystals;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The rift crystal of a scar by night. A hunter creeping past a cluster, crouched, does not wake it; walking, they do: it
 * hums, and bursts, and a hunter still beside it is hit by the shards. Woken again, a hunter who backs off in time is not.
 * By day it sleeps. Picture: a cluster humming (wild-scar-crystal.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnScarCrystalsTest implements FabricClientGameTest {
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
				Domain torn = RiftService.tearAt(level, centre[0]);
				RiftService.seal(level, torn);
				player.setGameMode(GameType.CREATIVE);
				player.teleportTo(level, centre[0].getX() + 0.5, centre[0].getY() + 2.0, centre[0].getZ() + 0.5, Set.of(), 0.0F, 30.0F, true);
			});
			context.waitTicks(200);
			world.getConnection().waitForChunksRender();

			// a bare floor with one cluster on it, and the hunter on foot a few steps off
			BlockPos[] crystal = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				Domain scar = DomainService.at(server, centre[0].getX(), centre[0].getZ());
				check(scar != null && scar.phase() == Domain.Phase.SCAR, "the ground is a rift's scar");
				BlockPos floor = centre[0].atY(centre[0].getY() + 6);
				for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-10, 0, -10), floor.offset(10, 4, 10))) {
					level.setBlock(pos, pos.getY() == floor.getY() ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
				}
				crystal[0] = floor.above();
				level.setBlock(crystal[0], MistinnBlocks.RIFT_CRYSTAL_CLUSTER.defaultBlockState(), 2);
				ScarCrystals.reset();
				ServerPlayer player = player(server);
				player.setGameMode(GameType.SURVIVAL);
				player.getAbilities().flying = false;
				player.teleportTo(level, crystal[0].getX() + 0.5, crystal[0].getY(), crystal[0].getZ() - 6.5, Set.of(), 0.0F, 20.0F, true);
			});
			context.waitTicks(30);
			check(!humming(world, crystal[0]), "a few steps off, the crystal sleeps");

			// crouched, creeping past
			context.runOnClient(mc -> mc.options.keyShift.setDown(true));
			context.waitTicks(5);
			place(world, crystal[0], 1.5);
			context.waitTicks(30);
			check(!humming(world, crystal[0]), "a hunter creeping past, crouched, does not wake it");

			// walking: it hums, and bursts
			float before = world.getServer().computeOnServer(server -> player(server).getHealth());
			context.runOnClient(mc -> mc.options.keyShift.setDown(false));
			boolean hums = false;
			for (int i = 0; i < 20 && !hums; i++) {
				context.waitTick();
				hums = humming(world, crystal[0]);
			}
			check(hums, "a hunter walking near wakes it: it hums");
			context.runOnClient(mc -> mc.gui.hud.toggle());
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.teleportTo(server.overworld(), player.getX(), player.getY(), player.getZ(), Set.of(), 0.0F, 40.0F, true);
			});
			context.waitTicks(ScarCrystals.HUMS / 2);
			context.takeScreenshot(TestScreenshotOptions.of("wild-scar-crystal").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.waitTicks(ScarCrystals.HUMS);
			check(!humming(world, crystal[0]), "it bursts");
			float after = world.getServer().computeOnServer(server -> player(server).getHealth());
			check(after < before, "and a hunter still beside it is hit by the shards: " + before + " to " + after);

			// woken again, the hunter backs off in time
			world.getServer().runOnServer(server -> ScarCrystals.reset());
			place(world, crystal[0], 1.5);
			hums = false;
			for (int i = 0; i < 20 && !hums; i++) {
				context.waitTick();
				hums = humming(world, crystal[0]);
			}
			check(hums, "woken again, it hums");
			place(world, crystal[0], 7.0);
			context.waitTicks(2);
			float away = world.getServer().computeOnServer(server -> player(server).getHealth());
			context.waitTicks(ScarCrystals.HUMS + 5);
			check(!humming(world, crystal[0]), "it bursts all the same");
			float later = world.getServer().computeOnServer(server -> player(server).getHealth());
			check(later >= away - 0.01F, "but a hunter who backed off in time is not hit: " + away + " to " + later);

			// by day it sleeps
			world.getServer().runCommand("time set 6000");
			world.getServer().runOnServer(server -> ScarCrystals.reset());
			place(world, crystal[0], 1.5);
			context.waitTicks(30);
			check(!humming(world, crystal[0]), "by day it sleeps");
		}
	}

	/** The hunter stands this far to the north of the cluster, facing it. */
	private static void place(final TestSingleplayerContext world, final BlockPos crystal, final double off) {
		world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), crystal.getX() + 0.5, crystal.getY(), crystal.getZ() + 0.5 - off,
			Set.of(), 0.0F, 30.0F, true));
	}

	private static boolean humming(final TestSingleplayerContext world, final BlockPos crystal) {
		return world.getServer().computeOnServer(server -> ScarCrystals.humming(crystal));
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn scar crystals] ok: " + what);
	}
}
