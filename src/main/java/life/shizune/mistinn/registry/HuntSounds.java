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

	private static SoundEvent register(final String name) {
		Identifier id = Mistinn.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void init() {
		// loading the class registers the fields above
	}
}
