package life.shizune.mistinn.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.bestiary.Bestiary;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.hunt.BeastMark;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.Grindmaw;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.trial.Boons;
import life.shizune.mistinn.trial.Tally;
import life.shizune.mistinn.trial.Trial;
import life.shizune.mistinn.trial.TrialBook;
import life.shizune.mistinn.trial.TrialFeet;
import life.shizune.mistinn.trial.Trials;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import org.jspecify.annotations.Nullable;

/** The hardest challenges: what each asks, what does not count, and how they stand on their tab. What can only be met head on is {@link MistinnTrialsPlayTest}'s. */
public final class MistinnTrialsTest {
	/** The Japanese dedication is part of every letter, even in translation. */
	@GameTest(maxTicks = 40)
	public void unchangedDedication(final GameTestHelper helper) throws IOException {
		for (String lang : List.of("zh_tw", "zh_hk", "zh_cn", "ja_jp", "en_us", "en_gb")) {
			try (var input = MistinnTrialsTest.class.getResourceAsStream("/assets/mistinn/lang/" + lang + ".json")) {
				JsonObject words = JsonParser.parseString(new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
				helper.assertTrue(words.get("gui.mistinn.thorncrown.title").getAsString().equals("愛しの君とこの世のはたて"), lang);
				helper.assertTrue(words.get("gui.mistinn.dawnmane.title").getAsString().equals("愛しの君に蒼き夜の花束を"), lang);
				helper.assertTrue(words.get("gui.mistinn.rougeveil.title").getAsString().equals("愛しの君へ花の届いた朝に"), lang);
			}
		}
		helper.succeed();
	}

	/** A title alone is no substitute for the record behind it. */
	@GameTest(maxTicks = 40)
	public void noBorrowedCrown(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		Trials.give(hunter, Trial.MELLOW_WISH, false);
		boolean forged = Trials.complete(hunter);
		leave(helper, hunter);
		helper.assertFalse(forged, "the last wish alone cannot open the letter");
		helper.assertTrue(life.shizune.mistinn.hunt.HuntSpawns.rules().stream().noneMatch(rule -> Bestiary.FIRSTBORN.stream().anyMatch(each -> each.type() == rule.type())),
			"no ordinary departure or wild spawn");
		helper.succeed();
	}

	// ── The tab ───────────────────────────────────────────────────

	/** Every challenge is on the tab in its own place, with the salt and the skill it really gives, and all of it is to be seen. */
	@GameTest(maxTicks = 40)
	public void allOnTheTab(final GameTestHelper helper) throws IOException {
		var tree = helper.getLevel().getServer().getAdvancements().tree();
		AdvancementNode root = tree.get(AchievementService.TRIALS_TAB);
		helper.assertTrue(root != null && root.isRoot(), "the tab is there");
		java.util.Set<String> places = new java.util.HashSet<>();
		for (Trial trial : Trial.values()) {
			AdvancementNode node = tree.get(Mistinn.id("hunt/" + trial.advancement()));
			helper.assertTrue(node != null && node.root() == root, trial.id + " hangs on it");
			helper.assertTrue(places.add(node.x() + "," + node.y()), trial.id + " has a place of its own: " + node.x() + "," + node.y());
			String kept = read(helper, "advancement/hunt/" + trial.advancement() + ".json").toString();
			helper.assertTrue(kept.contains("\"" + trial.reward + "\"") && kept.contains(trial.boon.key()), trial.id + " says what it gives: " + kept);
			if (trial.road != null) {
				helper.assertTrue(node.x() == 1 + trial.road.trials().indexOf(trial) / 2, trial.id + " stands by how hard it is: " + node.x());
			}
		}
		helper.assertTrue(Trial.values().length == 31 && java.util.Arrays.stream(Trial.values()).map(each -> each.boon).distinct().count() == 31, "each with a skill of its own");
		ServerPlayer hunter = hunter(helper);
		java.util.Set<Identifier> seen = new java.util.HashSet<>();
		net.minecraft.server.advancements.AdvancementVisibilityEvaluator.evaluateVisibility(root,
			node -> hunter.getAdvancements().getOrStartProgress(node.holder()).isDone(), (node, visible) -> {
				if (visible) {
					seen.add(node.holder().id());
				}
			});
		leave(helper, hunter);
		helper.assertTrue(seen.size() == Trial.values().length + 1, "all of them shown to one who has met none: " + seen.size());
		helper.succeed();
	}

	private static JsonObject read(final GameTestHelper helper, final String path) throws IOException {
		try (Reader reader = helper.getLevel().getServer().getResourceManager().getResourceOrThrow(Mistinn.id(path)).openAsReader()) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	/** One met pays once, teaches its skill, and with all that can be met here the last is met too. */
	@GameTest(maxTicks = 40)
	public void onePaysOnceAndTheLastComesLast(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		int before = SaltService.get(hunter);
		Trials.met(hunter, Trial.TWENTY_TIDES);
		Trials.met(hunter, Trial.TWENTY_TIDES);
		int paid = SaltService.get(hunter) - before;
		boolean knows = Boons.has(hunter, Trial.TWENTY_TIDES.boon);
		Boons.take(hunter, Trial.TWENTY_TIDES.boon, false);
		boolean aside = !Boons.has(hunter, Trial.TWENTY_TIDES.boon) && Boons.earned(hunter, Trial.TWENTY_TIDES.boon);
		Boons.take(hunter, Trial.TWENTY_TIDES.boon, true);
		boolean again = Boons.has(hunter, Trial.TWENTY_TIDES.boon);
		Boons.take(hunter, Trial.WARDEN.boon, true);
		boolean unlearnt = Boons.has(hunter, Trial.WARDEN.boon);
		for (Trial trial : Trial.values()) {
			if (trial != Trial.MELLOW_WISH && !trial.headOn() && trial != Trial.ALL_CROWNS) {
				Trials.met(hunter, trial);
			}
		}
		boolean early = Trials.has(hunter, Trial.MELLOW_WISH) || Trials.complete(hunter);
		Trials.met(hunter, Trial.ALL_CROWNS);
		boolean last = Trials.has(hunter, Trial.MELLOW_WISH) && Trials.complete(hunter);
		leave(helper, hunter);
		helper.assertTrue(paid == Trial.TWENTY_TIDES.reward, "paid once: " + paid);
		helper.assertTrue(knows && aside && again, "its skill is learnt, laid aside and taken up: " + knows + aside + again);
		helper.assertFalse(unlearnt, "and none that is not learnt can be taken up");
		helper.assertFalse(early, "the last waits for the rest");
		helper.assertTrue(last, "and on another's server, not for what can only be met alone");
		helper.succeed();
	}

	// ── Fights ────────────────────────────────────────────────────

	/** One who came along to the fight and gave a blow in it is help, as another hunter's would be. */
	@GameTest(maxTicks = 120)
	public void inCompanyIsNotAlone(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		// a mock hunter cannot be hurt at first
		helper.runAfterDelay(70, () -> {
			life.shizune.mistinn.comrade.Comrade ally = java.util.Objects.requireNonNull(
				life.shizune.mistinn.registry.DragonEntities.COMRADE.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.LOAD));
			fight(helper, veteran(helper), hunter, foe -> foe.hurtServer(helper.getLevel(), foe.damageSources().mobAttack(ally), 1.0F));
			boolean alone = Trials.has(hunter, Trial.CLEAN_TEN);
			int names = Tally.of(hunter, Trial.THREE_CLEAN);
			leave(helper, hunter);
			helper.assertTrue(!alone && names == 0, "with help it still counted as alone: " + alone + ", " + names);
			helper.succeed();
		});
	}

	/** A veteran beast brought down alone and unhurt counts; hurt, helped, already worn down, or in gear that makes it easy, it does not. */
	@GameTest(maxTicks = 120)
	public void cleanAndAlone(final GameTestHelper helper) {
		ServerPlayer clean = hunter(helper);
		ServerPlayer hurt = hunter(helper);
		ServerPlayer first = hunter(helper);
		ServerPlayer second = hunter(helper);
		ServerPlayer late = hunter(helper);
		ServerPlayer wished = hunter(helper);
		ServerPlayer blunt = hunter(helper);
		ServerPlayer quick = hunter(helper);
		ServerPlayer guarded = hunter(helper);
		wished.setItemSlot(EquipmentSlot.CHEST, new ItemStack(HuntItems.MELLOW_WISH_ARMOR.get(1)));
		blunt.getMainHandItem().set(MistinnComponents.EDGE_LOST, Edge.most(blunt.getMainHandItem()));
		// a mock hunter cannot be hurt at first
		helper.runAfterDelay(70, () -> {
			fight(helper, veteran(helper), clean, foe -> { });
			fight(helper, veteran(helper), hurt, foe -> hurt.hurtServer(helper.getLevel(), foe.damageSources().mobAttack((Mob) foe), 1.0F));
			fight(helper, veteran(helper), first, foe -> blow(foe, second, 2.0F));
			Grindmaw worn = veteran(helper);
			worn.setHealth(worn.getMaxHealth() * 0.5F);
			fight(helper, worn, late, foe -> { });
			fight(helper, veteran(helper), wished, foe -> { });
			fight(helper, veteran(helper), blunt, foe -> { });
			Grindmaw frenzied = beast(helper);
			Frenzy.drive(frenzied, Frenzy.MOST);
			fight(helper, frenzied, quick, foe -> { });
			Grindmaw last = veteran(helper);
			blow(last, guarded, 2.0F);
			boolean up = ParryService.raise(guarded);
			// long enough for the guard to be seen
			helper.runAfterDelay(3, () -> {
				last.setHealth(1.0F);
				blow(last, guarded, 5000.0F);
				last.discard();
				String met = "";
				for (ServerPlayer each : List.of(clean, hurt, first, second, late, wished, blunt, quick, guarded)) {
					StringBuilder line = new StringBuilder();
					for (Trial trial : List.of(Trial.CLEAN_TEN, Trial.ONLY_WALK, Trial.BLUNT_TEN, Trial.FOUR_MINUTES)) {
						line.append(Trials.has(each, trial) ? 'x' : '-');
					}
					met += line + " ";
				}
				int row = Tally.of(clean, Trial.THREE_CLEAN);
				leave(helper, clean, hurt, first, second, late, wished, blunt, quick, guarded);
				helper.assertTrue(met.equals("xx-- ---- ---- ---- ---- ---- xxx- xx-x x--- "), "clean, hurt, helped, helping, late, in wish armour, blunt, frenzied, guarded: " + met);
				helper.assertTrue(up && row == 1, "and one of three in a row: " + up + ", " + row);
				helper.succeed();
			});
		});
	}

	/** A blow a skill or a lucky number makes nothing of has still touched the hunter; one turned aside as well as it can be has not. */
	@GameTest(maxTicks = 120)
	public void touchedIsTouched(final GameTestHelper helper) {
		ServerPlayer lucky = hunter(helper);
		ServerPlayer turning = hunter(helper);
		helper.runAfterDelay(70, () -> {
			Boons.only(lucky, life.shizune.mistinn.trial.Boon.FIRST_NOTHING);
			float whole = BodyService.get(lucky).get(life.shizune.mistinn.body.BodyPart.TORSO);
			fight(helper, veteran(helper), lucky, foe -> lucky.hurtServer(helper.getLevel(), foe.damageSources().mobAttack((Mob) foe), 6.0F));
			boolean unhurt = BodyService.get(lucky).get(life.shizune.mistinn.body.BodyPart.TORSO) == whole;
			int[] perfects = {0};
			fight(helper, veteran(helper), turning, foe -> {
				turning.snapTo(foe.getX(), foe.getY(), foe.getZ() - (foe.getBbWidth() + turning.getBbWidth()) / 2.0 - 1.0, 0.0F, 0.0F);
				StaminaService.restore(turning, 100.0F);
				int before = ParryService.perfects;
				ParryService.raise(turning);
				turning.hurtServer(helper.getLevel(), foe.damageSources().mobAttack((Mob) foe), 8.0F);
				perfects[0] = ParryService.perfects - before;
			});
			boolean luck = Trials.has(lucky, Trial.CLEAN_TEN);
			boolean turned = Trials.has(turning, Trial.CLEAN_TEN);
			int parries = Tally.of(turning, Trial.TWENTY_PARRIES);
			leave(helper, lucky, turning);
			helper.assertTrue(unhurt && !luck, "a blow that came to nothing still touched them: " + unhurt + ", " + luck);
			helper.assertTrue(perfects[0] == 1 && turned && parries == 1, "one turned aside at the last moment did not: " + perfects[0] + ", " + turned + ", " + parries);
			helper.succeed();
		});
	}

	// ── The feet ──────────────────────────────────────────────────

	/** Slips, parries and arrows are counted in a row, and begin again with the first harm. */
	@GameTest(maxTicks = 120)
	public void inARow(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		Grindmaw beast = beast(helper);
		LivingEntity husk = still(helper, EntityTypes.HUSK);
		helper.runAfterDelay(70, () -> {
			TrialFeet.slipped(hunter, beast.damageSources().mobAttack(beast));
			TrialFeet.slipped(hunter, beast.damageSources().mobAttack(beast));
			int same = Tally.of(hunter, Trial.FIFTY_SLIPS);
			TrialFeet.slipped(hunter, husk.damageSources().mobAttack(husk));
			int small = Tally.of(hunter, Trial.FIFTY_SLIPS);
			TrialFeet.guarded(hunter, beast, true);
			TrialFeet.guarded(hunter, beast, true);
			int parries = Tally.of(hunter, Trial.TWENTY_PARRIES);
			TrialFeet.guarded(hunter, beast, false);
			int blocked = Tally.of(hunter, Trial.TWENTY_PARRIES);
			hunter.hurtServer(helper.getLevel(), hunter.damageSources().cactus(), 1.0F);
			int after = Tally.of(hunter, Trial.FIFTY_SLIPS);
			TrialFeet.guarded(hunter, beast, true);
			for (int i = Tally.of(hunter, Trial.TWENTY_PARRIES); i < Trial.TWENTY_PARRIES.goal; i++) {
				TrialFeet.guarded(hunter, beast, true);
			}
			boolean met = Trials.has(hunter, Trial.TWENTY_PARRIES);
			beast.discard();
			leave(helper, hunter);
			helper.assertTrue(same == 1, "two hits of one blow are one slip: " + same);
			helper.assertTrue(small == 1, "and a husk's is none: " + small);
			helper.assertTrue(parries == 2 && blocked == 0, "a blow only blocked begins the row again: " + parries + ", " + blocked);
			helper.assertTrue(after == 0, "and so does any harm: " + after);
			helper.assertTrue(met, "twenty in a row is the challenge");
			helper.succeed();
		});
	}

	// ── Patience ──────────────────────────────────────────────────

	/** What is brought down is counted, but not what a cage made; and a fall begins again what must be done standing. */
	@GameTest(maxTicks = 40)
	public void countedStanding(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		LivingEntity free = still(helper, EntityTypes.HUSK);
		LivingEntity caged = still(helper, EntityTypes.HUSK);
		Trials.caged(caged);
		LivingEntity cow = still(helper, EntityTypes.COW);
		for (LivingEntity each : List.of(free, caged, cow)) {
			each.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 5000.0F);
		}
		int all = Tally.of(hunter, Trial.TEN_THOUSAND);
		int standing = Tally.of(hunter, Trial.NEVER_DOWN);
		Trials.homecoming(hunter);
		int trips = Tally.of(hunter, Trial.THIRTY_TRIPS);
		Trials.fell(hunter);
		Trials.strayed(hunter);
		int kept = Tally.of(hunter, Trial.TEN_THOUSAND);
		int begun = Tally.of(hunter, Trial.NEVER_DOWN) + Tally.of(hunter, Trial.THIRTY_TRIPS);
		Trials.hunted(hunter, "grindmaw", 1.6F, Frenzy.MOST);
		Trials.hunted(hunter, "grindmaw", 1.6F, 0);
		int hunts = Tally.of(hunter, Trial.THREE_HUNDRED);
		int tens = Tally.of(hunter, Trial.ALL_TENS);
		int crowns = Tally.of(hunter, Trial.ALL_CROWNS);
		Trials.awakened(hunter, WeaponStyle.SLASH, 5);
		Trials.awakened(hunter, WeaponStyle.SLASH, 5);
		Trials.awakened(hunter, WeaponStyle.REAP, 4);
		int awake = Tally.of(hunter, Trial.SEVEN_AWAKE);
		leave(helper, hunter);
		helper.assertTrue(all == 1 && standing == 1 && trips == 1, "one husk, and neither the caged one nor the cow: " + all + ", " + standing + ", " + trips);
		helper.assertTrue(kept == 1 && begun == 0, "a fall takes only what is done in a row: " + kept + ", " + begun);
		helper.assertTrue(hunts == 2 && tens == 1 && crowns == 1, "a kind counts once: " + hunts + ", " + tens + ", " + crowns);
		helper.assertTrue(awake == 1, "and a branch once, with all its steps: " + awake);
		helper.succeed();
	}

	/** A word at each quarter of a long way and at each step of a short one, and one for a row gone that had come to anything. */
	@GameTest(maxTicks = 20)
	public void wordOnTheWay(final GameTestHelper helper) {
		String slips = said(Trial.FIFTY_SLIPS, 11, 12);
		String broken = said(Trial.FIFTY_SLIPS, 31, 0);
		helper.assertTrue("message.mistinn.trial.along".equals(slips), "a quarter of the way is worth a word: " + slips);
		helper.assertTrue(said(Trial.FIFTY_SLIPS, 12, 13) == null && said(Trial.FIFTY_SLIPS, 11, 0) == null, "one more is not, nor is a row that had hardly begun");
		helper.assertTrue("message.mistinn.trial.broken".equals(broken), "a row of thirty-one gone is: " + broken);
		helper.assertTrue("message.mistinn.trial.along".equals(said(Trial.THREE_CLEAN, 0, 1)), "each of three is a step of its own");
		helper.assertTrue(said(Trial.WARDEN, 0, 1) == null && said(Trial.MELLOW_WISH, 6, 7) == null, "what is done at one go has no way to be along, and the last keeps its own counsel");
		helper.succeed();
	}

	private static @Nullable String said(final Trial trial, final int had, final int count) {
		Component news = Tally.news(trial, had, count);
		return news == null ? null : ((TranslatableContents) news.getContents()).getKey();
	}

	// ── The book ──────────────────────────────────────────────────

	/** The book outside the saves: kept once, paid in one world only, and a broken one laid aside and not lost. */
	@GameTest(maxTicks = 20)
	public void theBook(final GameTestHelper helper) throws IOException {
		Path folder = Files.createTempDirectory("mistinn-trials");
		Path file = folder.resolve("book.json");
		UUID who = UUID.randomUUID();
		TrialBook.keepAt(file);
		try {
			helper.assertTrue(TrialBook.met(who).isEmpty() && TrialBook.names(who) == 0, "a new book is empty");
			TrialBook.meet(who, Trial.NOT_A_MARK);
			TrialBook.meet(who, Trial.NOT_A_MARK);
			helper.assertTrue(TrialBook.met(who).equals(List.of(Trial.NOT_A_MARK)), "met once, written once: " + TrialBook.met(who));
			helper.assertTrue(TrialBook.beaten(who, "snuffer") == 1 && TrialBook.beaten(who, "snuffer") == 1 && TrialBook.beaten(who, "rust_wheel") == 2, "each name counts once");
			helper.assertTrue(TrialBook.pays(who, Trial.NOT_A_MARK, "one") && !TrialBook.pays(who, Trial.NOT_A_MARK, "two"), "paid in the first world and no other");
			helper.assertTrue(TrialBook.met(UUID.randomUUID()).isEmpty(), "and another hunter's page is their own");
			Files.writeString(file, "{ not a book");
			helper.assertTrue(TrialBook.met(who).isEmpty(), "one that cannot be read is an empty one");
			helper.assertTrue(Files.readString(folder.resolve("book.json.broken")).equals("{ not a book"), "and is kept beside it");
		} finally {
			TrialBook.keepAt(FabricLoader.getInstance().getConfigDir().resolve("mistinn-trials.json"));
		}
		helper.succeed();
	}

	// ── Helpers ───────────────────────────────────────────────────

	/** A whole fight: the first blow, whatever happens in it, and the last. */
	private static void fight(final GameTestHelper helper, final Grindmaw foe, final ServerPlayer hunter, final Consumer<LivingEntity> middle) {
		blow(foe, hunter, 2.0F);
		middle.accept(foe);
		foe.setHealth(1.0F);
		blow(foe, hunter, 5000.0F);
		helper.assertTrue(foe.isDeadOrDying(), "it is down");
		foe.discard();
	}

	private static void blow(final LivingEntity foe, final ServerPlayer hunter, final float amount) {
		foe.damageCooldownTime = 0;
		foe.hurtServer(hunter.level(), hunter.damageSources().playerAttack(hunter), amount);
	}

	private static Grindmaw beast(final GameTestHelper helper) {
		Grindmaw beast = helper.spawn(HuntEntities.GRINDMAW, new BlockPos(2, 2, 2));
		beast.setNoAi(true);
		return beast;
	}

	private static Grindmaw veteran(final GameTestHelper helper) {
		Grindmaw beast = beast(helper);
		beast.setMark(BeastMark.VETERAN);
		beast.setHealth(beast.getMaxHealth());
		return beast;
	}

	private static LivingEntity still(final GameTestHelper helper, final EntityType<? extends Mob> type) {
		return helper.spawnWithNoFreeWill(type, new BlockPos(2, 2, 4));
	}

	private static ServerPlayer hunter(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		BlockPos at = helper.absolutePos(new BlockPos(2, 2, 0));
		hunter.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
		hunter.setOnGround(true);
		hunter.getInventory().setSelectedSlot(0);
		hunter.getInventory().setItem(0, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)));
		return hunter;
	}

	private static void leave(final GameTestHelper helper, final ServerPlayer... hunters) {
		for (ServerPlayer hunter : hunters) {
			helper.getLevel().getServer().getPlayerList().remove(hunter);
		}
	}
}
