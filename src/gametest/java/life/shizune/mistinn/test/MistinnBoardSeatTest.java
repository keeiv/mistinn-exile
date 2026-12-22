package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardOrders;
import life.shizune.mistinn.board.BoardResult;
import life.shizune.mistinn.board.BoardService;
import life.shizune.mistinn.board.Seat;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.story.StoryProgress;
import life.shizune.mistinn.story.StoryService;
import life.shizune.mistinn.story.StoryStep;
import life.shizune.mistinn.supply.SupplyService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Sitting down to the board and getting up again: a hunter is handed back exactly what they sat down with (a limp
 * too), where they sat down, whether the game ran its course, they would have died in it, or the world was closed
 * under it. What went on in the world meanwhile, a crate from the station coming down, is neither undone nor done
 * twice, and their own client is told of everything the hand-back changed.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBoardSeatTest implements FabricClientGameTest {
	private static List<ItemStack> carried = List.of();
	private static int salted;
	private static String grid = "";
	private static double[] stood = new double[3];
	private static double pace;
	private static BlockPos crate = BlockPos.ZERO;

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
				// a leg gone useless before they sit: the limp is the body's own, and comes back with it
				BodyService.set(player, BodyService.get(player).with(BodyPart.LEFT_LEG, 0.0F));
				// and a crate from the station already coming down, to land while they play
				long now = server.overworld().getGameTime();
				crate = player.blockPosition().offset(6, 0, 0);
				player.setAttached(SupplyService.ORDER, new SupplyService.Order(SupplyService.OFFERS.getFirst().id(), now + 40));
				player.setAttached(SupplyService.DROP, new SupplyService.Drop(crate, now + 40, now + 40 + SupplyService.MARKED));
				BoardService.layNow(server.getLevel(Board.KEY));
				remember(player);
				check(pace < 0.1, "the hunter limps to begin with: " + pace);
				check(grid.contains("tourniquet"), "the hunter carries something in their pockets to begin with");
				check(BoardService.open(player, Board.Mode.ALONE) == BoardResult.SEATED, "a hunter alone sits down to the board");
			});
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Board.KEY && mc.player != null, 400);
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = hunter(server);
				check(Seat.taken(player) && BoardService.stage() == BoardService.PLAY, "they are sat, and the game is played");
				check(nothingOfTheirOwn(player), "with nothing they came with in hand or in their pockets, only their piece's own kit");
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
			world.getServer().runOnServer(server -> {
				// winded at the very end: their own client is told so, and must be told it is over once they are up
				StaminaService.spend(hunter(server), 1000.0F);
				// and the story went on outside while they sat: it is not taken back when they get up
				hunter(server).setAttached(StoryService.PROGRESS, new StoryProgress(StoryStep.RADIO, Optional.empty(), List.of(), true));
				// and a share of something reached their hands from outside while they sat: it is theirs to keep
				GridService.store(hunter(server), new ItemStack(Items.EMERALD, 5));
				GridService.set(hunter(server), GridService.get(hunter(server)).withBelt(new ItemStack(MistinnItems.SKYTOW_CASE)));
				// and so did a share of salt; a skill forgotten at the board pays nothing, or it could be learnt again for free
				salted = SaltService.get(hunter(server)) + 40;
				SaltService.share(hunter(server), 40);
				SaltService.add(hunter(server), 500);
				check(SaltService.get(hunter(server)) == salted, "nothing is paid in at the board itself: " + SaltService.get(hunter(server)));
				BoardService.end(server, Board.Side.LAMP);
			});
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.OVERWORLD && mc.player != null, 400);
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				int emeralds = 0;
				int cases = 0;
				for (int i = 0; i < hunter(server).getInventory().getContainerSize(); i++) {
					if (hunter(server).getInventory().getItem(i).is(MistinnItems.SKYTOW_CASE)) {
						cases += hunter(server).getInventory().getItem(i).getCount();
						hunter(server).getInventory().setItem(i, ItemStack.EMPTY);
					}
					if (hunter(server).getInventory().getItem(i).is(Items.EMERALD)) {
						emeralds += hunter(server).getInventory().getItem(i).getCount();
						hunter(server).getInventory().setItem(i, ItemStack.EMPTY);
					}
				}
				check(SaltService.get(hunter(server)) == salted, "and the salt that reached them while they sat is still theirs: " + SaltService.get(hunter(server)));
				check(emeralds == 5, "what reached them while they sat is handed back with their own things, and none of the board's kit: " + emeralds);
				check(cases == 1, "a case received and worn at the board also comes back, once");
				same(hunter(server), "after the game");
				StoryProgress story = StoryService.get(hunter(server));
				check(story != null && story.step() == StoryStep.RADIO, "and the story where it had got to while they sat: " + story);
				int barrels = 0;
				for (BlockPos at : BlockPos.betweenClosed(crate.offset(-2, -3, -2), crate.offset(2, 8, 2))) {
					if (server.overworld().getBlockState(at).is(Blocks.BARREL)) {
						barrels++;
					}
				}
				check(barrels == 1, "the crate that was coming down when they sat lands once, not again when they get up: " + barrels);
			});
			context.runOnClient(mc -> {
				check(grid.equals(written(mc.player.registryAccess(), mc.player.getAttachedOrElse(MistinnAttachments.GRID, GridInventory.EMPTY))), "their own client sees their pockets as they were: "
					+ written(mc.player.registryAccess(), mc.player.getAttachedOrElse(MistinnAttachments.GRID, GridInventory.EMPTY)));
				check(ItemStack.matches(mc.player.getInventory().getItem(0), new ItemStack(Items.DIAMOND_SWORD)), "and the blade back in their hand");
				check(mc.player.experienceLevel == 7, "and what they had learnt");
				check(StaminaService.get(mc.player) == StaminaService.max(mc.player), "and their breath back, as the server has it: "
					+ StaminaService.get(mc.player) + " of " + StaminaService.max(mc.player));
			});

			// sat again, and the world is closed under the game
			world.getServer().runOnServer(server -> check(BoardService.open(hunter(server), Board.Mode.ALONE) == BoardResult.SEATED, "they sit down again"));
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Board.KEY && mc.player != null, 400);
			context.waitTicks(10);
			world.getServer().runOnServer(server -> check(nothingOfTheirOwn(hunter(server)), "with nothing of their own again"));
			// and this one is decided, but they leave while everyone is still looking at the board
			world.getServer().runOnServer(server -> {
				BoardService.doneTicks = 100000;
				BoardService.end(server, Board.Side.LAMP);
				check(BoardService.stage() == BoardService.DONE && hunter(server).getAttachedOrElse(BoardOrders.GAMES, 0) == 1, "the game is decided, and not yet handed over");
			});
			context.waitTicks(5);
		}

		try (TestSingleplayerContext world = save.open()) {
			context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.OVERWORLD && mc.player != null, 600);
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				same(hunter(server), "after the world was closed under the game and opened again");
				check(hunter(server).getAttachedOrElse(BoardOrders.GAMES, 0) == 2, "and the game they saw decided still counts");
			});
		}
	}

	private static ServerPlayer hunter(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/** What a seated hunter holds is their piece's kit: none of what they sat down with, in hand or in their pockets. */
	private static boolean nothingOfTheirOwn(final ServerPlayer player) {
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack held = player.getInventory().getItem(i);
			if (held.is(Items.DIAMOND_SWORD) || held.is(Items.BREAD) || held.is(MistinnItems.LAMP_OIL)) {
				return false;
			}
		}
		return !written(player.registryAccess(), GridService.get(player)).contains("tourniquet");
	}

	private static void remember(final ServerPlayer player) {
		List<ItemStack> all = new ArrayList<>();
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			all.add(player.getInventory().getItem(i).copy());
		}
		carried = all;
		grid = written(player.registryAccess(), GridService.get(player));
		stood = new double[] {player.getX(), player.getY(), player.getZ()};
		pace = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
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
		check(Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - pace) < 1.0E-6, when + ", and limping as they did: "
			+ player.getAttributeValue(Attributes.MOVEMENT_SPEED) + " / " + pace);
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
