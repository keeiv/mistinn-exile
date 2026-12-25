package life.shizune.mistinn.weapon.flow;

import life.shizune.mistinn.weapon.WeaponMaterial;
import net.minecraft.world.item.Item;

/** 刀鞘: worn at the hip in a place of its own ({@link life.shizune.mistinn.grid.GridInventory#scabbard}), and any long sword goes into it. */
public class ScabbardItem extends Item {
	public final WeaponMaterial material;

	public ScabbardItem(final WeaponMaterial material, final Properties properties) {
		super(properties);
		this.material = material;
	}
}
