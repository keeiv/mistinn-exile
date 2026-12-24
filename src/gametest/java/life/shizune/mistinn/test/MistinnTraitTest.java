package life.shizune.mistinn.test;

import java.util.Objects;
import life.shizune.mistinn.awakening.Awakening;
import life.shizune.mistinn.awakening.EasedRoll;
import life.shizune.mistinn.awakening.HeadStart;
import life.shizune.mistinn.awakening.Trait;
import life.shizune.mistinn.awakening.TraitBlows;
import life.shizune.mistinn.awakening.TraitMarks;
import life.shizune.mistinn.awakening.TraitSteps;
import life.shizune.mistinn.awakening.TraitTurns;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.BeastTrips;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.hunt.Swiftfang;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** 武器覺醒: what each trait does against a great beast, and that it does nothing anywhere else. */
public final class MistinnTraitTest {
	/** A step is chosen after the one before it, one trait to a step, and on a liberated weapon only. */
	@GameTest(maxTicks = 20)
	public void aTraitToAStep(final GameTestHelper helper) {
		ItemStack weapon = weapon(WeaponMaterial.LIBERATED);
		helper.assertTrue(Trait.at(1).size() == 3 && Awakening.traits(weapon).isEmpty(), "three to choose from, none chosen");
		helper.assertTrue(Awakening.choose(weapon, Trait.ROOTED) && Awakening.choose(weapon, Trait.AFTERSTEP), "the first step is open and may be chosen anew");
		helper.assertTrue(Awakening.traits(weapon).equals(java.util.List.of(Trait.AFTERSTEP)), "one at a time: " + Awakening.traits(weapon));
		helper.assertFalse(Awakening.choose(weapon(WeaponMaterial.IRON), Trait.ROOTED), "iron does not awaken");
		helper.succeed();
	}

	/** 截鋒: the blow after a parry wears twice as hard at a part, and only that one, and only with the trait. */
	@GameTest(maxTicks = 40)
	public void theBlowAfterAParryBreaksHarder(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer plain = facing(helper, beast);
		parry(helper, plain, beast);
		float usual = worn(helper, plain, beast);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER);
		helper.assertTrue(Math.abs(worn(helper, hunter, beast) - usual) < 0.01F, "nothing without a parry");
		parry(helper, hunter, beast);
		float after = worn(helper, hunter, beast);
		helper.assertTrue(usual > 0.0F && Math.abs(after - usual * 2.0F) < 0.01F, "twice as hard after one: " + after + " of " + usual);
		helper.assertTrue(Math.abs(worn(helper, hunter, beast) - usual) < 0.01F, "and once");
		helper.succeed();
	}

	/** 掠影: a blow slipped in a roll sends the next light swing forward, not into the beast. */
	@GameTest(maxTicks = 40)
	public void aSlippedBlowIsFollowedUp(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer hunter = facing(helper, beast, Trait.AFTERSTEP);
		TraitSteps.swung(hunter);
		helper.assertTrue(hunter.getDeltaMovement().horizontalDistance() < 0.05, "an ordinary swing stays where it is");
		hunter.snapTo(hunter.position().add(0.0, 0.0, 6.0));
		StaminaService.restore(hunter, StaminaService.MAX);
		RollService.request(hunter, 0.0F);
		helper.assertFalse(hunter.hurtServer(helper.getLevel(), beast.damageSources().mobAttack(beast), 4.0F), "the blow passes through the roll");
		TraitSteps.swung(hunter);
		helper.assertTrue(hunter.getDeltaMovement().z < -1.0, "forward at a run: " + hunter.getDeltaMovement());
		hunter.setDeltaMovement(Vec3.ZERO);
		TraitSteps.swung(hunter);
		helper.assertTrue(hunter.getDeltaMovement().horizontalDistance() < 0.05, "and once");
		helper.succeed();
	}

	/** 沉樁: a charge begun after standing still holds against one shove; the blow still hurts. */
	@GameTest(maxTicks = 100)
	public void aRootedChargeHolds(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer hunter = facing(helper, beast, Trait.ROOTED);
		hunter.gameMode.useItem(hunter, helper.getLevel(), hunter.getMainHandItem(), InteractionHand.MAIN_HAND);
		helper.assertTrue(hunter.isUsingItem() && !TraitSteps.rooted(hunter), "a charge begun on the move is not rooted");
		hunter.stopUsingItem();
		float before = BodyService.get(hunter).total();
		helper.runAfterDelay(70, () -> {
			hunter.gameMode.useItem(hunter, helper.getLevel(), hunter.getMainHandItem(), InteractionHand.MAIN_HAND);
			helper.assertTrue(TraitSteps.rooted(hunter), "one begun after standing still is");
			hunter.hurtServer(helper.getLevel(), beast.damageSources().mobAttack(beast), 2.0F);
			hunter.setDeltaMovement(0.0, 0.3, -0.8);
		});
		helper.runAfterDelay(72, () -> {
			helper.assertTrue(BodyService.get(hunter).total() < before, "the blow hurts");
			helper.assertTrue(hunter.isUsingItem() && hunter.getDeltaMovement().horizontalDistance() < 0.05, "but does not move them: " + hunter.getDeltaMovement());
			helper.assertFalse(TraitSteps.rooted(hunter), "once a charge");
			helper.succeed();
		});
	}

	/** 借勢: a charge begun after a parry is half drawn already, and the one after it is not. */
	@GameTest(maxTicks = 40)
	public void aParryDrawsTheNextChargeHalfway(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER, Trait.BORROWED_FORCE);
		int full = HeavyNumbers.chargeTicks(hunter, WeaponStyle.SLASH);
		helper.assertTrue(HeavyNumbers.charge(hunter, WeaponStyle.SLASH, 0) == 0.0F, "nothing beforehand");
		parry(helper, hunter, beast);
		helper.assertTrue(HeavyNumbers.charge(hunter, WeaponStyle.SLASH, 0) == TraitSteps.BORROWED, "half of it at once");
		helper.assertTrue(HeavyNumbers.charge(hunter, WeaponStyle.SLASH, full / 2.0F) == 1.0F, "full in half the time");
		helper.assertTrue(HeavyService.release(hunter, hunter.getMainHandItem(), 1), "a tap is a blow");
		helper.assertTrue(HeavyNumbers.charge(hunter, WeaponStyle.SLASH, 0) == 0.0F, "and it is spent");
		helper.succeed();
	}

	/** 游刃: a roll costs half after a light blow has landed on the beast, once. */
	@GameTest(maxTicks = 20)
	public void aRollAfterALightBlowIsCheap(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER, Trait.SLIP);
		float usual = RollService.cost(hunter, RollService.Kind.ROLL);
		worn(helper, hunter, beast);
		helper.assertTrue(Math.abs(RollService.cost(hunter, RollService.Kind.ROLL) - usual / 2.0F) < 0.01F, "half after a blow");
		RollService.request(hunter, 0.0F);
		helper.assertTrue(RollService.cost(hunter, RollService.Kind.ROLL) == usual, "and once");
		helper.succeed();
	}

	/** 續震: a full heavy blow that lands gives the next charge a third of its way; a light one gives nothing. */
	@GameTest(maxTicks = 60)
	public void aFullBlowQuickensTheNext(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER, Trait.AFTERSHOCK);
		worn(helper, hunter, beast);
		helper.assertTrue(HeavyNumbers.charge(hunter, WeaponStyle.SLASH, 0) == 0.0F, "a light blow gives nothing");
		helper.assertTrue(HeavyService.release(hunter, hunter.getMainHandItem(), HeavyNumbers.chargeTicks(hunter, WeaponStyle.SLASH)), "a full one is let go");
		helper.runAfterDelay(12, () -> {
			helper.assertTrue(HeavyNumbers.charge(hunter, WeaponStyle.SLASH, 0) == TraitBlows.AFTERSHOCK, "and the next is begun");
			helper.succeed();
		});
	}

	/** 拆甲: the third blow in a row loosens the part, and it wears half as hard again for a while. */
	@GameTest(maxTicks = 20)
	public void blowsInARowLoosenAPart(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER, Trait.SLIP, Trait.UNRIVETER);
		float usual = worn(helper, hunter, beast);
		for (int i = 2; i <= TraitMarks.LOOSENS; i++) {
			helper.assertTrue(Math.abs(worn(helper, hunter, beast) - usual) < 0.01F, "blow " + i + " is as the first");
		}
		float loose = worn(helper, hunter, beast);
		helper.assertTrue(Math.abs(loose - usual * TraitMarks.LOOSE_WEAR) < 0.01F, "then it is loose: " + loose + " of " + usual);
		helper.succeed();
	}

	/** 逐傷: a blow on a broken part gives back a light blow's breath, once a second. */
	@GameTest(maxTicks = 20)
	public void aBrokenPartGivesBreathBack(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER, Trait.SLIP, Trait.OPEN_WOUND);
		StaminaService.spend(hunter, 60.0F);
		float low = StaminaService.get(hunter);
		worn(helper, hunter, beast);
		helper.assertTrue(StaminaService.get(hunter) == low, "nothing from a whole one");
		for (int i = 0; i < beast.boxes().size(); i++) {
			beast.breakPart(helper.getLevel(), i);
		}
		worn(helper, hunter, beast);
		worn(helper, hunter, beast);
		float back = StaminaService.get(hunter) - low;
		helper.assertTrue(Math.abs(back - StaminaService.swingCost(hunter.getMainHandItem())) < 0.01F, "one blow's breath from two: " + back);
		helper.succeed();
	}

	/** 震髓: three full blows into its own bring it down, and the next time it takes five. */
	@GameTest(maxTicks = 300)
	public void fullBlowsBreakItsOwnOff(final GameTestHelper helper) {
		Swiftfang beast = (Swiftfang) helper.spawn(Objects.requireNonNull(HuntKinds.byId("stormhide")).type(), new BlockPos(3, 2, 0));
		beast.setNoAi(true);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER, Trait.SLIP, Trait.MARROW_QUAKE);
		int[] downs = {0};
		int all = TraitMarks.QUAKES * 2 + TraitMarks.STEADIER;
		for (int i = 0; i < all; i++) {
			int blow = i;
			helper.runAfterDelay(1 + i * 24L, () -> {
				beast.perform(Swiftfang.BITE);
				beast.setHealth(beast.getMaxHealth());
				StaminaService.restore(hunter, StaminaService.MAX);
				HeavyService.release(hunter, hunter.getMainHandItem(), HeavyNumbers.chargeTicks(hunter, WeaponStyle.SLASH));
			});
			helper.runAfterDelay(12 + i * 24L, () -> {
				if (BeastTrips.tripped(beast)) {
					downs[0]++;
					helper.assertTrue(blow == TraitMarks.QUAKES - 1 || blow == all - 1, "down at blow " + (blow + 1));
				}
			});
		}
		helper.runAfterDelay(14 + all * 24L, () -> {
			helper.assertTrue(downs[0] == 2, "down twice: " + downs[0]);
			helper.succeed();
		});
	}

	/** 回天: a parry with next to no breath left gives half of it back, and not again at once. */
	@GameTest(maxTicks = 20)
	public void aLastParryGivesBreathBack(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER, Trait.SLIP, Trait.UNRIVETER, Trait.SECOND_WIND);
		float max = StaminaService.max(hunter);
		parry(helper, hunter, beast);
		helper.assertTrue(StaminaService.get(hunter) <= max, "with breath to spare it is a parry like any other");
		for (int time = 0; time < 2; time++) {
			ParryService.forget(hunter);
			StaminaService.restore(hunter, max);
			StaminaService.spend(hunter, max * 0.8F);
			helper.assertTrue(ParryService.raise(hunter), "the guard goes up");
			float before = StaminaService.get(hunter);
			ParryService.meet(hunter, helper.getLevel(), beast.damageSources().mobAttack(beast), 1.0F);
			float back = StaminaService.get(hunter) - before - ParryService.REFUND;
			helper.assertTrue(Math.abs(back - (time == 0 ? max * TraitTurns.WIND : 0.0F)) < 0.1F, "back the " + (time + 1) + ". time: " + back);
		}
		helper.succeed();
	}

	/** 奪命: three blows soon after a wound give back two fifths of what it took. */
	@GameTest(maxTicks = 100)
	public void bloodIsTakenBack(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER, Trait.SLIP, Trait.UNRIVETER, Trait.RECLAIM);
		helper.runAfterDelay(65, () -> {
			float whole = BodyService.get(hunter).total();
			hunter.hurtServer(helper.getLevel(), beast.damageSources().mobAttack(beast), 5.0F);
			float hurt = BodyService.get(hunter).total();
			helper.assertTrue(hurt < whole, "the blow takes something");
			worn(helper, hunter, beast);
			worn(helper, hunter, beast);
			helper.assertTrue(BodyService.get(hunter).total() == hurt, "two are not enough");
			worn(helper, hunter, beast);
			float back = BodyService.get(hunter).total() - hurt;
			helper.assertTrue(Math.abs(back - (whole - hurt) * TraitTurns.RECLAIMED) < 0.2F, "the third brings it back: " + back + " of " + (whole - hurt));
			worn(helper, hunter, beast);
			helper.succeed();
		});
	}

	/** 棄守: a roll out of a charge costs twice and keeps it; without the breath for that it is an ordinary roll. */
	@GameTest(maxTicks = 60)
	public void aRollKeepsTheCharge(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER, Trait.BORROWED_FORCE, Trait.UNRIVETER, Trait.CAST_OFF);
		float cost = RollService.cost(hunter, RollService.Kind.ROLL);
		// a hunter without a client does not count the ticks of a charge: a parry gives it half of one
		parry(helper, hunter, beast);
		ParryService.forget(hunter);
		hunter.gameMode.useItem(hunter, helper.getLevel(), hunter.getMainHandItem(), InteractionHand.MAIN_HAND);
		helper.assertTrue(hunter.isUsingItem() && hunter.getTicksUsingItem() == 0, "charging, from half: " + hunter.getTicksUsingItem());
		helper.runAfterDelay(TraitSteps.MOMENT - 5, () -> {
			helper.assertTrue(hunter.getTicksUsingItem() == 0, "ticks counted: " + hunter.getTicksUsingItem());
			float before = StaminaService.get(hunter);
			RollService.request(hunter, 0.0F);
			helper.assertTrue(!hunter.isUsingItem() && Math.abs(before - StaminaService.get(hunter) - cost * 2.0F) < 0.01F, "twice the cost: " + (before - StaminaService.get(hunter)));
		});
		helper.runAfterDelay(TraitSteps.MOMENT + 10, () -> {
			helper.assertTrue(HeavyNumbers.charge(hunter, WeaponStyle.SLASH, 0) == TraitSteps.BORROWED, "and the charge is kept past the parry's own time");
			hunter.gameMode.useItem(hunter, helper.getLevel(), hunter.getMainHandItem(), InteractionHand.MAIN_HAND);
			StaminaService.spend(hunter, StaminaService.get(hunter) - cost * 1.5F);
			RollService.request(hunter, 0.0F);
			helper.assertTrue(Math.abs(StaminaService.get(hunter) - cost * 0.5F) < 0.01F, "no breath for twice, so once: " + StaminaService.get(hunter));
			helper.succeed();
		});
	}

	/** 逆鱗: two parries in a row make the next heavy blow a full one at once; a wound between them begins the row anew. */
	@GameTest(maxTicks = 100)
	public void twoParriesChargeInFull(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER, Trait.SLIP, Trait.UNRIVETER, Trait.RECLAIM, Trait.REVERSED_SCALE);
		helper.runAfterDelay(65, () -> parry(helper, hunter, beast));
		helper.runAfterDelay(67, () -> {
			ParryService.forget(hunter);
			hunter.damageCooldownTime = 0;
			helper.assertTrue(hunter.hurtServer(helper.getLevel(), beast.damageSources().mobAttack(beast), 3.0F), "a wound between");
			parry(helper, hunter, beast);
			helper.assertTrue(HeavyNumbers.charge(hunter, WeaponStyle.SLASH, 0) == 0.0F, "begins the row anew");
		});
		helper.runAfterDelay(69, () -> {
			parry(helper, hunter, beast);
			helper.assertTrue(HeavyNumbers.charge(hunter, WeaponStyle.SLASH, 0) == 1.0F, "two in a row, and it is full at once");
			helper.succeed();
		});
	}

	/** 追獵: for a while after a part breaks, a light blow with a side held carries the hunter that way. */
	@GameTest(maxTicks = 20)
	public void aBrokenPartIsChased(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER, Trait.SLIP, Trait.UNRIVETER, Trait.RECLAIM, Trait.RELENTLESS);
		hunter.setLastClientInput(new Input(false, false, true, false, false, false, false));
		worn(helper, hunter, beast);
		helper.assertTrue(hunter.getDeltaMovement().horizontalDistance() < 0.05, "nothing before one breaks");
		wearDown(helper, hunter, beast, 1.0F);
		helper.assertTrue(beast.isAlive() && beast.boxes().stream().anyMatch(part -> beast.broken(part.id())), "one breaks");
		hunter.setDeltaMovement(Vec3.ZERO);
		worn(helper, hunter, beast);
		helper.assertTrue(hunter.getDeltaMovement().x < -0.5, "to the left of north is west: " + hunter.getDeltaMovement());
		helper.succeed();
	}

	/** What a trait gave is no use to another weapon: neither a charge begun beforehand nor a cheaper roll. */
	@GameTest(maxTicks = 20)
	public void whatItGaveStaysWithTheWeapon(final GameTestHelper helper) {
		GreatBeast beast = beast(helper);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER, Trait.BORROWED_FORCE);
		parry(helper, hunter, beast);
		helper.assertTrue(HeadStart.of(hunter, 0.0F) == TraitSteps.BORROWED, "half a charge is there");
		ItemStack own = hunter.getMainHandItem();
		hunter.setItemInHand(InteractionHand.MAIN_HAND, weapon(WeaponMaterial.LIBERATED));
		helper.assertTrue(HeadStart.of(hunter, 0.0F) == 0.0F, "and not with another in the hand");
		hunter.setItemInHand(InteractionHand.MAIN_HAND, own);
		helper.assertTrue(HeadStart.of(hunter, 0.0F) == TraitSteps.BORROWED, "back with its own");
		Awakening.choose(own, Trait.SLIP);
		worn(helper, hunter, beast);
		helper.assertTrue(EasedRoll.cost(hunter, 10.0F) == 5.0F, "a roll for half");
		hunter.setItemInHand(InteractionHand.MAIN_HAND, weapon(WeaponMaterial.LIBERATED));
		helper.assertTrue(EasedRoll.cost(hunter, 10.0F) == 10.0F, "and for all of it with another");
		helper.succeed();
	}

	/** 斷山: a full heavy blow that breaks a part brings the beast down, twice at the most. */
	@GameTest(maxTicks = 200)
	public void aBreakingBlowBringsItDown(final GameTestHelper helper) {
		Swiftfang beast = (Swiftfang) helper.spawn(Objects.requireNonNull(HuntKinds.byId("stormhide")).type(), new BlockPos(3, 2, 0));
		beast.setNoAi(true);
		ServerPlayer hunter = facing(helper, beast, Trait.EDGE_TURNER, Trait.SLIP, Trait.OPEN_WOUND, Trait.RECLAIM, Trait.MOUNTAIN_BREAKER);
		// short of it by more than the liberated burst adds
		wearDown(helper, hunter, beast, 0.7F);
		helper.assertTrue(beast.boxes().stream().noneMatch(part -> beast.broken(part.id())) && !BeastTrips.tripped(beast), "nearly there, and on its feet");
		Objects.requireNonNull(hunter.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(100.0);
		StaminaService.restore(hunter, StaminaService.MAX);
		HeavyService.release(hunter, hunter.getMainHandItem(), HeavyNumbers.chargeTicks(hunter, WeaponStyle.SLASH));
		helper.runAfterDelay(12, () -> {
			helper.assertTrue(beast.isAlive() && beast.boxes().stream().anyMatch(part -> beast.broken(part.id())), "a part breaks");
			helper.assertTrue(BeastTrips.tripped(beast), "and it goes down");
			helper.succeed();
		});
	}

	/** Strikes the beast from where the hunter stands until a part is this far worn towards breaking; its health is kept up. */
	private static void wearDown(final GameTestHelper helper, final ServerPlayer hunter, final GreatBeast beast, final float share) {
		for (int i = 0; i < 400 && beast.boxes().stream().noneMatch(part -> beast.worn(part) >= part.toughness() * share); i++) {
			beast.damageCooldownTime = 0;
			beast.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 5.0F);
			beast.setHealth(beast.getMaxHealth());
		}
	}

	static void parry(final GameTestHelper helper, final ServerPlayer hunter, final GreatBeast beast) {
		ParryService.forget(hunter);
		StaminaService.restore(hunter, StaminaService.MAX);
		helper.assertTrue(ParryService.raise(hunter), "the guard goes up");
		ParryService.meet(hunter, helper.getLevel(), beast.damageSources().mobAttack(beast), 1.0F);
	}

	/** What one blow of the hunter's own hand wears off the part it lands on. */
	private static float worn(final GameTestHelper helper, final ServerPlayer hunter, final GreatBeast beast) {
		float before = wear(beast);
		beast.damageCooldownTime = 0;
		helper.assertTrue(beast.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 4.0F), "the blow lands");
		return wear(beast) - before;
	}

	private static float wear(final GreatBeast beast) {
		float all = 0.0F;
		for (BeastPart part : beast.boxes()) {
			all += beast.worn(part);
		}
		return all;
	}

	static GreatBeast beast(final GameTestHelper helper) {
		GreatBeast beast = helper.spawn(HuntEntities.CINDERBACK, new BlockPos(3, 2, 1));
		beast.setNoAi(true);
		return beast;
	}

	/** A hunter in front of the beast, looking at its head, with a liberated blade awakened to these traits. */
	static ServerPlayer facing(final GameTestHelper helper, final GreatBeast beast, final Trait... traits) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		ItemStack weapon = weapon(WeaponMaterial.LIBERATED);
		for (Trait trait : traits) {
			helper.assertTrue(Awakening.choose(weapon, trait), trait + " is chosen");
		}
		hunter.setItemInHand(InteractionHand.MAIN_HAND, weapon);
		Vec3 head = beast.boxes().getFirst().centre(beast, beast.size());
		hunter.snapTo(head.x, beast.getY(), head.z + 2.2, 180.0F, 0.0F);
		hunter.lookAt(EntityAnchorArgument.Anchor.EYES, head);
		return hunter;
	}

	private static ItemStack weapon(final WeaponMaterial material) {
		return new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(material));
	}
}
