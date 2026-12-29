package life.shizune.mistinn.test;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.comrade.Comrade;
import life.shizune.mistinn.comrade.ComradeArm;
import life.shizune.mistinn.comrade.ComradeLog;
import life.shizune.mistinn.comrade.ComradeSpar;
import life.shizune.mistinn.comrade.ComradeTalk;
import life.shizune.mistinn.comrade.ComradeWho;
import life.shizune.mistinn.comrade.ComradeWord;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.DragonSpar;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.station.StaffRole;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** What those who come along say: that there are words for all of it, that they say it one at a time and only when it is so, and that nobody says over what has only just been said. */
public class MistinnComradeTalkTest {
	private static final List<String> LANGUAGES = List.of("zh_tw", "zh_cn", "zh_hk", "en_gb", "en_us", "ja_jp");
	private static int grounds;

	/** A dragon that has not woken, a hunter, and all three of them. */
	private record Set4(ServerLevel level, WhiteDragon dragon, ServerPlayer hunter, ComradeSpar with, Comrade apostle, Comrade clare, Comrade maren) {
		private void clears() {
			List.of(this.dragon, this.apostle, this.clare, this.maren).forEach(net.minecraft.world.entity.Entity::discard);
			this.hunter.discard();
		}

		private boolean said(final String begins) {
			return ComradeTalk.said(this.with).stream().anyMatch(each -> each.startsWith(begins));
		}
	}

	private static synchronized Set4 set(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = new BlockPos(-800 + 160 * grounds++, 200, -16000);
		DragonSpar.keepsClear(middle);
		MockHunter.force(level, middle, 64, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-24, -1, -24), middle.offset(24, -1, 24))) {
			level.setBlock(each, Blocks.STONE.defaultBlockState(), 2);
		}
		WhiteDragon dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
		dragon.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		dragon.setNoAi(true);
		level.addFreshEntity(dragon);
		dragon.fate(DragonPhase.WHITE);
		dragon.light(DragonPhase.WHITE.lamps);
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		hunter.teleportTo(level, middle.getX() + 0.5, middle.getY(), middle.getZ() + 18.5, Set.of(), 180.0F, 0.0F, true);
		ComradeSpar with = new ComradeSpar(dragon, hunter);
		return new Set4(level, dragon, hunter, with, with.joins(level, ComradeWho.APOSTLE, ComradeArm.LONGSWORD), with.joins(level, ComradeWho.CLARE, ComradeArm.BOW),
			with.joins(level, ComradeWho.MAREN, ComradeArm.SHIELD));
	}

	private static Map<String, String> words(final String language) {
		try (Reader in = new InputStreamReader(Objects.requireNonNull(Mistinn.class.getResourceAsStream("/assets/mistinn/lang/" + language + ".json")), StandardCharsets.UTF_8)) {
			return new Gson().fromJson(in, new TypeToken<Map<String, String>>() {
			}.getType());
		} catch (IOException e) {
			throw new IllegalStateException(language, e);
		}
	}

	/** Every line has its words in every language, every word written is said by somebody, and there is something to say to everything. */
	@GameTest
	public void allOfItIsWritten(final GameTestHelper helper) {
		Map<String, Map<String, String>> all = new TreeMap<>();
		LANGUAGES.forEach(language -> all.put(language, words(language)));
		List<String> wrong = ComradeTalk.unwritten(all);
		helper.assertTrue(wrong.isEmpty(), wrong.size() + ": " + String.join("; ", wrong.stream().limit(12).toList()));
		helper.succeed();
	}

	/** What cannot wait is said over anything; what can waits its turn; and what is only worth saying for a moment is not said late. */
	@GameTest(maxTicks = 60)
	public void aWordInTime(final GameTestHelper helper) {
		Set4 all = set(helper);
		helper.runAfterDelay(10, () -> {
			ComradeTalk talk = new ComradeTalk(all.with);
			talk.says(ComradeWord.HEALS);
			talk.waits(5);
			talk.says(ComradeWord.BREATH);
			talk.waits(11);
			helper.assertTrue(talk.said().size() == 1, "something was said over it that need not have been: " + talk.said());
			talk.says(ComradeWord.BEHIND);
			helper.assertTrue(talk.said().size() == 2 && talk.said().getLast().startsWith("behind"), "a lamp from behind has to wait: " + talk.said());
			talk.waits(1);
			talk.says(ComradeWord.HORN);
			talk.waits(1);
			helper.assertTrue(talk.said().size() == 2, "the horn is news enough to be said over that: " + talk.said());
			talk.waits(69);
			helper.assertTrue(talk.said().size() == 3 && talk.said().getLast().startsWith("horn"), "and is not said when there is time for it: " + talk.said());
			talk.says(ComradeWord.SNUFFED);
			talk.waits(400);
			helper.assertTrue(talk.said().size() == 3, "something was said that was over long ago: " + talk.said());
			talk.says(ComradeWord.BEHIND);
			helper.assertTrue(talk.said().size() == 4, "there is no saying it again: " + talk.said());
			talk.waits(120);
			talk.says(ComradeWord.BEHIND);
			helper.assertTrue(talk.said().size() == 4, "it is said over and over: " + talk.said());
			all.clears();
			helper.succeed();
		});
	}

	/** They have all they know said before any of it comes round again, and what was only news the first time does not. */
	@GameTest(maxTicks = 60)
	public void nobodySaysItTwiceRunning(final GameTestHelper helper) {
		Set4 all = set(helper);
		helper.runAfterDelay(10, () -> {
			ComradeTalk talk = new ComradeTalk(all.with);
			for (ComradeWord word : ComradeWord.values()) {
				for (ComradeWho who : ComradeWho.values()) {
					List<String> turns = talk.turns(word, who, 12);
					if (turns.contains("nothing")) {
						continue;
					}
					int kinds = new HashSet<>(turns).size();
					helper.assertTrue(new HashSet<>(turns.subList(0, kinds)).size() == kinds, word + " of " + who + " comes round before all of it was said: " + turns);
					for (int i = 1; i < turns.size() && kinds > 1; i++) {
						helper.assertTrue(!turns.get(i).equals(turns.get(i - 1)) || kinds == 2, word + " of " + who + " is said twice running: " + turns);
					}
				}
			}
			List<String> flies = talk.turns(ComradeWord.FLIES, ComradeWho.CLARE, 8);
			helper.assertTrue(flies.stream().noneMatch(each -> each.endsWith(".0")), "what is only news once is said again: " + flies);
			all.clears();
			helper.succeed();
		});
	}

	/** As they come in they talk to one another in turn, to the end if nothing comes of it; and the next time they know they have been here. */
	@GameTest(maxTicks = 60)
	public void theyTalkInTurn(final GameTestHelper helper) {
		Set4 all = set(helper);
		helper.runAfterDelay(10, () -> {
			ComradeTalk talk = new ComradeTalk(all.with);
			talk.comes();
			talk.waits(900);
			List<String> first = talk.said().stream().filter(each -> each.startsWith("come_acm_first")).toList();
			helper.assertTrue(first.size() > 2 && first.equals(first.stream().sorted().toList()), "they do not say it in turn, or not all of it: " + talk.said());
			ComradeTalk again = new ComradeTalk(all.with);
			again.comes();
			helper.assertTrue(again.said().getFirst().startsWith("come_acm_again"), "they have forgotten that they were here: " + again.said());
			again.waits(20);
			again.says(ComradeWord.HORN);
			again.waits(400);
			helper.assertTrue(again.said().stream().filter(each -> each.startsWith("come_")).count() == 1, "they go on with it as if nothing had happened: " + again.said());
			all.clears();
			helper.succeed();
		});
	}

	/** Out of breath, down and up again by the hunter's hand: each of them is said, and by the one it is about. */
	@GameTest(maxTicks = 700)
	public void whatIsSaidIsSo(final GameTestHelper helper) {
		Set4 all = set(helper);
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(ComradeTalk.said(all.with).isEmpty(), "there is something to be said of nothing: " + ComradeTalk.said(all.with));
			StaminaService.spend(all.hunter, 200.0F);
		});
		helper.runAfterDelay(26, () -> helper.assertTrue(all.said("breath."), "nobody has seen that the hunter is out of breath: " + ComradeTalk.said(all.with)));
		helper.runAfterDelay(170, () -> all.maren.hurtServer(all.level, all.dragon.damageSources().mobAttack(all.dragon), 900.0F));
		helper.runAfterDelay(174, () -> {
			helper.assertTrue(all.said("fell.maren"), "Maren is down, and says nothing: " + ComradeTalk.said(all.with));
			all.maren.helped(400, all.hunter);
		});
		helper.runAfterDelay(330, () -> {
			helper.assertTrue(all.said("thanks.maren"), "Maren was helped up, and does not thank the hunter: " + ComradeTalk.said(all.with));
			all.clare.hurtServer(all.level, all.dragon.damageSources().mobAttack(all.dragon), 900.0F);
		});
		helper.runAfterDelay(333, () -> all.clare.helped(400, all.maren));
		helper.runAfterDelay(500, () -> {
			helper.assertTrue(all.said("helped.clare") && !all.said("thanks.clare"), "Clare was helped up by Maren, and says something else: " + ComradeTalk.said(all.with));
			List<String> over = ComradeTalk.over(all.with);
			helper.assertTrue(over.isEmpty(), "said over one another: " + over);
			all.clears();
			helper.succeed();
		});
	}

	/** Back in the village they have something of their own to say about it, once; and the others who live there have not. */
	@GameTest
	public void onceBackInTheVillage(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper.getLevel(), GameType.SURVIVAL);
		helper.assertTrue(ComradeLog.opens(hunter, StaffRole.GODFIRE_QUEST) == null, "there is something to say of a fight there never was");
		ComradeTalk.went(hunter, true);
		helper.assertTrue(ComradeLog.opens(hunter, StaffRole.GODFIRE_MERCHANT) == null, "somebody speaks of it who was not there");
		String clare = ComradeLog.opens(hunter, StaffRole.GODFIRE_QUEST);
		String maren = ComradeLog.opens(hunter, StaffRole.GODFIRE_HALL);
		helper.assertTrue(clare != null && clare.startsWith("dragon_won_") && maren != null && maren.startsWith("dragon_won_"), "they say " + clare + " and " + maren);
		Map<String, String> words = words("en_gb");
		helper.assertTrue(words.containsKey(StaffRole.GODFIRE_QUEST.key() + "." + clare + ".0"), "Clare has no words for it");
		helper.assertTrue(words.containsKey(StaffRole.GODFIRE_HALL.key() + "." + maren + ".0"), "Maren has no words for it");
		helper.assertTrue(ComradeLog.opens(hunter, StaffRole.GODFIRE_QUEST) == null, "Clare says it all over again");
		ComradeTalk.went(hunter, false);
		String lost = ComradeLog.opens(hunter, StaffRole.GODFIRE_HALL);
		helper.assertTrue(lost != null && lost.startsWith("dragon_lost_"), "it was lost, and Maren says " + lost);
		hunter.discard();
		helper.succeed();
	}
}
