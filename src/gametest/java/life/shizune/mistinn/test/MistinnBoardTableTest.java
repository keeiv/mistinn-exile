package life.shizune.mistinn.test;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.UUID;
import java.util.function.Function;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardGround;
import life.shizune.mistinn.board.BoardResult;
import life.shizune.mistinn.board.BoardService;
import life.shizune.mistinn.board.BoardSlot;
import life.shizune.mistinn.client.board.BoardTableScreen;
import life.shizune.mistinn.client.board.BoardView;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The table as a hunter sets it, by the pointer and the real button: alone in a world, where only playing alone is
 * open; with a second hunter in the world, every way open and a game of theirs to sit down to; sat to a game opened
 * across, and crossed over to the bell. Then that game seen from the bell's own side: the view over the bell's court,
 * the bell at the bottom of the screen and the lamp beyond it. The table is shot at the two common screen sizes, in
 * Taiwan Chinese, Japanese and British English.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBoardTableTest implements FabricClientGameTest {
	private static UUID second;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		BoardService.seatingTicks = 300;
		BoardService.doneTicks = 40;
		size(context, 854, 480, "zh_tw");
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runOnServer(server -> {
				server.setDifficulty(Difficulty.NORMAL, true);
				BoardService.layNow(server.getLevel(Board.KEY));
				host(server).getInventory().clearContent();
				host(server).getInventory().setItem(0, new ItemStack(MistinnItems.SALT_PIECE));
			});
			context.waitTicks(5);
			table(context);
			context.takeScreenshot("board-table-alone");
			click(context, mc -> table(mc).tileCentre(BoardSlot.Kind.BOW.ordinal()));
			check(BoardTableScreen.taken() == BoardSlot.Kind.BOW, "the real button on a piece takes it: " + BoardTableScreen.taken());
			context.getInput().pressKey(InputConstants.KEY_2);
			context.waitTicks(2);
			check(BoardTableScreen.taken() == BoardSlot.Kind.SHIELD, "and the number keys take one too: " + BoardTableScreen.taken());
			click(context, mc -> table(mc).choiceCentre(Board.Mode.ACROSS.ordinal()));
			check(context.computeOnClient(mc -> mc.gui.screen() instanceof BoardTableScreen), "alone in the world, playing across is not open and the table stays");
			world.getServer().runOnServer(server -> check(BoardService.stage() == BoardService.IDLE, "and no game was opened"));

			world.getServer().runOnServer(server -> {
				GameProfile profile = new GameProfile(UUID.randomUUID(), "Second");
				second = profile.id();
				ServerPlayer mate = new ServerPlayer(server, server.overworld(), profile, ClientInformation.createDefault());
				// a line that goes nowhere: what the server sends this hunter is kept and never read
				Connection line = new Connection(PacketFlow.SERVERBOUND);
				new io.netty.channel.embedded.EmbeddedChannel(line);
				server.getPlayerList().placeNewPlayer(line, mate, CommonListenerCookie.createInitial(profile, false));
				mate.teleportTo(host(server).getX() + 2.0, host(server).getY(), host(server).getZ());
				mate.getInventory().clearContent();
				mate.getInventory().setItem(0, new ItemStack(MistinnItems.SALT_PIECE));
			});
			context.waitTicks(10);
			context.takeScreenshot("board-table-others");
			click(context, mc -> table(mc).choiceCentre(Board.Mode.ACROSS.ordinal()));
			context.waitTicks(5);
			world.getServer().runOnServer(server -> check(BoardService.stage() == BoardService.SEATING && BoardService.side(host(server)) == Board.Side.LAMP,
				"with someone else in the world, the real button opens a game across, the host at the lamp"));
			table(context);
			context.takeScreenshot("board-table-seated-lamp");
			click(context, mc -> table(mc).choiceCentre(BoardTableScreen.CROSS));
			context.waitTicks(5);
			world.getServer().runOnServer(server -> {
				check(BoardService.side(host(server)) == Board.Side.BELL, "crossing over by the real button sits them at the bell: " + BoardService.side(host(server)));
				check(BoardService.join(mate(server)) == BoardResult.SEATED && BoardService.side(mate(server)) == Board.Side.LAMP, "and the second hunter sits down across, at the lamp");
			});
			context.waitTicks(3);
			check(context.computeOnClient(mc -> mc.player.getAttachedOrElse(BoardService.VIEW, BoardService.View.NONE).side() == Board.Side.BELL.ordinal()),
				"the table is told where they sit now");
			context.takeScreenshot("board-table-seated-bell");
			context.runOnClient(mc -> mc.gui.setScreen(null));

			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Board.KEY && mc.player != null && BoardView.active(), 900);
			context.waitTicks(60);
			context.runOnClient(mc -> {
				int width = mc.getWindow().getGuiScaledWidth();
				int height = mc.getWindow().getGuiScaledHeight();
				check(BoardView.turn() == 0.0F, "the bell's view faces the lamp: " + BoardView.turn());
				// the hunter is pressed behind their own heart, so the view hangs over them: the heart a little up the screen
				// from them, the lamp far up beyond it, and the board's left and right turned with it
				float[] self = BoardView.screen(mc.player.position(), width, height, 1.0F);
				float[] own = BoardView.screen(Vec3.atBottomCenterOf(BoardGround.heart(Board.Side.BELL)), width, height, 1.0F);
				float[] far = BoardView.screen(Vec3.atBottomCenterOf(BoardGround.heart(Board.Side.LAMP)), width, height, 1.0F);
				float[] lampward = BoardView.screen(mc.player.position().add(0.0, 0.0, 8.0), width, height, 1.0F);
				float[] west = BoardView.screen(mc.player.position().add(-6.0, 0.0, 0.0), width, height, 1.0F);
				check(self != null && lampward != null && lampward[1] < self[1], "towards the lamp is up the screen from the bell");
				check(own != null && own[1] < self[1] && (far == null || far[1] < own[1]), "their heart is ahead of them and the lamp's beyond it, up the screen");
				check(west != null && west[0] > self[0], "and the bell's west is on the right, the board turned whole, as the small field draws it");
			});
			context.takeScreenshot("board-bell-court");
			world.getServer().runOnServer(server -> BoardService.end(server, Board.Side.BELL));
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.OVERWORLD && mc.player != null && !BoardView.active(), 900);
			context.waitTicks(30);

			size(context, 960, 540, "ja_jp");
			table(context);
			context.takeScreenshot("board-table-ja");
			context.runOnClient(mc -> mc.gui.setScreen(null));
			size(context, 854, 480, "en_gb");
			table(context);
			context.takeScreenshot("board-table-en");
			context.runOnClient(mc -> mc.gui.setScreen(null));
			world.getServer().runOnServer(server -> server.getPlayerList().remove(mate(server)));
		}
	}

	/** The window at a size hunters' screens come out at, gui scale two, in a language. */
	private static void size(final ClientGameTestContext context, final int width, final int height, final String language) {
		context.runOnClient(mc -> {
			mc.getWindow().setWindowed(width, height);
			mc.options.guiScale().set(2);
			mc.resizeGui();
			mc.getLanguageManager().setSelected(language);
			mc.reloadResourcePacks();
		});
		context.waitTicks(20);
		context.waitFor(mc -> mc.gui.overlay() == null, 1200);
	}

	/** The salt piece turned over in the hand, as the right button does, which sets the table. */
	private static void table(final ClientGameTestContext context) {
		context.runOnClient(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND));
		context.waitTicks(3);
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof BoardTableScreen), "the salt piece sets the table");
	}

	private static BoardTableScreen table(final Minecraft mc) {
		return (BoardTableScreen) mc.gui.screen();
	}

	/** The pointer sent to a place on the table and the real left button pressed there. */
	private static void click(final ClientGameTestContext context, final Function<Minecraft, double[]> where) {
		double[] at = context.computeOnClient(mc -> {
			double[] gui = where.apply(mc);
			double scale = mc.getWindow().getGuiScale();
			return new double[] {gui[0] * scale, gui[1] * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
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
		System.out.println("[mistinn board table] ok: " + what);
	}
}
