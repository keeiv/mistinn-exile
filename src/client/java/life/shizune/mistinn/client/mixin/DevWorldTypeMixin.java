package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.dev.DevWorld;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Choosing the developer world chooses creative with it; passing it by on the way to another type gives back the mode there was. */
@Mixin(WorldCreationUiState.class)
public abstract class DevWorldTypeMixin {
	@Unique
	private WorldCreationUiState.@Nullable SelectedGameMode mistinn$before;

	@Shadow
	public abstract WorldCreationUiState.SelectedGameMode getGameMode();

	@Shadow
	public abstract void setGameMode(WorldCreationUiState.SelectedGameMode gameMode);

	@Inject(method = "setWorldType", at = @At("TAIL"))
	private void mistinn$creative(final WorldCreationUiState.WorldTypeEntry type, final CallbackInfo ci) {
		boolean developer = type.preset() != null && type.preset().is(DevWorld.PRESET);
		if (developer && this.mistinn$before == null) {
			this.mistinn$before = this.getGameMode();
			this.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
		} else if (!developer && this.mistinn$before != null) {
			this.setGameMode(this.mistinn$before);
			this.mistinn$before = null;
		}
	}
}
