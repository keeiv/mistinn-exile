package life.shizune.mistinn.test;

import java.util.function.Consumer;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.hunt.Grindmaw;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.Stat;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.trial.Boon;
import life.shizune.mistinn.trial.BoonBlows;
import life.shizune.mistinn.trial.BoonGuards;
import life.shizune.mistinn.trial.BoonSteps;
import life.shizune.mistinn.trial.Boons;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** What each skill learnt from the hardest challenges does, and that it does nothing for whoever has not learnt it. */
public final class MistinnBoonsTest {
	/** A mock hunter cannot be hurt for its first ticks. */
	private static final int SETTLED = 70;

	// ── Blows ─────────────────────────────────────────────────────

	@GameTest(maxTicks = 40)
	public void whatABlowGains(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		Grindmaw beast = beast(helper);
		LivingEntity husk = still(helper, EntityTypes.HUSK);
		float none = BoonBlows.bonus(hunter, beast);
		Boons.only(hunter, Boon.OLD_HAND);
		float great = BoonBlows.bonus(hunter, beast);
		float small = BoonBlows.bonus(hunter, husk);
		Boons.only(hunter, Boon.OPENING_MINUTE);
		float opening = BoonBlows.bonus(hunter, husk);
		Boons.only(hunter, Boon.FOG_SENSE);
		float standing = BoonBlows.bonus(hunter, husk);
		hunter.setShiftKeyDown(true);
		float crouched = BoonBlows.bonus(hunter, husk);
		husk.setHealth(husk.getMaxHealth() - 1.0F);
		float woken = BoonBlows.bonus(hunter, husk);
		hunter.setShiftKeyDown(false);
		Boons.only(hunter, Boon.CHANGING_HANDS);
		helper.runAfterDelay(3, () -> {
			float before = BoonBlows.bonus(hunter, husk);
			hunter.getInventory().setItem(0, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.THRUST).get(WeaponMaterial.IRON)));
			helper.runAfterDelay(3, () -> {
				float changed = BoonBlows.bonus(hunter, husk);
				float same = BoonBlows.bonus(hunter, beast);
				helper.runAfterDelay(2, () -> {
					float next = BoonBlows.bonus(hunter, husk);
					beast.discard();
					leave(helper, hunter);
					helper.assertTrue(none == 0.0F && great == BoonBlows.OLD_HAND && small == 0.0F, "great foes only: " + none + ", " + great + ", " + small);
					helper.assertTrue(opening == BoonBlows.OPENING_MINUTE, "the first minute: " + opening);
					helper.assertTrue(standing == 0.0F && crouched == BoonBlows.FIRST_CUT && woken == 0.0F, "the first cut from a crouch: " + standing + ", " + crouched + ", " + woken);
					helper.assertTrue(before == 0.0F && changed == BoonBlows.CHANGING_HANDS && same == changed && next == 0.0F,
						"one swing after changing weapons, whoever it reaches: " + before + ", " + changed + ", " + same + ", " + next);
					helper.succeed();
				});
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void whatABlowDoes(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		LivingEntity husk = still(helper, EntityTypes.HUSK);
		husk.setHealth(4.0F);
		blow(husk, hunter, 2.0F);
		boolean plain = husk.isAlive();
		Boons.only(hunter, Boon.SWEEP);
		LivingEntity other = still(helper, EntityTypes.HUSK);
		other.setHealth(12.0F);
		blow(other, hunter, 2.0F);
		boolean high = other.isAlive();
		blow(other, hunter, 8.0F);
		boolean low = other.isAlive();
		Boons.only(hunter, Boon.FEED);
		BodyService.set(hunter, BodyService.damage(BodyService.get(hunter), BodyPart.LEFT_LEG, 30.0F));
		float hurt = BodyService.get(hunter).get(BodyPart.LEFT_LEG);
		blow(still(helper, EntityTypes.HUSK), hunter, 2.0F);
		float fed = BodyService.get(hunter).get(BodyPart.LEFT_LEG) - hurt;
		Boons.only(hunter, Boon.AFTER_GLOW);
		StaminaService.spend(hunter, 60.0F);
		float leg = BodyService.get(hunter).get(BodyPart.LEFT_LEG);
		Grindmaw beast = beast(helper);
		blow(beast, hunter, 2.0F);
		beast.setHealth(1.0F);
		blow(beast, hunter, 5000.0F);
		float breath = StaminaService.get(hunter);
		float glow = BodyService.get(hunter).get(BodyPart.LEFT_LEG) - leg;
		Boons.only(hunter);
		LivingEntity first = still(helper, EntityTypes.HUSK);
		int salt = SaltService.get(hunter);
		blow(first, hunter, 5000.0F);
		int usual = SaltService.get(hunter) - salt;
		Boons.only(hunter, Boon.SALT_WIND);
		blow(still(helper, EntityTypes.HUSK), hunter, 5000.0F);
		int more = SaltService.get(hunter) - salt - usual;
		beast.discard();
		leave(helper, hunter);
		helper.assertTrue(plain && high && !low, "only one nearly down, and only for whoever tidies up: " + plain + ", " + high + ", " + low);
		helper.assertTrue(Math.abs(fed - BoonBlows.FEED) < 0.01F, "a blow mends the worst part: " + fed);
		helper.assertTrue(breath == StaminaService.max(hunter) && glow > 5.0F, "a great foe down gives breath and body back: " + breath + ", " + glow);
		helper.assertTrue(usual > 0 && more == Math.round(usual * 1.3F), "and three tenths more salt: " + usual + ", " + more);
		helper.succeed();
	}

	/** The shadow answers a blow turned aside, once, and leaves the foe as open to the hunter's own next blow as it was. */
	@GameTest(maxTicks = 60)
	public void theShadowAnswers(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		LivingEntity husk = still(helper, EntityTypes.HUSK);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
		husk.setHealth(200.0F);
		hunter.snapTo(husk.getX(), husk.getY(), husk.getZ() - 1.5, 0.0F, 0.0F);
		// what is in the hand counts only once the hunter has had a tick of their own
		hunter.doTick();
		float own = (float) hunter.getAttributeValue(Attributes.ATTACK_DAMAGE);
		helper.runAfterDelay(2, () -> {
			life.shizune.mistinn.trial.TrialFeet.guarded(hunter, husk, true);
			helper.runAfterDelay(10, () -> {
				float unlearnt = husk.getHealth();
				Boons.only(hunter, Boon.ECHO, Boon.SLOW_WATER);
				life.shizune.mistinn.trial.TrialFeet.guarded(hunter, husk, true);
				boolean slowed = husk.hasEffect(MobEffects.SLOWNESS);
				helper.runAfterDelay(20, () -> {
					float struck = unlearnt - husk.getHealth();
					int open = husk.damageCooldownTime;
					leave(helper, hunter);
					helper.assertTrue(unlearnt == 200.0F, "no shadow for whoever has not learnt it: " + unlearnt);
					helper.assertTrue(own > 3.0F && struck > own * 0.4F && struck <= own * BoonBlows.ECHO_SHARE, "one blow, a little less than the hunter's: " + struck + " of " + own);
					helper.assertTrue(open == 0, "and nothing taken from the hunter's next: " + open);
					helper.assertTrue(slowed, "whoever stands near is slowed");
					helper.succeed();
				});
			});
		});
	}

	@GameTest(maxTicks = 40)
	public void aBluntWeaponAndTheChart(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		ItemStack sword = hunter.getMainHandItem();
		sword.set(MistinnComponents.EDGE_LOST, Edge.most(sword));
		int usual = Edge.percent(hunter, sword);
		int strength = SkillService.stat(hunter, Stat.STRENGTH);
		double reach = hunter.getAttributeValue(Attributes.STEP_HEIGHT);
		double weight = BoonSteps.weight(hunter, 0.1);
		Boons.only(hunter, Boon.DULL_TEETH, Boon.PAST_THE_EDGE, Boon.KNOW_THE_ROAD, Boon.LIGHT_PACK);
		int learnt = Edge.percent(hunter, sword);
		int past = SkillService.stat(hunter, Stat.STRENGTH);
		double step = hunter.getAttributeValue(Attributes.STEP_HEIGHT);
		double light = BoonSteps.weight(hunter, 0.1);
		Boons.only(hunter);
		double back = hunter.getAttributeValue(Attributes.STEP_HEIGHT);
		leave(helper, hunter);
		helper.assertTrue(usual == 40 && learnt == 75, "a blunt sword does " + usual + ", and " + learnt + " in a hand that knows it");
		helper.assertTrue(past == strength + 2, "two points past the chart: " + strength + ", " + past);
		helper.assertTrue(reach < 1.0 && step >= 1.0 && back == reach, "a whole block is a step, whilst it is in use: " + reach + ", " + step + ", " + back);
		helper.assertTrue(weight == 0.1 && Math.abs(light - 0.06) < 1.0E-6, "a pack weighs six tenths: " + weight + ", " + light);
		helper.succeed();
	}

	// ── Harm ──────────────────────────────────────────────────────

	@GameTest(maxTicks = 40)
	public void whatHarmLoses(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		Grindmaw beast = beast(helper);
		LivingEntity husk = still(helper, EntityTypes.HUSK);
		hunter.snapTo(beast.getX(), beast.getY(), beast.getZ() - beast.getBbWidth() / 2.0 - 1.5, 0.0F, 0.0F);
		DamageSource bite = beast.damageSources().mobAttack(beast);
		DamageSource hit = husk.damageSources().mobAttack((Mob) husk);
		DamageSource fire = hunter.damageSources().onFire();
		float plain = BoonGuards.taken(hunter, bite, EquipmentSlot.CHEST) * BoonGuards.taken(hunter, fire, EquipmentSlot.CHEST);
		Boons.only(hunter, Boon.BARE);
		float bare = BoonGuards.taken(hunter, hit, EquipmentSlot.CHEST);
		float burning = BoonGuards.taken(hunter, fire, EquipmentSlot.CHEST);
		hunter.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
		float dressed = BoonGuards.taken(hunter, hit, EquipmentSlot.CHEST);
		float half = BoonGuards.taken(hunter, hit, EquipmentSlot.CHEST, EquipmentSlot.LEGS);
		Boons.only(hunter, Boon.INSIDE);
		float close = BoonGuards.taken(hunter, bite, EquipmentSlot.CHEST);
		Boons.only(hunter, Boon.MEASURED);
		float measured = BoonGuards.taken(hunter, bite, EquipmentSlot.CHEST);
		float ordinary = BoonGuards.taken(hunter, hit, EquipmentSlot.CHEST);
		Boons.only(hunter, Boon.COOL_HEAD);
		float cool = BoonGuards.taken(hunter, fire, EquipmentSlot.CHEST);
		Boons.only(hunter, Boon.THICK_BLOOD);
		float thick = BoonGuards.taken(hunter, hunter.damageSources().wither(), EquipmentSlot.CHEST);
		beast.discard();
		leave(helper, hunter);
		helper.assertTrue(plain == 1.0F, "nothing learnt, nothing lost: " + plain);
		helper.assertTrue(bare == BoonGuards.BARE && burning == 1.0F && dressed == 1.0F && Math.abs(half - 0.8F) < 0.001F,
			"where nothing is worn, and only what strikes: " + bare + ", " + burning + ", " + dressed + ", " + half);
		helper.assertTrue(close == BoonGuards.INSIDE && measured == BoonGuards.MEASURED && ordinary == 1.0F, "close, and from great beasts: " + close + ", " + measured + ", " + ordinary);
		helper.assertTrue(cool == BoonGuards.COOL && thick == BoonGuards.THICK, "fire, and what withers: " + cool + ", " + thick);
		helper.succeed();
	}

	@GameTest(maxTicks = 160)
	public void theFirstAndTheLast(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		LivingEntity husk = still(helper, EntityTypes.HUSK);
		DamageSource hit = husk.damageSources().mobAttack((Mob) husk);
		helper.runAfterDelay(SETTLED, () -> {
			Boons.only(hunter, Boon.FIRST_NOTHING);
			float whole = total(hunter);
			hurt(hunter, hit, 4.0F);
			float first = whole - total(hunter);
			hurt(hunter, hit, 4.0F);
			float second = whole - total(hunter);
			Boons.only(hunter, Boon.ANSWERED);
			WoundService.inflict(hunter, BodyPart.TORSO, false, true);
			hurt(hunter, hit, 500.0F);
			boolean answered = hunter.isAlive() && total(hunter) == whole && !WoundService.bleeding(hunter);
			long until = BoonGuards.answersIn(hunter);
			hunter.removeAllEffects();
			hurt(hunter, hit, 500.0F);
			boolean again = hunter.isAlive() && total(hunter) == whole;
			leave(helper, hunter);
			helper.assertTrue(first == 0.0F && second > 0.0F, "the first comes to nothing, the next does not: " + first + ", " + second);
			helper.assertTrue(answered && until == BoonGuards.DAY, "a death is not one: " + answered + ", " + until);
			helper.assertFalse(again, "but only once a day");
			helper.succeed();
		});
	}

	/** A great foe's blow turned aside leaves nothing, and one from behind can be met. */
	@GameTest(maxTicks = 40)
	public void nothingThroughAndAllRound(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		Grindmaw beast = beast(helper);
		hunter.snapTo(beast.getX(), beast.getY(), beast.getZ() - (beast.getBbWidth() + hunter.getBbWidth()) / 2.0 - 1.0, 0.0F, 0.0F);
		Consumer<ServerPlayer> raise = who -> {
			ParryService.forget(who);
			StaminaService.restore(who, StaminaService.MAX);
			ParryService.raise(who);
		};
		DamageSource bite = beast.damageSources().mobAttack(beast);
		raise.accept(hunter);
		ParryService.meet(hunter, helper.getLevel(), bite, 10.0F);
		float usual = ParryService.lastTaken / ParryService.lastFull;
		Boons.only(hunter, Boon.NOTHING_THROUGH);
		raise.accept(hunter);
		Boolean met = ParryService.meet(hunter, helper.getLevel(), bite, 10.0F);
		float now = ParryService.lastTaken;
		hunter.snapTo(hunter.getX(), hunter.getY(), hunter.getZ(), 180.0F, 0.0F);
		raise.accept(hunter);
		Boolean behind = ParryService.meet(hunter, helper.getLevel(), bite, 10.0F);
		Boons.only(hunter, Boon.ALL_ROUND);
		raise.accept(hunter);
		ParryService.age(hunter, ParryService.PERFECT + 1);
		int perfects = ParryService.perfects;
		Boolean round = ParryService.meet(hunter, helper.getLevel(), bite, 10.0F);
		int late = ParryService.perfects - perfects;
		beast.discard();
		leave(helper, hunter);
		helper.assertTrue(Math.abs(usual - ParryService.GREAT) < 0.001F && Boolean.FALSE.equals(met) && now == 0.0F, "three tenths, then nothing: " + usual + ", " + now);
		helper.assertTrue(behind == null && round != null && late == 1, "from behind and a tick late, for whoever has learnt it: " + behind + ", " + round + ", " + late);
		helper.succeed();
	}

	// ── Footing and breath ────────────────────────────────────────

	@GameTest(maxTicks = 60)
	public void breathAndPace(final GameTestHelper helper) {
		ServerPlayer slow = hunter(helper);
		ServerPlayer quick = hunter(helper);
		double pace = quick.getAttributeValue(Attributes.MOVEMENT_SPEED);
		Boons.only(quick, Boon.NO_PAUSE, Boon.STROLL, Boon.HEAR, Boon.COOL_HEAD);
		helper.runAfterDelay(2, () -> {
			StaminaService.restore(slow, 100.0F);
			StaminaService.restore(quick, 100.0F);
			StaminaService.spend(slow, 50.0F);
			StaminaService.spend(quick, 50.0F);
			quick.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200));
			quick.setRemainingFireTicks(200);
			float from = StaminaService.get(quick);
			helper.runAfterDelay(10, () -> {
				float waited = StaminaService.get(slow);
				float back = StaminaService.get(quick);
				double stroll = quick.getAttributeValue(Attributes.MOVEMENT_SPEED);
				boolean sees = !quick.hasEffect(MobEffects.BLINDNESS);
				int fire = quick.getRemainingFireTicks();
				leave(helper, slow, quick);
				helper.assertTrue(waited == from && back > from + 5.0F, "breath comes back at once: " + waited + ", " + back + " from " + from);
				helper.assertTrue(Math.abs(stroll / pace - 1.0 - BoonSteps.STROLL) < 0.01, "a walk is quicker: " + pace + ", " + stroll);
				helper.assertTrue(sees && fire <= 20, "no dark, and no long fire: " + sees + ", " + fire);
				helper.succeed();
			});
		});
	}

	@GameTest(maxTicks = 500)
	public void woundsCloseByThemselves(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		ServerPlayer other = hunter(helper);
		Boons.only(hunter, Boon.STUBBORN);
		helper.runAfterDelay(SETTLED, () -> {
			WoundService.inflict(hunter, BodyPart.LEFT_ARM, false, true);
			WoundService.inflict(other, BodyPart.LEFT_ARM, false, true);
			boolean open = WoundService.bleeding(hunter);
			helper.runAfterDelay(420, () -> {
				boolean closed = !WoundService.bleeding(hunter);
				boolean still = WoundService.bleeding(other);
				leave(helper, hunter, other);
				helper.assertTrue(open && closed && still, "twenty seconds, for whoever has learnt it: " + open + ", " + closed + ", " + still);
				helper.succeed();
			});
		});
	}

	/** An arrow knocked aside flies back and strikes whoever sent it. */
	@GameTest(maxTicks = 60)
	public void anArrowGoesBack(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		LivingEntity archer = helper.spawnWithNoFreeWill(EntityTypes.SKELETON, new BlockPos(2, 2, 6));
		archer.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60.0);
		archer.setHealth(60.0F);
		Boons.only(hunter, Boon.RETURNED);
		Arrow arrow = new Arrow(helper.getLevel(), archer, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
		arrow.setPos(hunter.getX(), hunter.getY() + 1.2, hunter.getZ() + 1.0);
		helper.getLevel().addFreshEntity(arrow);
		helper.runAfterDelay(1, () -> {
			life.shizune.mistinn.trial.TrialFeet.knocked(hunter, (AbstractArrow) arrow);
			helper.runAfterDelay(20, () -> {
				float struck = 60.0F - archer.getHealth();
				leave(helper, hunter);
				helper.assertTrue(arrow.isRemoved() && struck >= 6.0F, "back where it came from, and harder: " + struck);
				helper.succeed();
			});
		});
	}

	// ── Helpers ───────────────────────────────────────────────────

	private static float total(final ServerPlayer hunter) {
		Body body = BodyService.get(hunter);
		float total = 0.0F;
		for (BodyPart part : BodyPart.values()) {
			total += body.get(part);
		}
		return total;
	}

	private static void hurt(final ServerPlayer hunter, final DamageSource source, final float amount) {
		hunter.damageCooldownTime = 0;
		hunter.hurtServer(hunter.level(), source, amount);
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

	private static LivingEntity still(final GameTestHelper helper, final EntityType<? extends Mob> type) {
		return helper.spawnWithNoFreeWill(type, new BlockPos(2, 2, 4));
	}

	private static ServerPlayer hunter(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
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
