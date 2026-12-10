package life.shizune.mistinn.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.ClipboardManager;
import java.nio.ByteBuffer;
import org.lwjgl.sdl.SDLClipboard;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Copying a long text crashed the game (MC-313113): the clipboard's text was encoded on LWJGL's small thread stack, which
 * a book or a long command outgrows. It is encoded off the stack now, in memory sized to the text, and freed after.
 */
@Mixin(ClipboardManager.class)
public abstract class ClipboardSizeMixin {
	@WrapOperation(method = "setClipboard", at = @At(value = "INVOKE", target = "Lorg/lwjgl/sdl/SDLClipboard;SDL_SetClipboardText(Ljava/lang/CharSequence;)Z"))
	private boolean mistinn$offTheStack(final CharSequence text, final Operation<Boolean> original) {
		ByteBuffer utf8 = MemoryUtil.memUTF8(text);
		try {
			return SDLClipboard.SDL_SetClipboardText(utf8);
		} finally {
			MemoryUtil.memFree(utf8);
		}
	}
}
