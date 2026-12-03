package life.shizune.mistinn.client.look;

import java.io.FileNotFoundException;
import java.io.InputStream;
import java.util.List;
import life.shizune.mistinn.edition.Edition;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.server.packs.resources.IoSupplier;

/**
 * The game window wears the mod's name and its bell: the title bar reads 霧宿：追放－鎏金 (or 霜銀, or the same in the
 * player's language) instead of the base game's, and the taskbar shows the mod's icon. The name follows the language
 * once it changes; before any language has loaded it falls back to the English name.
 */
public final class WindowLook {
	private static final String ICON = "/assets/mistinn/icon.png";
	private static String shown = "";

	private WindowLook() {
	}

	/** Keeps the title bar in step with the language: the first screen that opens after a change puts the new name up. */
	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
			if (!name().equals(shown)) {
				mc.updateTitle();
			}
		});
	}

	/** The name the title bar is given now; remembered, so a language change can be noticed. */
	public static String title() {
		shown = name();
		return shown;
	}

	private static String name() {
		Edition build = Edition.peek();
		String editionKey = "edition.mistinn." + build.key();
		String edition = Language.getInstance().has(editionKey) ? I18n.get(editionKey) : build == Edition.GOLD ? "Gilded" : "Frostsilver";
		return Language.getInstance().has("window.mistinn.title") ? I18n.get("window.mistinn.title", edition) : "Mistinn: Exile - " + edition;
	}

	/** The icons the window offers the system, in place of the base game's. */
	public static List<IoSupplier<InputStream>> icons() {
		return List.of(() -> {
			InputStream in = WindowLook.class.getResourceAsStream(ICON);
			if (in == null) {
				throw new FileNotFoundException(ICON);
			}
			return in;
		});
	}
}
