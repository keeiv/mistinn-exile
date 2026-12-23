package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import life.shizune.mistinn.client.epic.Legacy;
import life.shizune.mistinn.client.guide.GuideContents;
import life.shizune.mistinn.client.guide.GuideLeaf;
import life.shizune.mistinn.client.guide.GuideLeafScreen;
import life.shizune.mistinn.client.guide.HunterGuideScreen;
import life.shizune.mistinn.client.ledger.LedgerClient;
import life.shizune.mistinn.client.station.StationTalkScreen;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.text.KeyNames;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Every page of the hunter's guide is written in both languages and fits on its page: wrapped to the page's
 * width in the game's own font, it never runs past the rows above the page number.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnGuidePagesTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		if (Boolean.getBoolean("mistinn.photo") || Boolean.getBoolean("mistinn.animsheet")
			|| Boolean.getBoolean("mistinn.reel") || Boolean.getBoolean("mistinn.medreel") || Boolean.getBoolean("mistinn.bossreel")) {
			return;
		}
		context.runOnClient(mc -> {
			// every page that runs over is told at once, not the first alone
			StringBuilder over = new StringBuilder();
			for (String code : Languages.codes(mc)) {
				ClientLanguage language = ClientLanguage.loadFrom(mc.getResourceManager(), List.of(code), false);
				for (int page = 1; page <= MistinnItems.GUIDE_PAGES; page++) {
					String key = "item.mistinn.hunter_guide.page." + page;
					String text = language.getOrDefault(key, "");
					check(!text.isEmpty(), code + " has no page " + page);
					int rows = mc.font.split(Component.literal(text), HunterGuideScreen.PAGE_WIDTH).size();
					check(page != 64 || rows <= HunterGuideScreen.PAGE_ROWS - 6, code + " leaves room for the case recipe below the text: " + rows);
					if (rows > HunterGuideScreen.PAGE_ROWS) {
						over.append(' ').append(code).append(" page ").append(page).append('=').append(rows);
					}
					// the epic's own copy of a page fits as well
					if (language.has(key + ".epic")) {
						int epic = mc.font.split(Component.literal(language.getOrDefault(key + ".epic", "")), HunterGuideScreen.PAGE_WIDTH).size();
						check(epic <= HunterGuideScreen.PAGE_ROWS, code + " the epic's page " + page + " runs to " + epic + " rows");
					}
				}
				for (int page : new int[] {1, 61, 62}) {
					check(language.has("item.mistinn.hunter_guide.page." + page + ".epic"), code + " the epic rewrites page " + page);
				}
			}
			check(over.isEmpty(), "pages past the " + HunterGuideScreen.PAGE_ROWS + " rows a page holds:" + over);
			// the contents hold every chapter, in order: each on a line of its own on its spread, none down over the link
			java.util.Set<String> lines = new java.util.HashSet<>();
			for (int i = 0; i < GuideContents.CHAPTERS.size(); i++) {
				check(GuideContents.CHAPTERS.get(i) <= MistinnItems.GUIDE_PAGES, "chapter " + i + " starts past the last page");
				check(i == 0 || GuideContents.CHAPTERS.get(i) > GuideContents.CHAPTERS.get(i - 1), "chapter " + i + " is out of order");
				double[] at = GuideContents.line(0, 0, i);
				check(lines.add(GuideContents.spreadOf(i) + ":" + (int) at[0] + "," + (int) at[1]), "contents line " + i + " lies over another");
				check(at[1] + 4.0 < GuideContents.LINK_Y - 4, "contents line " + i + " runs down over the link");
			}
		});
		context.runOnClient(MistinnGuidePagesTest::keys);
		loose(context);
	}

	/** The lines that say which key to press have a place for each in every language, and name the one it is really on. */
	private static void keys(final Minecraft mc) {
		for (String code : Languages.codes(mc)) {
			ClientLanguage language = ClientLanguage.loadFrom(mc.getResourceManager(), List.of(code), false);
			KeyNames.LINES.forEach((line, keys) -> {
				String text = language.getOrDefault(line, "");
				int places = (int) java.util.regex.Pattern.compile("%\\d\\$s").matcher(text).results().map(java.util.regex.MatchResult::group).distinct().count();
				check(places == keys.length + (text.contains("%" + (keys.length + 1) + "$s") ? 1 : 0), code + ": " + line + " has " + places + " places");
			});
		}
		KeyMapping journal = KeyMapping.get("key.mistinn.journal");
		String line = "staff.mistinn.archivist.map.1";
		String before = KeyNames.say(line).getString();
		check(before.contains(journal.getTranslatedKeyMessage().getString()) && !before.contains("%"), "the archivist names the journal's key: " + before);
		journal.setKey(InputConstants.getKey("key.keyboard.f9"));
		KeyMapping.resetMapping();
		check(KeyNames.say(line).getString().contains("F9"), "and the one it was moved to: " + KeyNames.say(line).getString());
		check(StationTalkScreen.lines(StaffRole.ARCHIVIST, "map").get(1).contains("F9"), "in their own words too");
		journal.setKey(journal.getDefaultKey());
		KeyMapping.resetMapping();
	}

	/**
	 * The loose sheet some guides carry: kept in every language, each side within the sheet; it is not in a guide
	 * until its hunter has held the look at dawn from the top of the world, and then the guide opens to it.
	 */
	private static void loose(final ClientGameTestContext context) {
		StringBuilder over = new StringBuilder();
		context.runOnClient(mc -> {
			for (String code : Languages.codes(mc)) {
				check(GuideLeaf.languages().contains(code), "the loose sheet is kept in " + code);
				List<String> sides = GuideLeaf.sheets(code);
				check(sides.size() >= 2 && !String.join("", sides).contains("\uFFFD"), code + "'s loose sheet reads whole");
				for (int i = 0; i < sides.size(); i++) {
					int bottom = GuideLeafScreen.lay(mc.font, sides.get(i)).bottom();
					if (bottom > GuideLeafScreen.TEXT_BOTTOM) {
						over.append(' ').append(code).append(" side ").append(i + 1).append('=').append(bottom);
					}
				}
			}
		});
		Path file = FabricLoader.getInstance().getGameDir().resolve("mistinn-test-leaf.json");
		context.runOnClient(mc -> {
			try {
				Files.deleteIfExists(file);
			} catch (java.io.IOException e) {
				throw new AssertionError(e);
			}
			LedgerClient.use(file);
		});
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String command : List.of("gamemode survival @a", "setblock 0 299 0 minecraft:stone", "tp @a 0.5 300 0.5 0 -90",
				"item replace entity @a armor.head with mistinn:helmet_2", "weather clear", "gamerule advance_time true", "time set 23600", "gamerule spawn_mobs false")) {
				world.getServer().runCommand(command);
			}
			// held from before sunrise, past the moment the day turns over, and on after it
			context.waitTicks(390);
			check(!context.computeOnClient(mc -> GuideLeaf.carried()), "the look held only up to sunrise puts nothing in the guide");
			context.waitTicks(GuideLeaf.HALF + 40);
			check(context.computeOnClient(mc -> GuideLeaf.carried()), "the look held across sunrise puts the sheet in the guide");
			Screen opened = context.computeOnClient(mc -> GuideLeaf.open(mc));
			check(opened instanceof GuideLeafScreen, "the guide opens to the sheet the first time");
			check(context.computeOnClient(mc -> GuideLeaf.open(mc)) instanceof HunterGuideScreen, "after that, to the guide");
			// the sheet in its first language, every side as found and with everything on it lifted
			GuideLeafScreen sheet = context.computeOnClient(mc -> new GuideLeafScreen(new HunterGuideScreen(), GuideLeaf.sheets("zh_tw")));
			context.runOnClient(mc -> mc.gui.setScreen(sheet));
			int sides = context.computeOnClient(mc -> sheet.sides());
			for (int i = 0; i < sides; i++) {
				int side = i;
				context.runOnClient(mc -> sheet.turn(side));
				context.waitTicks(40);
				context.takeScreenshot("mistinn-sheet-" + (side + 1));
				context.runOnClient(mc -> sheet.uncover());
				context.waitTicks(2);
				context.takeScreenshot("mistinn-sheet-" + (side + 1) + "-under");
			}
			// the first and last sides in two of the other languages, for how their words wrap
			for (String code : List.of("en_gb", "ja_jp")) {
				GuideLeafScreen other = context.computeOnClient(mc -> new GuideLeafScreen(new HunterGuideScreen(), GuideLeaf.sheets(code)));
				context.runOnClient(mc -> mc.gui.setScreen(other));
				context.waitTicks(20);
				context.takeScreenshot("mistinn-sheet-" + code + "-first");
				context.runOnClient(mc -> other.turn(other.sides() - 1));
				context.runOnClient(mc -> other.uncover());
				context.waitTicks(20);
				context.takeScreenshot("mistinn-sheet-" + code + "-last");
			}
			held(context);
			pack(context);
			context.runOnClient(mc -> mc.gui.setScreen(null));
		}
		context.runOnClient(mc -> LedgerClient.use(life.shizune.mistinn.client.ledger.Ledger.defaultFile()));
		check(over.isEmpty(), "every side of the loose sheet stays above its arrows (" + GuideLeafScreen.TEXT_BOTTOM + "):" + over);
	}

	/** The pointer held on what is hidden on the sheet: the black-out scraped away, the red lifted, the grey drawn back. */
	private static void held(final ClientGameTestContext context) {
		GuideLeafScreen sheet = context.computeOnClient(mc -> new GuideLeafScreen(new HunterGuideScreen(), GuideLeaf.sheets("zh_tw")));
		context.runOnClient(mc -> mc.gui.setScreen(sheet));
		for (String shot : List.of("x", "r", "n", "n-last")) {
			char kind = shot.charAt(0);
			int found = context.computeOnClient(mc -> {
				for (int i = shot.endsWith("last") ? sheet.sides() - 1 : 0; i < sheet.sides(); i++) {
					sheet.turn(i);
					if (sheet.spot(kind).length > 0) {
						return i;
					}
				}
				return -1;
			});
			check(found >= 0, "the sheet hides something as '" + kind + "'");
			double[] at = context.computeOnClient(mc -> {
				sheet.turn(found);
				int[] spot = sheet.spot(kind);
				double scale = mc.getWindow().getGuiScale();
				return new double[] {spot[0] * scale, spot[1] * scale};
			});
			context.getInput().setCursorPos(at[0], at[1]);
			context.waitTicks(80);
			context.takeScreenshot("mistinn-sheet-held-" + shot);
		}
		context.getInput().setCursorPos(0.0, 0.0);
	}

	/** The epic's pack waiting, on a full window and on a short one, where its button lies over the foot of the book. */
	private static void pack(final ClientGameTestContext context) {
		Path pack = FabricLoader.getInstance().getGameDir().resolve("mistinn-test-guide-pack.dat");
		context.runOnClient(mc -> {
			CompoundTag root = new CompoundTag();
			ListTag pieces = new ListTag();
			RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, Objects.requireNonNull(mc.level).registryAccess());
			pieces.add(ItemStack.CODEC.encodeStart(ops, new ItemStack(Items.IRON_SWORD)).getOrThrow());
			root.put("pack", pieces);
			try {
				NbtIo.writeCompressed(root, pack);
			} catch (java.io.IOException e) {
				throw new AssertionError(e);
			}
			Legacy.override = pack;
			Legacy.reread();
			mc.gui.setScreen(new HunterGuideScreen());
		});
		context.waitTicks(10);
		context.takeScreenshot("mistinn-guide-pack");
		context.getInput().resizeWindow(854, 400);
		context.waitTicks(10);
		context.takeScreenshot("mistinn-guide-pack-short");
		context.getInput().resizeWindow(854, 480);
		context.runOnClient(mc -> {
			Legacy.override = null;
			Legacy.reread();
		});
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
