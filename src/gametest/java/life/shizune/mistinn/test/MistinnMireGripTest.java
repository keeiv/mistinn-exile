package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.block.FenMireBlock;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * The mire takes whoever stands still. A hunter walking straight into the mire is only slowed; the same hunter, having
 * stood still in it for a while, is taken, gets far less far with the same steps, and only after a few more of them pulls
 * free. Picture: looking down at the mud closed over the feet (fen-mire-grip.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnMireGripTest implements FabricClientGameTest {
	private static final int Y = 100;
	private static final int STEPS = 15;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);

			// a long strip of mire, the hunter at its west end facing east
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				at[0] = player(server).blockPosition().atY(Y).offset(0, 0, 120);
				BlockPos p = at[0];
				for (int x = -4; x <= 24; x++) {
					for (int z = -3; z <= 3; z++) {
						level.setBlock(p.offset(x, -1, z), MistinnBlocks.FEN_MIRE.defaultBlockState(), 2);
						level.setBlock(p.offset(x, -2, z), MistinnBlocks.FEN_PEAT.defaultBlockState(), 2);
						for (int y = 0; y <= 5; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				player(server).setGameMode(GameType.SURVIVAL);
			});
			home(world, at[0]);
			context.waitTicks(20);

			// walking on at once: only slowed
			check(!context.computeOnClient(mc -> FenMireBlock.taken(mc.player)), "a hunter who has just stepped in is not taken");
			double free = walk(context, STEPS);
			check(free > 0.6, "walking on, the hunter gets on: " + free);

			// standing still a while: taken, and the same steps get far less far
			home(world, at[0]);
			context.waitTicks(FenMireBlock.GRIPS + 30);
			check(context.computeOnClient(mc -> FenMireBlock.taken(mc.player)), "after standing still, the mire has taken the hunter");
			System.out.println("[mistinn mire grip] server sees it too: " + world.getServer().computeOnServer(server -> FenMireBlock.taken(player(server))));
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.runOnClient(mc -> mc.player.setXRot(70.0F));
			context.waitTicks(10);
			context.takeScreenshot(TestScreenshotOptions.of("fen-mire-grip").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.runOnClient(mc -> mc.player.setXRot(20.0F));
			double held = walk(context, STEPS);
			check(held < free * 0.7, "taken, the same steps get far less far: " + held + " against " + free);

			// a few more hard steps and the leg comes free
			context.runOnClient(mc -> mc.options.keyUp.setDown(true));
			boolean loose = false;
			for (int i = 0; i < 60 && !loose; i++) {
				context.waitTick();
				loose = !context.computeOnClient(mc -> FenMireBlock.taken(mc.player));
			}
			context.runOnClient(mc -> mc.options.keyUp.setDown(false));
			check(loose, "a few more hard steps pull the hunter free");
		}
	}

	/** Puts the hunter back on the west end of the strip, facing east. */
	private static void home(final TestSingleplayerContext world, final BlockPos at) {
		world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), at.getX() + 0.5, Y, at.getZ() + 0.5, Set.of(), -90.0F,
			20.0F, true));
	}

	/** Holds forward for some ticks and says how far east the hunter got. */
	private static double walk(final ClientGameTestContext context, final int ticks) {
		double from = context.computeOnClient(mc -> mc.player.getX());
		context.runOnClient(mc -> mc.options.keyUp.setDown(true));
		context.waitTicks(ticks);
		context.runOnClient(mc -> mc.options.keyUp.setDown(false));
		return context.computeOnClient(mc -> mc.player.getX()) - from;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn mire grip] ok: " + what);
	}
}
