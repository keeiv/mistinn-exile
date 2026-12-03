package life.shizune.mistinn.test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

/**
 * Notes the layout of each container screen the tour opens: the panel's size, where the game writes its two labels and
 * where every slot sits, all in the panel's own pixels. The artists paint the new panels to these numbers, which the
 * base game sets in code, so nothing of its pictures is needed.
 */
final class LayoutLog {
	private static final Map<String, String> LAYOUTS = Collections.synchronizedMap(new LinkedHashMap<>());

	private LayoutLog() {
	}

	/** Records the layout of the screen, if it is a container screen and has not been recorded under this name. */
	static void record(final String name, final Screen screen) {
		if (!(screen instanceof AbstractContainerScreen<?> container) || LAYOUTS.containsKey(name)) {
			return;
		}
		List<String> slots = new ArrayList<>();
		for (Slot slot : container.getMenu().slots) {
			slots.add("[" + slot.x + "," + slot.y + "]");
		}
		String json = "{\"screen\":\"" + screen.getClass().getSimpleName() + "\""
			+ ",\"panel\":[" + field(container, "imageWidth") + "," + field(container, "imageHeight") + "]"
			+ ",\"title_label\":[" + field(container, "titleLabelX") + "," + field(container, "titleLabelY") + "]"
			+ ",\"inventory_label\":[" + field(container, "inventoryLabelX") + "," + field(container, "inventoryLabelY") + "]"
			+ ",\"slots_item_top_left\":[" + String.join(",", slots) + "]}";
		LAYOUTS.put(name, json);
	}

	/** Writes every recorded layout to layouts.json in the folder. */
	static void write(final Path dir) {
		List<String> entries = new ArrayList<>();
		synchronized (LAYOUTS) {
			for (Map.Entry<String, String> entry : LAYOUTS.entrySet()) {
				entries.add(" \"" + entry.getKey() + "\": " + entry.getValue());
			}
		}
		try {
			Files.createDirectories(dir);
			Files.writeString(dir.resolve("layouts.json"), "{\n" + String.join(",\n", entries) + "\n}\n", StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new IllegalStateException("could not write the container layouts", e);
		}
	}

	private static int field(final AbstractContainerScreen<?> screen, final String name) {
		try {
			Field field = AbstractContainerScreen.class.getDeclaredField(name);
			field.setAccessible(true);
			return field.getInt(screen);
		} catch (ReflectiveOperationException e) {
			return -1;
		}
	}
}
