package life.shizune.mistinn.test;

import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.SpecialWeapon;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.world.item.ItemStack;
import static life.shizune.mistinn.test.MistinnCombatTest.check;

/** The combat test's numbers as the design writes them: charges, strength, costs and each weapon's shape. */
public final class CombatNumbers {
	private CombatNumbers() {
	}

	static void numbersAsWritten() {
		check(WeaponStyle.FLURRY.chargeTicks == 12 && WeaponStyle.SLASH.chargeTicks == 16 && WeaponStyle.THRUST.chargeTicks == 18
			&& WeaponStyle.REAP.chargeTicks == 20 && WeaponStyle.SMASH.chargeTicks == 24 && WeaponStyle.CLEAVE.chargeTicks == 26, "charge times by branch, as designed");
		check(near(HeavyNumbers.damage(10.0, 1.0F, 0), 20.0), "a full charge doubles the blow");
		check(near(HeavyNumbers.damage(10.0, 0.5F, 5), 18.0), "half a charge with five strength: 10 x 1.5 x 1.2");
		check(near(HeavyNumbers.heavyScale(10), 1.4), "strength adds 4% a point to a heavy blow");
		check(near(HeavyNumbers.burstDamage(4, 1.0F), 20.0), "the lantern's burst: (6 + 4) x 2");
		check(near(HeavyNumbers.cost(new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)), 1.0F), 22.0),
			"a full heavy slash costs twice the swing's 11 stamina");
		check(HeavyService.MIN_CHARGE == 0.3F, "under 30% charge nothing is let go");
		check(HeavyNumbers.shape(WeaponStyle.FLURRY, null).hits() == 2, "the dagger cuts twice");
		check(HeavyNumbers.shape(WeaponStyle.SMASH, SpecialWeapon.TIDE_MAUL).kind() == HeavyService.Kind.RING, "the tide maul tolls all around");
		check(HeavyNumbers.shape(WeaponStyle.THRUST, SpecialWeapon.LANTERN_STAFF).kind() == HeavyService.Kind.BURST, "the lantern staff bursts");
		check(SpecialWeapon.TIDE_MAUL.requirements.size() == 2 && SpecialWeapon.SNUFFER_HOOK.requirements.getFirst().achievement() != null,
			"the maul asks for two stats, the hook for the Snuffer first");
		check(AchievementService.SUNKEN_BELL.equals(SpecialWeapon.BELL_CLAPPER.requirements.getFirst().achievement()), "the clapper asks for the Sunken Bell first");
		check(AchievementService.RUST_WHEEL.equals(SpecialWeapon.RUST_RIM.requirements.getFirst().achievement())
			&& SpecialWeapon.RUST_RIM.requirements.get(1).stat() == life.shizune.mistinn.skill.Stat.CONSTITUTION, "the rim asks for the Rust Wheel first, then constitution");
		for (SpecialWeapon special : SpecialWeapon.values()) {
			check(net.minecraft.locale.Language.getInstance().has("tooltip.mistinn.special." + special.id), special.id + " says what its heavy blow does");
		}
	}

	static boolean near(final double a, final double b) {
		return Math.abs(a - b) < 1.0E-3;
	}
}
