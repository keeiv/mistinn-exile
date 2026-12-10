package life.shizune.mistinn.test;

import java.util.LinkedHashSet;
import java.util.Set;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.skill.SpeedPerks;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

/**
 * The speed roads' knacks and capstones on a dedicated server: what each changes, and that a hunter without it is as
 * before.
 */
public final class MistinnSpeedPerksTest {
	private static Skills with(final String... ids) {
		Set<String> all = new LinkedHashSet<>(Set.of(SkillTree.ROOT));
		all.addAll(Set.of(ids));
		return new Skills(all);
	}

	private static boolean near(final double a, final double b) {
		return Math.abs(a - b) < 1.0E-4;
	}

	/** 輕身, 見切, 滑壘, 後手 and 流影. */
	@GameTest(maxTicks = 20)
	public void footworkRoad(final GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		SkillService.set(player, with());
		helper.assertTrue(RollService.cost(player, RollService.Kind.ROLL) == StaminaService.ROLL && SpeedPerks.dodgeTicks(player) == 0
			&& SpeedPerks.slideReach(player) == 1.0F, "without the road nothing changes");
		SpeedPerks.slipped(player);
		helper.assertTrue(SpeedPerks.counter(player) == 0.0F, "and a slipped blow readies nothing");

		SkillService.set(player, with(SpeedPerks.LIGHT, SpeedPerks.READ, SpeedPerks.SLIDE, SpeedPerks.COUNTER, SpeedPerks.FLOWING));
		helper.assertTrue(near(RollService.cost(player, RollService.Kind.ROLL), StaminaService.ROLL * 0.8F), "輕身: a roll costs a fifth less");
		helper.assertTrue(SpeedPerks.dodgeTicks(player) == 1, "見切: a tick more of dodge");
		helper.assertTrue(SpeedPerks.slideReach(player) == 1.3F, "滑壘: a slide carries 30% further");
		StaminaService.spend(player, 60.0F);
		float before = StaminaService.get(player);
		SpeedPerks.slipped(player);
		SpeedPerks.slipped(player);
		helper.assertTrue(near(StaminaService.get(player) - before, StaminaService.ROLL * 0.8F), "流影: a slipped blow hands the roll back, once a roll: "
			+ (StaminaService.get(player) - before));
		helper.assertTrue(SpeedPerks.counter(player) == SpeedPerks.COUNTER_BONUS && SpeedPerks.counter(player) == 0.0F, "後手: the next blow goes deeper, and only that one");
		helper.succeed();
	}

	/** 長跑, 喘息, 躡足, 霧裡人 and 無聲. */
	@GameTest(maxTicks = 20)
	public void strideRoad(final GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		SkillService.set(player, with());
		helper.assertTrue(SpeedPerks.sprintCost(player, 1.0F) == 1.0F && SpeedPerks.breath(player, 1.0F) == 1.0F && SpeedPerks.breathDelay(player, 20) == 20
			&& SpeedPerks.noise(player, NoiseService.Noise.SPRINT) == 1.0 && SpeedPerks.sight(player) == 1.0, "without the road nothing changes");

		SkillService.set(player, with(SpeedPerks.LONG_RUN, SpeedPerks.BREATH, SpeedPerks.SOFT, SpeedPerks.MIST));
		helper.assertTrue(SpeedPerks.sprintCost(player, 1.0F) == 0.75F, "長跑: running tires a quarter less");
		helper.assertTrue(near(SpeedPerks.breath(player, 1.0F), 1.2F) && SpeedPerks.breathDelay(player, 20) == 15, "喘息: breath comes back a fifth faster, a quarter sooner");
		helper.assertTrue(near(SpeedPerks.noise(player, NoiseService.Noise.SPRINT), 0.7) && SpeedPerks.noise(player, NoiseService.Noise.SWING) == 1.0
			&& SpeedPerks.noise(player, NoiseService.Noise.TREATMENT) == 1.0, "躡足: running, rolling and sliding feet carry 30% less, nothing else");
		helper.assertTrue(near(SpeedPerks.sight(player), 0.8), "霧裡人: creatures see the hunter from a fifth less far");

		SkillService.set(player, with(SpeedPerks.SILENT));
		helper.assertTrue(SpeedPerks.noise(player, NoiseService.Noise.SWING) == 1.0, "無聲 asks the hunter to keep low");
		player.setShiftKeyDown(true);
		helper.assertTrue(SpeedPerks.noise(player, NoiseService.Noise.SWING) == 0.0 && SpeedPerks.noise(player, NoiseService.Noise.TREATMENT) == 1.0,
			"無聲: crouched, the hunter's own noises carry nowhere, though a kit torn open still does");
		helper.succeed();
	}
}
