package life.shizune.mistinn.mixin;

import life.shizune.mistinn.edge.Edge;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A weapon mended at an anvil comes off it sharp as well; one only named or enchanted there does not. */
@Mixin(AnvilMenu.class)
public abstract class AnvilEdgeMixin {
	@Inject(method = "createResult", at = @At("TAIL"))
	private void mistinn$sharpen(final CallbackInfo ci) {
		AnvilMenu menu = (AnvilMenu) (Object) this;
		ItemStack input = menu.getSlot(AnvilMenu.INPUT_SLOT).getItem();
		ItemStack result = menu.getSlot(AnvilMenu.RESULT_SLOT).getItem();
		if (!result.isEmpty() && result.getDamageValue() < input.getDamageValue()) {
			Edge.sharpen(result);
		}
	}
}
