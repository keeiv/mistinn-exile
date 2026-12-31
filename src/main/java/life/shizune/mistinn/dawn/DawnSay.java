package life.shizune.mistinn.dawn;

import life.shizune.mistinn.registry.DawnSounds;
import net.minecraft.sounds.SoundEvent;

/** What is heard of the dawnmane that no move of its brings with it. */
enum DawnSay {
	CLANGS(DawnSounds.CLANGS), SNUFFED(DawnSounds.SNUFFED), BREAKS(DawnSounds.BREAKS), PRINTS(DawnSounds.PRINTS), KINDLES(DawnSounds.KINDLES), LEAPS(DawnSounds.LEAPS), GROWL(DawnSounds.GROWL);

	final SoundEvent sound;

	DawnSay(final SoundEvent sound) {
		this.sound = sound;
	}
}
