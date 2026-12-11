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
 * The board playing a whole game against itself, nobody sat at it: pawns go down all five roads, pieces fell one
 * another, posts fall, and one side puts out the other's heart well inside the half hour. Along the way no piece
 * stands for long with nothing to do, and the game is not decided before it has been fought.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBoardGameTest implements FabricClientGameTest {
	/** The game's own half hour, and a little over. */
	private static final int LONGEST = 38000;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			long began = world.getServer().computeOnServer(server -> {
				server.setDifficulty(Difficulty.NORMAL, true);
				BoardService.doneTicks = 100000;
				BoardService.playItself(server);
				// someone has to be there for the board to go on at all: the hunter looks down on it from above, touching nothing
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.setGameMode(GameType.SPECTATOR);
				player.teleportTo(server.getLevel(Board.KEY), 0.5, 110.0, 0.5, Set.of(), 0.0F, 90.0F, true);
				server.tickRateManager().setTickRate(200.0F);
				return server.overworld().getGameTime();
			});
			int idlest = 0;
			long ran = 0L;
			long told = 0L;
			while (ran < LONGEST) {
				context.waitTicks(10);
				ran = world.getServer().computeOnServer(server -> server.overworld().getGameTime()) - began;
				boolean done = world.getServer().computeOnServer(server -> BoardService.stage() == BoardService.DONE);
				if (!done) {
					idlest = Math.max(idlest, world.getServer().computeOnServer(server -> BoardTally.idlest()));
				}
				if (ran - told >= 1200 || done) {
					told = ran;
					int idle = idlest;
					long minute = ran / 1200;
					world.getServer().runOnServer(server -> System.out.println("[mistinn board game] minute " + minute
						+ ": posts " + BoardTally.standing(Board.Side.LAMP) + "/" + BoardTally.standing(Board.Side.BELL)
						+ " felled " + BoardTally.felled(Board.Side.LAMP) + "/" + BoardTally.felled(Board.Side.BELL)
						+ " pawns " + BoardTally.pawns(Board.Side.LAMP) + "/" + BoardTally.pawns(Board.Side.BELL)
						+ " worth " + BoardTally.worth(Board.Side.LAMP) + "/" + BoardTally.worth(Board.Side.BELL)
						+ " grown " + BoardTally.grown(Board.Side.LAMP) + "/" + BoardTally.grown(Board.Side.BELL)
						+ " doing " + BoardTally.doing() + " idlest " + idle + "\n  lamp: " + BoardTally.places(Board.Side.LAMP) + "\n  bell: " + BoardTally.places(Board.Side.BELL)));
				}
				if (done) {
					break;
				}
			}
			long took = ran;
			int idle = idlest;
			world.getServer().runOnServer(server -> {
				Board.Side won = BoardService.won();
				int felled = BoardTally.felled(Board.Side.LAMP) + BoardTally.felled(Board.Side.BELL);
				check(won != null, "a side won, in " + took + " ticks");
				check(took > 4 * 1200, "not before the game had been fought");
				check(took < 30 * 1200, "and by a heart put out, not by the clock");
				check(felled >= 6, "pieces fell one another along the way: " + felled);
				check(BoardTally.standing(won.other()) <= 8, "and posts fell: the losing side has " + BoardTally.standing(won.other()) + " of thirteen standing");
				check(idle < 400, "no piece stood for long with nothing to do: " + idle + " ticks at most");
				server.tickRateManager().setTickRate(20.0F);
			});
		}
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn board game] ok: " + what);
	}
}
