package life.shizune.mistinn.test;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardGround;
import life.shizune.mistinn.board.BoardOrders;
import life.shizune.mistinn.board.BoardResult;
import life.shizune.mistinn.board.BoardService;
import life.shizune.mistinn.board.BoardSlot;
import life.shizune.mistinn.board.BoardTally;
import life.shizune.mistinn.board.Seat;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Two hunters at one board, the second one the server's own (nobody plays them): first sat on one side together
 * against the board, where neither can hurt the other, a hunter who gets up leaves their place to the board, and one
 * who stays is still pressed in their own place;
 * then sat across from each other, where a blow lands, a place worn to nothing crumbles and pays whoever did it,
 * and the game once decided counts as one played and leaves nothing of the board on anyone; then on one side again,
 * to the end. What a decided game earns is remembered once each hunter is back where they sat down, and a game got
 * up from earns nothing.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBoardSidesTest implements FabricClientGameTest {
	private static UUID second;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		BoardService.seatingTicks = 40;
		BoardService.pressTicks = 40;
		BoardService.doneTicks = 40;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runOnServer(server -> {
				server.setDifficulty(Difficulty.NORMAL, true);
				BoardService.layNow(server.getLevel(Board.KEY));
				GameProfile profile = new GameProfile(UUID.randomUUID(), "Second");
				second = profile.id();
				ServerPlayer mate = new ServerPlayer(server, server.overworld(), profile, ClientInformation.createDefault());
				// a line that goes nowhere: what the server sends this hunter is kept and never read
				Connection line = new Connection(PacketFlow.SERVERBOUND);
				new io.netty.channel.embedded.EmbeddedChannel(line);
				server.getPlayerList().placeNewPlayer(line, mate, CommonListenerCookie.createInitial(profile, false));
				mate.teleportTo(host(server).getX() + 2.0, host(server).getY(), host(server).getZ());
				for (ServerPlayer player : server.getPlayerList().getPlayers()) {
					player.getInventory().clearContent();
					player.getInventory().setItem(0, new ItemStack(MistinnItems.SALT_PIECE));
				}
				check(BoardService.open(host(server), Board.Mode.TOGETHER) == BoardResult.SEATED, "a game is opened for one side together");
				check(BoardService.join(mate(server)) == BoardResult.SEATED, "and the second hunter sits down to it");
				BoardService.choose(mate(server), BoardSlot.Kind.BOW);
			});
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Board.KEY && mc.player != null, 600);
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerPlayer host = host(server);
				ServerPlayer mate = mate(server);
				ServerLevel board = server.getLevel(Board.KEY);
				check(BoardService.side(host) == Board.Side.LAMP && BoardService.side(mate) == Board.Side.LAMP, "both are of the lamp");
				check(BoardTally.hunters(Board.Side.LAMP) == 2 && BoardTally.hunters(Board.Side.BELL) == 0, "two places of the lamp are hunters', and the bell is all the board's");
				check(Seat.taken(mate) && mate.level() == board, "the second hunter is on the board with their things kept");
				float before = BoardTally.life(mate);
				mate.hurtServer(board, host.damageSources().playerAttack(host), 8.0F);
				check(BoardTally.life(mate) == before && before > 0.0F, "one's own side cannot be hurt: " + before + " " + BoardTally.life(mate));
				// the first to sit down gets up first
				BoardService.resign(host);
			});
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.OVERWORLD && mc.player != null, 400);
			context.waitTicks(5);
			world.getServer().runOnServer(server -> {
				ServerPlayer mate = mate(server);
				check(BoardTally.hunters(Board.Side.LAMP) == 1 && BoardService.stage() == BoardService.PLAY, "the first hunter gets up, and the board plays their place on");
				check(BoardService.spares(mate) && BoardService.pressed(mate), "the second hunter crumbles and is pressed again");
				net.minecraft.core.BlockPos own = BoardGround.press(Board.Side.LAMP, 1);
				check(mate.blockPosition().distSqr(own) <= 2, "in their own place, not the one left by whoever got up first: " + mate.blockPosition() + " / " + own);
				BoardService.resign(mate);
			});
			context.waitTicks(20);
			world.getServer().runOnServer(server -> check(!Seat.taken(mate(server)) && mate(server).level().dimension() == Level.OVERWORLD,
				"the second hunter gets up and is back where they were"));
			context.waitTicks(30);
			world.getServer().runOnServer(server -> {
				check(BoardService.stage() == BoardService.IDLE, "with nobody sat at it the game is put away: " + BoardService.stage());
				check(host(server).getAttachedOrElse(BoardOrders.GAMES, 0) == 0, "a game got up from undecided, its lesson unfinished, does not count as played");
				check(!AchievementService.has(host(server), Achievement.BOARD_GAME) && !AchievementService.has(mate(server), Achievement.BOARD_GAME),
					"nor is anything of it remembered");
				check(BoardService.open(host(server), Board.Mode.ACROSS) == BoardResult.SEATED, "a game is opened to be played across");
				check(BoardService.join(mate(server)) == BoardResult.SEATED, "and the second hunter sits down");
			});
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Board.KEY && mc.player != null, 600);
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerPlayer host = host(server);
				ServerPlayer mate = mate(server);
				check(BoardService.side(host) == Board.Side.LAMP && BoardService.side(mate) == Board.Side.BELL, "they sit across from each other");
				check(BoardTally.hunters(Board.Side.LAMP) == 1 && BoardTally.hunters(Board.Side.BELL) == 1, "each side has one hunter and five of the board's");
				BoardOrders.Field field = host.getAttachedOrElse(BoardOrders.FIELD, BoardOrders.Field.NONE);
				int hunters = 0;
				for (int place = 0; place < Board.PIECES * 2; place++) {
					hunters += field.get(BoardOrders.Field.PLACES + place * BoardOrders.Field.PLACE + 10);
				}
				check(hunters == 2, "the field as the board shows it has both hunters: " + hunters);
				// the first hunter sets their place on the second, the way the right button does, and the board strikes for them
				mate.teleportTo(host.getX() + 1.5, host.getY(), host.getZ());
				BoardTally.set(host, mate);
			});
			context.waitTicks(30);
			world.getServer().runOnServer(server -> {
				ServerPlayer host = host(server);
				ServerPlayer mate = mate(server);
				check(BoardTally.life(mate) < BoardTally.most(mate), "a hunter's place strikes a hunter of the other side: " + BoardTally.life(mate) + " of " + BoardTally.most(mate));
				BoardTally.wear(mate, host, 1000.0F);
				check(mate.isAlive() && BoardService.pressed(mate), "worn to nothing, they crumble and are pressed again");
				check(BoardTally.felledBy(host) == 1, "and whoever did it is paid for it: " + BoardTally.felledBy(host));
				BoardService.end(server, Board.Side.LAMP);
			});
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.OVERWORLD && mc.player != null, 600);
			context.waitTicks(30);
			world.getServer().runOnServer(server -> {
				ServerPlayer host = host(server);
				ServerPlayer mate = mate(server);
				check(host.getAttachedOrElse(BoardOrders.GAMES, 0) == 1 && mate.getAttachedOrElse(BoardOrders.GAMES, 0) == 1, "a game decided counts as one played, for both");
				check(!Seat.taken(host) && !Seat.taken(mate) && host.getInventory().getItem(0).is(MistinnItems.SALT_PIECE) && mate.getInventory().getItem(0).is(MistinnItems.SALT_PIECE),
					"and both have back what they sat down with");
				check(host.getAttribute(Attributes.MOVEMENT_SPEED).getModifiers().stream().noneMatch(modifier -> modifier.id().getPath().startsWith("board_")),
					"nothing of the board is left on how fast they go: " + host.getAttribute(Attributes.MOVEMENT_SPEED).getModifiers());
				check(AchievementService.has(host, Achievement.BOARD_GAME) && AchievementService.has(mate, Achievement.BOARD_GAME),
					"a game played to its end is remembered by both, won or lost");
				check(AchievementService.has(host, Achievement.BOARD_WHOLE) && AchievementService.has(host, Achievement.BOARD_ACROSS),
					"the winner, never crumbled, beat a hunter sat across the board");
				check(!AchievementService.has(mate, Achievement.BOARD_WHOLE) && !AchievementService.has(mate, Achievement.BOARD_ACROSS)
					&& !AchievementService.has(host, Achievement.BOARD_LAMP), "the loser earns only the game, and nobody sat on one side with another");
				check(BoardService.open(host, Board.Mode.TOGETHER) == BoardResult.SEATED && BoardService.join(mate) == BoardResult.SEATED,
					"they sit down on one side together once more");
			});
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Board.KEY && mc.player != null, 600);
			context.waitTicks(40);
			world.getServer().runOnServer(server -> BoardService.end(server, Board.Side.LAMP));
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.OVERWORLD && mc.player != null, 600);
			context.waitTicks(30);
			world.getServer().runOnServer(server -> {
				ServerPlayer mate = mate(server);
				check(AchievementService.has(host(server), Achievement.BOARD_LAMP) && AchievementService.has(mate, Achievement.BOARD_LAMP),
					"and winning it, both remember sitting under one lamp");
				check(AchievementService.has(mate, Achievement.BOARD_WHOLE), "the second hunter too has now won without crumbling");
				server.getPlayerList().remove(mate);
			});
		}
	}

	private static ServerPlayer host(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static ServerPlayer mate(final MinecraftServer server) {
		return server.getPlayerList().getPlayer(second);
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn board sides] ok: " + what);
	}
}
