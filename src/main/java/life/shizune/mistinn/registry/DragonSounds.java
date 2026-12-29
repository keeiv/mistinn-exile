package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The white dragon's voices, what its body does to the ground it goes over, and the lamps about it. How loud each is lies in the list of sounds. */
public final class DragonSounds {
	public static final SoundEvent ROAR = register("entity.white_dragon.roar", 128);
	public static final SoundEvent ROAR_FAR = register("entity.white_dragon.roar_far", 160);
	public static final SoundEvent ROAR_SHORT = register("entity.white_dragon.roar_short", 112);
	public static final SoundEvent ROAR_LAST = register("entity.white_dragon.roar_last", 128);
	public static final SoundEvent BREATH_IN = register("entity.white_dragon.breath_in", 40);
	public static final SoundEvent BREATH_OUT = register("entity.white_dragon.breath_out", 40);
	public static final SoundEvent LOW_ASK = register("entity.white_dragon.low_ask", 56);
	public static final SoundEvent LOW_WARN = register("entity.white_dragon.low_warn", 56);
	public static final SoundEvent LOW_IMPATIENT = register("entity.white_dragon.low_impatient", 56);
	public static final SoundEvent LOW_KNOWS = register("entity.white_dragon.low_knows", 56);
	public static final SoundEvent LOW_UNSURE = register("entity.white_dragon.low_unsure", 56);
	public static final SoundEvent SNORT = register("entity.white_dragon.snort", 48);
	public static final SoundEvent BITE = register("entity.white_dragon.bite", 48);
	public static final SoundEvent BITE_MISS = register("entity.white_dragon.bite_miss", 48);
	public static final SoundEvent STRAIN = register("entity.white_dragon.strain", 48);
	public static final SoundEvent HURT = register("entity.white_dragon.hurt", 48);
	public static final SoundEvent STAGGER = register("entity.white_dragon.stagger", 64);
	public static final SoundEvent TOPPLE = register("entity.white_dragon.topple", 96);
	public static final SoundEvent BREAKS = register("entity.white_dragon.breaks", 96);
	public static final SoundEvent CHARGE_BREATH = register("entity.white_dragon.charge_breath", 64);
	public static final SoundEvent BREATH_LOOP = register("entity.white_dragon.breath_loop", 72);
	public static final SoundEvent BREATH_END = register("entity.white_dragon.breath_end", 64);
	public static final SoundEvent BLOW_OUT = register("entity.white_dragon.blow_out", 48);
	public static final SoundEvent GULP = register("entity.white_dragon.gulp", 48);
	public static final SoundEvent COUNT = register("entity.white_dragon.count", 48);
	public static final SoundEvent DEATH = register("entity.white_dragon.death", 128);
	public static final SoundEvent STEP = register("entity.white_dragon.step", 48);
	public static final SoundEvent STEP_RUN = register("entity.white_dragon.step_run", 56);
	public static final SoundEvent STEP_HEAVY = register("entity.white_dragon.step_heavy", 72);
	public static final SoundEvent CLAW_LAND = register("entity.white_dragon.claw_land", 56);
	public static final SoundEvent CLAW_SWIPE = register("entity.white_dragon.claw_swipe", 48);
	public static final SoundEvent FALL = register("entity.white_dragon.fall", 96);
	public static final SoundEvent HORN_BREAK = register("entity.white_dragon.horn_break", 72);
	public static final SoundEvent HORN_IN = register("entity.white_dragon.horn_in", 72);
	public static final SoundEvent HORN_OUT = register("entity.white_dragon.horn_out", 64);
	public static final SoundEvent HORN_STUCK = register("entity.white_dragon.horn_stuck", 56);
	public static final SoundEvent IRON = register("entity.white_dragon.iron", 56);
	public static final SoundEvent SALT_BURST = register("entity.white_dragon.salt_burst", 64);
	public static final SoundEvent SALT_CRACK = register("entity.white_dragon.salt_crack", 56);
	public static final SoundEvent SHAKE = register("entity.white_dragon.shake", 56);
	public static final SoundEvent SLIDE = register("entity.white_dragon.slide", 48);
	public static final SoundEvent TAIL_LAND = register("entity.white_dragon.tail_land", 72);
	public static final SoundEvent TAIL_SWING = register("entity.white_dragon.tail_swing", 56);
	public static final SoundEvent WING_BEAT = register("entity.white_dragon.wing_beat", 72);
	public static final SoundEvent WING_CLOSE = register("entity.white_dragon.wing_close", 72);
	public static final SoundEvent WING_FOLD = register("entity.white_dragon.wing_fold", 48);
	public static final SoundEvent WING_OPEN = register("entity.white_dragon.wing_open", 64);
	public static final SoundEvent WING_STRIKE = register("entity.white_dragon.wing_strike", 64);
	public static final SoundEvent LAMP_LIT = register("entity.white_dragon.lamp_lit", 48);
	public static final SoundEvent LAMP_BURNS = register("entity.white_dragon.lamp_burns", 24);
	public static final SoundEvent LAMP_OUT = register("entity.white_dragon.lamp_out", 48);
	public static final SoundEvent SALT_BURNS = register("entity.white_dragon.salt_burns", 56);
	public static final SoundEvent FLOOD = register("entity.white_dragon.flood", 96);
	public static final SoundEvent FLOOD_WARN = register("entity.white_dragon.flood_warn", 96);
	public static final SoundEvent DOWN = register("duel.white_dragon.down", 24);
	public static final SoundEvent DOWN_HUM = register("duel.white_dragon.down_hum", 24);
	public static final SoundEvent LIFT = register("duel.white_dragon.lift", 24);
	public static final SoundEvent RISE = register("duel.white_dragon.rise", 24);
	public static final SoundEvent HOOK_CUT = register("duel.white_dragon.hook_cut", 24);
	public static final SoundEvent HOOK_LAST = register("duel.white_dragon.hook_last", 24);
	public static final SoundEvent BAR_IN = register("duel.white_dragon.bar_in", 24);
	public static final SoundEvent BAR_BREAK = register("duel.white_dragon.bar_break", 24);
	public static final SoundEvent BAR_LAMP_OUT = register("duel.white_dragon.bar_lamp_out", 24);
	public static final SoundEvent FIRE_HUM = register("entity.ghost_fire.hum", 20);
	public static final SoundEvent FIRE_HUM_LOW = register("entity.ghost_fire.hum_low", 20);
	public static final SoundEvent FIRE_TENSE = register("entity.ghost_fire.tense", 32);
	public static final SoundEvent FIRE_SNAP = register("entity.ghost_fire.snap", 48);
	public static final SoundEvent FIRE_LOST = register("entity.ghost_fire.lost", 40);
	public static final SoundEvent FIRE_LIES = register("entity.ghost_fire.lies", 20);
	public static final SoundEvent FIRE_OUT = register("entity.ghost_fire.out", 48);
	public static final SoundEvent FIRE_READY = register("entity.ghost_fire.ready", 56);
	public static final SoundEvent FIRE_SEND = register("entity.ghost_fire.send", 56);
	public static final SoundEvent FIRE_FLY = register("entity.ghost_fire.fly", 40);
	public static final SoundEvent FIRE_NEAR = register("entity.ghost_fire.near", 24);
	public static final SoundEvent FIRE_BURST = register("entity.ghost_fire.burst", 64);
	public static final SoundEvent FIRE_TURNED = register("entity.ghost_fire.turned", 56);
	public static final SoundEvent FIRE_TURNED_HIT = register("entity.ghost_fire.turned_hit", 72);
	public static final SoundEvent FIRE_BLOCKED = register("entity.ghost_fire.blocked", 48);

	private DragonSounds() {
	}

	/** Carried this many blocks: how loud it is there is a matter for the list of sounds. */
	private static SoundEvent register(final String name, final int far) {
		Identifier id = Mistinn.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, far));
	}

	public static void init() {
		// loading the class registers the fields above
	}
}
