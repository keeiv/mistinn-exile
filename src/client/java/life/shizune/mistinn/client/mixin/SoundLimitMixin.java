package life.shizune.mistinn.client.mixin;

import com.mojang.blaze3d.audio.Library;
import java.nio.IntBuffer;
import life.shizune.mistinn.fix.VanillaFixes;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Room for many more sounds at once (MC-1538). Vanilla asked OpenAL for no number of sources, took the device's
 * default (two hundred and fifty-five on OpenAL Soft), kept eight for streams and capped the rest at two hundred and
 * fifty-five; past that a new sound found no source and stayed silent, so a build full of humming blocks dropped
 * sounds at random. The context is now asked for {@value #SOURCES} sources, and the cap follows. A device that gives
 * fewer is taken at its word, as before. Switched by {@link VanillaFixes#SOUND_LIMIT}; read when the sound engine
 * starts or reloads.
 */
@Mixin(Library.class)
public abstract class SoundLimitMixin {
	/** Sources asked of the device. */
	@Unique
	private static final int SOURCES = 1024;
	/** ALC_MONO_SOURCES. */
	@Unique
	private static final int MONO_SOURCES = 0x1010;

	@Inject(method = "createAttributes", at = @At("RETURN"), cancellable = true)
	private void mistinn$askForMoreSources(final MemoryStack stack, final boolean enableHrtf, final CallbackInfoReturnable<IntBuffer> cir) {
		if (!VanillaFixes.on(VanillaFixes.SOUND_LIMIT)) {
			return;
		}
		IntBuffer vanilla = cir.getReturnValue();
		IntBuffer asked = stack.callocInt(vanilla.remaining() + 2);
		// copy each key and value up to the closing zero, then add the count
		for (int i = vanilla.position(); i + 1 < vanilla.limit() && vanilla.get(i) != 0; i += 2) {
			asked.put(vanilla.get(i)).put(vanilla.get(i + 1));
		}
		asked.put(MONO_SOURCES).put(SOURCES).put(0).flip();
		cir.setReturnValue(asked);
	}

	@ModifyConstant(method = "init", constant = @Constant(intValue = 255))
	private int mistinn$raiseTheCap(final int vanilla) {
		return VanillaFixes.on(VanillaFixes.SOUND_LIMIT) ? SOURCES : vanilla;
	}
}
