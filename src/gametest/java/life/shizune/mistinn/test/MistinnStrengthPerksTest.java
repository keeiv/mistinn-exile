package life.shizune.mistinn.test;

import java.util.LinkedHashSet;
import java.util.Set;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import life.shizune.mistinn.skill.StrengthPerks;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * The strength roads' knacks and capstones on a dedicated server: what each changes, and that a hunter without it is
 * as before.
 */
public final class MistinnStrengthPerksTest {
	private static Skills with(final String... ids) {
		Set<String> all = new LinkedHashSet<>(Set.of(SkillTree.ROOT));
		all.addAll(Set.of(ids));
		return new Skills(all);
	}

	/** 快刀, 斬鐵, 破綻 and 連刃. */
	@GameTest(maxTicks = 40)
	public void bladeRoad(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper);
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 2, 1));
		DamageSource cut = player.damageSources().playerAttack(player);
		SkillService.set(player, with());
		helper.assertTrue(StrengthPerks.swingCost(player, 10.0F) == 10.0F && StrengthPerks.blow(zombie, cut, 10.0F) == 10.0F, "without the road nothing changes");

		SkillService.set(player, with(StrengthPerks.QUICK, StrengthPerks.KEEN, StrengthPerks.OPENING, StrengthPerks.CHAIN));
		helper.assertTrue(StrengthPerks.swingCost(player, 10.0F) == 7.5F, "快刀: a light swing costs a quarter less");
		Item weapon = BuiltInRegistries.ITEM.stream().filter(item -> WeaponStyle.of(item) != null).findFirst().orElseThrow();
		int worn = 0;
		for (int i = 0; i < 1000; i++) {
			worn += StrengthPerks.weaponWear(player, new ItemStack(weapon), 1);
		}
		helper.assertTrue(worn > 600 && worn < 800, "斬鐵: a weapon wears about 30% slower: " + worn + " of 1000");
		helper.assertTrue(StrengthPerks.weaponWear(player, new ItemStack(Items.SHEARS), 1) == 1, "and only weapons");

		// a row of light hits on one foe
		float first = StrengthPerks.blow(zombie, cut, 10.0F);
		float second = StrengthPerks.blow(zombie, cut, 10.0F);
		for (int i = 0; i < 8; i++) {
			StrengthPerks.blow(zombie, cut, 10.0F);
		}
		float tenth = StrengthPerks.blow(zombie, cut, 10.0F);
		helper.assertTrue(first == 10.0F && Math.abs(second - 10.8F) < 1.0E-4 && Math.abs(tenth - 14.0F) < 1.0E-4,
			"連刃: each light hit in a row goes 8% deeper, to 40% at most: " + first + " " + second + " " + tenth);
		Zombie beside = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 2, 1));
		helper.assertTrue(StrengthPerks.blow(beside, cut, 10.0F) == 10.0F && StrengthPerks.chainCount(player) == 10, "a sweep over one beside them breaks no row");
		boolean gained = StrengthPerks.heavy(() -> StrengthPerks.blow(zombie, cut, 10.0F) > 10.0F);
		helper.assertTrue(!gained && StrengthPerks.chainCount(player) == 10, "a heavy blow neither gains from the row nor counts in it");

		StaggerService.stagger(zombie, StaggerService.TICKS, new Vec3(1.0, 0.0, 0.0));
		SkillService.set(player, with(StrengthPerks.OPENING));
		helper.assertTrue(StrengthPerks.staggered(zombie) && Math.abs(StrengthPerks.blow(zombie, cut, 10.0F) - 12.0F) < 1.0E-4, "破綻: a staggered foe takes a fifth more");
		helper.succeed();
	}

	/** 蓄勢, 崩山, 破甲, 餘勁 and 斷嶽. */
	@GameTest(maxTicks = 40)
	public void heavyRoad(final GameTestHelper helper) {
		ServerPlayer player = MockHunter.in(helper);
		Zombie struck = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 2, 1));
		Zombie near = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 2, 2));
		Zombie far = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(7, 2, 7));
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			near.setItemSlot(slot, ItemStack.EMPTY);
		}
		struck.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
		DamageSource blow = player.damageSources().playerAttack(player);
		SkillService.set(player, with());
		helper.assertTrue(StrengthPerks.chargeTime(player, 20.0F) == 20.0F && StrengthPerks.staggerTicks(player, 16) == 16
			&& StrengthPerks.armourBreak(player, struck, blow, 10.0F) == 10.0F && StrengthPerks.split(player, struck) == 0, "without the road nothing changes");

		SkillService.set(player, with(StrengthPerks.WIND_UP, StrengthPerks.AVALANCHE, StrengthPerks.ARMOUR_BREAK, StrengthPerks.REBOUND, StrengthPerks.SPLITTER));
		helper.assertTrue(StrengthPerks.chargeTime(player, 20.0F) == 17.0F, "蓄勢: a heavy blow charges 15% sooner");
		helper.assertTrue(StrengthPerks.staggerTicks(player, 16) == 24, "崩山: a full charge staggers half as long again");
		float through = StrengthPerks.armourBreak(player, struck, blow, 10.0F);
		helper.assertTrue(through > 10.0F, "破甲: against armour a heavy blow goes in deeper: " + through);
		SkillService.set(player, with(StrengthPerks.ARMOUR_BREAK));
		net.minecraft.world.entity.LivingEntity bare = helper.spawn(EntityTypes.PIG, new BlockPos(5, 2, 1));
		helper.assertTrue(bare.getArmorValue() == 0 && StrengthPerks.armourBreak(player, bare, blow, 10.0F) == 10.0F, "and against none, no deeper");

		SkillService.set(player, with(StrengthPerks.REBOUND, StrengthPerks.SPLITTER));
		StaminaService.spend(player, 50.0F);
		float before = StaminaService.get(player);
		StrengthPerks.landed(player);
		helper.assertTrue(Math.abs(StaminaService.get(player) - before - StrengthPerks.REBOUND_STAMINA) < 1.0E-3, "餘勁: a heavy blow that lands gives six stamina back");
		int rocked = StrengthPerks.split(player, struck);
		helper.assertTrue(rocked == 1 && StaggerService.staggered(near) && !StaggerService.staggered(far) && !StaggerService.staggered(struck),
			"斷嶽: the foes round the struck one are rocked, not those further off: " + rocked);
		helper.succeed();
	}
}
