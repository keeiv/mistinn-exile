package life.shizune.mistinn.test;

import life.shizune.mistinn.body.Ailments;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;

/**
 * What is no blow: poison stops short of killing, the want of air takes one part after another, and no roll is
 * clear of either.
 */
public final class MistinnAilmentsTest {
	/** Ticks a hunter just come into the world goes unhurt. */
	private static final int UNHURT = 65;

	@GameTest(maxTicks = 100)
	public void poisonNeverKills(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		helper.runAfterDelay(UNHURT, () -> {
			BodyService.set(hunter, Body.FULL.with(BodyPart.LEFT_LEG, 0.0F).with(BodyPart.RIGHT_LEG, 0.0F).with(BodyPart.TORSO, 40.0F));
			for (int i = 0; i < 60; i++) {
				hunter.damageCooldownTime = 0;
					MobEffects.POISON.value().applyEffectTick(helper.getLevel(), hunter, 0);
			}
			Body body = BodyService.get(hunter);
			helper.assertTrue(hunter.isAlive() && !body.lethal(), "poison leaves the last part: " + body);
			helper.assertTrue(body.get(BodyPart.TORSO) < 12.0F, "but wears it down that far: " + body);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void noAirTakesOnePartAfterAnother(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		helper.runAfterDelay(UNHURT, () -> {
			BodyService.restoreAll(hunter);
			DamageSource drown = helper.getLevel().damageSources().drown();
			int blows = 0;
			while (hunter.isAlive() && !DownService.isDown(hunter) && blows < 100) {
				hunter.damageCooldownTime = 0;
					hunter.hurtServer(helper.getLevel(), drown, 2.0F);
				blows++;
				if (blows == 5) {
					Body body = BodyService.get(hunter);
					helper.assertTrue(body.get(BodyPart.TORSO) < 40.0F && body.get(BodyPart.HEAD) == BodyPart.MAX, "the chest goes first: " + body);
				}
			}
			// one a second, as the game drowns: some twice its own ten seconds, not a minute and more
			helper.assertTrue(blows >= 18 && blows <= 24, "drowning takes some twenty seconds: " + blows);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void noRollIsClearOfThem(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		helper.runAfterDelay(UNHURT, () -> {
			hunter.setAttached(MistinnAttachments.STAMINA, StaminaService.max(hunter));
			RollService.request(hunter, 0.0F);
			helper.assertTrue(RollService.dodging(hunter), "in the middle of a roll");
			helper.assertTrue(!hunter.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1.0F), "a blow passes");
			for (DamageSource harm : new DamageSource[] {helper.getLevel().damageSources().magic(), helper.getLevel().damageSources().onFire(),
				helper.getLevel().damageSources().starve(), helper.getLevel().damageSources().drown()}) {
				hunter.damageCooldownTime = 0;
				helper.assertTrue(Ailments.within(harm) || Ailments.airless(harm), "no blow: " + harm);
				helper.assertTrue(hunter.hurtServer(helper.getLevel(), harm, 1.0F), "a roll is not clear of " + harm);
			}
			helper.succeed();
		});
	}
}
