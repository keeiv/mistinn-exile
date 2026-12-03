package life.shizune.mistinn.client.mixin;

import com.mojang.blaze3d.platform.Window;
import java.io.InputStream;
import java.util.List;
import life.shizune.mistinn.client.look.WindowLook;
import net.minecraft.server.packs.resources.IoSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The window's icon is the mod's bell, on every system the game sets an icon on. */
@Mixin(Window.class)
public abstract class WindowIconMixin {
	@ModifyArg(method = "setIcon(Lnet/minecraft/server/packs/PackMetadataResources;Lcom/mojang/blaze3d/platform/IconSet;)V",
		at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;setIcon(Ljava/util/List;)V"))
	private List<IoSupplier<InputStream>> mistinn$ourIcon(final List<IoSupplier<InputStream>> icons) {
		return WindowLook.icons();
	}
}
