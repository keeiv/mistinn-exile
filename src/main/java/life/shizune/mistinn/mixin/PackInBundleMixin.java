package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.mistinn.grid.GridLogic;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A pack with things in it goes into no bundle, as it goes into no shulker box. */
@Mixin(BundleContents.class)
public abstract class PackInBundleMixin {
	@ModifyReturnValue(method = "canItemBeInBundle", at = @At("RETURN"))
	private static boolean mistinn$notAFullPack(final boolean fits, final ItemStack stack) {
		return fits && !GridLogic.holdsThings(stack);
	}
}
