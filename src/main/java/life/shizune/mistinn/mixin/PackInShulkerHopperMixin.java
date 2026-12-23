package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import life.shizune.mistinn.grid.GridLogic;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Nor does a hopper put a pack with things in it into a shulker box. */
@Mixin(ShulkerBoxBlockEntity.class)
public abstract class PackInShulkerHopperMixin {
	@ModifyReturnValue(method = "canPlaceItemThroughFace", at = @At("RETURN"))
	private boolean mistinn$notAFullPack(final boolean fits, final int slot, final ItemStack stack, final @Nullable Direction direction) {
		return fits && !GridLogic.holdsThings(stack);
	}
}
