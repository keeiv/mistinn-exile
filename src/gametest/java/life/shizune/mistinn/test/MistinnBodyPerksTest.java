package life.shizune.mistinn.test;

import java.util.LinkedHashSet;
import java.util.Set;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.skill.BodyPerks;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;

/**
 * The constitution roads' knacks and capstones on a dedicated server: what each changes, and that a hunter without it
 * is as before.
 */
public final class MistinnBodyPerksTest {
	private static Skills with(final String... ids) {
		Set<String> all = new LinkedHashSet<>(Set.of(SkillTree.ROOT));
		all.addAll(Set.of(ids));
		return new Skills(all);
	}

	private static boolean near(final double a, final double b) {
		return Math.abs(a - b) < 1.0E-4;
	}

	/** 硬骨, 忍痛, 厚皮, 護心 and 鐵骨. */
	@GameTest(maxTicks = 20)
	public void boneRoad(final GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		DamageSource fall = player.damageSources().fall();
		DamageSource blow = player.damageSources().generic();
		SkillService.set(player, with());
		helper.assertTrue(BodyPerks.breakChance(player, 0.4F, true) == 0.4F && BodyPerks.brokenLeg(player) == 1.0
			&& BodyPerks.taken(player, fall, null) == 1.0F && BodyPerks.taken(player, blow, BodyPart.HEAD) == 1.0F, "without the road nothing changes");

		SkillService.set(player, with(BodyPerks.HARD, BodyPerks.GRIT, BodyPerks.THICK, BodyPerks.HEART));
		helper.assertTrue(near(BodyPerks.breakChance(player, 0.4F, true), 0.3), "硬骨: a bone breaks a quarter less often");
		helper.assertTrue(BodyPerks.brokenLeg(player) == 0.5, "忍痛: a broken leg limps half as much");
		helper.assertTrue(near(BodyPerks.taken(player, fall, null), 0.85), "厚皮: a fall hurts 15% less");
		helper.assertTrue(near(BodyPerks.taken(player, blow, BodyPart.HEAD), 0.9) && near(BodyPerks.taken(player, blow, BodyPart.TORSO), 0.9)
			&& BodyPerks.taken(player, blow, BodyPart.LEFT_ARM) == 1.0F, "護心: blows to the head and chest hurt a tenth less, not the arms");

		SkillService.set(player, with(BodyPerks.IRON));
		helper.assertTrue(BodyPerks.breakChance(player, 0.4F, true) == 0.0F && BodyPerks.breakChance(player, 0.4F, false) == 0.4F,
			"鐵骨: a blow never breaks a bone, a fall or a blast still can");
		helper.succeed();
	}

	/** 止血, 耐飢, 回氣, 熱血 and 不屈. */
	@GameTest(maxTicks = 20)
	public void bloodRoad(final GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		Body dying = Body.FULL.with(BodyPart.LEFT_ARM, 0.0F).with(BodyPart.RIGHT_ARM, 0.0F).with(BodyPart.LEFT_LEG, 0.0F);
		SkillService.set(player, with());
		helper.assertTrue(BodyPerks.bleed(player, 1.0F) == 1.0F && BodyPerks.hunger(player, 1.0F) == 1.0F && BodyPerks.mending(player) == 1.0F
			&& BodyPerks.fury(player) == 0.0F && BodyPerks.unyielding(player, dying) == dying, "without the road nothing changes");

		SkillService.set(player, with(BodyPerks.CLOT, BodyPerks.FAST, BodyPerks.MEND, BodyPerks.FURY, BodyPerks.UNYIELDING));
		helper.assertTrue(near(BodyPerks.bleed(player, 1.0F), 0.7), "止血: wounds bleed 30% slower");
		helper.assertTrue(near(BodyPerks.hunger(player, 1.0F), 0.8), "耐飢: hunger comes a fifth slower");
		helper.assertTrue(BodyPerks.mending(player) == 2.0F, "回氣: out of a fight, the body mends twice as fast");
		BodyPerks.taken(player, player.damageSources().generic(), BodyPart.TORSO);
		helper.assertTrue(BodyPerks.mending(player) == 1.0F, "and not just after a hit");

		helper.assertTrue(BodyPerks.fury(player) == 0.0F, "熱血 waits for a body nearly spent");
		BodyService.set(player, Body.whole(10.0F));
		helper.assertTrue(BodyPerks.fury(player) == BodyPerks.FURY_BONUS, "熱血: with the body nearly spent, blows go 15% deeper");

		Body held = BodyPerks.unyielding(player, dying);
		helper.assertTrue(!held.lethal() && held.get(BodyPart.LEFT_ARM) == 1.0F && held.get(BodyPart.LEFT_LEG) == 0.0F && player.hasEffect(MobEffects.RESISTANCE),
			"不屈: the blow that would kill leaves the hunter on the last of their strength, with a moment's resistance");
		helper.assertTrue(BodyPerks.unyielding(player, dying).lethal() && BodyPerks.unyieldingIn(player) > 0, "and only once in ten minutes");
		helper.succeed();
	}

	/** 不屈 through the body itself: the hunter lives, and the resistance it leaves takes the edge off the next blows. */
	@GameTest(maxTicks = 20)
	public void unyieldingHoldsTheBody(final GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		ServerPlayer plain = helper.makeMockServerPlayerInLevel();
		SkillService.set(player, with(BodyPerks.UNYIELDING));
		BodyService.set(player, Body.FULL.with(BodyPart.LEFT_ARM, 0.0F).with(BodyPart.RIGHT_ARM, 0.0F).with(BodyPart.LEFT_LEG, 0.0F));
		helper.assertTrue(player.isAlive() && !BodyService.get(player).lethal(), "不屈: the hunter is alive on the last of their strength");
		// the same step the body's own hurt takes after armour
		float lost = ((life.shizune.mistinn.mixin.LivingEntityInvoker) player).mistinn$getDamageAfterMagicAbsorb(player.damageSources().generic(), 4.0F);
		float plainLost = ((life.shizune.mistinn.mixin.LivingEntityInvoker) plain).mistinn$getDamageAfterMagicAbsorb(plain.damageSources().generic(), 4.0F);
		helper.assertTrue(lost < plainLost * 0.5F, "the resistance after it softens a blow: " + lost + " against " + plainLost);
		helper.succeed();
	}
}
