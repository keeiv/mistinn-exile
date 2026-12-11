package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardResult;
import life.shizune.mistinn.board.BoardService;
import life.shizune.mistinn.board.Seat;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Sitting down to the board and getting up again: a hunter is handed back exactly what they sat down with, where
 * they sat down, whether the game ran its course, they would have died in it, or the world was closed under it.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBoardSeatTest implements FabricClientGameTest {
	private static List<ItemStack> carried = List.of();
	private static String grid = "";
	private static double[] stood = new double[3];

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		BoardService.seatingTicks = 10;
		BoardService.aloneTicks = 10;
		BoardService.doneTicks = 20;
		BoardService.pressTicks = 20;
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			save = world.getWorldSave();
			world.getConnection().waitForChunksRender();
			world.getServer().runOnServer(server -> {
				server.setDifficulty(Difficulty.NORMAL, true);
				ServerPlayer player = hunter(server);
				player.getInventory().clearContent();
				player.getInventory().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
				player.getInventory().setItem(3, new ItemStack(Items.BREAD, 5));
				player.getInventory().setItem(5, new ItemStack(MistinnItems.LAMP_OIL, 7));
				GridService.insert(player, new ItemStack(MistinnItems.TOURNIQUET, 2));
				player.getFoodData().setFoodLevel(13);
				player.giveExperienceLevels(7);
				BoardService.layNow(server.getLevel(Board.KEY));
				remember(player);
				check(grid.contains("tourniquet"), "the hunter carries something in their pockets to begin with");
				check(BoardService.open(player, Board.Mode.ALONE) == BoardResult.SEATED, "a hunter alone sits down to the board");
			});
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Board.KEY && mc.player != null, 400);
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = hunter(server);
				check(Seat.taken(player) && BoardService.stage() == BoardService.PLAY, "they are sat, and the game is played");
				check(player.getInventory().isEmpty() && !written(player.registryAccess(), GridService.get(player)).contains("tourniquet"), "with empty hands and empty pockets");
				check(player.getFoodData().getFoodLevel() == 20, "and fed");
				player.hurtServer(player.level(), player.damageSources().generic(), 1000.0F);
			});
			context.waitTicks(5);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = hunter(server);
				check(player.isAlive() && Board.is(player.level()) && player.getHealth() == player.getMaxHealth(),
					"a blow that would kill only crumbles them: alive, whole, still on the board");
				player.hurtServer(player.level(), player.damageSources().generic(), 3.0F);
				check(player.getHealth() == player.getMaxHealth(), "and nothing hurts them while they are pressed again");
			});
			context.waitTicks(30);
			world.getServer().runOnServer(server -> BoardService.end(server, Board.Side.LAMP));
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.OVERWORLD && mc.player != null, 400);
			context.waitTicks(20);
			world.getServer().runOnServer(server -> same(hunter(server), "after the game"));
			context.runOnClient(mc -> {
				check(grid.equals(written(mc.player.registryAccess(), mc.player.getAttachedOrElse(MistinnAttachments.GRID, GridInventory.EMPTY))), "their own client sees their pockets as they were: "
					+ written(mc.player.registryAccess(), mc.player.getAttachedOrElse(MistinnAttachments.GRID, GridInventory.EMPTY)));
				check(ItemStack.matches(mc.player.getInventory().getItem(0), new ItemStack(Items.DIAMOND_SWORD)), "and the blade back in their hand");
				check(mc.player.experienceLevel == 7, "and what they had learnt");
			});

			// sat again, and the world is closed under the game
			world.getServer().runOnServer(server -> check(BoardService.open(hunter(server), Board.Mode.ALONE) == BoardResult.SEATED, "they sit down again"));
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Board.KEY && mc.player != null, 400);
			context.waitTicks(10);
			world.getServer().runOnServer(server -> check(hunter(server).getInventory().isEmpty(), "empty-handed again"));
		}

		try (TestSingleplayerContext world = save.open()) {
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.OVERWORLD && mc.player != null, 600);
			context.waitTicks(20);
			world.getServer().runOnServer(server -> same(hunter(server), "after the world was closed under the game and opened again"));
		}
	}

	private static ServerPlayer hunter(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void remember(final ServerPlayer player) {
		List<ItemStack> all = new ArrayList<>();
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			all.add(player.getInventory().getItem(i).copy());
		}
		carried = all;
		grid = written(player.registryAccess(), GridService.get(player));
		stood = new double[] {player.getX(), player.getY(), player.getZ()};
	}

	private static void same(final ServerPlayer player, final String when) {
		check(!Seat.taken(player) && player.level().dimension() == Level.OVERWORLD, when + ", the hunter is up from the board and back in the world");
		for (int i = 0; i < carried.size(); i++) {
			if (!ItemStack.matches(carried.get(i), player.getInventory().getItem(i))) {
				throw new AssertionError("failed: " + when + ", slot " + i + " held " + carried.get(i) + " and now holds " + player.getInventory().getItem(i));
			}
		}
		check(!player.getInventory().isEmpty(), when + ", every slot holds what it held");
		check(grid.equals(written(player.registryAccess(), GridService.get(player))), when + ", their pockets hold what they held: " + written(player.registryAccess(), GridService.get(player)));
		check(player.getFoodData().getFoodLevel() == 13 && player.experienceLevel == 7, when + ", as hungry and as learned as they were");
		check(player.distanceToSqr(stood[0], stood[1], stood[2]) < 1.0, when + ", standing where they stood");
		check(player.getAbilities().mayBuild, when + ", free to build again");
	}

	/** Pockets as they would be written down: two of them are the same when this is. */
	private static String written(final net.minecraft.core.HolderLookup.Provider registries, final GridInventory pockets) {
		return GridInventory.CODEC.encodeStart(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), pockets).getOrThrow().toString();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn board seat] ok: " + what);
	}
}
