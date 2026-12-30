package life.shizune.mistinn.thorn;

import life.shizune.mistinn.registry.ThornSounds;
import net.minecraft.sounds.SoundEvent;

/** What is heard of the thorncrown that no move of its brings with it. */
enum ThornSay {
	HARDENS(ThornSounds.HARDENS), SHATTERS(ThornSounds.SHATTERS), SPLINTERS(ThornSounds.SPLINTERS), GROWL(ThornSounds.GROWL), PLANTED(ThornSounds.PLANTED);

	final SoundEvent sound;

	ThornSay(final SoundEvent sound) {
		this.sound = sound;
	}
}
