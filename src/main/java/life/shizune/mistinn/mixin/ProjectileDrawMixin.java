package life.shizune.mistinn.mixin;

import java.util.List;
import life.shizune.mistinn.grid.GridAmmo;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** As soon as a shot is drawn, what it spent of arrows carried in the grid is taken from there ({@link GridAmmo}). */
@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileDrawMixin {
	@Inject(method = "draw", at = @At("RETURN"))
	private static void mistinn$settleGrid(final ItemStack weapon, final ItemStack ammo, final LivingEntity shooter, final CallbackInfoReturnable<List<ItemStack>> cir) {
		if (shooter instanceof ServerPlayer player) {
			GridAmmo.settle(player);
		}
	}
}
