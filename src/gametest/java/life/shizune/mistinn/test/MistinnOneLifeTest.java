package life.shizune.mistinn.test;

import java.util.Optional;
import life.shizune.mistinn.bell.BellService;
import life.shizune.mistinn.bell.RestService;
import life.shizune.mistinn.client.death.MissionEndScreen;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;

/**
 * A hardcore world has one life in it. The death screen there offered the way back to the bell and the bed like any other,
 * and whoever took it found themselves a spectator; now it says what there is: to stay and watch, or to leave.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnOneLifeTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(s -> s.setGameMode(WorldCreationUiState.SelectedGameMode.HARDCORE)).create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runOnServer(server -> {
				check(server.isHardcore(), "the world has one life in it");
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				BlockPos bell = hunter.blockPosition().offset(2, 0, 0);
				hunter.level().setBlockAndUpdate(bell, MistinnBlocks.GOLDEN_BELL.defaultBlockState());
				check(BellService.rest(hunter, bell), "the bell rings");
				hunter.setAttached(MistinnAttachments.REST, RestService.get(hunter).withBed(Optional.of(GlobalPos.of(hunter.level().dimension(), bell.above(4))), true));
			});
			context.waitTicks(5);
			world.getServer().runCommand("kill @a");
			context.waitFor(mc -> mc.gui.screen() instanceof MissionEndScreen, 200);
			context.waitTicks(160);
			MissionEndScreen screen = context.computeOnClient(mc -> (MissionEndScreen) mc.gui.screen());
			check("death.mistinn.return.over".equals(screen.onwardKey()), "it does not promise a way back: " + screen.onwardKey());
			check(screen.choiceCount() == 2, "to watch or to leave, with neither bell nor bed among them: " + screen.choiceCount());
			context.takeScreenshot("one-life");
			double[] at = screen.choiceCentre(0);
			double scale = context.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
			context.getInput().setCursorPos(at[0] * scale, at[1] * scale);
			context.waitTicks(2);
			context.getInput().pressMouse(MistinnClientGameTest.LEFT);
			context.waitFor(mc -> mc.gui.screen() == null && mc.player != null && mc.player.isAlive(), 200);
			context.waitTicks(10);
			world.getServer().runOnServer(server -> check(server.getPlayerList().getPlayers().getFirst().isSpectator(), "and staying is to watch"));
		}
	}

	private static void check(final boolean holds, final String what) {
		if (!holds) {
			throw new AssertionError(what);
		}
	}
}
