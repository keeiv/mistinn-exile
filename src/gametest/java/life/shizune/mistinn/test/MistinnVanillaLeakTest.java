package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.client.death.MissionEndScreen;
import life.shizune.mistinn.client.title.MistinnSettingsScreen;
import life.shizune.mistinn.client.title.ModeSelectScreen;
import life.shizune.mistinn.client.worldmap.WorldMapScreen;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The measure of the total conversion: tours everything a player sees in ordinary play (the title and every menu
 * behind it, a new world, the HUD, chat, the inventory, each kind of container, a trader, the pause menu and what is
 * behind it, the creative inventory, death, leaving, the world list) and writes down every screen, HUD slot and
 * interface texture that still comes from the base game. The report under leaks/ lists what was seen; any leak fails
 * the test, unless -PleakLoose asks only for the report (while a new phase is still being painted).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnVanillaLeakTest implements FabricClientGameTest {
	private static final List<String> CONTAINERS = List.of("chest", "barrel", "furnace", "blast_furnace", "smoker", "crafting_table", "anvil",
		"enchanting_table", "brewing_stand", "smithing_table", "grindstone", "loom", "stonecutter", "cartography_table", "hopper", "dispenser",
		"crafter", "lectern", "beacon", "shulker_box");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		boolean[] reloaded = {false};
		context.runOnClient(mc -> {
			LeakLog.hook();
			mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.FULL);
			mc.options.languageCode = "zh_tw";
			mc.getLanguageManager().setSelected("zh_tw");
			mc.reloadResourcePacks().thenRun(() -> reloaded[0] = true);
		});
		context.waitFor(mc -> reloaded[0], 1200);
		context.waitTicks(40);
		LeakCrawl crawl = new LeakCrawl(context);
		title(context, crawl);
		newWorld(context);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			play(context, world, crawl);
			LeakLog.stop = "leave";
		}
		context.waitTicks(20);
		crawl.crawl("world-list", mc -> new SelectWorldScreen(new TitleScreen()), 0);
		context.runOnClient(mc -> mc.gui.setScreen(new TitleScreen()));
		context.waitTicks(10);
		int leaks = context.computeOnClient(LeakLog::write);
		System.out.println("[mistinn leak] total " + leaks);
		if (!Boolean.getBoolean("mistinn.leakLoose") && leaks > 0) {
			throw new AssertionError("failed: " + leaks + " pieces of the base game still show; see leaks/leak-report.txt");
		}
	}

	/** The title and every menu reachable from it without starting a world. */
	private static void title(final ClientGameTestContext context, final LeakCrawl crawl) {
		LeakLog.stop = "title";
		String title = context.computeOnClient(mc -> mc.gui.screen() == null ? "" : mc.gui.screen().getClass().getName());
		LeakCrawl.shot(context, "title", title);
		crawl.crawl("options", mc -> new OptionsScreen(new TitleScreen(), mc.options), 2);
		crawl.crawl("safety", mc -> new SafetyScreen(new TitleScreen()), 0);
		crawl.crawl("multiplayer", mc -> new JoinMultiplayerScreen(new TitleScreen()), 1);
		crawl.crawl("language", mc -> new LanguageSelectScreen(new TitleScreen(), mc.options, mc.getLanguageManager()), 0);
		crawl.crawl("accessibility", mc -> new AccessibilityOptionsScreen(new TitleScreen(), mc.options), 1);
		crawl.crawl("credits", mc -> new CreditsAndAttributionScreen(new TitleScreen()), 1);
		crawl.crawl("world-map", mc -> new WorldMapScreen(new TitleScreen()), 0);
		crawl.crawl("hunter-settings", mc -> new MistinnSettingsScreen(new TitleScreen()), 0);
		// the in-between screens, held still long enough to see
		crawl.crawl("saving", mc -> new net.minecraft.client.gui.screens.GenericMessageScreen(
			net.minecraft.network.chat.Component.translatable("menu.savingLevel")), 0);
		crawl.crawl("disconnected", mc -> new net.minecraft.client.gui.screens.DisconnectedScreen(new TitleScreen(),
			net.minecraft.network.chat.Component.translatable("disconnect.lost"),
			net.minecraft.network.chat.Component.translatable("disconnect.timeout")), 0);
		context.runOnClient(mc -> mc.gui.setScreen(new TitleScreen()));
		context.waitTicks(10);
	}

	/** The way into a new world: with none saved, the world list asks for the mode, then shows the world settings. */
	private static void newWorld(final ClientGameTestContext context) {
		LeakLog.stop = "new-world";
		context.runOnClient(mc -> mc.gui.setScreen(new SelectWorldScreen(mc.gui.screen())));
		context.waitFor(mc -> mc.gui.screen() instanceof ModeSelectScreen || mc.gui.screen() instanceof SelectWorldScreen, 400);
		context.waitTicks(10);
		LeakCrawl.shot(context, "new-world", current(context));
		if (context.computeOnClient(mc -> mc.gui.screen() instanceof ModeSelectScreen)) {
			context.runOnClient(mc -> ((ModeSelectScreen) mc.gui.screen()).pick(WorldMode.FREE));
			context.waitFor(mc -> mc.gui.screen() instanceof CreateWorldScreen, 1200);
			context.waitTicks(10);
			LeakCrawl.shot(context, "new-world-settings", current(context));
		}
		context.runOnClient(mc -> mc.gui.setScreen(new TitleScreen()));
		context.waitTicks(5);
		LeakLog.stop = "world-loading";
	}

	private static void play(final ClientGameTestContext context, final TestSingleplayerContext world, final LeakCrawl crawl) {
		for (String command : List.of("time set noon", "weather clear", "xp add @a 5 levels", "effect give @a minecraft:speed 600",
			"effect give @a minecraft:night_vision 600", "give @a minecraft:iron_sword", "give @a minecraft:bread 8", "give @a minecraft:torch 16")) {
			world.getServer().runCommand(command);
		}
		// a tutorial card too, so its recolouring is applied and seen on the ink card
		context.runOnClient(mc -> mc.gui.toastManager().addToast(new net.minecraft.client.gui.components.toasts.TutorialToast(mc.font,
			net.minecraft.client.gui.components.toasts.TutorialToast.Icons.MOVEMENT_KEYS,
			net.minecraft.network.chat.Component.translatable("tutorial.move.title", "W", "A", "S", "D"),
			net.minecraft.network.chat.Component.translatable("tutorial.move.description", "Space"), true)));
		context.waitTicks(40);
		LeakLog.stop = "hud";
		LeakCrawl.shot(context, "hud", "");
		world.getServer().runCommand("say the mist is thick tonight");
		context.waitTicks(5);
		crawl.crawl("chat", mc -> new ChatScreen("", false), 0);
		closeAll(context);
		crawl.crawl("inventory", mc -> new InventoryScreen(mc.player), 0);
		closeAll(context);
		for (String name : CONTAINERS) {
			container(context, world, name);
		}
		LeakMounts.largeChest(context, world);
		LeakMounts.mount(context, world, "horse");
		LeakMounts.mount(context, world, "nautilus");
		trader(context, world);
		LeakReading.book(context);
		LeakReading.recipeBook(context, world);
		LeakReading.gameModes(context);
		crawl.crawl("pause", mc -> {
			mc.gui.setScreen(null);
			mc.pauseGame(false);
			return null;
		}, 1);
		closeAll(context);
		world.getServer().runCommand("gamemode creative @a");
		context.waitTicks(10);
		crawl.crawl("creative", mc -> new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(),
			mc.options.operatorItemsTab().get()), 0);
		closeAll(context);
		world.getServer().runCommand("gamemode survival @a");
		context.waitTicks(10);
		death(context, world);
	}

	/** Puts the block beside the hunter, uses it as the hunter would, and photographs what opens. */
	private static void container(final ClientGameTestContext context, final TestSingleplayerContext world, final String name) {
		container(context, world, name, "container-" + name);
	}

	/** The same, with the photograph under its own name. */
	static void container(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final String photo) {
		LeakLog.stop = "container " + name;
		boolean used = world.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ServerLevel level = server.overworld();
			Block block = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(name));
			if (block == Blocks.AIR) {
				return false;
			}
			BlockPos pos = player.blockPosition().relative(player.getDirection(), 2);
			level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
			level.setBlockAndUpdate(pos, block.defaultBlockState());
			level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
			if (name.equals("lectern")) {
				return false; // an empty lectern opens nothing; the book screen is its own stop (LeakReading)
			}
			BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
			return player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit).consumesAction();
		});
		context.waitTicks(6);
		String opened = current(context);
		if (!used || opened.isEmpty()) {
			LeakLog.NOTES.add("using " + name + " opened nothing");
		} else {
			LeakCrawl.shot(context, photo, opened);
			context.runOnClient(mc -> LayoutLog.record(name, mc.gui.screen()));
		}
		closeAll(context);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			BlockPos pos = player.blockPosition().relative(player.getDirection(), 2);
			server.overworld().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		});
	}

	private static void trader(final ClientGameTestContext context, final TestSingleplayerContext world) {
		LeakLog.stop = "trader";
		world.getServer().runCommand("execute as @p at @s run summon minecraft:wandering_trader ^ ^ ^2 {NoAI:1b}");
		context.waitTicks(5);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			for (Entity trader : server.overworld().getEntities(net.minecraft.world.entity.EntityTypes.WANDERING_TRADER, entity -> true)) {
				player.interactOn(trader, InteractionHand.MAIN_HAND, trader.position());
				return;
			}
		});
		context.waitTicks(8);
		String opened = current(context);
		if (opened.isEmpty()) {
			LeakLog.NOTES.add("the wandering trader opened nothing");
		} else {
			LeakCrawl.shot(context, "trader", opened);
			context.runOnClient(mc -> LayoutLog.record("trader", mc.gui.screen()));
		}
		closeAll(context);
		world.getServer().runCommand("kill @e[type=minecraft:wandering_trader]");
	}

	private static void death(final ClientGameTestContext context, final TestSingleplayerContext world) {
		LeakLog.stop = "death";
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			for (int i = 0; i < 12 && player.isAlive(); i++) {
				player.damageCooldownTime = 0;
				player.hurtServer(server.overworld(), player.damageSources().generic(), 1000.0F);
			}
		});
		context.waitFor(mc -> mc.player != null && mc.player.isDeadOrDying() && mc.gui.screen() != null, 400);
		context.waitTicks(110);
		LeakCrawl.shot(context, "death", current(context));
		if (context.computeOnClient(mc -> mc.gui.screen() instanceof MissionEndScreen)) {
			MistinnClientGameTest.returnToMission(context);
		} else {
			context.runOnClient(mc -> {
				mc.player.respawn();
				mc.gui.setScreen(null);
			});
		}
		context.waitTicks(60);
		LeakLog.stop = "respawn";
		LeakCrawl.shot(context, "respawn", current(context));
	}

	static void closeAll(final ClientGameTestContext context) {
		context.runOnClient(mc -> {
			if (mc.player != null && mc.player.containerMenu != mc.player.inventoryMenu) {
				mc.player.closeContainer();
			}
			mc.gui.setScreen(null);
		});
		context.waitTicks(4);
	}

	static String current(final ClientGameTestContext context) {
		return context.computeOnClient(MistinnVanillaLeakTest::screenClass);
	}

	private static String screenClass(final Minecraft mc) {
		Screen screen = mc.gui.screen();
		return screen == null ? "" : screen.getClass().getName();
	}
}
