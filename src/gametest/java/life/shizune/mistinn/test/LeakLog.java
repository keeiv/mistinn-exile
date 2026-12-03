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
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

/**
 * What the leak tour saw: every screen class that was opened (with the stop it was first seen at), which element
 * draws each of the game's own HUD slots, and which of the game's interface textures, its font and its click still
 * come from the base game rather than the mod. Writes it all out as the leak report.
 */
final class LeakLog {
	/** Base-game screens whose look the theme layer already replaces: the container screens, reskinned in phase four. */
	static final Set<String> ALLOWED = Set.of(
		"net.minecraft.client.gui.screens.inventory.AnvilScreen",
		"net.minecraft.client.gui.screens.inventory.BeaconScreen",
		"net.minecraft.client.gui.screens.inventory.BlastFurnaceScreen",
		"net.minecraft.client.gui.screens.inventory.BrewingStandScreen",
		"net.minecraft.client.gui.screens.inventory.CartographyTableScreen",
		"net.minecraft.client.gui.screens.inventory.ContainerScreen",
		"net.minecraft.client.gui.screens.inventory.CrafterScreen",
		"net.minecraft.client.gui.screens.inventory.CraftingScreen",
		"net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen",
		"net.minecraft.client.gui.screens.inventory.DispenserScreen",
		"net.minecraft.client.gui.screens.inventory.EnchantmentScreen",
		"net.minecraft.client.gui.screens.inventory.FurnaceScreen",
		"net.minecraft.client.gui.screens.inventory.GrindstoneScreen",
		"net.minecraft.client.gui.screens.inventory.HorseInventoryScreen",
		"net.minecraft.client.gui.screens.inventory.HopperScreen",
		"net.minecraft.client.gui.screens.inventory.LoomScreen",
		"net.minecraft.client.gui.screens.inventory.MerchantScreen",
		"net.minecraft.client.gui.screens.inventory.NautilusInventoryScreen",
		"net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen",
		"net.minecraft.client.gui.screens.inventory.SmithingScreen",
		"net.minecraft.client.gui.screens.inventory.SmokerScreen",
		"net.minecraft.client.gui.screens.inventory.StonecutterScreen");
	/** Base-game files kept on purpose, and why. */
	static final Map<String, String> KEPT_FILES = Map.of(
		"textures/gui/title/mojangstudios.png", "the Mojang mark stays before ours",
		"textures/gui/title/minecraft.png", "shown only in the base game's own credits, which stay theirs",
		"textures/gui/title/edition.png", "shown only in the base game's own credits, which stay theirs",
		"textures/font/ascii.png", "the base font stays for legibility in every language");
	/** HUD slots the mod wraps but which still draw the base game's own element inside. */
	static final Set<String> WRAPPED = Set.of("minecraft:boss_bar");

	static volatile String stop = "boot";
	static final Map<String, String> SCREENS = Collections.synchronizedMap(new LinkedHashMap<>());
	static final Map<String, String> HUD = Collections.synchronizedMap(new LinkedHashMap<>());
	static final List<String> SHOTS = Collections.synchronizedList(new ArrayList<>());
	static final List<String> NOTES = Collections.synchronizedList(new ArrayList<>());
	private static boolean hooked;

	private LeakLog() {
	}

	/** Starts listening; runs once per game, on the client thread. */
	static void hook() {
		if (hooked) {
			return;
		}
		hooked = true;
		ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> SCREENS.putIfAbsent(screen.getClass().getName(), stop));
		for (Field field : VanillaHudElements.class.getFields()) {
			if (field.getType() != Identifier.class) {
				continue;
			}
			try {
				Identifier id = (Identifier) field.get(null);
				HudElementRegistry.replaceElement(id, old -> {
					HUD.put(id.toString(), shortName(old.getClass().getName()));
					return old;
				});
			} catch (ReflectiveOperationException | RuntimeException e) {
				HUD.put(field.getName(), "(could not look: " + e.getMessage() + ")");
			}
		}
	}

	static String shortName(final String name) {
		int lambda = name.indexOf("$$Lambda");
		return lambda < 0 ? name : name.substring(0, lambda) + " (lambda)";
	}

	static String status(final String screenClass) {
		if (screenClass.startsWith("life.shizune.")) {
			return "mod ";
		}
		if (screenClass.startsWith("net.minecraft.")) {
			return ALLOWED.contains(screenClass) ? "kept" : "LEAK";
		}
		return "else";
	}

	static String hudStatus(final String id, final String element) {
		if (WRAPPED.contains(id)) {
			return "WRAP";
		}
		return element.startsWith("life.shizune.") ? "mod " : "LEAK";
	}

	/** Builds the report on the client thread and writes it under the game folder; returns the number of leaks. */
	static int write(final Minecraft mc) {
		List<String> lines = new ArrayList<>();
		int screenLeaks = 0;
		List<String> screens = new ArrayList<>();
		synchronized (SCREENS) {
			for (Map.Entry<String, String> entry : SCREENS.entrySet()) {
				String status = status(entry.getKey());
				screenLeaks += status.equals("LEAK") ? 1 : 0;
				screens.add(status + "  " + entry.getKey() + "  @ " + entry.getValue());
			}
		}
		int hudLeaks = 0;
		List<String> hud = new ArrayList<>();
		synchronized (HUD) {
			for (Map.Entry<String, String> entry : HUD.entrySet()) {
				String status = hudStatus(entry.getKey(), entry.getValue());
				hudLeaks += status.equals("mod ") ? 0 : 1;
				hud.add(status + "  " + entry.getKey() + "  <- " + entry.getValue());
			}
		}
		Map<String, int[]> folders = new TreeMap<>();
		mc.getResourceManager().listResources("textures/gui", id -> id.getNamespace().equals("minecraft") && id.getPath().endsWith(".png"))
			.forEach((id, resource) -> {
				String rest = id.getPath().substring("textures/gui/".length());
				int slash = rest.lastIndexOf('/');
				String folder = slash < 0 ? "(top)" : rest.substring(0, slash);
				folders.computeIfAbsent(folder, key -> new int[2])[base(resource) ? 0 : 1]++;
			});
		int textureLeaks = 0;
		List<String> textures = new ArrayList<>();
		for (Map.Entry<String, int[]> entry : folders.entrySet()) {
			int[] count = entry.getValue();
			textureLeaks += count[0];
			textures.add((count[0] == 0 ? "mod " : "LEAK") + "  " + entry.getKey() + "  base " + count[0] + " / ours " + count[1]);
		}
		List<String> singles = new ArrayList<>();
		int singleLeaks = 0;
		// the sounds the interface makes: which file each event plays now
		for (String event : List.of("ui.button.click", "ui.toast.in", "ui.toast.out", "ui.toast.challenge_complete", "entity.player.levelup",
			"entity.experience_orb.pickup")) {
			net.minecraft.client.sounds.WeighedSoundEvents sounds = mc.getSoundManager().getSoundEvent(Identifier.withDefaultNamespace(event));
			String plays = sounds == null ? "(nothing)" : sounds.getSound(net.minecraft.util.RandomSource.create()).getLocation().toString();
			boolean leak = plays.startsWith("minecraft:");
			singleLeaks += leak ? 1 : 0;
			singles.add((leak ? "LEAK" : "mod ") + "  sound " + event + "  plays " + plays);
		}
		for (String path : List.of("textures/font/ascii.png", "sounds.json", "textures/gui/title/minecraft.png",
			"textures/gui/title/edition.png", "textures/gui/title/mojangstudios.png")) {
			Optional<Resource> top = mc.getResourceManager().getResource(Identifier.withDefaultNamespace(path));
			String from = top.map(Resource::sourcePackId).orElse("(none)");
			String kept = KEPT_FILES.get(path);
			boolean leak = from.equals("vanilla") && kept == null;
			singleLeaks += leak ? 1 : 0;
			singles.add((leak ? "LEAK" : kept != null && from.equals("vanilla") ? "kept" : "mod ") + "  minecraft:" + path + "  from " + from
				+ (kept != null ? "  (" + kept + ")" : ""));
		}
		lines.add("# Mistinn vanilla leak report");
		lines.add("screens " + screenLeaks + " · hud " + hudLeaks + " · gui textures " + textureLeaks + " · font and sound " + singleLeaks);
		lines.add("");
		lines.add("## screens (class, first stop)");
		lines.addAll(screens);
		lines.add("");
		lines.add("## hud slots (slot <- element drawing it)");
		lines.addAll(hud);
		lines.add("");
		lines.add("## minecraft:textures/gui by folder");
		lines.addAll(textures);
		lines.add("");
		lines.add("## single files");
		lines.addAll(singles);
		lines.add("");
		lines.add("## notes");
		lines.addAll(NOTES);
		lines.add("");
		lines.add("## screenshots");
		lines.addAll(SHOTS);
		Path dir = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("leaks");
		try {
			Files.createDirectories(dir);
			Files.write(dir.resolve("leak-report.txt"), lines, StandardCharsets.UTF_8);
			LayoutLog.write(dir);
		} catch (IOException e) {
			throw new IllegalStateException("could not write the leak report", e);
		}
		for (String line : lines) {
			System.out.println("[mistinn leak] " + line);
		}
		return screenLeaks + hudLeaks + textureLeaks + singleLeaks;
	}

	private static boolean base(final Resource resource) {
		return resource.sourcePackId().equals("vanilla");
	}
}
