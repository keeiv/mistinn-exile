package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.client.death.DeathScene;
import life.shizune.mistinn.client.death.MissionEndScreen;
import life.shizune.mistinn.hunt.Hirari;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** 天下潔, as whoever fell from it sees it: the screen after that fall is spoken by somebody else, in every language alike. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnHirariScreenTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!getClass().getSimpleName().equals(System.getProperty("mistinn.only"))) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("difficulty peaceful");
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				BlockPos pos = hunter.blockPosition().above(12).immutable();
				for (BlockPos floor : BlockPos.betweenClosed(pos.offset(-8, -1, -8), pos.offset(8, -1, 8))) {
					hunter.level().setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				hunter.setGameMode(GameType.SURVIVAL);
				hunter.teleportTo(server.overworld(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 180.0F, 10.0F, true);
			});
			context.waitTicks(30);
			world.getServer().runOnServer(server -> Hirari.fling(server.getPlayerList().getPlayers().getFirst()));
			context.waitFor(mc -> mc.gui.screen() instanceof MissionEndScreen, 900);
			context.waitFor(mc -> DeathScene.seconds() > DeathScene.SCREEN + 1.8F, 400);
			context.waitTicks(5);
			String[] seen = context.computeOnClient(mc -> mc.gui.screen() instanceof MissionEndScreen end
				? new String[] {end.quoteKey(), end.onwardKey()} : new String[] {String.valueOf(mc.gui.screen()), ""});
			if (!seen[0].startsWith("death.mistinn.quote.hirari.") || !seen[1].equals("death.mistinn.return.hirari")) {
				throw new AssertionError("that fall has a voice of its own: " + seen[0] + " / " + seen[1]);
			}
			for (String code : new String[] {"zh_tw", "en_gb", "ja_jp"}) {
				context.runOnClient(mc -> {
					mc.getLanguageManager().setSelected(code);
					mc.options.languageCode = code;
					mc.reloadResourcePacks();
				});
				context.waitTicks(60);
				context.waitFor(mc -> mc.gui.overlay() == null, 1200);
				context.waitTicks(5);
				context.takeScreenshot("hirari-screen-" + code);
			}
			context.runOnClient(mc -> mc.player.respawn());
			context.waitFor(mc -> mc.player != null && mc.player.isAlive(), 200);
		}
	}
}
