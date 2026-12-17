package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The great beasts' voices and the sounds of their moves. */
public final class HuntSounds {
	public static final SoundEvent CINDERBACK_AMBIENT = register("entity.cinderback.ambient");
	public static final SoundEvent CINDERBACK_HURT = register("entity.cinderback.hurt");
	public static final SoundEvent CINDERBACK_DEATH = register("entity.cinderback.death");
	public static final SoundEvent CINDERBACK_STEP = register("entity.cinderback.step");
	public static final SoundEvent CINDERBACK_ROAR = register("entity.cinderback.roar");
	public static final SoundEvent CINDERBACK_SPEW = register("entity.cinderback.spew");
	public static final SoundEvent CINDERBACK_ERUPT = register("entity.cinderback.erupt");
	public static final SoundEvent GRINDMAW_AMBIENT = register("entity.grindmaw.ambient");
	public static final SoundEvent GRINDMAW_HURT = register("entity.grindmaw.hurt");
	public static final SoundEvent GRINDMAW_DEATH = register("entity.grindmaw.death");
	public static final SoundEvent GRINDMAW_STEP = register("entity.grindmaw.step");
	public static final SoundEvent GRINDMAW_ROAR = register("entity.grindmaw.roar");
	public static final SoundEvent GRINDMAW_DIG = register("entity.grindmaw.dig");
	public static final SoundEvent GRINDMAW_EMERGE = register("entity.grindmaw.emerge");

	private HuntSounds() {
	}

	/** The shared bodies, and the five voices each has (its kinds speak in them, a rarer one deeper). */
	public static final java.util.List<String> BODIES = java.util.List.of("heavyfoot", "wingclaw", "furfang", "swiftfang", "longscale", "shellback",
		"jointleg", "leaper", "elder");
	public static final java.util.List<String> VOICES = java.util.List.of("ambient", "hurt", "death", "step", "roar");
	private static final java.util.Map<String, SoundEvent> BODY = new java.util.HashMap<>();
	private static final java.util.Set<String> MISSING = java.util.concurrent.ConcurrentHashMap.newKeySet();

	static {
		for (String body : BODIES) {
			for (String voice : VOICES) {
				BODY.put(body + "." + voice, register("entity." + body + "." + voice));
			}
		}
	}

	/** One of a shared body's voices; a voice it does not have is its roar, and said once in the log, never a crash. */
	public static SoundEvent body(final String body, final String voice) {
		SoundEvent sound = BODY.get(body + "." + voice);
		if (sound != null) {
			return sound;
		}
		if (MISSING.add(body + "." + voice)) {
			Mistinn.LOGGER.warn("no voice {} for {}: its roar is used", voice, body);
		}
		SoundEvent roar = BODY.get(body + ".roar");
		if (roar == null) {
			throw new IllegalArgumentException("no body " + body);
		}
		return roar;
	}

	private static SoundEvent register(final String name) {
		Identifier id = Mistinn.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void init() {
		// loading the class registers the fields above
	}
}
