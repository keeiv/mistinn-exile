package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The starwake's voice, and what its iron and the fire in that sound like. How loud each is lies in the list of sounds. */
public final class StarSounds {
	public static final SoundEvent ROAR = register("entity.starwake.roar", 144);
	public static final SoundEvent CRY = register("entity.starwake.cry", 80);
	public static final SoundEvent HURT = register("entity.starwake.hurt", 72);
	public static final SoundEvent LAST = register("entity.starwake.last", 64);
	public static final SoundEvent BREATH_IN = register("entity.starwake.breath_in", 40);
	public static final SoundEvent BREATH_OUT = register("entity.starwake.breath_out", 40);
	/** What is in it coming up to where it will burn, letting go, burning, and going out. */
	public static final SoundEvent SPOOLS = register("entity.starwake.spools", 80);
	public static final SoundEvent LIGHTS = register("entity.starwake.lights", 112);
	public static final SoundEvent BURNS = register("entity.starwake.burns", 96);
	public static final SoundEvent CUTS = register("entity.starwake.cuts", 96);
	/** It has gone by, and this comes after it. */
	public static final SoundEvent CRACKS = register("entity.starwake.cracks", 128);
	/** The edge of its blades lighting up, the whole of them through the air, into the ground, and along it. */
	public static final SoundEvent GLINTS = register("entity.starwake.glints", 64);
	public static final SoundEvent SWINGS = register("entity.starwake.swings", 64);
	public static final SoundEvent STRIKES = register("entity.starwake.strikes", 80);
	public static final SoundEvent DRAGS = register("entity.starwake.drags", 80);
	public static final SoundEvent DRAWS = register("entity.starwake.draws", 72);
	public static final SoundEvent CHOKES = register("entity.starwake.chokes", 80);
	/** What comes down out of the sky, and when it is there. */
	public static final SoundEvent FALLS = register("entity.starwake.falls", 160);
	public static final SoundEvent LANDS = register("entity.starwake.lands", 192);
	public static final SoundEvent STEP = register("entity.starwake.step", 40);

	private StarSounds() {
	}

	private static SoundEvent register(final String name, final int reach) {
		Identifier id = Mistinn.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, reach));
	}

	public static void init() {
	}
}
