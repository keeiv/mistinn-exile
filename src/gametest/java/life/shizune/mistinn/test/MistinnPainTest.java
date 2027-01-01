package life.shizune.mistinn.test;

import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.UsableBody;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.medical.PainkillerItem;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skill.SlideService;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * 止疼片: whatever hurts, broken, dead or struck in the head or chest, is not felt while they last, and every roll is paid for
 * with the body's health instead.
 */
public final class MistinnPainTest {
	private static final java.util.List<Holder<Attribute>> WEAKENED = java.util.List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH,
		Attributes.ATTACK_DAMAGE, Attributes.ATTACK_SPEED, Attributes.BLOCK_BREAK_SPEED);

	/** Life lent by a golden apple goes before the body's own, and is counted as taken; what it cannot take goes on to the body. */
	@GameTest
	public void lentLifeGoesFirst(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		// heard from as a real one is, or nothing hurts them for the first three seconds
		hunter.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		hunter.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
		Body whole = BodyService.get(hunter);
		float lent = hunter.getAbsorptionAmount();
		helper.assertTrue(lent == 8.0F, "two steps of it lend eight: " + lent);
		hunter.hurtServer(helper.getLevel(), hunter.damageSources().magic(), 3.0F);
		helper.assertTrue(BodyService.get(hunter).equals(whole), "a light blow does not reach the body");
		helper.assertTrue(hunter.getAbsorptionAmount() == lent - 3.0F, "it is taken off what was lent: " + hunter.getAbsorptionAmount());
		helper.assertTrue(hunter.getStats().getValue(Stats.CUSTOM.get(Stats.DAMAGE_ABSORBED)) == 30, "and counted");
		hunter.damageCooldownTime = 0;
		hunter.hurtServer(helper.getLevel(), hunter.damageSources().magic(), 9.0F);
		helper.assertTrue(hunter.getAbsorptionAmount() == 0.0F, "a heavy one takes the rest");
		helper.assertTrue(BodyService.get(hunter).total() < whole.total(), "and goes on to the body");
		helper.succeed();
	}

	/** Every limb broken: slow and weak without the pills, and exactly as strong as a whole hunter with them. */
	@GameTest
	public void brokenBonesAreNotFelt(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		double[] whole = values(hunter);
		breakAll(hunter);
		double[] hurt = values(hunter);
		TreatmentService.numb(hunter, PainkillerItem.NUMB_TICKS);
		double[] numb = values(hunter);
		for (int i = 0; i < whole.length; i++) {
			String name = WEAKENED.get(i).getRegisteredName();
			helper.assertTrue(hurt[i] < whole[i] - 1.0E-4, name + " is less with every limb broken: " + hurt[i] + " of " + whole[i]);
			helper.assertTrue(Math.abs(numb[i] - whole[i]) < 1.0E-4, name + " is whole again under painkillers: " + numb[i] + " of " + whole[i]);
		}
		// the bones are still broken, and a splint still has something to hold
		helper.assertTrue(WoundService.broken(hunter, BodyPart.LEFT_LEG), "the pills mend nothing");
		hunter.removeAttached(life.shizune.mistinn.registry.MistinnAttachments.PAINKILLER);
		BodyService.applyPenalties(hunter, BodyService.get(hunter));
		helper.assertTrue(values(hunter)[0] < whole[0] - 1.0E-4, "and it all comes back when they wear off");
		helper.succeed();
	}

	/** Both legs gone, whether broken or dead: a whole hunter's roll, as far and as safe, and paid for in health. */
	@GameTest(maxTicks = 60)
	public void numbLegsRollAsWholeOnes(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		float far = RollService.rollSpeed(hunter, UsableBody.of(hunter));
		int safe = RollService.dodgeTicks(hunter, UsableBody.of(hunter));
		breakAll(hunter);
		helper.assertTrue(RollService.kind(hunter) == RollService.Kind.DIVE, "two broken legs only dive");
		TreatmentService.numb(hunter, PainkillerItem.NUMB_TICKS);
		helper.assertTrue(RollService.kind(hunter) == RollService.Kind.ROLL, "numb, they roll");
		WoundService.clearAll(hunter);
		BodyService.set(hunter, Body.whole(BodyService.max(hunter)).with(BodyPart.LEFT_LEG, 0.0F).with(BodyPart.RIGHT_LEG, 0.0F));
		helper.assertTrue(RollService.kind(hunter) == RollService.Kind.ROLL, "and so do dead ones");
		helper.assertTrue(RollService.rollSpeed(hunter, UsableBody.of(hunter)) == far && RollService.dodgeTicks(hunter, UsableBody.of(hunter)) == safe,
			"as far and as safe as on whole legs");
		// broken ones pay as dead ones do
		BodyService.restoreAll(hunter);
		breakAll(hunter);
		TreatmentService.numb(hunter, PainkillerItem.NUMB_TICKS);
		// too hungry to mend meanwhile, or the body may win back some of the price before it is counted
		hunter.getFoodData().setFoodLevel(BodyService.REGEN_FOOD - 1);
		float before = BodyService.get(hunter).total();
		RollService.request(hunter, 0.0F);
		helper.runAfterDelay(RollService.ROLL_LANDING + 3, () -> {
			float paid = before - BodyService.get(hunter).total();
			helper.getLevel().getServer().getPlayerList().remove(hunter);
			helper.assertTrue(Math.abs(paid - TreatmentService.NUMB_STRAIN) < 1.0F, "a numb roll on broken legs costs the body its health: " + paid);
			helper.succeed();
		});
	}

	/** The head stops swimming and the chest breathes. */
	@GameTest
	public void headAndChestAreNotFelt(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		float breath = StaminaService.rate(hunter);
		BodyService.set(hunter, Body.whole(BodyService.max(hunter)).with(BodyPart.HEAD, 0.0F).with(BodyPart.TORSO, 0.0F));
		helper.assertTrue(UsableBody.of(hunter).destroyed(BodyPart.HEAD) && StaminaService.rate(hunter) < breath, "a dead head and chest are felt");
		TreatmentService.numb(hunter, PainkillerItem.NUMB_TICKS);
		helper.assertFalse(UsableBody.of(hunter).destroyed(BodyPart.HEAD), "numb, the view does not darken");
		helper.assertTrue(StaminaService.rate(hunter) == breath, "and the breath comes back as it did: " + StaminaService.rate(hunter));
		helper.succeed();
	}

	/** Two dead arms cannot swing hard or hold a line; numb, they do both, and two numb legs slide. */
	@GameTest
	public void numbArmsStillWork(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		ItemStack blade = new ItemStack(MistinnItems.ANCHOR_BLADE);
		hunter.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, blade);
		BodyService.set(hunter, Body.whole(BodyService.max(hunter)).with(BodyPart.LEFT_ARM, 0.0F).with(BodyPart.RIGHT_ARM, 0.0F));
		helper.assertTrue(!HeavyService.canLetGo(hunter, blade) && SkytowService.hands(hunter) == 0, "two dead arms do neither");
		TreatmentService.numb(hunter, PainkillerItem.NUMB_TICKS);
		helper.assertTrue(HeavyService.canLetGo(hunter, blade) && SkytowService.hands(hunter) == 2, "numb, they do both");
		helper.succeed();
	}

	/** What was cut off is not pain: a missing leg takes the roll whatever the hunter has swallowed. */
	@GameTest
	public void whatIsGoneStaysGone(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.setAttached(life.shizune.mistinn.body.LostLimbs.LOST, 1 << BodyPart.LEFT_LEG.ordinal());
		BodyService.set(hunter, Body.whole(BodyService.max(hunter)));
		TreatmentService.numb(hunter, PainkillerItem.NUMB_TICKS);
		helper.assertTrue(RollService.kind(hunter) == RollService.Kind.DIVE && UsableBody.of(hunter).destroyed(BodyPart.LEFT_LEG), "there is no leg to roll on");
		helper.assertFalse(SlideService.able(hunter), "nor to slide on");
		helper.succeed();
	}

	/** A teammate with a broken arm and nothing dead is one the pills help. */
	@GameTest
	public void pillsHelpABrokenArm(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		PainkillerItem pills = (PainkillerItem) MistinnItems.PAINKILLERS;
		helper.assertFalse(pills.helps(hunter, new ItemStack(pills)), "nothing hurts yet");
		WoundService.inflict(hunter, BodyPart.LEFT_ARM, true, false);
		helper.assertTrue(pills.helps(hunter, new ItemStack(pills)), "a broken arm does");
		helper.succeed();
	}

	private static void breakAll(final ServerPlayer hunter) {
		for (BodyPart part : BodyPart.values()) {
			if (part.isArm() || part.isLeg()) {
				WoundService.inflict(hunter, part, true, false);
			}
		}
	}

	private static double[] values(final ServerPlayer hunter) {
		return WEAKENED.stream().mapToDouble(hunter::getAttributeValue).toArray();
	}
}
