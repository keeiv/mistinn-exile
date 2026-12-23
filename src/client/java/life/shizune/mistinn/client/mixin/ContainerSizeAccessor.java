package life.shizune.mistinn.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How large a container's window is, to know before it opens whether the gear beside it has room. */
@Mixin(AbstractContainerScreen.class)
public interface ContainerSizeAccessor {
	@Accessor("imageWidth")
	int mistinn$imageWidth();

	@Accessor("imageHeight")
	int mistinn$imageHeight();
}
