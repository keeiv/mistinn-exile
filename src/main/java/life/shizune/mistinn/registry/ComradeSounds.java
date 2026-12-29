package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** 弒神笛γ struck with and blown, what the three of them play between them, and what can be heard of them besides. How loud each is lies in the list of sounds. */
public final class ComradeSounds {
	public static final SoundEvent HORN_HIT_LOW = register("comrade.horn.hit_low", 48);
	public static final SoundEvent HORN_HIT_MID = register("comrade.horn.hit_mid", 48);
	public static final SoundEvent HORN_HIT_HIGH = register("comrade.horn.hit_high", 48);
	public static final SoundEvent HORN_SWING = register("comrade.horn.swing", 24);
	public static final SoundEvent HORN_SET = register("comrade.horn.set", 24);
	public static final SoundEvent HORN_BREATH = register("comrade.horn.breath", 24);
	public static final SoundEvent HORN_BROKEN = register("comrade.horn.broken", 48);
	public static final SoundEvent HORN_WIND = register("comrade.horn.wind", 48);
	public static final SoundEvent SONG_EDGE_A = register("comrade.song.edge_a", 64);
	public static final SoundEvent SONG_ECHO_A = register("comrade.song.echo_a", 64);
	public static final SoundEvent SONG_BREATH_A = register("comrade.song.breath_a", 64);
	public static final SoundEvent SONG_LIMB_A = register("comrade.song.limb_a", 64);
	public static final SoundEvent SONG_STAND_A = register("comrade.song.stand_a", 64);
	public static final SoundEvent SONG_GUARD_B = register("comrade.song.guard_b", 64);
	public static final SoundEvent SONG_GUARD_C = register("comrade.song.guard_c", 64);
	public static final SoundEvent SONG_EASE_B = register("comrade.song.ease_b", 64);
	public static final SoundEvent SONG_EASE_C = register("comrade.song.ease_c", 64);
	public static final SoundEvent SONG_BUG_B = register("comrade.song.bug_b", 64);
	public static final SoundEvent SONG_GRACE_B = register("comrade.song.grace_b", 64);
	public static final SoundEvent SONG_WARD_C = register("comrade.song.ward_c", 64);
	public static final SoundEvent SONG_MEND_C = register("comrade.song.mend_c", 64);
	public static final SoundEvent DUET = register("comrade.song.duet", 64);
	public static final SoundEvent GREAT_A = register("comrade.great.a", 64);
	public static final SoundEvent GREAT_B = register("comrade.great.b", 64);
	public static final SoundEvent GREAT_C = register("comrade.great.c", 64);
	public static final SoundEvent GREAT_A_BLADE = register("comrade.great.a_blade", 64);
	public static final SoundEvent GREAT_B_ARROW = register("comrade.great.b_arrow", 64);
	public static final SoundEvent GREAT_C_SHIELD = register("comrade.great.c_shield", 64);
	public static final SoundEvent GREAT_FOURTH = register("comrade.great.fourth", 96);
	public static final SoundEvent GREAT_LOST = register("comrade.great.lost", 64);
	public static final SoundEvent DOWN = register("comrade.body.down", 32);
	public static final SoundEvent UP = register("comrade.body.up", 32);
	public static final SoundEvent REACH = register("comrade.body.reach", 32);
	public static final SoundEvent DRINK = register("comrade.body.drink", 32);
	public static final SoundEvent WHET = register("comrade.body.whet", 32);
	public static final SoundEvent MEND = register("comrade.body.mend", 32);

	private ComradeSounds() {
	}

	/** Loads the class, so that everything in it is registered. */
	public static void init() {
	}

	private static SoundEvent register(final String name, final int range) {
		Identifier id = Mistinn.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, range));
	}
}
