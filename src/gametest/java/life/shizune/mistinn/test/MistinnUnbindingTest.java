package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.awakening.Awakening;
import life.shizune.mistinn.awakening.Trait;
import life.shizune.mistinn.awakening.Unbinding;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.Rageheart;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** 醒刃台: what each step of an awakening costs, that it is taken once and only for what it buys, and choosing anew. */
public final class MistinnUnbindingTest {
	@GameTest(maxTicks = 20)
	public void aStepIsPaidForAndTaken(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		ItemStack weapon = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.LIBERATED));
		helper.assertTrue(Unbinding.ask(hunter, Trait.EDGE_TURNER) == Unbinding.Result.WEAPON, "an empty hand has nothing to awaken");
		hunter.setItemInHand(InteractionHand.MAIN_HAND, weapon);
		Unbinding.Cost cost = Unbinding.cost(weapon, Trait.EDGE_TURNER);
		helper.assertTrue(Unbinding.ask(hunter, Trait.SLIP) == Unbinding.Result.CLOSED, "the second step waits for the first");
		helper.assertTrue(Unbinding.ask(hunter, Trait.EDGE_TURNER) == Unbinding.Result.SALT, "it wants salt");
		SaltService.set(hunter, cost.salt() + Unbinding.ANEW);
		Rageheart other = Rageheart.values()[(cost.kind().ordinal() + 1) % Rageheart.values().length];
		hunter.getInventory().add(new ItemStack(other.item(), 9));
		helper.assertTrue(Unbinding.ask(hunter, Trait.EDGE_TURNER) == Unbinding.Result.HEARTS, "and hearts of its own kind");
		hunter.getInventory().add(new ItemStack(cost.kind().item(), cost.ofKind()));
		helper.assertTrue(Unbinding.ask(hunter, Trait.EDGE_TURNER) == Unbinding.Result.DONE, "then it is done");
		helper.assertTrue(Awakening.traits(hunter.getMainHandItem()).equals(List.of(Trait.EDGE_TURNER)), "the trait is on the weapon");
		helper.assertTrue(SaltService.get(hunter) == Unbinding.ANEW + Achievement.UNBOUND.reward && Carried.count(hunter, cost.kind().item()) == 0
			&& Carried.count(hunter, other.item()) == 9 - cost.ofAny(), "and only what it costs is gone");
		helper.assertTrue(AchievementService.has(hunter, Achievement.UNBOUND) && !AchievementService.has(hunter, Achievement.UNBOUND_WHOLE), "the first step is remembered, and is not the last");
		helper.assertTrue(Unbinding.ask(hunter, Trait.EDGE_TURNER) == Unbinding.Result.SAME, "not paid for twice");
		helper.assertTrue(Unbinding.ask(hunter, Trait.ROOTED) == Unbinding.Result.DONE && SaltService.get(hunter) == Achievement.UNBOUND.reward
			&& Carried.count(hunter, other.item()) == 9 - cost.ofAny(), "choosing anew takes a little salt and no hearts");
		helper.assertTrue(Awakening.traits(hunter.getMainHandItem()).equals(List.of(Trait.ROOTED)), "and the new one is there in its place");
		helper.succeed();
	}

	/** Whichever kinds pay for the rest of a step, the one the next step asks for is the last to go. */
	@GameTest(maxTicks = 20)
	public void whatTheNextStepWantsIsLeft(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		ItemStack weapon = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.LIBERATED));
		hunter.setItemInHand(InteractionHand.MAIN_HAND, weapon);
		Unbinding.Cost cost = Unbinding.cost(weapon, Trait.at(1).getFirst());
		ItemStack begun = weapon.copy();
		Awakening.choose(begun, Trait.at(1).getFirst());
		Rageheart next = Unbinding.cost(begun, Trait.at(2).getFirst()).kind();
		Rageheart spare = Rageheart.values()[(next.ordinal() + 1) % Rageheart.values().length];
		SaltService.set(hunter, cost.salt());
		hunter.getInventory().add(new ItemStack(cost.kind().item(), cost.ofKind()));
		hunter.getInventory().add(new ItemStack(next.item(), 3));
		hunter.getInventory().add(new ItemStack(spare.item(), cost.ofAny()));
		helper.assertTrue(Unbinding.ask(hunter, Trait.at(1).getFirst()) == Unbinding.Result.DONE, "paid");
		helper.assertTrue(Carried.count(hunter, next.item()) == 3 && Carried.count(hunter, spare.item()) == 0, "with the spare ones");
		helper.succeed();
	}

	/** All five steps have three traits; together they cost what a weapon is meant to, and every branch asks for each kind of heart. */
	@GameTest(maxTicks = 20)
	public void aWholeWeaponCostsWhatItShould(final GameTestHelper helper) {
		for (WeaponStyle style : WeaponStyle.values()) {
			ItemStack weapon = new ItemStack(MistinnItems.WEAPONS.get(style).get(WeaponMaterial.LIBERATED));
			int salt = 0;
			int hearts = 0;
			java.util.Set<Rageheart> kinds = java.util.EnumSet.noneOf(Rageheart.class);
			for (int step = 1; step <= Unbinding.MOST; step++) {
				helper.assertTrue(Trait.at(step).size() == 3, "three traits at step " + step);
				Unbinding.Cost cost = Unbinding.cost(weapon, Trait.at(step).getFirst());
				salt += cost.salt();
				hearts += cost.ofKind() + cost.ofAny();
				kinds.add(cost.kind());
				helper.assertTrue(Awakening.choose(weapon, Trait.at(step).getLast()), "step " + step + " is open");
			}
			helper.assertTrue(salt == 30000 && hearts == 33 && kinds.size() == Rageheart.values().length, style + ": " + salt + " salt, " + hearts + " hearts, " + kinds);
		}
		helper.succeed();
	}
}
