package life.shizune.mistinn.mixin;

import life.shizune.mistinn.grid.GridAmmo;
import life.shizune.mistinn.weapon.bow.BowString;
import life.shizune.mistinn.weapon.bow.HuntingBowItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Outside creative mode the vanilla storage slots go unused, so a bow that finds nothing in hand or on the hotbar looks
 * in the pockets, the rig and the backpack ({@link GridAmmo}). A hunting bow takes the kind its hunter has settled on.
 */
@Mixin(Player.class)
public abstract class PlayerProjectileMixin {
	@Inject(method = "getProjectile", at = @At("RETURN"), cancellable = true)
	private void mistinn$fromGrid(final ItemStack weapon, final CallbackInfoReturnable<ItemStack> cir) {
		if (weapon.getItem() instanceof HuntingBowItem) {
			ItemStack settled = BowString.pick((Player) (Object) this, cir.getReturnValue());
			if (settled != cir.getReturnValue()) {
				cir.setReturnValue(settled);
				return;
			}
		}
		if (!cir.getReturnValue().isEmpty() || !(weapon.getItem() instanceof ProjectileWeaponItem shooter)) {
			return;
		}
		ItemStack found = GridAmmo.find((Player) (Object) this, shooter.getAllSupportedProjectiles());
		if (!found.isEmpty()) {
			cir.setReturnValue(found);
		}
	}
}
