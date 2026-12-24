package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import com.mojang.brigadier.tree.CommandNode;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.awakening.Awakening;
import life.shizune.mistinn.awakening.Trait;
import life.shizune.mistinn.client.dev.DevClient;
import life.shizune.mistinn.client.dev.DevScreen;
import life.shizune.mistinn.dev.DevCatalog;
import life.shizune.mistinn.dev.DevCatalog.Tool;
import life.shizune.mistinn.dev.DevWorld;
import life.shizune.mistinn.domain.DomainService;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntMark;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * 霧宿開發者世界, made the way a player makes it, through its world type: it is quiet, its galleries come up, everything the mod
 * has is in its catalogue, every tool works or says why it does not, and all of it is still there when the world is opened again.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnDevWorldTest implements FabricClientGameTest {
	/** Tools that take the client somewhere a test cannot follow at speed: tried by hand. */
	private static final Set<String> SLOW = Set.of("board_alone", "board_together", "board_across");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setWorldType(
			new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(DevWorld.PRESET))))
			.create()) {
			save = world.getWorldSave();
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				check(WorldMode.of(server) == WorldMode.DEV && WorldMode.still(server), "a developer world, and nothing comes of itself");
				check(player(server).gameMode.getGameModeForPlayer() == GameType.CREATIVE, "whoever makes one is in creative");
			});
			world.getServer().runOnServer(server -> {
				ServerPlayer guest = MockHunter.in(server.overworld(), GameType.SURVIVAL);
				CommandNode<CommandSourceStack> dev = server.getCommands().getDispatcher().getRoot().getChild("dev");
				check(dev.canUse(player(server).createCommandSourceStack()), "whoever made the world may use its tools");
				check(!dev.canUse(guest.createCommandSourceStack()), "a guest may not, until they are trusted with commands");
				guest.discard();
			});
			check(context.computeOnClient(DevClient::allowed), "and the owner's own game knows that they may");
			long from = System.currentTimeMillis();
			context.waitFor(mc -> DevWorld.laid(mc.getSingleplayerServer()), 1800);
			Mistinn.LOGGER.info("[dev] galleries in {} ms", System.currentTimeMillis() - from);
			world.getServer().runOnServer(MistinnDevWorldTest::complete);
			look(context, world);
			tools(context, world);
			long again = System.currentTimeMillis();
			// a card of the story still on its way would stop the world under it
			context.waitFor(mc -> {
				mc.gui.setScreen(null);
				return DevWorld.laid(mc.getSingleplayerServer());
			}, 1200);
			Mistinn.LOGGER.info("[dev] galleries laid again, {} ms after the last tool", System.currentTimeMillis() - again);
			world.getServer().runOnServer(server -> check(WorldMode.of(server) == WorldMode.DEV, "still one after all of that"));
		}
		try (TestSingleplayerContext world = save.open()) {
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				check(WorldMode.of(server) == WorldMode.DEV, "opened again, it is still a developer world");
				check(DevWorld.laid(server), "and the galleries stand as they were left");
				check(server.overworld().getAttached(DevWorld.MEMORY).fresh().isEmpty(), "with nothing in them that is new");
			});
		}
	}

	/** Everything registered is on a page: nothing was forgotten, and nothing can be. */
	private static void complete(final MinecraftServer server) {
		List<String> missing = new ArrayList<>();
		BuiltInRegistries.ITEM.keySet().stream().filter(MistinnDevWorldTest::ours).filter(id -> DevCatalog.find(server, DevCatalog.ITEMS, id) == null).forEach(id -> missing.add("item " + id));
		BuiltInRegistries.ENTITY_TYPE.stream().filter(type -> ours(BuiltInRegistries.ENTITY_TYPE.getKey(type)))
			.filter(type -> type.create(server.overworld(), net.minecraft.world.entity.EntitySpawnReason.LOAD) instanceof Mob)
			.filter(type -> DevCatalog.find(server, DevCatalog.CREATURES, BuiltInRegistries.ENTITY_TYPE.getKey(type)) == null)
			.forEach(type -> missing.add("creature " + BuiltInRegistries.ENTITY_TYPE.getKey(type)));
		check(missing.isEmpty(), "everything has a tool: " + missing);
		check(DomainService.all(server).isEmpty(), "no land of its own came up: " + DomainService.all(server));
		List<String> alive = new ArrayList<>();
		int shown = 0;
		for (net.minecraft.world.entity.Entity entity : server.overworld().getAllEntities()) {
			if (entity instanceof Mob && !DevWorld.exhibit(entity)) {
				alive.add(entity.getType() + " " + entity.blockPosition().toShortString());
			}
			shown += DevWorld.exhibit(entity) ? 1 : 0;
		}
		Mistinn.LOGGER.info("[dev] {} tools, {} exhibits near", DevCatalog.all(server).size(), shown);
		check(alive.isEmpty(), "no creature came of itself: " + alive);
	}

	private static boolean ours(final Identifier id) {
		return id.getNamespace().equals(Mistinn.MOD_ID);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void look(final ClientGameTestContext context, final TestSingleplayerContext world) {
		for (String place : List.of("hub", "creatures", "blocks", "items", "builds", "proving", "dark_room", "shore", "hills")) {
			world.getServer().runOnServer(server -> check(use(server, DevCatalog.PLACES, "place_" + place), place));
			context.waitTicks(30);
			context.takeScreenshot("dev-" + place);
		}
		world.getServer().runOnServer(server -> use(server, DevCatalog.PLACES, "place_proving"));
		context.waitTicks(5);
		for (String page : List.of("places", "creatures", "events", "late", "hunter", "world")) {
			context.runOnClient(mc -> {
				DevScreen screen = new DevScreen();
				DevScreen.turnTo(page);
				mc.gui.setScreen(screen);
			});
			context.waitTicks(3);
			context.takeScreenshot("dev-panel-" + page);
		}
		context.runOnClient(mc -> mc.gui.setScreen(null));
	}

	/** Every tool there is, one after another. One may refuse, saying why; none may break. */
	private static void tools(final ClientGameTestContext context, final TestSingleplayerContext world) {
		List<String> keys = world.getServer().computeOnServer(server -> DevCatalog.all(server).stream().map(tool -> tool.row().key()).toList());
		List<String> broke = new ArrayList<>();
		for (String key : keys) {
			String page = key.substring(0, key.indexOf('/'));
			Identifier id = Identifier.parse(key.substring(page.length() + 1));
			if (SLOW.contains(id.getPath())) {
				continue;
			}
			world.getServer().runOnServer(server -> {
				Tool tool = DevCatalog.find(server, page, id);
				if (page.equals(DevCatalog.EVENTS) || page.equals(DevCatalog.BUILDS)) {
					// each from the same open ground, wherever the last one left them
					player(server).stopRiding();
					player(server).teleportTo(server.overworld(), 260.5 + (page.equals(DevCatalog.BUILDS) ? keys.indexOf(key) % 30 * 64 : 0), 64.0, 40.5, Set.of(), 0.0F, 20.0F, true);
				}
				if (page.equals(DevCatalog.LATE)) {
					// clear of the lands the events have laid
					player(server).teleportTo(server.overworld(), -300.5 - keys.indexOf(key) % 30 * 48, 64.0, 40.5, Set.of(), 0.0F, 20.0F, true);
				}
				long from = System.nanoTime();
				try {
					Component said = tool.action().run(player(server), 1);
					if (said != null && said.getStyle().getColor() != null) {
						Mistinn.LOGGER.info("[dev] {} refused: {}", key, said.getString());
						if (page.equals(DevCatalog.BUILDS) || key.startsWith("late/") && key.contains("work_") && !key.endsWith("next")) {
							// a building is raised wherever it is asked for
							broke.add(key);
						}
					}
				} catch (RuntimeException error) {
					Mistinn.LOGGER.error("[dev] {} broke", key, error);
					broke.add(key);
				}
				if (key.endsWith(":homestead") && player(server).getY() < 60.0) {
					// buried where the land was not there yet when it was built
					broke.add(key);
				}
				long took = (System.nanoTime() - from) / 1_000_000L;
				if (took > 500) {
					Mistinn.LOGGER.info("[dev] {} took {} ms", key, took);
				}
				if (tool.on() != null && !page.equals(DevCatalog.SKILLS) && !page.equals(DevCatalog.DEEDS)) {
					DevCatalog.use(player(server), tool, 1);
				}
			});
			context.runOnClient(mc -> {
				if (mc.gui.screen() != null) {
					mc.gui.setScreen(null);
				}
			});
			context.waitTick();
		}
		check(broke.isEmpty(), "every tool works: " + broke);
		world.getServer().runOnServer(MistinnDevWorldTest::late);
	}

	/** The late game's page does what it says, on a weapon and in the log. */
	private static void late(final MinecraftServer server) {
		ServerPlayer player = player(server);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.getValue(Mistinn.id("liberated_greatsword"))));
		Trait last = Trait.at(3).getLast();
		use(server, DevCatalog.LATE, "trait_" + last.id());
		check(Awakening.traits(player.getMainHandItem()).size() == 3 && Awakening.traits(player.getMainHandItem()).contains(last), "a trait of the third step");
		use(server, DevCatalog.LATE, "trait_" + last.id());
		check(Awakening.traits(player.getMainHandItem()).size() == 2, "and off again");
		use(server, DevCatalog.LATE, "beasts_marked");
		check(HuntLog.get(player).kinds(HuntMark::all) == HuntSpawns.rules().size(), "every beast marked");
	}

	private static boolean use(final MinecraftServer server, final String page, final String id) {
		return DevCatalog.use(player(server), DevCatalog.find(server, page, Mistinn.id(id)), 1);
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}
}
