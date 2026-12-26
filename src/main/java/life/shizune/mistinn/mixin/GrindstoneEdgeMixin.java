package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.mistinn.edge.Edge;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Whatever comes off a grindstone comes off it sharp. */
@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneEdgeMixin {
	@ModifyReturnValue(method = "computeResult", at = @At("RETURN"))
	private ItemStack mistinn$sharpen(final ItemStack result) {
		if (!result.isEmpty()) {
			Edge.sharpen(result);
		}
		return result;
	}
}
