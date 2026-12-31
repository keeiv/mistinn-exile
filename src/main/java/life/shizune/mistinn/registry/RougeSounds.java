package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The rougeveil's voice, and what its silks, its nine tails and its porcelain sound like. How loud each is lies in the list of sounds. */
public final class RougeSounds {
	/** All of its song, up from its chest to one long high note; and only the end of that, as from further away. */
	public static final SoundEvent SONG = register("entity.rougeveil.song", 160);
	public static final SoundEvent CALL = register("entity.rougeveil.call", 160);
	public static final SoundEvent ROAR = register("entity.rougeveil.roar", 128);
	public static final SoundEvent YIPS = register("entity.rougeveil.yips", 64);
	public static final SoundEvent PURR = register("entity.rougeveil.purr", 48);
	public static final SoundEvent HURT = register("entity.rougeveil.hurt", 64);
	public static final SoundEvent BREATH_IN = register("entity.rougeveil.breath_in", 40);
	public static final SoundEvent BREATH_OUT = register("entity.rougeveil.breath_out", 40);
	public static final SoundEvent SNORTS = register("entity.rougeveil.snorts", 40);
	/** Everything it has coming open, and going shut again. */
	public static final SoundEvent OPENS = register("entity.rougeveil.opens", 96);
	public static final SoundEvent FOLDS = register("entity.rougeveil.folds", 64);
	public static final SoundEvent SHIVERS = register("entity.rougeveil.shivers", 40);
	/** One of its tails through the air, and all nine one after another. */
	public static final SoundEvent SWEEPS = register("entity.rougeveil.sweeps", 64);
	public static final SoundEvent NINE = register("entity.rougeveil.nine", 80);
	/** Petals going by, petals drawn together, and the light in them. */
	public static final SoundEvent PETALS = register("entity.rougeveil.petals", 56);
	public static final SoundEvent GATHERS = register("entity.rougeveil.gathers", 64);
	public static final SoundEvent FLARES = register("entity.rougeveil.flares", 64);
	public static final SoundEvent CLINKS = register("entity.rougeveil.clinks", 40);
	public static final SoundEvent STEP = register("entity.rougeveil.step", 40);
	/** A song that comes to nothing, and the last of its breath. */
	public static final SoundEvent FAILS = register("entity.rougeveil.fails", 112);
	public static final SoundEvent LAST = register("entity.rougeveil.last", 48);

	private RougeSounds() {
	}

	private static SoundEvent register(final String name, final int reach) {
		Identifier id = Mistinn.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, reach));
	}

	public static void init() {
	}
}
