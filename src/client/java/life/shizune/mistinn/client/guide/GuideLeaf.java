package life.shizune.mistinn.client.guide;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.ledger.LedgerClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * A loose sheet some guides carry folded in at the back. It is not the station's print, so its words are not
 * kept with the guide's own: they sit in a file of their own, one line to a language, and are read from there.
 * A guide only carries it once its hunter has stood where the sheet's writer stood and looked where he looked.
 */
public final class GuideLeaf {
	/** Where the sheet's words are kept. */
	static final Identifier WORDS = Mistinn.id("guide/leaf.dat");
	/** Noted in the hunter's ledger: the sheet has been found, and it has been read. */
	static final String FOUND = "leaf";
	static final String READ = "leaf.read";
	/**
	 * How long the look has to be held on each side of sunrise, in ticks: half of 3412 over 5, once before the day
	 * turns over and once after it (what is left over is the helm's number).
	 */
	public static final int HALF = 3412 / 5 / 2;
	/** How high the hunter has to stand, and how far up they have to look. */
	static final double HIGH = 300.0;
	static final float UP = -85.0F;
	/** The hour before and after sunrise, as the day's ticks run. */
	static final long DAWN_FROM = 22500L;
	static final long DAWN_TO = 500L;
	private static final Identifier HELM = Mistinn.id("helmet_2");

	/** Ticks the look has been held before sunrise and since it; -1 after, until the day has turned over. */
	private static int before;
	private static int after = -1;
	private static long lastDay = -1L;
	private static @Nullable Map<String, String> words;

	private GuideLeaf() {
	}

	/** Whether this hunter's guide carries the sheet. */
	public static boolean carried() {
		return LedgerClient.ledger().seen(FOUND);
	}

	/**
	 * The screen the guide opens to: the sheet first, the first time it is there to be found and whenever the hunter
	 * opens the guide crouching; otherwise the guide.
	 */
	public static Screen open(final Minecraft mc) {
		HunterGuideScreen guide = new HunterGuideScreen();
		if (!carried()) {
			return guide;
		}
		boolean unread = !LedgerClient.ledger().seen(READ);
		if (unread || mc.player != null && mc.player.isShiftKeyDown()) {
			LedgerClient.ledger().see(READ);
			return new GuideLeafScreen(guide, sheets());
		}
		return guide;
	}

	/** Each tick: whether the hunter is holding the look that puts the sheet in their guide. */
	public static void tick(final Minecraft mc) {
		LocalPlayer player = mc.player;
		ClientLevel level = mc.level;
		if (player == null || level == null || carried() || !looking(player, level)) {
			before = 0;
			after = -1;
			lastDay = -1L;
			return;
		}
		long day = Math.floorMod(level.getOverworldClockTime(), 24000L);
		if (after < 0 && lastDay >= DAWN_FROM && day < DAWN_TO) {
			// the day has turned over under the hunter's eyes
			after = 0;
		}
		lastDay = day;
		if (after < 0) {
			before++;
		} else {
			after++;
		}
		if (before >= HALF && after >= HALF) {
			before = 0;
			after = -1;
			lastDay = -1L;
			LedgerClient.ledger().see(FOUND);
			// somewhere above, a damp page lifts and settles back
			player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.35F, 0.5F);
		}
	}

	/** At dawn on a clear day, at the top of the world, under the tide-patrol helm, looking straight up. */
	static boolean looking(final LocalPlayer player, final ClientLevel level) {
		if (player.isCreative() || player.isSpectator() || level.dimension() != Level.OVERWORLD) {
			return false;
		}
		long day = Math.floorMod(level.getOverworldClockTime(), 24000L);
		boolean dawn = day >= DAWN_FROM || day < DAWN_TO;
		return dawn && !level.isRaining() && player.onGround() && player.getY() >= HIGH && player.getXRot() <= UP
			&& HELM.equals(BuiltInRegistries.ITEM.getKey(player.getItemBySlot(EquipmentSlot.HEAD).getItem()));
	}

	/** The sheet's words in the language the game is in (or the nearest kept), cut into its sides. */
	public static List<String> sheets() {
		return sheets(Minecraft.getInstance().getLanguageManager().getSelected());
	}

	/** The sheet's words in a language (or the nearest kept), cut into its sides. */
	public static List<String> sheets(final String language) {
		String text = text(language);
		List<String> sides = new ArrayList<>();
		StringBuilder side = new StringBuilder();
		for (String line : text.split("\n", -1)) {
			if (line.equals("---")) {
				sides.add(side.toString().strip());
				side.setLength(0);
			} else {
				side.append(line).append('\n');
			}
		}
		if (!side.toString().isBlank()) {
			sides.add(side.toString().strip());
		}
		return sides;
	}

	/** The sheet's words in a language, falling back to the nearest one kept. */
	public static String text(final String language) {
		Map<String, String> all = words();
		String code = language.toLowerCase(Locale.ROOT);
		for (String each : List.of(code, code.startsWith("zh") ? "zh_tw" : code.startsWith("ja") ? "ja_jp" : "en_gb", "en_gb")) {
			String kept = all.get(each);
			if (kept != null) {
				return kept;
			}
		}
		return "";
	}

	/** The languages the sheet is kept in. */
	public static java.util.Set<String> languages() {
		return words().keySet();
	}

	private static Map<String, String> words() {
		if (words == null) {
			Map<String, String> read = new HashMap<>();
			Resource resource = Minecraft.getInstance().getResourceManager().getResource(WORDS).orElse(null);
			if (resource != null) {
				try (BufferedReader reader = resource.openAsReader()) {
					for (String line = reader.readLine(); line != null; line = reader.readLine()) {
						int tab = line.indexOf('\t');
						if (tab > 0) {
							read.put(line.substring(0, tab), unfold(Base64.getDecoder().decode(line.substring(tab + 1).strip())));
						}
					}
				} catch (IOException | IllegalArgumentException e) {
					Mistinn.LOGGER.warn("Could not read {}", WORDS, e);
				}
			}
			words = read;
		}
		return words;
	}

	/** Undoes the folding the words are kept in: each byte was turned against a running count from the same start. */
	static String unfold(final byte[] folded) {
		long state = 0x3412_0001L;
		byte[] plain = new byte[folded.length];
		for (int i = 0; i < folded.length; i++) {
			state += 0x9E3779B97F4A7C15L;
			long z = state;
			z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
			z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
			z ^= z >>> 31;
			plain[i] = (byte) (folded[i] ^ (z >>> 56));
		}
		return new String(plain, StandardCharsets.UTF_8);
	}
}
