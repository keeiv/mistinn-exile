package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.registry.MistinnAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The open recipe book recounts what a hunter has only when the inventory says it changed; a change to the pockets,
 * the rig or the backpack (synced as a new grid) says so too, so its craftable marks follow the grid as it changes.
 */
@Mixin(RecipeBookComponent.class)
public abstract class RecipeBookGridMixin {
	@Unique
	private Object mistinn$lastGrid;

	@Inject(method = "tick", at = @At("HEAD"))
	private void mistinn$gridChanged(final CallbackInfo ci) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		Object grid = player.getAttached(MistinnAttachments.GRID);
		if (grid != this.mistinn$lastGrid) {
			if (this.mistinn$lastGrid != null) {
				player.getInventory().setChanged();
			}
			this.mistinn$lastGrid = grid;
		}
	}
}
