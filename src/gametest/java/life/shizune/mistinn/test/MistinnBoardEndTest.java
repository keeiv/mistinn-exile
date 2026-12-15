package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardService;
import life.shizune.mistinn.board.BoardTally;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;

/**
 * How a game ends, without playing a whole one to get there: the board plays itself a quarter of an hour in, with
 * one side's middle road and court already broken open. The other side's pieces go through and put the heart out,
 * and the game is decided by that, not by the clock.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBoardEndTest implements FabricClientGameTest {
	private static final int LONGEST = 9600;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runOnServer(server -> {
				server.setDifficulty(Difficulty.NORMAL, true);
				BoardService.doneTicks = 100000;
				BoardService.playItself(server);
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.setGameMode(GameType.SPECTATOR);
				player.teleportTo(server.getLevel(Board.KEY), 0.5, 110.0, -60.5, Set.of(), 0.0F, 90.0F, true);
			});
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				BoardTally.age(15 * 1200);
				BoardTally.breach(server.getLevel(Board.KEY), Board.Side.BELL, 2);
				check(BoardTally.heartStands(Board.Side.BELL) && BoardTally.standing(Board.Side.BELL) == 9, "the bell's middle road and court lie open: " + BoardTally.standing(Board.Side.BELL));
			});
			// pawns that have come all the way down the road strike the heart they find open, as the board's pieces do
			float heart = world.getServer().computeOnServer(server -> {
				BoardTally.pawnsAtHeart(server.getLevel(Board.KEY), Board.Side.LAMP, 2, 3);
				return BoardTally.heartLeft(Board.Side.BELL);
			});
			context.waitTicks(60);
			float struck = world.getServer().computeOnServer(server -> BoardTally.heartLeft(Board.Side.BELL));
			check(struck < heart, "pawns through the gate strike the open heart: " + heart + " -> " + struck);
			int ran = 0;
			while (ran < LONGEST) {
				context.waitTicks(20);
				ran += 20;
				if (world.getServer().computeOnServer(server -> BoardService.stage() == BoardService.DONE)) {
					break;
				}
				if (ran % 1200 == 0) {
					int minute = ran / 1200;
					world.getServer().runOnServer(server -> System.out.println("[mistinn board end] minute " + minute + ": posts " + BoardTally.standing(Board.Side.LAMP) + "/"
						+ BoardTally.standing(Board.Side.BELL) + " doing " + BoardTally.doing() + " tick " + server.getAverageTickTimeNanos() / 1000000.0 + " ms\n  lamp: "
						+ BoardTally.places(Board.Side.LAMP)));
				}
			}
			int took = ran;
			world.getServer().runOnServer(server -> {
				check(BoardService.won() == Board.Side.LAMP, "the lamp wins the game: " + BoardService.won() + " after " + took + " ticks");
				check(!BoardTally.heartStands(Board.Side.BELL) && BoardTally.heartStands(Board.Side.LAMP), "by putting the bell's heart out");
				System.out.println("[mistinn board end] tick " + server.getAverageTickTimeNanos() / 1000000.0 + " ms");
			});
		}
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn board end] ok: " + what);
	}
}
