package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * Walks the base game's menus the way a player would: opens a screen, photographs it, then presses each of its
 * buttons in turn (from a freshly opened copy each time) to find the screens behind them. Buttons that leave,
 * close, reset, delete or open a folder are never pressed, nor the switches that only cycle a setting. Each screen
 * class is walked once; the mod's own screens are photographed but not walked.
 */
@SuppressWarnings("UnstableApiUsage")
final class LeakCrawl {
	private static final List<String> NEVER_PARTS = List.of("done", "back", "cancel", "quit", "disconnect", "returnto", "reset", "delete",
		"folder", "show_data", "refresh", "copy", "realms");
	private static final Set<String> NEVER_KEYS = Set.of("gui.yes", "gui.no", "gui.ok", "selectserver.select", "selectserver.delete",
		"selectserver.edit", "selectworld.create", "menu.returntogame");
	private final ClientGameTestContext context;
	private final Set<String> walked = new HashSet<>();

	LeakCrawl(final ClientGameTestContext context) {
		this.context = context;
	}

	/**
	 * Opens the screen the root gives (null when the root opened one itself), photographs it, and walks its buttons
	 * to the given depth.
	 */
	void crawl(final String label, final Function<Minecraft, Screen> root, final int depth) {
		crawl(label, root, List.of(), depth);
	}

	private void crawl(final String label, final Function<Minecraft, Screen> root, final List<String> path, final int depth) {
		String where = path.isEmpty() ? label : label + " > " + String.join(" > ", path);
		if (!open(where, root, path)) {
			return;
		}
		String screenClass = this.context.computeOnClient(mc -> mc.gui.screen() == null ? "" : mc.gui.screen().getClass().getName());
		if (screenClass.isEmpty() || !this.walked.add(screenClass)) {
			return;
		}
		shot(this.context, label, screenClass);
		if (depth <= 0 || !screenClass.startsWith("net.minecraft.")) {
			return;
		}
		List<String> keys = this.context.computeOnClient(mc -> pressable(mc.gui.screen()));
		for (String key : keys) {
			List<String> next = new ArrayList<>(path);
			next.add(key);
			crawl(label, root, next, depth - 1);
		}
	}

	private boolean open(final String where, final Function<Minecraft, Screen> root, final List<String> path) {
		LeakLog.stop = where;
		this.context.runOnClient(mc -> {
			Screen screen = root.apply(mc);
			if (screen != null) {
				mc.gui.setScreen(screen);
			}
		});
		this.context.waitTicks(4);
		for (String key : path) {
			boolean moved = this.context.computeOnClient(mc -> {
				Screen before = mc.gui.screen();
				AbstractButton button = before == null ? null : find(before, key);
				if (button == null) {
					return false;
				}
				try {
					button.onPress(null);
				} catch (RuntimeException e) {
					LeakLog.NOTES.add("pressing " + key + " on " + before.getClass().getSimpleName() + " threw " + e);
					return false;
				}
				return mc.gui.screen() != before;
			});
			if (!moved) {
				return false;
			}
			this.context.waitTicks(4);
		}
		return true;
	}

	/** Photographs the screen now showing, named after the stop and the screen class. */
	static void shot(final ClientGameTestContext context, final String label, final String screenClass) {
		String simple = screenClass.isEmpty() ? "none" : screenClass.substring(screenClass.lastIndexOf('.') + 1);
		String name = (label + "-" + simple).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]+", "-");
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos", "leaks")));
		LeakLog.SHOTS.add(name + ".png  " + LeakLog.status(screenClass) + "  " + screenClass);
	}

	private static List<String> pressable(final Screen screen) {
		Set<String> keys = new LinkedHashSet<>();
		List<AbstractButton> buttons = new ArrayList<>();
		gather(screen, buttons, 0);
		for (AbstractButton button : buttons) {
			if (button instanceof CycleButton<?> || !button.visible || !button.active) {
				continue;
			}
			String key = key(button.getMessage());
			String lower = key.toLowerCase(Locale.ROOT);
			if (key.isBlank() || NEVER_KEYS.contains(lower) || NEVER_PARTS.stream().anyMatch(lower::contains)) {
				continue;
			}
			keys.add(key);
		}
		return new ArrayList<>(keys);
	}

	private static AbstractButton find(final Screen screen, final String key) {
		List<AbstractButton> buttons = new ArrayList<>();
		gather(screen, buttons, 0);
		for (AbstractButton button : buttons) {
			if (button.visible && button.active && !(button instanceof CycleButton<?>) && key(button.getMessage()).equals(key)) {
				return button;
			}
		}
		return null;
	}

	private static void gather(final ContainerEventHandler parent, final List<AbstractButton> into, final int depth) {
		if (depth > 4) {
			return;
		}
		for (GuiEventListener child : parent.children()) {
			if (child instanceof AbstractButton button) {
				into.add(button);
			} else if (child instanceof ContainerEventHandler container) {
				gather(container, into, depth + 1);
			}
		}
	}

	private static String key(final Component message) {
		if (message.getContents() instanceof TranslatableContents translatable) {
			return translatable.getKey();
		}
		return message.getString();
	}
}
