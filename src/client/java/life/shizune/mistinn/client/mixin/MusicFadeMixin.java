package life.shizune.mistinn.client.mixin;

import life.shizune.mistinn.client.music.MistinnMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.Music;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The music manager plays music the mod's way (see {@link MistinnMusic}): what it starts is made into a piece that rises
 * in, and the mod's loops go round without a seam; where it would cut a piece off to play another, the piece falls away
 * instead, and the next comes once it is gone. A looping piece never ends by itself, so it gives way to any other
 * music wanted; wanted again while it falls, it rises back.
 */
@Mixin(MusicManager.class)
public abstract class MusicFadeMixin {
	@Shadow
	private SoundInstance currentMusic;

	@Inject(method = "getCurrentMusicTranslationKey", at = @At("RETURN"), cancellable = true)
	private void mistinn$oneNameForBothParts(final CallbackInfoReturnable<String> cir) {
		String key = cir.getReturnValue();
		// a piece's opening is a file of its own, and still the same piece
		if (key != null && key.startsWith("mistinn.music/") && key.endsWith("_intro")) {
			cir.setReturnValue(key.substring(0, key.length() - "_intro".length()));
		}
	}

	@Redirect(method = "startPlaying", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
		target = "Lnet/minecraft/client/sounds/MusicManager;currentMusic:Lnet/minecraft/client/resources/sounds/SoundInstance;"))
	private void mistinn$asItPlays(final MusicManager self, final SoundInstance made) {
		this.currentMusic = MistinnMusic.of(made);
	}

	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;stop(Lnet/minecraft/client/resources/sounds/SoundInstance;)V"))
	private void mistinn$fallAway(final SoundManager sounds, final SoundInstance music) {
		if (music instanceof MistinnMusic ours && !Minecraft.getInstance().isPaused()) {
			ours.fallAway();
		} else {
			sounds.stop(music);
		}
	}

	@Inject(method = "canReplace", at = @At("HEAD"), cancellable = true)
	private static void mistinn$giveWay(final Music music, final SoundInstance current, final CallbackInfoReturnable<Boolean> cir) {
		if (!(current instanceof MistinnMusic ours)) {
			return;
		}
		if (music.sound().value().location().equals(current.getIdentifier())) {
			// the same piece wanted: it plays on (and rises back if it was falling away)
			ours.keep();
			cir.setReturnValue(false);
		} else if (ours.loops()) {
			cir.setReturnValue(true);
		}
	}
}
