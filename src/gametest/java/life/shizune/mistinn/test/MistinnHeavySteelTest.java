package life.shizune.mistinn.test;

import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** A better metal is worth having in every branch: none falls far behind another as the materials go up. */
public final class MistinnHeavySteelTest {
	@GameTest
	public void everyBranchGrowsWithItsMetal(final GameTestHelper helper) {
		for (WeaponStyle style : WeaponStyle.values()) {
			helper.assertTrue(style.damage(WeaponMaterial.IRON) == style.baseDamage + 2.0, "iron is as it was for " + style);
			double last = 0.0;
			for (WeaponMaterial material : new WeaponMaterial[] {WeaponMaterial.WOOD, WeaponMaterial.STONE, WeaponMaterial.IRON, WeaponMaterial.DIAMOND,
				WeaponMaterial.NETHERITE, WeaponMaterial.CARBON_GOLD, WeaponMaterial.LIBERATED}) {
				helper.assertTrue(style.damage(material) > last, style + " hits harder in " + material);
				last = style.damage(material);
			}
			// the fist's one point counts in every blow
			double gain = (style.damage(WeaponMaterial.LIBERATED) + 1.0) / (style.damage(WeaponMaterial.IRON) + 1.0);
			helper.assertTrue(gain > 1.5 && gain < 1.85, style + " gains " + gain + " from iron to the best");
		}
		helper.succeed();
	}
}
