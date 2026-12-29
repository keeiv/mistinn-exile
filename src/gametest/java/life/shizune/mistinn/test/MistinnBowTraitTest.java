package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import life.shizune.mistinn.awakening.Awakening;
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
import life.shizune.mistinn.mixin.UseTimeAccessor;
import life.shizune.mistinn.registry.BowItems;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.bow.BowDraw;
import life.shizune.mistinn.weapon.bow.BowStep;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** 獵弓的覺醒: what each trait is to a liberated hunting bow, whose parry is a step out of the way with the string in hand. */
public final class MistinnBowTraitTest {
	private static final float FULL = 1.0F;

	/** A hunter before the beast with a liberated bow, awakened to these. */
	private static ServerPlayer archer(final GameTestHelper helper, final GreatBeast beast, final Trait... traits) {
		ServerPlayer hunter = MistinnTraitTest.facing(helper, beast);
		ItemStack bow = new ItemStack(BowItems.HUNTING_BOWS.get(WeaponMaterial.LIBERATED));
		for (Trait trait : traits) {
			helper.assertTrue(Awakening.choose(bow, trait), trait + " is chosen for a bow");
		}
		hunter.setItemInHand(InteractionHand.MAIN_HAND, bow);
		hunter.getInventory().setItem(8, new ItemStack(Items.ARROW, 64));
		StaminaService.restore(hunter, StaminaService.MAX);
		return hunter;
	}

	/** An arrow loosed at this stage goes into the beast where the hunter looks; what it wore off its parts. */
	private static float hits(final GameTestHelper helper, final ServerPlayer hunter, final GreatBeast beast, final int stage) {
		float before = wear(beast);
		for (AbstractArrow arrow : MistinnBowTest.loose(hunter, BowDraw.ticks(stage) + 1)) {
			into(helper, hunter, beast, arrow, 10.0F);
		}
		return wear(beast) - before;
	}

	private static void into(final GameTestHelper helper, final ServerPlayer hunter, final GreatBeast beast, final AbstractArrow arrow, final float amount) {
		Vec3 head = beast.boxes().getFirst().centre(beast, beast.size());
		arrow.setPos(head.x, head.y - arrow.getBbHeight() * 0.5, head.z);
		beast.damageCooldownTime = 0;
		beast.hurtServer(helper.getLevel(), hunter.damageSources().arrow(arrow, hunter), amount);
		arrow.discard();
	}

	private static float wear(final GreatBeast beast) {
		float all = 0.0F;
		for (BeastPart part : beast.boxes()) {
			all += beast.worn(part);
		}
		return all;
	}

	private static void draws(final GameTestHelper helper, final ServerPlayer hunter) {
		hunter.getCooldowns().removeCooldown(hunter.getCooldowns().getCooldownGroup(hunter.getMainHandItem()));
		hunter.getMainHandItem().use(helper.getLevel(), hunter, InteractionHand.MAIN_HAND);
		helper.assertTrue(BowDraw.drawing(hunter), "the string is taken");
	}

	/** Draws anew and steps out of the way of a blow of the beast's. */
	private static void slips(final GameTestHelper helper, final ServerPlayer hunter, final GreatBeast beast) {
		hunter.stopUsingItem();
		draws(helper, hunter);
		hunter.setOnGround(true);
		helper.assertTrue(BowStep.handle(hunter, 0.0F), "they step");
		float health = BodyService.get(hunter).total();
		hunter.hurtServer(helper.getLevel(), beast.damageSources().mobAttack(beast), 6.0F);
		helper.assertTrue(BodyService.get(hunter).total() == health, "and it goes by");
	}

	/** The liberated bows can be awakened, and no other. */
	@GameTest(maxTicks = 20)
	public void aBowIsAwakenedToo(final GameTestHelper helper) {
		List<String> wrong = new ArrayList<>();
		for (WeaponMaterial material : BowItems.HUNTING_BOWS.keySet()) {
			if (Awakening.takes(new ItemStack(BowItems.HUNTING_BOWS.get(material))) != (material == WeaponMaterial.LIBERATED || material == WeaponMaterial.LIBERATED_SILVER)) {
				wrong.add(material.name());
			}
		}
		helper.assertTrue(wrong.isEmpty(), "the liberated bows and no others: " + wrong);
		helper.succeed();
	}

	/** 截鋒, 借勢: a step out of a blow's way with the string in hand is what a parry is to a blade, and one step is one of them. */
	@GameTest(maxTicks = 40)
	public void aStepIsItsParry(final GameTestHelper helper) {
		GreatBeast beast = MistinnTraitTest.beast(helper);
		ServerPlayer hunter = archer(helper, beast, Trait.EDGE_TURNER, Trait.BORROWED_FORCE);
		float plain = hits(helper, hunter, beast, 1);
		slips(helper, hunter, beast);
		float stepped = (float) BowStep.GAINED / BowDraw.ticks(BowDraw.FULL);
		float share = BowDraw.share(hunter);
		helper.assertTrue(Math.abs(share - stepped - TraitSteps.BORROWED) < 0.06F, "half a draw comes with it: " + share);
		hunter.stopUsingItem();
		float turned = hits(helper, hunter, beast, 1);
		float after = hits(helper, hunter, beast, 1);
		hunter.discard();
		helper.assertTrue(plain > 0.0F && turned > plain * TraitBlows.TURNED_WEAR * 0.95F && after < plain * 1.3F,
			"the next arrow wears twice as hard, and only that: " + plain + ", " + turned + ", " + after);
		helper.succeed();
	}

	/** 掠影: the arrow after a slipped blow throws them back from it. */
	@GameTest(maxTicks = 40)
	public void backFromIt(final GameTestHelper helper) {
		GreatBeast beast = MistinnTraitTest.beast(helper);
		ServerPlayer hunter = archer(helper, beast, Trait.AFTERSTEP);
		slips(helper, hunter, beast);
		hunter.setDeltaMovement(Vec3.ZERO);
		MistinnBowTest.loose(hunter, BowDraw.ticks(1) + 1).forEach(AbstractArrow::discard);
		Vec3 goes = hunter.getDeltaMovement();
		hunter.setDeltaMovement(Vec3.ZERO);
		MistinnBowTest.loose(hunter, BowDraw.ticks(1) + 1).forEach(AbstractArrow::discard);
		Vec3 next = hunter.getDeltaMovement();
		double back = goes.normalize().dot(hunter.getLookAngle().multiply(1.0, 0.0, 1.0).normalize());
		hunter.discard();
		helper.assertTrue(goes.horizontalDistance() > 1.0 && back < -0.99 && next.horizontalDistance() < 0.01, "back, and once: " + goes + ", " + next);
		helper.succeed();
	}

	/** 游刃, 追獵: an arrow short of a full draw is a light blow; 續震, 斷山: one drawn as far as it goes is a heavy one. */
	@GameTest(maxTicks = 60)
	public void lightAndHeavy(final GameTestHelper helper) {
		GreatBeast beast = MistinnTraitTest.beast(helper);
		ServerPlayer hunter = archer(helper, beast, Trait.ROOTED, Trait.SLIP);
		hits(helper, hunter, beast, 2);
		hunter.setOnGround(true);
		draws(helper, hunter);
		float breath = StaminaService.get(hunter);
		helper.assertTrue(BowStep.handle(hunter, 0.0F), "they step");
		float eased = breath - StaminaService.get(hunter);
		hunter.discard();
		ServerPlayer other = archer(helper, beast, Trait.ROOTED, Trait.AFTERSHOCK);
		hits(helper, other, beast, 2);
		draws(helper, other);
		float none = BowDraw.share(other);
		other.stopUsingItem();
		hits(helper, other, beast, 3);
		draws(helper, other);
		float given = BowDraw.share(other);
		other.discard();
		helper.assertTrue(Math.abs(eased - BowStep.COST * 0.5F) < 0.01F, "half the breath for a step after one: " + eased);
		helper.assertTrue(none < 0.05F && Math.abs(given - TraitBlows.AFTERSHOCK) < 0.05F, "a head start after a full one only: " + none + ", " + given);
		helper.succeed();
	}

	/** 拆甲: the second arrow in a row loosens a part, and three abreast are one of them. */
	@GameTest(maxTicks = 40)
	public void abreastIsOneBlow(final GameTestHelper helper) {
		GreatBeast beast = MistinnTraitTest.beast(helper);
		ServerPlayer hunter = archer(helper, beast, Trait.ROOTED, Trait.SLIP, Trait.UNRIVETER);
		float plain = hits(helper, hunter, beast, 1);
		float second = hits(helper, hunter, beast, 1);
		float loose = hits(helper, hunter, beast, 1);
		helper.assertTrue(Math.abs(second - plain) < plain * 0.05F && loose > plain * TraitMarks.LOOSE_WEAR * 0.95F, "loose from the third: " + plain + ", " + second + ", " + loose);
		hunter.discard();
		helper.succeed();
	}

	/** 震髓: two arrows drawn as far as they go into its own blow bring it down, and two lighter ones do not. */
	@GameTest(maxTicks = 60)
	public void intoItsOwnBlow(final GameTestHelper helper) {
		Swiftfang beast = (Swiftfang) helper.spawn(Objects.requireNonNull(HuntKinds.byId("stormhide")).type(), new BlockPos(3, 2, 0));
		beast.setNoAi(true);
		ServerPlayer hunter = archer(helper, beast, Trait.ROOTED, Trait.SLIP, Trait.MARROW_QUAKE);
		beast.perform(Swiftfang.BITE);
		hits(helper, hunter, beast, 2);
		hits(helper, hunter, beast, 2);
		helper.assertTrue(!BeastTrips.tripped(beast), "two light ones do nothing to it");
		hits(helper, hunter, beast, 3);
		helper.assertTrue(!BeastTrips.tripped(beast), "nor does one");
		hits(helper, hunter, beast, 3);
		helper.assertTrue(BeastTrips.tripped(beast), "the second does");
		hunter.discard();
		helper.succeed();
	}

	/** 回天, 奪命: next to no breath left comes back by half with a step in time, and blood with arrows in time. */
	@GameTest(maxTicks = 60)
	public void turnedRound(final GameTestHelper helper) {
		GreatBeast beast = MistinnTraitTest.beast(helper);
		ServerPlayer hunter = archer(helper, beast, Trait.ROOTED, Trait.SLIP, Trait.OPEN_WOUND, Trait.SECOND_WIND);
		StaminaService.spend(hunter, StaminaService.get(hunter) - BowStep.COST - 2.0F);
		slips(helper, hunter, beast);
		float breath = StaminaService.get(hunter);
		hunter.discard();
		helper.assertTrue(breath >= StaminaService.max(hunter) * TraitTurns.WIND, "half of it is back: " + breath);
		helper.succeed();
	}

	/** 棄守: a roll out of a draw keeps it for the next, at twice the breath. */
	@GameTest(maxTicks = 40)
	public void aRollKeepsTheString(final GameTestHelper helper) {
		GreatBeast beast = MistinnTraitTest.beast(helper);
		ServerPlayer hunter = archer(helper, beast, Trait.ROOTED, Trait.SLIP, Trait.OPEN_WOUND, Trait.CAST_OFF);
		draws(helper, hunter);
		float little = StaminaService.get(hunter);
		TraitTurns.rolled(hunter, 10.0F);
		helper.assertTrue(little == StaminaService.get(hunter), "a string hardly touched is nothing to keep");
		// a hunter without a client does not count the ticks of a draw
		((UseTimeAccessor) hunter).mistinn$useItemRemaining(hunter.getUseItemRemainingTicks() - 20);
		float share = BowDraw.share(hunter);
		float breath = StaminaService.get(hunter);
		TraitTurns.rolled(hunter, 10.0F);
		float cost = breath - StaminaService.get(hunter);
		hunter.stopUsingItem();
		draws(helper, hunter);
		float kept = BowDraw.share(hunter);
		hunter.discard();
		helper.assertTrue(share > 0.4F && Math.abs(kept - share) < 0.06F && Math.abs(cost - 10.0F) < 0.01F, "it is kept: " + share + ", " + kept + " for " + cost);
		helper.succeed();
	}

	/** 逆鱗: two in a row and the bow is drawn as far as it goes; the arrow let go, it is an ordinary bow again. */
	@GameTest(maxTicks = 60)
	public void drawnAtOnce(final GameTestHelper helper) {
		GreatBeast beast = MistinnTraitTest.beast(helper);
		ServerPlayer hunter = archer(helper, beast, Trait.ROOTED, Trait.SLIP, Trait.OPEN_WOUND, Trait.SECOND_WIND, Trait.REVERSED_SCALE);
		slips(helper, hunter, beast);
		float once = BowDraw.share(hunter);
		// one still slipping by a blow cannot take the string
		helper.runAfterDelay(8, () -> {
			StaminaService.restore(hunter, StaminaService.MAX);
			slips(helper, hunter, beast);
			float twice = BowDraw.share(hunter);
			MistinnBowTest.loose(hunter, hunter.getTicksUsingItem()).forEach(AbstractArrow::discard);
			hunter.stopUsingItem();
			helper.runAfterDelay(8, () -> {
				draws(helper, hunter);
				float after = BowDraw.share(hunter);
				hunter.discard();
				helper.assertTrue(once < 0.5F && twice == FULL && after < 0.1F, "drawn at once, once: " + once + ", " + twice + ", " + after);
				helper.succeed();
			});
		});
	}

	/** 追獵: with a part broken, a light arrow landing carries them to whichever side they hold. */
	@GameTest(maxTicks = 60)
	public void onItsHeels(final GameTestHelper helper) {
		GreatBeast beast = MistinnTraitTest.beast(helper);
		ServerPlayer hunter = archer(helper, beast, Trait.ROOTED, Trait.SLIP, Trait.OPEN_WOUND, Trait.SECOND_WIND, Trait.RELENTLESS);
		hunter.setLastClientInput(new Input(false, false, true, false, false, false, false));
		hits(helper, hunter, beast, 1);
		helper.assertTrue(hunter.getDeltaMovement().horizontalDistance() < 0.1, "nothing broken yet");
		for (int i = 0; i < 200 && beast.boxes().stream().noneMatch(part -> beast.broken(part.id())); i++) {
			beast.setHealth(beast.getMaxHealth());
			hits(helper, hunter, beast, 3);
			hunter.getInventory().setItem(8, new ItemStack(Items.ARROW, 64));
			StaminaService.restore(hunter, StaminaService.MAX);
		}
		hunter.setDeltaMovement(Vec3.ZERO);
		hits(helper, hunter, beast, 1);
		double goes = hunter.getDeltaMovement().horizontalDistance();
		hunter.discard();
		helper.assertTrue(goes > 0.5, "to one side: " + goes);
		helper.succeed();
	}
}
