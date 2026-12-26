package life.shizune.mistinn.test;

import java.util.LinkedHashSet;
import java.util.Set;
import life.shizune.mistinn.medical.RepairKitItem;
import life.shizune.mistinn.medical.RepairRules;
import life.shizune.mistinn.medical.Treatment;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.skill.MindPerks;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.team.RescueService;
import life.shizune.mistinn.tier.Tier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The intellect roads' knacks and capstones on a dedicated server: what each changes, and that a hunter without it
 * is as before.
 */
public final class MistinnMindPerksTest {
	private static Skills with(final String... ids) {
		Set<String> all = new LinkedHashSet<>(Set.of(SkillTree.ROOT));
		all.addAll(Set.of(ids));
		return new Skills(all);
	}

	/** 熟手, 藥理, 穩手, 急救 and 戰地醫師. */
	@GameTest(maxTicks = 20)
	public void medicRoad(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper);
		SkillService.set(player, with());
		int plain = SkillService.treatmentTicks(player, 100);
		helper.assertTrue(MindPerks.lasting(player, 100) == 100 && !MindPerks.steady(player, 0) && !MindPerks.keepsTreating(player)
			&& MindPerks.rescue(player, 3L) == 1 && !MindPerks.quickHands(player), "without the road nothing changes");
		helper.assertTrue(new DownService.Down(1200, 0L, 0L, player.getId(), 0, false, false).secondsToUp() == 10.0F,
			"and the rescue bar counts down the plain ten seconds");

		SkillService.set(player, with(MindPerks.QUICK, MindPerks.DOSE, MindPerks.STEADY, MindPerks.AID));
		helper.assertTrue(SkillService.treatmentTicks(player, 100) == Math.round(plain * MindPerks.QUICK_TIME), "熟手: treatments go 15% quicker");
		helper.assertTrue(MindPerks.lasting(player, 100) == 130, "藥理: painkillers and the injector last 30% longer");
		helper.assertTrue(MindPerks.steady(player, 0) && !MindPerks.steady(player, 1), "穩手: the first hit lets the treatment go on, the second does not");
		helper.assertTrue(!MindPerks.keepsTreating(player), "穩手 is not the capstone: a roll still breaks it off");
		int steps = 0;
		for (long tick = 0; tick < 60; tick++) {
			steps += MindPerks.rescue(player, tick);
		}
		helper.assertTrue(steps == 80, "急救: a mate is got up a quarter sooner (" + steps + " steps in 60 ticks)");
		// the bar counts down at the hands' own pace: what it shows at the start is how long the rescue really takes
		int ticks = 0;
		for (int done = 0; done < RescueService.RESCUE_TICKS; ticks++) {
			done += MindPerks.rescue(player, ticks);
		}
		float shown = new DownService.Down(1200, 0L, 0L, player.getId(), 0, false, MindPerks.quickHands(player)).secondsToUp();
		helper.assertTrue(Math.abs(shown - ticks / 20.0F) < 0.1F, "急救: the rescue bar shows the time it really takes: " + shown + " s shown, " + ticks / 20.0F + " s taken");

		SkillService.set(player, with(MindPerks.FIELD));
		helper.assertTrue(MindPerks.steady(player, 5) && MindPerks.keepsTreating(player), "戰地醫師: no hit, roll or slide breaks a treatment off");
		MindPerks.treated(player, player, Treatment.ARMOR_REPAIR);
		helper.assertTrue(!player.hasEffect(MobEffects.REGENERATION), "a repair is not a treatment");
		MindPerks.treated(player, player, Treatment.PILLS);
		helper.assertTrue(player.hasEffect(MobEffects.REGENERATION), "戰地醫師: a treatment done leaves a moment's mending");
		helper.succeed();
	}

	/** 穩手 and 戰地醫師 through a real treatment: which hits and rolls break it off. */
	@GameTest(maxTicks = 20)
	public void steadyHandsKeepTreating(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper);
		ItemStack pills = new ItemStack(life.shizune.mistinn.registry.MistinnItems.PAINKILLERS, 4);
		player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pills);
		life.shizune.mistinn.medical.TreatmentItem item = (life.shizune.mistinn.medical.TreatmentItem) pills.getItem();

		SkillService.set(player, with(MindPerks.STEADY));
		TreatmentService.start(player, net.minecraft.world.InteractionHand.MAIN_HAND, pills, item);
		TreatmentService.hurt(player, 5.0F);
		helper.assertTrue(TreatmentService.active(player), "穩手: the first heavy hit lets the treatment go on");
		TreatmentService.hurt(player, 5.0F);
		helper.assertTrue(!TreatmentService.active(player), "and the second breaks it off");
		TreatmentService.start(player, net.minecraft.world.InteractionHand.MAIN_HAND, pills, item);
		TreatmentService.moved(player);
		helper.assertTrue(!TreatmentService.active(player), "a roll still breaks it off");

		SkillService.set(player, with(MindPerks.FIELD));
		TreatmentService.start(player, net.minecraft.world.InteractionHand.MAIN_HAND, pills, item);
		TreatmentService.moved(player);
		TreatmentService.hurt(player, 5.0F);
		TreatmentService.hurt(player, 5.0F);
		helper.assertTrue(TreatmentService.active(player), "戰地醫師: rolls and hits leave the treatment running");
		TreatmentService.interrupt(player);
		helper.succeed();
	}

	/** 巧手, 遠投, 省料, 搜刮 and 百工. */
	@GameTest(maxTicks = 20)
	public void craftRoad(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper);
		SkillService.set(player, with());
		helper.assertTrue(MindPerks.mends(player, 100) == 100 && MindPerks.throwSpeed(player, 1.0F) == 1.0F && !MindPerks.spares(player)
			&& MindPerks.search(player, 3L) == 1 && !MindPerks.keepsMax(player), "without the road nothing changes");
		ItemStack plainPiece = new ItemStack(Items.IRON_CHESTPLATE);
		plainPiece.setDamageValue(plainPiece.getMaxDamage() - 1);
		RepairKitItem.apply(Tier.II, plainPiece, player);

		SkillService.set(player, with(MindPerks.HANDY, MindPerks.THROW, MindPerks.SPARE, MindPerks.SCAVENGE));
		ItemStack handyPiece = new ItemStack(Items.IRON_CHESTPLATE);
		handyPiece.setDamageValue(handyPiece.getMaxDamage() - 1);
		RepairKitItem.apply(Tier.II, handyPiece, player);
		helper.assertTrue(handyPiece.getDamageValue() < plainPiece.getDamageValue(), "巧手: a repair kit mends 30% more ("
			+ handyPiece.getDamageValue() + " against " + plainPiece.getDamageValue() + ")");
		helper.assertTrue(Math.abs(MindPerks.throwSpeed(player, 1.0F) - 1.2F) < 1.0E-4, "遠投: throws leave the hand a fifth faster");
		int spared = 0;
		for (int i = 0; i < 2000; i++) {
			spared += MindPerks.spares(player) ? 1 : 0;
		}
		helper.assertTrue(spared > 300 && spared < 500, "省料: about one throw in five costs nothing (" + spared + " of 2000)");
		int steps = 0;
		for (long tick = 0; tick < 60; tick++) {
			steps += MindPerks.search(player, tick);
		}
		helper.assertTrue(steps == 80, "搜刮: a cache is searched a quarter sooner");

		SkillService.set(player, with(MindPerks.MASTER));
		helper.assertTrue(RepairRules.plan(Tier.I, Tier.VI, 940, 940, false).newMax() < 940 && RepairRules.plan(Tier.I, Tier.VI, 940, 940, true).newMax() == 940
			&& MindPerks.keepsMax(player), "百工: a repair never wears a piece down, even with a kit below it");
		helper.succeed();
	}
}
