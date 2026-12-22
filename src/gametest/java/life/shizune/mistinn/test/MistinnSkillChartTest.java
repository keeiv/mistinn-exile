package life.shizune.mistinn.test;

import java.util.HashSet;
import java.util.Set;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.skill.Stat;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

/**
 * The skill chart on a dedicated server: eight roads out of the slide, ten stat points each, so every stat can reach
 * its cap; the old rows' ids where they were; the rings that let a hunter cross between neighbouring roads; and
 * forgetting, which gives half the salt back and never cuts a learned node off from the slide.
 */
public final class MistinnSkillChartTest {
	/** The chart's shape, and the old ids on it. */
	@GameTest(maxTicks = 20)
	public void chartHasItsRoads(final GameTestHelper helper) {
		int ready = (int) java.util.Arrays.stream(SkillTree.Road.values()).filter(SkillTree::ready).count();
		helper.assertTrue(SkillTree.NODES.size() == 1 + SkillTree.SPINE * SkillTree.Road.values().length + 4 + ready * 5,
			"the slide, eighty stat nodes, the four old majors, and four knacks and a capstone on each road that is ready: " + SkillTree.NODES.size());
		Set<String> all = new HashSet<>();
		SkillTree.NODES.forEach(node -> all.add(node.id()));
		Skills everything = new Skills(all);
		for (Stat stat : Stat.values()) {
			helper.assertTrue(everything.stat(stat) == Stat.CAP, stat.id + " reaches its cap over its two roads");
		}
		helper.assertTrue(everything.minorCount() == SkillTree.SPINE * SkillTree.Road.values().length, "knacks and capstones add no stat point");
		for (SkillTree.Node node : SkillTree.NODES) {
			for (String parent : node.parents()) {
				helper.assertTrue(SkillTree.node(parent) != null, node.id() + " hangs from a node that is there: " + parent);
			}
		}
		helper.assertTrue(SkillTree.node("strength_5").road() == SkillTree.Road.HEAVY && SkillTree.THOUSAND_WEIGHT.equals(SkillTree.Road.HEAVY.spur),
			"the old strength row is the heavy road, its major still on it");
		helper.assertTrue(SkillTree.node(SkillTree.GEAR_MASTER).parent().equals("intellect_5"), "the old majors hang where they did");
		helper.assertTrue(SkillTree.LEGACY.size() == 25, "the guide book still draws the old twenty-five");
		helper.assertTrue(SkillTree.node("strength_14").parents().containsAll(Set.of("strength_4", "speed_4")), "the fourth nodes ring the chart");
		helper.succeed();
	}

	/** Every knack and capstone the perk classes know is a node on the chart, with a name and words in en_gb. */
	@GameTest(maxTicks = 20)
	public void everyKnackIsOnTheChart(final GameTestHelper helper) {
		Set<String> perks = new HashSet<>();
		for (Class<?> type : java.util.List.of(life.shizune.mistinn.skill.StrengthPerks.class, life.shizune.mistinn.skill.SpeedPerks.class,
			life.shizune.mistinn.skill.BodyPerks.class, life.shizune.mistinn.skill.MindPerks.class)) {
			for (java.lang.reflect.Field field : type.getFields()) {
				if (field.getType() == String.class && java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
					try {
						perks.add((String) field.get(null));
					} catch (IllegalAccessException e) {
						throw new IllegalStateException(e);
					}
				}
			}
		}
		Set<String> chart = new HashSet<>();
		SkillTree.NODES.stream().filter(node -> node.kind() == SkillTree.Kind.NOTABLE || node.capstone()).forEach(node -> chart.add(node.id()));
		helper.assertTrue(perks.equals(chart), "the perk classes and the chart name the same knacks: " + perks.size() + " against " + chart.size());
		com.google.gson.JsonObject lang;
		try (java.io.InputStream in = MistinnSkillChartTest.class.getResourceAsStream("/assets/mistinn/lang/en_gb.json")) {
			lang = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (java.io.IOException e) {
			throw new IllegalStateException(e);
		}
		for (String id : perks) {
			helper.assertTrue(lang.has("skill.mistinn." + id) && lang.has("skill.mistinn." + id + ".desc"), id + " has a name and words");
		}
		helper.succeed();
	}

	/** A road can be entered from its neighbour's ring, and nodes are bought at the new prices. */
	@GameTest(maxTicks = 20)
	public void ringsCrossBetweenRoads(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper);
		// the first skill and five strength pay salt as achievements: earned before counting
		SkillService.set(player, new Skills(Set.of(SkillTree.ROOT, "strength_1", "strength_2", "strength_3", "strength_4", "strength_5")));
		AchievementService.learned(player);
		SkillService.set(player, new Skills(Set.of(SkillTree.ROOT, "strength_1", "strength_2", "strength_3", "strength_4")));
		SaltService.set(player, 10_000);
		int price = SkillService.price(player, "strength_14");
		helper.assertTrue(price == SkillService.MINOR_PRICE + SkillService.MINOR_STEP * 4, "the fifth minor node costs 400: " + price);
		helper.assertTrue(SkillService.unlock(player, "strength_14") == SkillService.Result.UNLOCKED, "the blade road's fourth node is reached from the heavy road's");
		helper.assertTrue(SaltService.get(player) == 10_000 - price, "and charged once");
		helper.assertTrue(SkillService.unlock(player, "strength_13") == SkillService.Result.UNLOCKED, "and from it the node before, back along its own road");
		helper.assertTrue(SkillService.unlock(player, "strength_16") == SkillService.Result.LOCKED_PARENT, "but not one further on without the fifth");
		helper.assertTrue(SkillService.stat(player, Stat.STRENGTH) == 6, "every minor node is a strength point, whichever road");
		helper.succeed();
	}

	/** Forgetting gives half back, and only what nothing else hangs from. */
	@GameTest(maxTicks = 20)
	public void forgettingGivesHalfBack(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper);
		SkillService.set(player, new Skills(Set.of(SkillTree.ROOT, "strength_1", "strength_2", "strength_3")));
		SaltService.set(player, 0);
		helper.assertTrue(SkillService.forget(player, "strength_2") == SkillService.Result.HOLDS_OTHERS, "the middle of a road holds the rest");
		helper.assertTrue(SkillService.forget(player, SkillTree.ROOT) == SkillService.Result.CANNOT_FORGET, "the slide cannot be forgotten");
		helper.assertTrue(SkillService.forget(player, "speed_1") == SkillService.Result.CANNOT_FORGET, "nor what was never learned");
		int refund = SkillService.refund(SkillService.get(player), "strength_3");
		helper.assertTrue(refund == (SkillService.MINOR_PRICE + SkillService.MINOR_STEP * 2) / 2, "half of what the third node costs: " + refund);
		helper.assertTrue(SkillService.forget(player, "strength_3") == SkillService.Result.FORGOTTEN, "the end of a road can be forgotten");
		helper.assertTrue(SaltService.get(player) == refund && !SkillService.get(player).has("strength_3"), "and half its salt comes back");
		helper.assertTrue(SkillService.stat(player, Stat.STRENGTH) == 2, "its point with it");

		// a node reached two ways stays when one of them is forgotten
		Set<String> both = new HashSet<>(Set.of(SkillTree.ROOT, "strength_14"));
		for (int i = 1; i <= 4; i++) {
			both.add("strength_" + i);
			both.add("speed_" + i);
		}
		SkillService.set(player, new Skills(both));
		helper.assertTrue(SkillService.forget(player, "strength_4") == SkillService.Result.FORGOTTEN, "the blade node still hangs from the footwork road's fourth");
		helper.assertTrue(SkillService.forget(player, "speed_4") == SkillService.Result.HOLDS_OTHERS, "and that one now holds it alone");
		// a node taught some other way does not pin the rest
		SkillService.set(player, new Skills(Set.of(SkillTree.ROOT, "strength_1", SkillTree.BATTLE_HARDENED)));
		helper.assertTrue(SkillService.forget(player, "strength_1") == SkillService.Result.FORGOTTEN, "a team-taught major off another road holds nothing here");
		helper.succeed();
	}

	/** A capstone holds its whole road, and can itself be let go: then the road comes loose again. */
	@GameTest(maxTicks = 20)
	public void aCapstoneCanBeForgotten(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper);
		Set<String> road = new HashSet<>(Set.of(SkillTree.ROOT, SkillTree.THOUSAND_WEIGHT));
		SkillTree.road(SkillTree.Road.HEAVY).forEach(node -> road.add(node.id()));
		String capstone = SkillTree.Road.HEAVY.capstone();
		road.add(capstone);
		SkillService.set(player, new Skills(road));
		SaltService.set(player, 0);
		helper.assertTrue(SkillService.forget(player, "strength_10") == SkillService.Result.HOLDS_OTHERS, "the road's end is held by its capstone");
		helper.assertTrue(SkillService.forget(player, capstone) == SkillService.Result.FORGOTTEN, "which goes first");
		helper.assertTrue(SaltService.get(player) == SkillService.CAPSTONE_PRICE / 2, "for half its salt: " + SaltService.get(player));
		helper.assertTrue(SkillService.forget(player, "strength_10") == SkillService.Result.FORGOTTEN, "and the road comes loose");
		helper.assertTrue(SkillService.forget(player, SkillTree.THOUSAND_WEIGHT) == SkillService.Result.CANNOT_FORGET, "what the team was taught stays");
		helper.succeed();
	}
}
