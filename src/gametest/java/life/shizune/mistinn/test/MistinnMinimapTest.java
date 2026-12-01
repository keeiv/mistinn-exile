package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.client.map.MinimapHud;
import life.shizune.mistinn.client.map.MinimapTexture;
import life.shizune.mistinn.client.worldmap.ExploredMap;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/**
 * The minimap stays up: a destroyed head and an open screen leave it be; only the debug screen covers it. Under the
 * open sky it shows the land, and the land in sight is remembered for when it is no longer loaded. Down a sealed
 * tunnel, where the sky does not reach, it shows the floor the hunter walks on, the rock round it dark; back under the
 * sky it shows the land again. Far off, the remembered land at home is let go after a while and read back when wanted.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnMinimapTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			context.waitTicks(20);
			check(context.computeOnClient(mc -> MinimapTexture.ready() && MinimapHud.reserved() > 0), "the minimap is up");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BodyService.set(player, BodyService.get(player).with(BodyPart.HEAD, 0.0F));
			});
			context.waitTicks(5);
			check(context.computeOnClient(mc -> MinimapHud.reserved() > 0), "a destroyed head does not take the minimap away");
			context.runOnClient(mc -> mc.gui.setScreen(new ChatScreen("", false)));
			context.waitTicks(3);
			check(context.computeOnClient(mc -> MinimapHud.reserved() > 0), "nor does an open screen");
			context.runOnClient(mc -> mc.gui.setScreen(null));
			context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F3);
			context.waitTicks(3);
			check(context.computeOnClient(mc -> MinimapHud.reserved() == 0), "only the debug screen, which fills that corner, covers it");
			context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F3);
			world.getServer().runOnServer(server -> BodyService.restoreAll(server.getPlayerList().getPlayers().getFirst()));

			context.waitTicks(60);
			check(context.computeOnClient(mc -> !MinimapTexture.cave()), "under the open sky the map shows the land");
			check(context.computeOnClient(mc -> ExploredMap.colourAt(mc.player.getBlockX(), mc.player.getBlockZ()) != 0),
				"and the land in sight is remembered, for when it is no longer loaded");

			// down a sealed tunnel running east, in solid stone
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				ServerLevel level = server.overworld();
				BlockPos at = player.blockPosition().offset(0, 40, 0);
				for (BlockPos stone : BlockPos.betweenClosed(at.offset(-20, -3, -20), at.offset(20, 6, 20))) {
					level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
				}
				for (BlockPos air : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(16, 2, 1))) {
					level.setBlockAndUpdate(air, Blocks.AIR.defaultBlockState());
				}
				player.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(80);
			check(context.computeOnClient(mc -> MinimapTexture.cave()), "where the sky does not reach, the map goes underground");
			int half = MinimapTexture.SIZE / 2;
			int scale = context.computeOnClient(mc -> Math.max(1, MinimapTexture.scale()));
			check(context.computeOnClient(mc -> MinimapTexture.pixel(half + 8 / scale, half) != MinimapTexture.rock()), "the tunnel ahead is drawn as floor");
			check(context.computeOnClient(mc -> MinimapTexture.pixel(half, half - 8 / scale) == MinimapTexture.rock()), "and the rock beside it as rock");

			// back out under the sky
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.teleportTo(server.overworld(), player.getX(), player.getY() + 10, player.getZ(), Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(60);
			check(context.computeOnClient(mc -> !MinimapTexture.cave()), "and comes back up with the hunter");

			// far off and a while later, the remembered land at home is let go, and read back when it is wanted
			int[] home = context.computeOnClient(mc -> new int[] {mc.player.getBlockX(), mc.player.getBlockZ()});
			check(context.computeOnClient(mc -> ExploredMap.held(home[0], home[1])), "the land at home is held while the hunter is there");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.teleportTo(player.level(), home[0] + 3000.5, player.getY(), home[1] + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(1500);
			check(context.computeOnClient(mc -> !ExploredMap.held(home[0], home[1])), "far off and long unused, it is let go");
			check(context.computeOnClient(mc -> ExploredMap.colourAt(home[0], home[1]) != 0 && ExploredMap.held(home[0], home[1])),
				"and read back from what was written out when it is wanted");
		}
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
		System.out.println("[mistinn minimap] ok: " + message);
	}
}
