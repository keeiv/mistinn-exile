package life.shizune.mistinn.mixin;

import life.shizune.mistinn.grid.GridCrafting;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedItemContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * What the recipe book counts as a hunter's (on both sides: the book's craftable marks and the server's placing) takes
 * in the pockets, the rig and the backpack too ({@link GridCrafting}).
 */
@Mixin(Inventory.class)
public abstract class InventoryCraftingMixin {
	@Shadow
	@Final
	public Player player;

	@Inject(method = "fillStackedContents", at = @At("TAIL"))
	private void mistinn$countGrid(final StackedItemContents contents, final CallbackInfo ci) {
		GridCrafting.account(this.player, contents);
	}
}
