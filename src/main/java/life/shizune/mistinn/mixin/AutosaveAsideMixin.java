package life.shizune.mistinn.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import life.shizune.mistinn.fix.SaveAside;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;

/** The save made every five minutes writes its small files behind the server's back ({@link SaveAside}). */
@Mixin(MinecraftServer.class)
public abstract class AutosaveAsideMixin {
	@WrapMethod(method = "autoSave")
	private void mistinn$aside(final Operation<Void> autosave) {
		SaveAside.during(autosave::call);
	}
}
