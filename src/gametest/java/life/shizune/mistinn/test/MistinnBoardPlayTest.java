package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardOrders;
import life.shizune.mistinn.board.BoardPawn;
import life.shizune.mistinn.board.BoardService;
import life.shizune.mistinn.board.BoardSlot;
import life.shizune.mistinn.board.BoardTable;
import life.shizune.mistinn.board.BoardTally;
import life.shizune.mistinn.board.Seat;
import life.shizune.mistinn.client.board.BoardBoxScreen;
import life.shizune.mistinn.client.board.BoardFieldScreen;
import life.shizune.mistinn.client.board.BoardHand;
import life.shizune.mistinn.client.board.BoardLesson;
import life.shizune.mistinn.client.board.BoardTableScreen;
import life.shizune.mistinn.client.board.BoardView;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A hunter's first game alone against the board, played the way the board is played: from above, with the
 * pointer. The salt piece sets the table and the game is sat down to; on the board the view hangs over their
 * place and nothing of the game's usual is drawn; the first game's lesson goes on as each thing is done (the view
 * pushed about, a walk by the right button to exactly where the pointer was, the pawns held back until then, a
 * pawn struck, a skill done); a blow that would kill presses them again; salt buys at the box; and getting up
 * hands back what they came with, their own view, and counts the game as played.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBoardPlayTest implements FabricClientGameTest {
	private static Vec3 sent = Vec3.ZERO;
	private static Vec3 from = Vec3.ZERO;
	private static double walked;
	private static int set;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		BoardService.aloneTicks = 10;
		BoardService.pressTicks = 40;
		BoardFieldScreen.driven = true;
		// as most hunters see it: the size a full screen comes out at, and the words the game is written in first
		context.runOnClient(mc -> {
			mc.getWindow().setWindowed(960, 540);
			mc.options.guiScale().set(2);
			mc.resizeGui();
			mc.getLanguageManager().setSelected("zh_tw");
			mc.reloadResourcePacks();
		});
		context.waitTicks(20);
		context.waitFor(mc -> mc.gui.overlay() == null, 1200);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runOnServer(server -> {
				server.setDifficulty(Difficulty.NORMAL, true);
				ServerPlayer player = hunter(server);
				player.getInventory().clearContent();
				player.getInventory().setItem(0, new ItemStack(MistinnItems.SALT_PIECE));
				player.getInventory().setItem(1, new ItemStack(MistinnItems.LAMP_OIL, 3));
				BoardService.layNow(server.getLevel(Board.KEY));
				check(server.getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,
					life.shizune.mistinn.Mistinn.id("salt_piece"))).isPresent(), "a salt piece can be made");
			});
			context.waitTicks(5);
			// the piece turned over in the hand, as the right button does
			context.runOnClient(mc -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND));
			context.waitTicks(3);
			context.takeScreenshot("board-01-table");
			context.runOnClient(mc -> {
				check(mc.gui.screen() instanceof BoardTableScreen, "the salt piece sets the table");
				((BoardTableScreen) mc.gui.screen()).sit(Board.Mode.ALONE.ordinal());
			});
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Board.KEY && mc.player != null, 600);
			context.waitTicks(40);
			context.runOnClient(mc -> System.out.println("[mistinn board play] on the board: view " + mc.player.getAttached(BoardService.VIEW) + " active " + BoardView.active()
				+ " screen " + mc.gui.screen()));
			context.waitFor(mc -> mc.gui.screen() instanceof BoardFieldScreen, 100);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = hunter(server);
				check(Seat.taken(player) && BoardService.stage() == BoardService.PLAY, "sat alone, the game is played");
				check(BoardTally.standing(Board.Side.LAMP) == 13 && BoardTally.standing(Board.Side.BELL) == 13, "every post and both hearts stand");
			});
			context.runOnClient(mc -> {
				BoardTable.Score score = mc.player.getAttached(BoardTable.SCORE);
				check(score != null && score.get(BoardTable.Score.POSTS) == 13 && score.get(BoardTable.Score.GROWN) == 1, "their own screen is told how the game stands: " + score);
				check(BoardView.active() && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK, "the board is seen from above");
				check(BoardLesson.step() == BoardLesson.Step.VIEW, "a first game begins with its lesson: " + BoardLesson.step());
				check(mc.player.getAttachedOrElse(BoardOrders.FIELD, BoardOrders.Field.NONE).get(BoardOrders.Field.HELD) == 1, "and the pawns are held back for it");
				// where something on the board lands on the screen, and where that place on the screen lands on the board, agree
				Vec3 somewhere = mc.player.position().add(5.0, 0.0, -7.0);
				float[] on = BoardView.screen(somewhere, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), 1.0F);
				Vec3 back = BoardView.ground(on[0], on[1], mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), 1.0F);
				check(back != null && back.distanceTo(new Vec3(somewhere.x, back.y, somewhere.z)) < 0.05, "the pointer and the board agree: " + somewhere + " " + back);
				screen(mc).point(mc.getWindow().getGuiScaledWidth() / 2.0, mc.getWindow().getGuiScaledHeight() / 2.0);
			});
			context.takeScreenshot("board-02-court");
			// the wheel brings the view down as near as it goes, over the court where the side's pieces still stand together
			context.getInput().scroll(12.0);
			context.waitTicks(10);
			context.takeScreenshot("board-02-near");
			context.getInput().scroll(-5.5);
			context.waitTicks(5);
			// the view let go, pushed about at the screen's edge, and brought back
			context.runOnClient(mc -> {
				screen(mc).keyPressed(new KeyEvent(InputConstants.KEY_Y, 0, 0));
				screen(mc).point(0.0, mc.getWindow().getGuiScaledHeight() / 2.0);
			});
			context.waitTicks(14);
			context.runOnClient(mc -> {
				check(BoardView.over(1.0F).distanceTo(mc.player.position()) > 10.0, "the view goes where the pointer pushes it");
				screen(mc).point(mc.getWindow().getGuiScaledWidth() / 2.0, mc.getWindow().getGuiScaledHeight() / 2.0);
				screen(mc).keyPressed(new KeyEvent(InputConstants.KEY_SPACE, 0, 0));
			});
			context.waitTicks(3);
			context.runOnClient(mc -> {
				screen(mc).keyReleased(new KeyEvent(InputConstants.KEY_SPACE, 0, 0));
				screen(mc).keyPressed(new KeyEvent(InputConstants.KEY_Y, 0, 0));
				check(BoardLesson.step() == BoardLesson.Step.WALK, "which is the lesson's first step done: " + BoardLesson.step());
				// the right button on the ground, up and to the right of the place
				int width = mc.getWindow().getGuiScaledWidth();
				int height = mc.getWindow().getGuiScaledHeight();
				sent = BoardView.ground(width * 0.7, height * 0.22, width, height, 1.0F);
				screen(mc).order(width * 0.7, height * 0.22);
			});
			context.waitFor(mc -> mc.player.position().distanceTo(new Vec3(sent.x, mc.player.getY(), sent.z)) < 0.8, 300);
			context.waitTicks(10);
			context.takeScreenshot("board-03-walked");
			context.runOnClient(mc -> check(BoardLesson.step() == BoardLesson.Step.ROAD, "walked to where the pointer was, and the lesson goes on: " + BoardLesson.step()));
			world.getServer().runOnServer(server -> {
				ServerPlayer player = hunter(server);
				check(player.position().distanceTo(new Vec3(sent.x, player.getY(), sent.z)) < 1.0, "the board has them there too");
				player.teleportTo(0.5, player.getY(), 26.5);
			});
			// the pawns come once the lesson lets them, and meet in the middle
			context.waitFor(mc -> pawn(mc) != null, 1200);
			context.waitTicks(20);
			context.takeScreenshot("board-04-pawns");
			for (int blow = 0; blow < 8; blow++) {
				context.runOnClient(mc -> {
					Entity pawn = pawn(mc);
					if (pawn == null) {
						return;
					}
					float[] on = BoardView.screen(pawn.position().add(0.0, 0.6, 0.0), mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), 1.0F);
					screen(mc).point(on[0], on[1]);
					screen(mc).order(on[0], on[1]);
					if (BoardHand.foeTargeted(mc)) {
						set++;
					}
				});
				context.waitTicks(40);
			}
			context.takeScreenshot("board-05-striking");
			check(set >= 3, "the right button on something of the other side sets the place on it: " + set);
			world.getServer().runOnServer(server -> check(BoardTally.salt(hunter(server)) > 100 || BoardTally.struck(hunter(server)),
				"and the board strikes for them: salt " + BoardTally.salt(hunter(server))));
			// a point no pointer on the board could give (once enough to strike everything of the other side) is no point at all
			context.runOnClient(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
				new BoardOrders.OrderPayload(BoardOrders.OrderPayload.SKILL, -1, 1.0E200, 0.0)));
			context.waitTicks(10);
			context.runOnClient(mc -> {
				check(mc.player.getAttached(BoardTable.SCORE).get(BoardTable.Score.READY) == 0, "a skill asked for off the edge of everything is not done");
				check(BoardLesson.step() == BoardLesson.Step.SKILL, "three strikes asked for, and the lesson is at the skills: " + BoardLesson.step());
				check(screen(mc).skill(0), "Q is done towards the pointer");
				// two quick starts after the pointer would be the double tap that sprints, anywhere else
				mc.player.setSprinting(true);
			});
			context.waitTicks(25);
			context.runOnClient(mc -> {
				check(mc.player.getAttached(BoardTable.SCORE).get(BoardTable.Score.READY) > 0, "and rests before it can be done again");
				check(!mc.player.isSprinting(), "and nobody sprints at the board: a place goes at its own pace");
			});
			world.getServer().runOnServer(server -> hunter(server).hurtServer(hunter(server).level(), hunter(server).damageSources().generic(), 1000.0F));
			context.waitTicks(25);
			context.takeScreenshot("board-06-pressed");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = hunter(server);
				check(player.isAlive() && BoardService.pressed(player) && Math.abs(player.getZ()) > 100.0, "a blow that would kill presses them again at their own end");
			});
			context.waitTicks(60);
			// salt enough for one of everything, spent at the box
			world.getServer().runOnServer(server -> BoardTally.grant(hunter(server), 1000));
			context.waitTicks(25);
			context.runOnClient(mc -> screen(mc).keyPressed(new KeyEvent(InputConstants.KEY_P, 0, 0)));
			context.waitTicks(3);
			context.takeScreenshot("board-07-box");
			context.runOnClient(mc -> ((BoardBoxScreen) mc.gui.screen()).buy(BoardSlot.Buy.EDGE));
			context.waitTicks(25);
			context.runOnClient(mc -> {
				BoardTable.Score score = mc.player.getAttached(BoardTable.SCORE);
				check(score.get(BoardTable.Score.BOUGHT) == 1, "an edge is bought at the box: " + score);
			});
			// and a longer stride: the hunter walks as much quicker for it as a piece of their kind would
			world.getServer().runOnServer(server -> walked = hunter(server).getAttributeValue(Attributes.MOVEMENT_SPEED));
			context.runOnClient(mc -> ((BoardBoxScreen) mc.gui.screen()).buy(BoardSlot.Buy.STRIDE));
			context.waitTicks(25);
			world.getServer().runOnServer(server -> {
				double now = hunter(server).getAttributeValue(Attributes.MOVEMENT_SPEED);
				check(now > walked * 1.06, "a stride bought makes the hunter walk a good deal quicker: " + walked + " -> " + now);
			});
			context.runOnClient(mc -> mc.gui.setScreen(null));
			context.waitTicks(3);
			context.runOnClient(mc -> screen(mc).keyPressed(new KeyEvent(InputConstants.KEY_TAB, 0, 0)));
			context.waitTicks(3);
			context.takeScreenshot("board-08-places");
			// the place sent off and the box opened over the board at once: the view keeps after the walking hunter all the same
			context.runOnClient(mc -> {
				screen(mc).keyReleased(new KeyEvent(InputConstants.KEY_TAB, 0, 0));
				screen(mc).order(mc.getWindow().getGuiScaledWidth() * 0.5, mc.getWindow().getGuiScaledHeight() * 0.2);
				from = mc.player.position();
				screen(mc).keyPressed(new KeyEvent(InputConstants.KEY_P, 0, 0));
			});
			context.waitTicks(30);
			context.runOnClient(mc -> {
				Vec3 over = BoardView.over(1.0F);
				check(mc.gui.screen() instanceof BoardBoxScreen && mc.player.position().distanceTo(from) > 2.0
					&& Math.hypot(over.x - mc.player.getX(), over.z - mc.player.getZ()) < 0.5,
					"with the box open over the board, the view still keeps after the hunter walking under it: " + from + " " + mc.player.position() + " " + over);
				mc.gui.setScreen(null);
			});
			context.waitTicks(3);
			world.getServer().runOnServer(server -> BoardService.resign(hunter(server)));
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.OVERWORLD && mc.player != null, 400);
			context.waitTicks(20);
			context.runOnClient(mc -> {
				check(!BoardView.active() && mc.gui.screen() == null && mc.options.getCameraType() == CameraType.FIRST_PERSON, "up from the board, the view is their own again");
				check(mc.player.getAttachedOrElse(BoardOrders.GAMES, 0) == 0, "a first game got up from half taught is taught again next time");
			});
			world.getServer().runOnServer(server -> {
				ServerPlayer player = hunter(server);
				check(!Seat.taken(player) && player.getInventory().getItem(0).is(MistinnItems.SALT_PIECE) && player.getInventory().getItem(1).getCount() == 3,
					"getting up hands back what they came with, and nothing of the board's");
				check(!player.getInventory().contains(new ItemStack(MistinnItems.ANCHOR_BLADE)), "the board's blade stays on the board");
			});
		} finally {
			BoardFieldScreen.driven = false;
			context.runOnClient(mc -> {
				mc.options.guiScale().set(0);
				mc.resizeGui();
				mc.getLanguageManager().setSelected("en_us");
				mc.reloadResourcePacks();
			});
			context.waitTicks(20);
			context.waitFor(mc -> mc.gui.overlay() == null, 1200);
		}
	}

	private static BoardFieldScreen screen(final Minecraft mc) {
		return (BoardFieldScreen) mc.gui.screen();
	}

	/** The nearest pawn of the other side within sight of the hunter, or null. */
	private static Entity pawn(final Minecraft mc) {
		Entity best = null;
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (entity instanceof BoardPawn pawn && pawn.isAlive() && pawn.side() == Board.Side.BELL && pawn.distanceTo(mc.player) < 24.0
				&& (best == null || pawn.distanceTo(mc.player) < best.distanceTo(mc.player))) {
				best = pawn;
			}
		}
		return best;
	}

	private static ServerPlayer hunter(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn board play] ok: " + what);
	}
}
