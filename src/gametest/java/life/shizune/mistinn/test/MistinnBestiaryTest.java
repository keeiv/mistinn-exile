package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.bestiary.Bestiary;
import life.shizune.mistinn.bestiary.BestiaryService;
import life.shizune.mistinn.bestiary.Haunts;
import life.shizune.mistinn.client.guide.GuideBestiaryPage;
import life.shizune.mistinn.client.guide.GuideHuntLeaf;
import life.shizune.mistinn.client.guide.GuideTitles;
import life.shizune.mistinn.client.guide.HunterGuideScreen;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntTitle;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;

/**
 * 獵物圖鑑: what a hunter knows of what they hunt. A creature is met when it strikes them, when
 * they strike it, or when it winds up a blow at them: its name, its picture and what it is. One
 * brought down tells its weakness; five, its tell. A keeper or a great foe brought down once
 * tells everything. Deeds already done in an old world fill it in. In the guide the bestiary is a
 * bookmark of its own, every creature drawn and every word fitting its page in both languages.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBestiaryTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		if (Boolean.getBoolean("mistinn.photo") || Boolean.getBoolean("mistinn.animsheet")
			|| Boolean.getBoolean("mistinn.reel") || Boolean.getBoolean("mistinn.medreel") || Boolean.getBoolean("mistinn.bossreel")) {
			return;
		}
		context.runOnClient(mc -> everyWordFits(mc));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("difficulty normal");
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(GameType.SURVIVAL);
				Bestiary.Record record = BestiaryService.get(player);
				check(Bestiary.ENTRIES.stream().noneMatch(entry -> record.seen(entry.id())), "a new hunter knows nothing of what they hunt");
				int hunts = life.shizune.mistinn.hunt.HuntKinds.all().size();
				check(Bestiary.ENTRIES.size() == 43 + hunts, "forty-three creatures in the bestiary and the " + hunts + " great beasts of the hunt: " + Bestiary.ENTRIES.size());
			});
			hunted(context, world);
			theGuide(context, world);
			naturalist(world);
		}
	}

	/** 博物: the last creature the bestiary lacks, met, fills it. */
	private static void naturalist(final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			Bestiary.Entry skeleton = Bestiary.of(EntityTypes.SKELETON);
			Bestiary.Record allBut = Bestiary.Record.EMPTY;
			for (Bestiary.Entry entry : Bestiary.ENTRIES) {
				// nobody meets the rime hermit any more: it is left out
				if (entry != skeleton && !life.shizune.mistinn.edition.Vanished.is(entry.type())) {
					allBut = allBut.with(entry.id(), 0);
				}
			}
			player.setAttached(life.shizune.mistinn.registry.MistinnAttachments.BESTIARY, allBut);
			AchievementService.clear(player);
			check(!AchievementService.has(player, Achievement.BESTIARY_FULL), "one creature short is not yet every one");
			BestiaryService.met(player, spawn(server.overworld(), player, EntityTypes.SKELETON));
			check(AchievementService.has(player, Achievement.BESTIARY_FULL), "the last one met fills the bestiary: naturalist");
		});
	}

	private static void hunted(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			ServerLevel level = server.overworld();
			Bestiary.Entry zombie = Bestiary.of(EntityTypes.ZOMBIE);
			Mob first = spawn(level, player, EntityTypes.ZOMBIE);
			first.hurtServer(level, player.damageSources().playerAttack(player), 1000.0F);
			check(BestiaryService.get(player).kills(zombie.id()) == 1, "a zombie brought down is counted: " + BestiaryService.get(player).kills(zombie.id()));
			check(Bestiary.knows(BestiaryService.get(player), zombie, Bestiary.Detail.WEAK), "one tells its weakness");
			check(!Bestiary.knows(BestiaryService.get(player), zombie, Bestiary.Detail.TELL), "but not yet its tell");

			int known = BestiaryService.get(player).size();
			spawn(level, player, EntityTypes.COW).hurtServer(level, player.damageSources().playerAttack(player), 1000.0F);
			check(BestiaryService.get(player).size() == known, "a cow is no prey of the bestiary");

			Bestiary.Entry thrall = Bestiary.of(MistinnEntities.LAMP_THRALL);
			Mob lamp = spawn(level, player, MistinnEntities.LAMP_THRALL);
			player.hurtServer(level, lamp.damageSources().mobAttack(lamp), 1.0F);
			check(BestiaryService.get(player).seen(thrall.id()) && BestiaryService.get(player).kills(thrall.id()) == 0, "struck by a lamp thrall, the hunter has met one");
			check(Bestiary.knows(BestiaryService.get(player), thrall, Bestiary.Detail.NAME)
				&& !Bestiary.knows(BestiaryService.get(player), thrall, Bestiary.Detail.WEAK), "its name and what it is, nothing more");

			Bestiary.Entry spider = Bestiary.of(EntityTypes.SPIDER);
			Mob crawler = spawn(level, player, EntityTypes.SPIDER);
			player.setInvulnerableTime(0);
			crawler.doHurtTarget(level, player);
			check(BestiaryService.get(player).seen(spider.id()), "a spider winding up a blow at the hunter is met too");

			Bestiary.Entry snuffer = Bestiary.of(MistinnEntities.SNUFFER);
			check(snuffer.great(), "a keeper is a great foe");
			BestiaryService.killed(player, spawn(level, player, MistinnEntities.SNUFFER));
			check(Bestiary.knows(BestiaryService.get(player), snuffer, Bestiary.Detail.TELL), "a keeper brought down once tells everything");

			for (int i = 1; i < Bestiary.TELL_KILLS; i++) {
				spawn(level, player, EntityTypes.ZOMBIE).hurtServer(level, player.damageSources().playerAttack(player), 1000.0F);
			}
			check(Bestiary.knows(BestiaryService.get(player), zombie, Bestiary.Detail.TELL), "five brought down tell its tell: " + BestiaryService.get(player).kills(zombie.id()));

			// an old world: what the hunter has already done fills the bestiary in
			player.setAttached(MistinnAttachments.BESTIARY, Bestiary.Record.EMPTY);
			AchievementService.grant(player, Achievement.RUST_WHEEL);
			BestiaryService.joined(player);
			check(BestiaryService.get(player).kills(Bestiary.of(MistinnEntities.RUST_WHEEL).id()) >= 1, "the rust wheel brought down long ago is in it");
			// and back to what was hunted here, for the guide
			for (int i = 0; i < Bestiary.TELL_KILLS; i++) {
				BestiaryService.killed(player, spawn(level, player, EntityTypes.ZOMBIE));
			}
			BestiaryService.met(player, spawn(level, player, MistinnEntities.LAMP_THRALL));
		});
		context.waitTicks(5);
		check(context.computeOnClient(mc -> mc.player.getAttachedOrElse(MistinnAttachments.BESTIARY, Bestiary.Record.EMPTY)
			.kills(Bestiary.of(EntityTypes.ZOMBIE).id())) == Bestiary.TELL_KILLS, "the hunter's own client hears of it");
	}

	private static void theGuide(final ClientGameTestContext context, final TestSingleplayerContext world) {
		HunterGuideScreen screen = context.computeOnClient(mc -> {
			// the deeds earned above would cover the picture
			mc.gui.toastManager().clear();
			HunterGuideScreen opened = new HunterGuideScreen();
			mc.gui.setScreen(opened);
			return opened;
		});
		context.waitTicks(3);
		click(context, context.computeOnClient(mc -> screen.tabCentre(HunterGuideScreen.Tab.BESTIARY)));
		check(context.computeOnClient(mc -> screen.tab()) == HunterGuideScreen.Tab.BESTIARY, "the bestiary has a bookmark of its own");
		context.takeScreenshot("mistinn-bestiary-first");
		context.runOnClient(mc -> screen.selectBestiary(Bestiary.ENTRIES.indexOf(Bestiary.of(MistinnEntities.GATE_SENTRY))));
		context.waitTicks(2);
		context.takeScreenshot("mistinn-bestiary-unmet");
		context.runOnClient(mc -> screen.selectBestiary(0));
		context.waitTicks(2);
		int zombie = Bestiary.ENTRIES.indexOf(Bestiary.of(EntityTypes.ZOMBIE));
		// the arrow turns the list a page at a time, as far as the zombie's
		for (int page = 1; page <= zombie / GuideBestiaryPage.PER_PAGE; page++) {
			click(context, context.computeOnClient(mc -> screen.nextPage()));
			int turned = page;
			check(context.computeOnClient(mc -> screen.bestiaryPage()) == turned, "the arrow turns the list");
		}
		click(context, context.computeOnClient(mc -> screen.bestiaryRow(zombie)));
		check(context.computeOnClient(mc -> screen.bestiarySelected()) == zombie, "a creature's line opens it");
		context.takeScreenshot("mistinn-bestiary-zombie");
		check(context.computeOnClient(mc -> Bestiary.ENTRIES.stream().anyMatch(entry -> !GuideBestiaryPage.twoLeaves(mc.font, entry))), "some words sit on one leaf");
		// every creature drawn once, with all of it known
		world.getServer().runOnServer(server -> {
			Bestiary.Record all = Bestiary.Record.EMPTY;
			for (Bestiary.Entry entry : Bestiary.ENTRIES) {
				all = all.with(entry.id(), Bestiary.TELL_KILLS);
			}
			player(server).setAttached(MistinnAttachments.BESTIARY, all);
			player(server).setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("mistcrown", new HuntLog.Line(1.2F, 0.95F, 7210, 9500, 3, 6, 8400))));
		});
		context.waitTicks(5);
		for (int i = 0; i < Bestiary.ENTRIES.size(); i++) {
			final int index = i;
			context.runOnClient(mc -> {
				mc.gui.toastManager().clear();
				screen.selectBestiary(index);
			});
			context.waitTicks(2);
			String id = Bestiary.ENTRIES.get(i).id();
			if (Set.of("mistinn:snuffer", "mistinn:crystal_elder", "mistinn:pirate", "minecraft:enderman", "mistinn:gilt_moth", "mistinn:rime_hermit",
				"mistinn:lantern_toad", "mistinn:chalk_tortoise", "mistinn:lantern_lurker", "mistinn:chalk_scorpion", "mistinn:ochre_vulture",
				"minecraft:phantom", "minecraft:blaze", "minecraft:ghast", "minecraft:witch", "minecraft:evoker", "minecraft:pillager", "minecraft:guardian").contains(id)) {
				context.takeScreenshot("mistinn-bestiary-" + id.substring(id.indexOf(':') + 1));
			}
		}
		hard(context, screen);
		leaves(context, screen);
		titles(context, screen);
		turned(context, screen);
		context.runOnClient(mc -> mc.gui.setScreen(null));
	}

	/** What dulls a weapon twice as fast has a whetstone by its picture, and says why under the pointer; flesh has none. */
	private static void hard(final ClientGameTestContext context, final HunterGuideScreen screen) {
		check(context.computeOnClient(mc -> Bestiary.ENTRIES.stream().filter(GuideBestiaryPage::dulls).map(Bestiary.Entry::key).collect(java.util.stream.Collectors.toSet()))
			.equals(Set.of("crystal_lizard", "crystal_drake", "gate_sentry", "crystal_elder")), "the crystal ones and the gate's sentry are hard, and nothing else in the bestiary");
		int drake = Bestiary.ENTRIES.indexOf(Bestiary.of(MistinnEntities.CRYSTAL_DRAKE));
		context.runOnClient(mc -> screen.selectBestiary(drake));
		double[] stone = context.computeOnClient(mc -> GuideBestiaryPage.hardCentre(screen));
		double scale = context.computeOnClient(mc -> mc.getWindow().getGuiScale());
		context.getInput().setCursorPos(stone[0] * scale, stone[1] * scale);
		context.waitTicks(3);
		context.takeScreenshot("mistinn-bestiary-hard");
	}

	/** The wheel and the keys turn every bookmark that has an arrow, no further than the arrow would, and nothing else. */
	private static void turned(final ClientGameTestContext context, final HunterGuideScreen screen) {
		click(context, context.computeOnClient(mc -> screen.tabCentre(HunterGuideScreen.Tab.BESTIARY)));
		context.runOnClient(mc -> screen.selectBestiary(0));
		context.getInput().scroll(-1.0);
		context.waitTicks(2);
		check(context.computeOnClient(mc -> screen.bestiaryPage()) == 1, "the wheel turns the bestiary's list on");
		context.getInput().scroll(1.0);
		context.waitTicks(2);
		context.getInput().scroll(1.0);
		context.waitTicks(2);
		check(context.computeOnClient(mc -> screen.bestiaryPage()) == 0, "and back, no further than its first page");
		check(press(context, screen, InputConstants.KEY_PAGEDOWN) && context.computeOnClient(mc -> screen.bestiaryPage()) == 1, "so do the page keys");
		context.runOnClient(mc -> screen.selectBestiary(GuideBestiaryPage.PER_PAGE - 1));
		check(press(context, screen, InputConstants.KEY_DOWN), "down is the next creature");
		check(context.computeOnClient(mc -> screen.bestiarySelected() == GuideBestiaryPage.PER_PAGE && screen.bestiaryPage() == 1), "and the list goes on with it");
		int last = Bestiary.ENTRIES.size() - 1;
		context.runOnClient(mc -> screen.selectBestiary(last));
		press(context, screen, InputConstants.KEY_DOWN);
		press(context, screen, InputConstants.KEY_RIGHT);
		check(context.computeOnClient(mc -> screen.bestiarySelected()) == last, "past the last there is nothing");

		click(context, context.computeOnClient(mc -> screen.tabCentre(HunterGuideScreen.Tab.PAGES)));
		int open = context.computeOnClient(mc -> screen.spread());
		context.getInput().scroll(-1.0);
		context.waitTicks(2);
		check(context.computeOnClient(mc -> screen.spread()) == open + 1, "the wheel turns the guide's own pages");
		press(context, screen, InputConstants.KEY_LEFT);
		check(context.computeOnClient(mc -> screen.spread()) == open, "and the arrow key turns them back");

		click(context, context.computeOnClient(mc -> screen.tabCentre(HunterGuideScreen.Tab.RECIPES)));
		int recipes = context.computeOnClient(mc -> screen.recipeSpread());
		press(context, screen, InputConstants.KEY_RIGHT);
		check(context.computeOnClient(mc -> screen.recipeSpread()) == recipes + 1, "the recipes turn too");

		click(context, context.computeOnClient(mc -> screen.tabCentre(HunterGuideScreen.Tab.SKILLS)));
		context.getInput().scroll(-1.0);
		context.waitTicks(2);
		check(context.computeOnClient(mc -> screen.tab() == HunterGuideScreen.Tab.SKILLS && mc.gui.screen() == screen), "the skills have no page to turn");
	}

	private static boolean press(final ClientGameTestContext context, final HunterGuideScreen screen, final int key) {
		return context.computeOnClient(mc -> screen.keyPressed(new KeyEvent(key, 0, 0)));
	}

	/** A great beast's page turns to a second leaf of its weakness and its tell, and opening another creature turns it back. */
	private static void leaves(final ClientGameTestContext context, final HunterGuideScreen screen) {
		for (String id : List.of("mistcrown")) {
			int index = Bestiary.ENTRIES.indexOf(Bestiary.ENTRIES.stream().filter(entry -> entry.id().equals("mistinn:" + id)).findFirst().orElseThrow());
			context.runOnClient(mc -> screen.selectBestiary(index));
			context.waitTicks(2);
			check(context.computeOnClient(mc -> GuideBestiaryPage.twoLeaves(mc.font, Bestiary.ENTRIES.get(index))), id + "'s words take two leaves");
			int list = context.computeOnClient(mc -> screen.bestiaryPage());
			context.takeScreenshot("mistinn-bestiary-" + id);
			click(context, context.computeOnClient(mc -> screen.bestiaryLeaf()));
			check(context.computeOnClient(mc -> GuideBestiaryPage.leaf()) == 1, id + "'s mark turns to its second leaf");
			check(context.computeOnClient(mc -> screen.bestiaryPage()) == list, "turning a creature's leaf leaves the list where it was");
			context.takeScreenshot("mistinn-bestiary-" + id + "-leaf");
			click(context, context.computeOnClient(mc -> screen.bestiaryLeaf()));
			check(context.computeOnClient(mc -> GuideBestiaryPage.leaf()) == 2, id + "'s last leaf is the hunter's own log of it");
			context.takeScreenshot("mistinn-bestiary-" + id + "-log");
			click(context, context.computeOnClient(mc -> screen.bestiaryLeaf()));
			check(context.computeOnClient(mc -> GuideBestiaryPage.leaf()) == 0, "and the mark there turns back to the first");
		}
		int zombie = Bestiary.ENTRIES.indexOf(Bestiary.of(EntityTypes.ZOMBIE));
		context.runOnClient(mc -> screen.selectBestiary(zombie));
		check(context.computeOnClient(mc -> GuideBestiaryPage.leaf()) == 0, "another creature opens on its first leaf");
	}

	/** What the log has earned can be worn from the stats page: a press for each in turn, and one more for none. */
	private static void titles(final ClientGameTestContext context, final HunterGuideScreen screen) {
		click(context, context.computeOnClient(mc -> screen.tabCentre(HunterGuideScreen.Tab.STATS)));
		check(context.computeOnClient(mc -> HuntTitle.worn(mc.player)) == null, "no title is worn at first");
		for (HuntTitle title : List.of(HuntTitle.CROWNTAKER, HuntTitle.UNSCATHED)) {
			click(context, context.computeOnClient(mc -> screen.titleCentre()));
			context.waitTicks(4);
			check(context.computeOnClient(mc -> HuntTitle.worn(mc.player)) == title, "a press puts on " + title);
			context.takeScreenshot("mistinn-guide-title-" + title.id());
		}
		click(context, context.computeOnClient(mc -> screen.titleCentre()));
		context.waitTicks(4);
		check(context.computeOnClient(mc -> HuntTitle.worn(mc.player)) == null, "past the last, none");
	}

	/** Every bookmark's label fits its bookmark, and every creature's name and words their page, in both languages. */
	private static void everyWordFits(final net.minecraft.client.Minecraft mc) {
		StringBuilder over = new StringBuilder();
		for (String code : Languages.codes(mc)) {
			ClientLanguage language = ClientLanguage.loadFrom(mc.getResourceManager(), List.of(code), false);
			for (HunterGuideScreen.Tab tab : HunterGuideScreen.Tab.values()) {
				int width = mc.font.width(language.getOrDefault(tab.key()));
				check(width <= HunterGuideScreen.TAB_W - 4, code + " bookmark " + tab + " fits: " + width + " wide");
			}
			logFits(mc, code, language);
			for (HuntTitle title : HuntTitle.values()) {
				int width = mc.font.width(language.getOrDefault("hunt.mistinn.title." + title.id()));
				check(width <= GuideTitles.WIDTH, code + " title " + title + " fits: " + width + " wide");
			}
			for (Bestiary.Entry entry : Bestiary.ENTRIES) {
				String haunt = Haunts.key(entry);
				// the child of the rift is come upon, not looked for; the hermit is gone
				check(haunt == null == (entry.type() == MistinnEntities.RIFT_CHILD || life.shizune.mistinn.edition.Vanished.is(entry.type())),
					entry.id() + " is said to be found somewhere, or is meant not to be: " + haunt);
				if (haunt != null) {
					int told = rows(mc, language.getOrDefault("gui.mistinn.bestiary.unmet"))
						+ rows(mc, language.getOrDefault("gui.mistinn.bestiary.where").replace("%s", language.getOrDefault(haunt)));
					check(language.has(haunt) && told <= GuideBestiaryPage.TEXT_ROWS, code + " says where to find " + entry.id() + " on its page: " + told);
				}
				String name = language.getOrDefault(entry.type().getDescriptionId());
				check(mc.font.width(name) <= GuideBestiaryPage.NAME_WIDTH, code + " " + entry.id() + "'s name fits its line");
				int desc = rows(mc, language.getOrDefault(GuideBestiaryPage.key(entry, "desc")));
				// the weakness and the tell as known in the end, still locked, and the weakness known while the tell is not
				String weakLine = language.getOrDefault("gui.mistinn.bestiary.weak");
				String tellLine = language.getOrDefault("gui.mistinn.bestiary.tell");
				int weak = rows(mc, weakLine.replace("%s", language.getOrDefault(GuideBestiaryPage.key(entry, "weak"))));
				int tell = rows(mc, tellLine.replace("%s", language.getOrDefault(GuideBestiaryPage.key(entry, "tell"))));
				int lockedTell = rows(mc, tellLine.replace("%s", language.getOrDefault("gui.mistinn.bestiary.locked.tell")
					.replace("%s", String.valueOf(Bestiary.TELL_KILLS)).replace("%d", String.valueOf(Bestiary.TELL_KILLS))));
				int locked = Math.max(rows(mc, weakLine.replace("%s", language.getOrDefault("gui.mistinn.bestiary.locked.weak"))), weak) + lockedTell;
				int lore = Math.max(weak + tell, locked);
				// one leaf under the picture, or the picture and what it is, then a second leaf of the rest
				boolean fits = desc + weak + tell <= GuideBestiaryPage.TEXT_ROWS ? desc + locked <= GuideBestiaryPage.TEXT_ROWS
					: desc <= GuideBestiaryPage.TEXT_ROWS && lore <= GuideBestiaryPage.LEAF_ROWS;
				if (!fits) {
					over.append(' ').append(code).append(' ').append(entry.key()).append('=').append(desc).append('+').append(lore);
				}
				check(!language.getOrDefault(GuideBestiaryPage.key(entry, "tell")).equals(GuideBestiaryPage.key(entry, "tell")), code + " has " + entry.id() + "'s words");
			}
		}
		check(over.isEmpty(), "every creature's words fit its leaves (" + GuideBestiaryPage.TEXT_ROWS + " rows under the picture, "
			+ GuideBestiaryPage.LEAF_ROWS + " on a second leaf):" + over);
	}

	/** The lines of a great beast's log, at their longest, fit across the page with their marks. */
	private static void logFits(final net.minecraft.client.Minecraft mc, final String code, final ClientLanguage language) {
		HuntLog.Line longest = new HuntLog.Line(GreatBeast.GOLD_LARGE, GreatBeast.GOLD_SMALL, 71999, 71999, 999, 10, 71999);
		for (GuideHuntLeaf.Row row : GuideHuntLeaf.rows(longest, 24.0)) {
			int mark = row.mark() == null ? 0 : life.shizune.mistinn.client.hunt.HuntMarks.SIZE + 4;
			int wide = mc.font.width(language.getOrDefault("gui.mistinn.bestiary.log." + row.key())) + 4 + mc.font.width(row.value()) + mark;
			check(wide <= GuideHuntLeaf.WIDTH, code + " log line " + row.key() + " fits: " + wide);
		}
	}

	private static int rows(final net.minecraft.client.Minecraft mc, final String text) {
		return mc.font.split(Component.literal(text), HunterGuideScreen.PAGE_WIDTH).size();
	}

	private static Mob spawn(final ServerLevel level, final ServerPlayer player, final EntityType<? extends Mob> type) {
		Mob mob = type.create(level, EntitySpawnReason.COMMAND);
		mob.setNoAi(true);
		BlockPos at = player.blockPosition().offset(0, 0, 2);
		mob.snapTo(at.getX() + 0.5, player.getY(), at.getZ() + 0.5, 180.0F, 0.0F);
		level.addFreshEntity(mob);
		return mob;
	}

	private static void click(final ClientGameTestContext context, final double[] gui) {
		double scale = context.computeOnClient(mc -> mc.getWindow().getGuiScale());
		context.getInput().setCursorPos(gui[0] * scale, gui[1] * scale);
		context.waitTicks(2);
		context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError("failed: " + message);
		}
		System.out.println("[mistinn bestiary] ok: " + message);
	}
}
