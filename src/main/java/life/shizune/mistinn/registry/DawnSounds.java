package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The dawnmane's voice, the noise its plate makes, and what its light sounds like. How loud each is lies in the list of sounds. */
public final class DawnSounds {
	public static final SoundEvent HOWL = register("entity.dawnmane.howl", 160);
	/** The one it calls them with, which is shorter than the one it calls with by itself. */
	public static final SoundEvent CALL = register("entity.dawnmane.call", 160);
	public static final SoundEvent ROAR = register("entity.dawnmane.roar", 128);
	public static final SoundEvent CRY = register("entity.dawnmane.cry", 128);
	public static final SoundEvent BARK = register("entity.dawnmane.bark", 64);
	public static final SoundEvent GROWL = register("entity.dawnmane.growl", 56);
	public static final SoundEvent BITE = register("entity.dawnmane.bite", 48);
	public static final SoundEvent STRAIN = register("entity.dawnmane.strain", 56);
	public static final SoundEvent HURT = register("entity.dawnmane.hurt", 64);
	public static final SoundEvent WHINE = register("entity.dawnmane.whine", 40);
	public static final SoundEvent PANTS = register("entity.dawnmane.pants", 40);
	public static final SoundEvent BREATH_IN = register("entity.dawnmane.breath_in", 40);
	public static final SoundEvent BREATH_OUT = register("entity.dawnmane.breath_out", 40);
	public static final SoundEvent SNIFFS = register("entity.dawnmane.sniffs", 32);
	public static final SoundEvent SNORTS = register("entity.dawnmane.snorts", 40);
	public static final SoundEvent FALL = register("entity.dawnmane.fall", 112);
	public static final SoundEvent RATTLES = register("entity.dawnmane.rattles", 56);
	public static final SoundEvent LIFTS = register("entity.dawnmane.lifts", 56);
	public static final SoundEvent SCRAPES = register("entity.dawnmane.scrapes", 56);
	public static final SoundEvent STEP = register("entity.dawnmane.step", 48);
	public static final SoundEvent SICKLE = register("entity.dawnmane.sickle", 64);
	public static final SoundEvent CLANGS = register("entity.dawnmane.clangs", 40);
	public static final SoundEvent PRINTS = register("entity.dawnmane.prints", 40);
	public static final SoundEvent KINDLES = register("entity.dawnmane.kindles", 64);
	public static final SoundEvent SNUFFED = register("entity.dawnmane.snuffed", 48);
	public static final SoundEvent GOES = register("entity.dawnmane.goes", 80);
	public static final SoundEvent STOPS = register("entity.dawnmane.stops", 64);
	public static final SoundEvent LEAPS = register("entity.dawnmane.leaps", 56);
	public static final SoundEvent IGNITES = register("entity.dawnmane.ignites", 112);
	/** All of its plates coming open one row after another, and what was under them. */
	public static final SoundEvent OPENS = register("entity.dawnmane.opens", 112);
	public static final SoundEvent GUTTERS = register("entity.dawnmane.gutters", 80);
	public static final SoundEvent GATHERS = register("entity.dawnmane.gathers", 128);
	public static final SoundEvent DAYBREAK = register("entity.dawnmane.daybreak", 160);
	public static final SoundEvent BREAKS = register("entity.dawnmane.breaks", 72);

	/** A howl that comes to nothing, and the last of its breath. */
	public static final SoundEvent FAILS = register("entity.dawnmane.fails", 80);
	public static final SoundEvent LAST = register("entity.dawnmane.last", 48);

	private DawnSounds() {
	}

	private static SoundEvent register(final String name, final int reach) {
		Identifier id = Mistinn.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, reach));
	}

	public static void init() {
	}
}
