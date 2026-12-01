package life.shizune.mistinn.client.sound;

import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

/**
 * The sound device's own filters and ring, through OpenAL's effects extension: one low-pass filter for what reaches the
 * listener straight, one for what goes into the ring, and one ring (a reverb in an effect slot) shared by every sound.
 * A filter or a ring set on a sound is copied onto it there and then, so the same two filters serve every sound in turn,
 * each set again before it is handed over; and the ring takes new numbers only when it is put back into its slot.
 *
 * <p>Made each time the device is opened (it is again after a resource reload, or a change of speakers) and forgotten
 * when it closes: the old ones go with it. A device without the extension, or that lends no sound a way into a ring,
 * is left as it is, and so is every sound on it. Everything that touches a sound is done on the sound thread; a call
 * queued before the device was opened again finds its numbers out of date and does nothing.
 */
final class Efx {
	private static volatile boolean ready;
	private static volatile boolean ringing;
	private static volatile int opened;
	private static int direct;
	private static int send;
	private static int effect;
	private static int slot;
	private static boolean eax;
	/** How many times a call to the device has come back with an error; a test expects none. */
	private static volatile int errors;

	private Efx() {
	}

	/** Whether the filters are there to be used; false on a device without them, or before one is open. */
	static boolean ready() {
		return ready;
	}

	/** Whether the ring is there too (the device lends sounds a way into it). */
	static boolean ringing() {
		return ringing;
	}

	/** Which opening of the device the filters belong to, to tell a call queued before a reopening. */
	static int opened() {
		return opened;
	}

	/** How many errors the device has given back to these calls. */
	static int errors() {
		return errors;
	}

	/** Makes the filters and the ring on the device just opened, if it has the extension. */
	static void open() {
		ready = false;
		ringing = false;
		opened++;
		try {
			long context = ALC10.alcGetCurrentContext();
			long device = context == 0L ? 0L : ALC10.alcGetContextsDevice(context);
			if (device == 0L || !ALC10.alcIsExtensionPresent(device, "ALC_EXT_EFX")) {
				return;
			}
			AL10.alGetError();
			direct = EXTEfx.alGenFilters();
			EXTEfx.alFilteri(direct, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
			send = EXTEfx.alGenFilters();
			EXTEfx.alFilteri(send, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
			if (AL10.alGetError() != AL10.AL_NO_ERROR) {
				return;
			}
			ready = true;
			if (ALC10.alcGetInteger(device, EXTEfx.ALC_MAX_AUXILIARY_SENDS) < 1) {
				return;
			}
			effect = EXTEfx.alGenEffects();
			EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_EAXREVERB);
			eax = AL10.alGetError() == AL10.AL_NO_ERROR;
			if (!eax) {
				EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_REVERB);
			}
			slot = EXTEfx.alGenAuxiliaryEffectSlots();
			EXTEfx.alAuxiliaryEffectSlotf(slot, EXTEfx.AL_EFFECTSLOT_GAIN, 0.0F);
			EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_AUXILIARY_SEND_AUTO, AL10.AL_TRUE);
			EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_EFFECT, effect);
			ringing = AL10.alGetError() == AL10.AL_NO_ERROR;
		} catch (RuntimeException | LinkageError e) {
			// a device or a driver that only says it has the extension: left as it is
			ready = false;
			ringing = false;
		}
	}

	/** Forgets the filters and the ring as the device closes; they close with it. */
	static void close() {
		ready = false;
		ringing = false;
		opened++;
	}

	/** Gives the shared ring the numbers of the place the listener is in. On the sound thread. */
	static void ring(final Reverb reverb, final int when) {
		if (!ringing || when != opened) {
			return;
		}
		if (eax) {
			EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_DENSITY, reverb.density());
			EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_DIFFUSION, reverb.diffusion());
			EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_GAIN, 0.32F);
			EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_GAINHF, 0.89F);
			EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_DECAY_TIME, reverb.decay());
			EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_DECAY_HFRATIO, reverb.decayHf());
			EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_REFLECTIONS_GAIN, reverb.reflections());
			EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_REFLECTIONS_DELAY, reverb.reflectionsDelay());
			EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_LATE_REVERB_GAIN, reverb.late());
			EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_LATE_REVERB_DELAY, reverb.lateDelay());
			EXTEfx.alEffectf(effect, EXTEfx.AL_EAXREVERB_AIR_ABSORPTION_GAINHF, 0.994F);
			EXTEfx.alEffecti(effect, EXTEfx.AL_EAXREVERB_DECAY_HFLIMIT, AL10.AL_TRUE);
		} else {
			EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DENSITY, reverb.density());
			EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DIFFUSION, reverb.diffusion());
			EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAIN, 0.32F);
			EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAINHF, 0.89F);
			EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DECAY_TIME, reverb.decay());
			EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DECAY_HFRATIO, reverb.decayHf());
			EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_REFLECTIONS_GAIN, reverb.reflections());
			EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_REFLECTIONS_DELAY, reverb.reflectionsDelay());
			EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_GAIN, reverb.late());
			EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_DELAY, reverb.lateDelay());
			EXTEfx.alEffecti(effect, EXTEfx.AL_REVERB_DECAY_HFLIMIT, AL10.AL_TRUE);
		}
		// the slot holds a copy: the new numbers take only when the effect is put back
		EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_EFFECT, effect);
		EXTEfx.alAuxiliaryEffectSlotf(slot, EXTEfx.AL_EFFECTSLOT_GAIN, reverb.wet());
		check();
	}

	/** Sets how one sound is muffled and how much of it rings. On the sound thread. */
	static void hear(final int source, final Muffle muffle, final int when) {
		if (!ready || when != opened) {
			return;
		}
		EXTEfx.alFilterf(direct, EXTEfx.AL_LOWPASS_GAIN, muffle.gain());
		EXTEfx.alFilterf(direct, EXTEfx.AL_LOWPASS_GAINHF, muffle.gainHf());
		AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, direct);
		if (ringing) {
			EXTEfx.alFilterf(send, EXTEfx.AL_LOWPASS_GAIN, muffle.sendGain());
			EXTEfx.alFilterf(send, EXTEfx.AL_LOWPASS_GAINHF, muffle.sendGainHf());
			into(source, slot, send);
		}
		check();
	}

	/** Takes every filter and the ring off one sound, as the game itself plays it. On the sound thread. */
	static void plain(final int source, final int when) {
		if (!ready || when != opened) {
			return;
		}
		AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, EXTEfx.AL_FILTER_NULL);
		if (ringing) {
			into(source, EXTEfx.AL_EFFECTSLOT_NULL, EXTEfx.AL_FILTER_NULL);
		}
		check();
	}

	/** A sound's first way into a ring, through a filter (or into none, through none). */
	private static void into(final int source, final int target, final int filter) {
		AL11.alSource3i(source, EXTEfx.AL_AUXILIARY_SEND_FILTER, target, 0, filter);
	}

	private static void check() {
		if (AL10.alGetError() != AL10.AL_NO_ERROR) {
			errors++;
		}
	}
}
