package life.shizune.mistinn.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.guide.GuideContents;
import life.shizune.mistinn.client.guide.GuideRecipePages;
import life.shizune.mistinn.client.guide.GuideRecipes;
import life.shizune.mistinn.client.guide.HunterGuideScreen;
import life.shizune.mistinn.client.tier.TierText;
import life.shizune.mistinn.edition.Vanished;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.registry.BuildingBlocks;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

/** The guide's crafting pages: every recipe of the mod has its page, read from the recipe files themselves. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnGuideRecipesTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.waitTicks(10);
			context.runOnClient(mc -> everyRecipeHasItsPage());
			theCraftingBookmarkAndItsContents(context);
			thePagesContents(context);
			theWhetstone(context);
			findTheCase(context, world);
		}
	}

	/** A bush picked up into a hunter's grid teaches the case, with the guide and keys there to explain it. */
	private static void findTheCase(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode survival @a");
		context.waitTicks(4);
		ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, Mistinn.id("skytow_case"));
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
			check(!hunter.getRecipeBook().contains(key), "no case recipe before finding a bush");
			GridService.set(hunter, GridService.get(hunter).with(Area.SAFE, List.of(new Placed(0, 0, 0, false, new ItemStack(Items.FIREFLY_BUSH)))));
		});
		context.waitTicks(4);
		check(world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().getRecipeBook().contains(key)),
			"a firefly bush in the grid teaches the case");
		context.runOnClient(mc -> {
			check(GuideRecipes.entries().stream().anyMatch(e -> e.result() == MistinnItems.SKYTOW_CASE && e.chapter() == GuideRecipes.Chapter.GEAR),
				"the case is with the other gear");
			check(GuideContents.CHAPTERS.contains(64), "a hunter can turn straight to the case");
			List<Component> lines = new java.util.ArrayList<>();
			lines.add(Component.empty());
			TierText.decorate(new ItemStack(MistinnItems.SKYTOW_CASE), lines);
			check(lines.stream().anyMatch(line -> line.getString().contains(Component.keybind("key.mistinn.skytow").getString())
				&& line.getString().contains(Component.keybind("key.sneak").getString())), "the case shows its keys");
		});
		for (boolean creative : new boolean[] {false, true}) {
			if (creative) {
				world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setGameMode(net.minecraft.world.level.GameType.CREATIVE));
				context.waitTicks(5);
			}
			context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
			context.waitTicks(4);
			context.takeScreenshot(creative ? "mistinn-guide-mode" : "mistinn-guide-no-case");
		}
	}

	private static void everyRecipeHasItsPage() {
		List<GuideRecipes.Entry> entries = GuideRecipes.entries();
		Set<String> shown = new HashSet<>();
		for (GuideRecipes.Entry entry : entries) {
			shown.add(BuiltInRegistries.ITEM.getKey(entry.result()).toString());
		}
		Path folder = FabricLoader.getInstance().getModContainer(Mistinn.MOD_ID).orElseThrow().findPath("data/mistinn/recipe").orElseThrow();
		Map<String, Set<String>> cooking = new HashMap<>();
		int files = 0;
		try (Stream<Path> list = Files.list(folder)) {
			for (Path file : list.filter(p -> p.toString().endsWith(".json")).toList()) {
				files++;
				check(Files.isRegularFile(folder.resolveSibling("advancement").resolve("recipes").resolve(file.getFileName())),
					"the recipe book can learn " + file.getFileName());
				try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
					JsonObject recipe = JsonParser.parseReader(reader).getAsJsonObject();
					if (!recipe.has("result")) {
						// a lining comes out as whatever went in: there is no one thing to give a page to
						continue;
					}
					String result = recipe.getAsJsonObject("result").get("id").getAsString();
					if (Vanished.is(BuiltInRegistries.ITEM.getValue(Identifier.parse(result)))) {
						// what went with the other edition is made no more, and the guide says nothing of it
						continue;
					}
					String way = recipe.get("type").getAsString().replace("minecraft:", "");
					if (Set.of("blasting", "smelting", "campfire_cooking", "smoking").contains(way)) {
						String pair = recipe.get("ingredient").getAsString() + ">" + result;
						cooking.computeIfAbsent(pair, ignored -> new HashSet<>()).add(way);
					}
					check(shown.contains(result), "the guide shows what " + file.getFileName() + " makes: " + result);
				}
			}
		} catch (java.io.IOException e) {
			throw new AssertionError(e);
		}
		check(files > 100, "every recipe file was read: " + files);
		check(entries.stream().filter(e -> e.result() instanceof BlockItem item && !BuildingBlocks.cutFrom(item.getBlock()).isEmpty())
			.allMatch(e -> e.chapter() == GuideRecipes.Chapter.BUILDING), "the stones to build with are together");
		check(entries.stream().noneMatch(e -> e.result() == HuntItems.CARBON_FURNACE && e.chapter() == GuideRecipes.Chapter.BUILDING), "and a furnace is not among them");
		check(cooking.containsValue(Set.of("smelting", "smoking", "campfire_cooking")), "food has pages with every way to cook it");
		for (GuideRecipes.Entry entry : entries) {
			if (entry.kind() == GuideRecipes.Kind.COOKING) {
				String pair = entry.list().getFirst().id() + ">" + BuiltInRegistries.ITEM.getKey(entry.result());
				check(entry.cookedIn().equals(cooking.remove(pair)), "one page with all the ways to cook or smelt " + pair);
			}
			for (GuideRecipes.Ingredient ingredient : entry.list()) {
				check(!ingredient.items().isEmpty(), "every ingredient stands for something: " + ingredient.id());
			}
			for (GuideRecipes.Ingredient ingredient : entry.grid()) {
				check(ingredient == null || !ingredient.items().isEmpty(), "every cell stands for something: " + entry.id() + " " + (ingredient == null ? "" : ingredient.id()));
			}
		}
		check(cooking.isEmpty(), "no missing cooking or smelting pages: " + cooking);
		check(GuideRecipes.chapters().keySet().equals(Set.of(GuideRecipes.Chapter.values())), "every chapter has pages: " + GuideRecipes.chapters());
	}

	private static void theCraftingBookmarkAndItsContents(final ClientGameTestContext context) {
		HunterGuideScreen screen = context.computeOnClient(mc -> {
			HunterGuideScreen opened = new HunterGuideScreen();
			mc.gui.setScreen(opened);
			return opened;
		});
		context.waitTicks(3);
		click(context, context.computeOnClient(mc -> screen.tabCentre(HunterGuideScreen.Tab.RECIPES)));
		check(context.computeOnClient(mc -> screen.tab()) == HunterGuideScreen.Tab.RECIPES, "the crafting bookmark opens the recipes");
		check(context.computeOnClient(mc -> screen.recipeSpread()) == 0, "on the contents");
		context.takeScreenshot("mistinn-guide-recipes-contents");
		int food = GuideRecipes.chapters().get(GuideRecipes.Chapter.FOOD);
		click(context, context.computeOnClient(mc -> screen.chapterLine(GuideRecipes.Chapter.FOOD)));
		check(context.computeOnClient(mc -> screen.recipeSpread()) == (food + 1) / 2, "a chapter's line turns to its first page");
		context.takeScreenshot("mistinn-guide-recipes-food");
		click(context, context.computeOnClient(mc -> screen.chapterLine(GuideRecipes.Chapter.WEAPONS)));
		check(context.computeOnClient(mc -> screen.recipeSpread()) == (food + 1) / 2, "and the contents' lines only work on the contents page");
		click(context, context.computeOnClient(mc -> screen.nextPage()));
		check(context.computeOnClient(mc -> screen.recipeSpread()) == (food + 1) / 2 + 1, "the arrow turns the crafting pages too");
		context.runOnClient(mc -> mc.gui.setScreen(null));
	}

	/** The pages' contents: the link between the arrows opens it, a chapter's line turns to that chapter, and the link closes it again. */
	private static void thePagesContents(final ClientGameTestContext context) {
		HunterGuideScreen screen = context.computeOnClient(mc -> {
			HunterGuideScreen opened = new HunterGuideScreen();
			mc.gui.setScreen(opened);
			return opened;
		});
		context.waitTicks(3);
		check(context.computeOnClient(mc -> screen.tab()) == HunterGuideScreen.Tab.PAGES && !screen.contentsOpen(), "the guide opens on its pages");
		click(context, context.computeOnClient(mc -> screen.contentsLink()));
		check(context.computeOnClient(mc -> screen.contentsOpen()), "the link opens the contents");
		context.takeScreenshot("mistinn-guide-contents");
		click(context, context.computeOnClient(mc -> screen.contentsLine(35)));
		check(context.computeOnClient(mc -> !screen.contentsOpen() && screen.spread() == 17), "a chapter's line turns to it: " + context.computeOnClient(mc -> screen.spread()));
		click(context, context.computeOnClient(mc -> screen.contentsLink()));
		click(context, context.computeOnClient(mc -> screen.contentsLink()));
		check(context.computeOnClient(mc -> !screen.contentsOpen() && screen.spread() == 17), "and the link closes it again, where the hunter was");
		// more chapters than one spread holds: the contents turn with the same arrows
		check(GuideContents.spreads() > 1, "the contents run over more than one spread");
		click(context, context.computeOnClient(mc -> screen.contentsLink()));
		check(context.computeOnClient(mc -> screen.contentsSpread()) == 0, "they open on the spread that lists the chapter being read");
		click(context, context.computeOnClient(mc -> screen.nextPage()));
		check(context.computeOnClient(mc -> screen.contentsOpen() && screen.contentsSpread() == 1), "the arrow turns the contents, not the pages");
		context.takeScreenshot("mistinn-guide-contents-2");
		click(context, context.computeOnClient(mc -> screen.contentsLine(64)));
		check(context.computeOnClient(mc -> !screen.contentsOpen() && screen.spread() == 31), "the case opens beside its recipe");
		illustrations(context, screen);
		click(context, context.computeOnClient(mc -> screen.contentsLink()));
		click(context, context.computeOnClient(mc -> screen.contentsLine(52)));
		check(context.computeOnClient(mc -> !screen.contentsOpen() && screen.spread() == 25), "a chapter on the later spread turns to it");
		click(context, context.computeOnClient(mc -> screen.contentsLink()));
		check(context.computeOnClient(mc -> screen.contentsSpread()) == 1, "and the contents open there again, on its spread");
		click(context, context.computeOnClient(mc -> screen.previousPage()));
		check(context.computeOnClient(mc -> screen.contentsOpen() && screen.contentsSpread() == 0), "the other arrow turns them back");
		context.runOnClient(mc -> mc.gui.setScreen(null));
	}

	/** See the table and the two facing pages under each script, then put the reader's language back. */
	private static void illustrations(final ClientGameTestContext context, final HunterGuideScreen screen) {
		Language before = context.computeOnClient(mc -> Language.getInstance());
		try {
			for (String code : List.of("en_gb", "zh_tw", "ja_jp")) {
				context.runOnClient(mc -> Language.inject(ClientLanguage.loadFrom(mc.getResourceManager(), List.of("en_us", code), false)));
				context.waitTicks(3);
				context.takeScreenshot("mistinn-guide-case-" + code);
				click(context, context.computeOnClient(mc -> screen.nextPage()));
				context.takeScreenshot("mistinn-guide-silk-" + code);
				click(context, context.computeOnClient(mc -> screen.nextPage()));
				context.takeScreenshot("mistinn-guide-arts-" + code);
				click(context, context.computeOnClient(mc -> screen.previousPage()));
				click(context, context.computeOnClient(mc -> screen.previousPage()));
			}
		} finally {
			context.runOnClient(mc -> Language.inject(before));
		}
	}

	/** The page on sharpness is a chapter of its own, and how a whetstone is made stands with the other repairs. */
	private static void theWhetstone(final ClientGameTestContext context) {
		HunterGuideScreen screen = context.computeOnClient(mc -> {
			HunterGuideScreen opened = new HunterGuideScreen();
			mc.gui.setScreen(opened);
			return opened;
		});
		context.waitTicks(3);
		int sharpness = 82;
		click(context, context.computeOnClient(mc -> screen.contentsLink()));
		int spread = GuideContents.spreadOf(GuideContents.CHAPTERS.indexOf(sharpness));
		while (context.computeOnClient(mc -> screen.contentsSpread()) < spread) {
			click(context, context.computeOnClient(mc -> screen.nextPage()));
		}
		click(context, context.computeOnClient(mc -> screen.contentsLine(sharpness)));
		check(context.computeOnClient(mc -> !screen.contentsOpen() && screen.spread() == (sharpness - 1) / 2), "the contents turn to sharpness");
		context.takeScreenshot("mistinn-guide-sharpness");
		List<GuideRecipes.Entry> entries = GuideRecipes.entries();
		int made = 0;
		while (entries.get(made).result() != MistinnItems.WHETSTONE) {
			made++;
		}
		check(entries.get(made).chapter() == GuideRecipes.Chapter.REPAIR, "a whetstone is with the repairs");
		context.runOnClient(mc -> {
			for (GuideRecipes.Entry entry : entries) {
				for (int rows = 1; rows <= 6; rows++) {
					String whole = Component.translatable(entry.result().getDescriptionId() + ".usage").getString();
					String told = GuideRecipePages.fitted(mc.font, whole, rows);
					check(told.equals(whole) || "。！？.!?…".indexOf(told.charAt(told.length() - 1)) >= 0, "no page stops in the middle of a sentence: " + told);
				}
			}
		});
		int at = (made + 1) / 2;
		click(context, context.computeOnClient(mc -> screen.tabCentre(HunterGuideScreen.Tab.RECIPES)));
		click(context, context.computeOnClient(mc -> screen.chapterLine(GuideRecipes.Chapter.REPAIR)));
		while (context.computeOnClient(mc -> screen.recipeSpread()) < at) {
			click(context, context.computeOnClient(mc -> screen.nextPage()));
		}
		context.takeScreenshot("mistinn-guide-whetstone");
		context.runOnClient(mc -> mc.gui.setScreen(null));
	}

	private static void click(final ClientGameTestContext context, final double[] gui) {
		double scale = context.computeOnClient(mc -> mc.getWindow().getGuiScale());
		context.getInput().setCursorPos(gui[0] * scale, gui[1] * scale);
		context.waitTicks(2);
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
