package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.mistinn.grid.GridLogic;
import net.minecraft.world.inventory.ShulkerBoxSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A pack with things in it goes into no shulker box: carried in a pack in its turn, there would be no end to what fits. */
@Mixin(ShulkerBoxSlot.class)
public abstract class PackInShulkerSlotMixin {
	@ModifyReturnValue(method = "mayPlace", at = @At("RETURN"))
	private boolean mistinn$notAFullPack(final boolean fits, final ItemStack stack) {
		return fits && !GridLogic.holdsThings(stack);
	}
}
