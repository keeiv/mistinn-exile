package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The thorncrown's voice and its thorns'. What its weight does to the ground is the same as any great beast's. */
public final class ThornSounds {
	public static final SoundEvent ROAR = register("entity.thorncrown.roar", 128);
	public static final SoundEvent SNARL = register("entity.thorncrown.snarl", 64);
	public static final SoundEvent GROWL = register("entity.thorncrown.growl", 56);
	public static final SoundEvent BITE = register("entity.thorncrown.bite", 48);
	public static final SoundEvent STRAIN = register("entity.thorncrown.strain", 56);
	public static final SoundEvent HURT = register("entity.thorncrown.hurt", 64);
	public static final SoundEvent BREATH_IN = register("entity.thorncrown.breath_in", 40);
	public static final SoundEvent BREATH_OUT = register("entity.thorncrown.breath_out", 40);
	public static final SoundEvent FALL = register("entity.thorncrown.fall", 112);
	public static final SoundEvent BRISTLES = register("entity.thorncrown.bristles", 56);
	public static final SoundEvent HARDENS = register("entity.thorncrown.hardens", 64);
	public static final SoundEvent PLANTED = register("entity.thorncrown.planted", 56);
	public static final SoundEvent SHATTERS = register("entity.thorncrown.shatters", 72);
	public static final SoundEvent SPLINTERS = register("entity.thorncrown.splinters", 48);

	private ThornSounds() {
	}

	private static SoundEvent register(final String name, final int reach) {
		Identifier id = Mistinn.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, reach));
	}

	public static void init() {
	}
}
