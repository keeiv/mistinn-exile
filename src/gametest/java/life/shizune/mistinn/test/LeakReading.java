package life.shizune.mistinn.test;

import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.RecipeBookType;

/**
 * The leak tour's stops that no block or creature opens by itself: a written book read, the recipe book open beside a
 * crafting grid, and the game-mode switcher.
 */
@SuppressWarnings("UnstableApiUsage")
final class LeakReading {
	private LeakReading() {
	}

	/** A written book of two pages, open on the first, as a lectern or the hunter's own hand shows it. */
	static void book(final ClientGameTestContext context) {
		LeakLog.stop = "book";
		context.runOnClient(mc -> mc.gui.setScreen(new BookViewScreen(new BookViewScreen.BookAccess(List.of(
			Component.literal("Low tide. The fog held. Salt on the glass.\n\nCrossed the quay by the watch bell; past the old stair the sea "
				+ "was still.\n\nLeft a lamp for the next watch."),
			Component.literal("The bell rang twice at dusk."))))));
		context.waitTicks(4);
		LeakCrawl.shot(context, "book", MistinnVanillaLeakTest.current(context));
		MistinnVanillaLeakTest.closeAll(context);
	}

	/** The crafting table again, its recipe book open this time; the book is closed again after. */
	static void recipeBook(final ClientGameTestContext context, final TestSingleplayerContext world) {
		context.runOnClient(mc -> mc.player.getRecipeBook().setOpen(RecipeBookType.CRAFTING, true));
		MistinnVanillaLeakTest.container(context, world, "crafting_table", "recipe-book");
		context.runOnClient(mc -> mc.player.getRecipeBook().setOpen(RecipeBookType.CRAFTING, false));
	}

	/** The game-mode switcher, opened without the key; it changes nothing until a key or the mouse is let go. */
	static void gameModes(final ClientGameTestContext context) {
		LeakLog.stop = "game modes";
		context.runOnClient(mc -> mc.gui.setScreen(new GameModeSwitcherScreen()));
		context.waitTicks(4);
		LeakCrawl.shot(context, "game-modes", MistinnVanillaLeakTest.current(context));
		MistinnVanillaLeakTest.closeAll(context);
	}
}
