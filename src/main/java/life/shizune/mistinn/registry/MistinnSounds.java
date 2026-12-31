package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The mod's sound events; the ids match assets/mistinn/sounds.json. */
public final class MistinnSounds {
	public static final SoundEvent ANCHOR_BLADE_SWING = register("weapon.anchor_blade.swing");
	public static final SoundEvent ANCHOR_BLADE_HIT = register("weapon.anchor_blade.hit");
	public static final SoundEvent BELL_GREATSWORD_SWING = register("weapon.bell_greatsword.swing");
	public static final SoundEvent BELL_GREATSWORD_HIT = register("weapon.bell_greatsword.hit");
	public static final SoundEvent MIST_SPEAR_SWING = register("weapon.mist_spear.swing");
	public static final SoundEvent MIST_SPEAR_HIT = register("weapon.mist_spear.hit");
	public static final SoundEvent SALT_FANG_SWING = register("weapon.salt_fang.swing");
	public static final SoundEvent SALT_FANG_HIT = register("weapon.salt_fang.hit");
	public static final SoundEvent HAMMER_SWING = register("weapon.hammer.swing");
	public static final SoundEvent SCYTHE_SWING = register("weapon.scythe.swing");
	/** 太刀: its cuts, the blade going home, and its edge a step keener. */
	public static final SoundEvent LONGSWORD_SWING = register("weapon.longsword.swing");
	public static final SoundEvent LONGSWORD_SHEATHE = register("weapon.longsword.sheathe");
	public static final SoundEvent LONGSWORD_KEEN = register("weapon.longsword.keen");
	/** 蓄滿: a heavy blow is fully charged. */
	public static final SoundEvent CHARGE_FULL = register("player.charge_full");
	/** 成就達成: an achievement is earned. */
	public static final SoundEvent ACHIEVEMENT = register("ui.achievement");
	/** 熄燈鉤鐮: the hook bites and drags. */
	public static final SoundEvent HOOK_PULL = register("weapon.snuffer_hook.pull");
	public static final SoundEvent HIT_WOOD = register("weapon.hit.wood");
	public static final SoundEvent HIT_STONE = register("weapon.hit.stone");
	public static final SoundEvent HIT_IRON = register("weapon.hit.iron");
	public static final SoundEvent HIT_DIAMOND = register("weapon.hit.diamond");
	public static final SoundEvent HIT_NETHERITE = register("weapon.hit.netherite");
	public static final SoundEvent GUIDE_OPEN = register("item.guide.open");
	public static final SoundEvent SKILL_UNLOCK = register("ui.skill.unlock");
	public static final SoundEvent GOLDEN_BELL_REST = register("block.golden_bell.rest");
	public static final SoundEvent ORE_BELL_BREAK = register("block.ore_bell.break");
	public static final SoundEvent RESIDUE_FORM = register("residue.form");
	public static final SoundEvent RESIDUE_RECOVER = register("residue.recover");
	public static final SoundEvent SALT_GAIN = register("salt.gain");
	// timed uses of the medical and repair items: CC0 foley and noise-modelled friction
	public static final SoundEvent INJECT_CAP = register("treatment.inject.cap");
	public static final SoundEvent INJECT_STAB = register("treatment.inject.stab");
	public static final SoundEvent INJECT_PUSH = register("treatment.inject.push");
	public static final SoundEvent INJECT_OUT = register("treatment.inject.out");
	public static final SoundEvent INJECT_FINISH = register("treatment.inject.finish");
	public static final SoundEvent SURGERY_OPEN = register("treatment.surgery.open");
	public static final SoundEvent SURGERY_CUT = register("treatment.surgery.cut");
	public static final SoundEvent SURGERY_STITCH = register("treatment.surgery.stitch");
	public static final SoundEvent SURGERY_CLINK = register("treatment.surgery.clink");
	public static final SoundEvent SURGERY_TEAR = register("treatment.surgery.tear");
	public static final SoundEvent SURGERY_FINISH = register("treatment.surgery.finish");
	public static final SoundEvent REPAIR_OPEN = register("treatment.repair.open");
	public static final SoundEvent REPAIR_PLATE = register("treatment.repair.plate");
	public static final SoundEvent REPAIR_HAMMER = register("treatment.repair.hammer");
	public static final SoundEvent REPAIR_STRAP = register("treatment.repair.strap");
	public static final SoundEvent REPAIR_FINISH = register("treatment.repair.finish");
	/** A whetstone drawn along a blade, hilt to tip; and the edge tried, and the stone put away. */
	public static final SoundEvent SHARPEN_STROKE = register("treatment.sharpen.stroke");
	public static final SoundEvent SHARPEN_FINISH = register("treatment.sharpen.finish");
	/** A blade that has begun to catch, and one that no longer cuts: for the one who holds it. */
	public static final SoundEvent EDGE_DULLING = register("weapon.edge.dulling");
	public static final SoundEvent EDGE_BLUNT = register("weapon.edge.blunt");
	public static final SoundEvent PILLS_CAP = register("treatment.pills.cap");
	public static final SoundEvent PILLS_RATTLE = register("treatment.pills.rattle");
	public static final SoundEvent PILLS_POUR = register("treatment.pills.pour");
	public static final SoundEvent PILLS_SWALLOW = register("treatment.pills.swallow");
	public static final SoundEvent PILLS_FINISH = register("treatment.pills.finish");
	/** A use broken off: the kit fumbled back into the pouch. */
	public static final SoundEvent TREATMENT_INTERRUPT = register("treatment.interrupt");
	/** The painkillers wear off: a breath drawn in through the teeth as the pain comes back. */
	public static final SoundEvent PAINKILLER_WEAR_OFF = register("treatment.wear_off");
	// 熄燈人, the Lighthouse Keeper
	public static final SoundEvent SNUFFER_AMBIENT = register("entity.snuffer.ambient");
	public static final SoundEvent SNUFFER_HURT = register("entity.snuffer.hurt");
	public static final SoundEvent SNUFFER_DEATH = register("entity.snuffer.death");
	public static final SoundEvent SNUFFER_STEP = register("entity.snuffer.step");
	public static final SoundEvent SNUFFER_SWEEP = register("entity.snuffer.sweep");
	public static final SoundEvent SNUFFER_SLAM = register("entity.snuffer.slam");
	public static final SoundEvent SNUFFER_HOOK = register("entity.snuffer.hook");
	public static final SoundEvent SNUFFER_SLIDE = register("entity.snuffer.slide");
	public static final SoundEvent SNUFFER_RUSH = register("entity.snuffer.rush");
	public static final SoundEvent SNUFFER_STEP_LEFT = register("entity.snuffer.step_left");
	public static final SoundEvent SNUFFER_STEP_RIGHT = register("entity.snuffer.step_right");
	public static final SoundEvent SNUFFER_BACK_STEP = register("entity.snuffer.back_step");
	public static final SoundEvent SNUFFER_CIRCLE = register("entity.snuffer.circle");
	public static final SoundEvent SNUFFER_BACK_JUMP = register("entity.snuffer.back_jump");
	public static final SoundEvent SNUFFER_DOUBLE_SWEEP = register("entity.snuffer.double_sweep");
	public static final SoundEvent SNUFFER_SPIN = register("entity.snuffer.spin");
	public static final SoundEvent SNUFFER_THRUST = register("entity.snuffer.thrust");
	public static final SoundEvent SNUFFER_TRIPLE_THRUST = register("entity.snuffer.triple_thrust");
	public static final SoundEvent SNUFFER_OVERHEAD = register("entity.snuffer.overhead");
	public static final SoundEvent SNUFFER_UPSWING = register("entity.snuffer.upswing");
	public static final SoundEvent SNUFFER_LEG_SWEEP = register("entity.snuffer.leg_sweep");
	public static final SoundEvent SNUFFER_BUTT = register("entity.snuffer.butt");
	public static final SoundEvent SNUFFER_LANTERN_BASH = register("entity.snuffer.lantern_bash");
	public static final SoundEvent SNUFFER_GRAB_THROW = register("entity.snuffer.grab_throw");
	public static final SoundEvent SNUFFER_SLAM_WAVE = register("entity.snuffer.slam_wave");
	public static final SoundEvent SNUFFER_HOOK_SLAM = register("entity.snuffer.hook_slam");
	public static final SoundEvent SNUFFER_HOOK_THRUST = register("entity.snuffer.hook_thrust");
	public static final SoundEvent SNUFFER_CHAIN_SWEEP = register("entity.snuffer.chain_sweep");
	public static final SoundEvent SNUFFER_TWIRL = register("entity.snuffer.twirl");
	public static final SoundEvent SNUFFER_LANTERN_SWING = register("entity.snuffer.lantern_swing");
	public static final SoundEvent SNUFFER_CHAIN_PULL = register("entity.snuffer.chain_pull");
	public static final SoundEvent SNUFFER_CROUCH = register("entity.snuffer.crouch");
	public static final SoundEvent SNUFFER_SNUFF = register("entity.snuffer.snuff");
	public static final SoundEvent SNUFFER_MIST_AMBUSH = register("entity.snuffer.mist_ambush");
	public static final SoundEvent SNUFFER_SOUL_SWEEP = register("entity.snuffer.soul_sweep");
	// 沉鐘
	public static final SoundEvent SUNKEN_BELL_RING = register("entity.sunken_bell.ring");
	public static final SoundEvent SUNKEN_BELL_RING_CRACKED = register("entity.sunken_bell.ring_cracked");
	public static final SoundEvent SUNKEN_BELL_TOLL = register("entity.sunken_bell.toll");
	public static final SoundEvent SUNKEN_BELL_DOUBLE_TOLL = register("entity.sunken_bell.double_toll");
	public static final SoundEvent SUNKEN_BELL_DEEP_TOLL = register("entity.sunken_bell.deep_toll");
	public static final SoundEvent SUNKEN_BELL_HUM = register("entity.sunken_bell.hum");
	public static final SoundEvent SUNKEN_BELL_CLAPPER_SWEEP = register("entity.sunken_bell.clapper_sweep");
	public static final SoundEvent SUNKEN_BELL_CLAPPER_SMASH = register("entity.sunken_bell.clapper_smash");
	public static final SoundEvent SUNKEN_BELL_RAM = register("entity.sunken_bell.bell_ram");
	public static final SoundEvent SUNKEN_BELL_CHAIN_LASH = register("entity.sunken_bell.chain_lash");
	public static final SoundEvent SUNKEN_BELL_UNDERTOW = register("entity.sunken_bell.undertow");
	public static final SoundEvent SUNKEN_BELL_WADE = register("entity.sunken_bell.wade");
	public static final SoundEvent SUNKEN_BELL_AMBIENT = register("entity.sunken_bell.ambient");
	public static final SoundEvent SUNKEN_BELL_HURT = register("entity.sunken_bell.hurt");
	public static final SoundEvent SUNKEN_BELL_DEATH = register("entity.sunken_bell.death");
	public static final SoundEvent SUNKEN_BELL_STEP = register("entity.sunken_bell.step");
	// the Rust Wheel: the game's own iron and chain sounds, under its own subtitles
	public static final SoundEvent RUST_WHEEL_SPIN = register("entity.rust_wheel.spin");
	public static final SoundEvent RUST_WHEEL_SCREECH = register("entity.rust_wheel.screech");
	public static final SoundEvent RUST_WHEEL_TILT = register("entity.rust_wheel.tilt");
	public static final SoundEvent RUST_WHEEL_CREAK = register("entity.rust_wheel.creak");
	public static final SoundEvent RUST_WHEEL_CHAIN = register("entity.rust_wheel.chain");
	public static final SoundEvent RUST_WHEEL_GRIND = register("entity.rust_wheel.grind");
	public static final SoundEvent RUST_WHEEL_CRASH = register("entity.rust_wheel.crash");
	public static final SoundEvent RUST_WHEEL_CLANG = register("entity.rust_wheel.clang");
	public static final SoundEvent RUST_WHEEL_HURT = register("entity.rust_wheel.hurt");
	public static final SoundEvent RUST_WHEEL_DEATH = register("entity.rust_wheel.death");
	public static final SoundEvent RUST_WHEEL_AMBIENT = register("entity.rust_wheel.ambient");
	public static final SoundEvent RUST_WHEEL_BREAK = register("entity.rust_wheel.break");
	public static final SoundEvent SUNKEN_BELL_DROP = register("entity.sunken_bell.bell_drop");
	// the creatures of the mist
	public static final SoundEvent SALT_CORPSE_AMBIENT = register("entity.salt_corpse.ambient");
	public static final SoundEvent SALT_CORPSE_HURT = register("entity.salt_corpse.hurt");
	public static final SoundEvent SALT_CORPSE_FALL = register("entity.salt_corpse.fall");
	public static final SoundEvent SALT_CORPSE_RISE = register("entity.salt_corpse.rise");
	public static final SoundEvent SALT_CORPSE_DEATH = register("entity.salt_corpse.death");
	public static final SoundEvent SALT_CORPSE_STEP = register("entity.salt_corpse.step");
	public static final SoundEvent LAMP_THRALL_AMBIENT = register("entity.lamp_thrall.ambient");
	public static final SoundEvent LAMP_THRALL_HURT = register("entity.lamp_thrall.hurt");
	public static final SoundEvent LAMP_THRALL_DEATH = register("entity.lamp_thrall.death");
	public static final SoundEvent LAMP_THRALL_FLARE = register("entity.lamp_thrall.flare");
	public static final SoundEvent LAMP_THRALL_RUSH = register("entity.lamp_thrall.rush");
	public static final SoundEvent LAMP_THRALL_SPEND = register("entity.lamp_thrall.spend");
	public static final SoundEvent LAMP_THRALL_STEP = register("entity.lamp_thrall.step");
	public static final SoundEvent MIST_SHADE_AMBIENT = register("entity.mist_shade.ambient");
	public static final SoundEvent MIST_SHADE_HURT = register("entity.mist_shade.hurt");
	public static final SoundEvent MIST_SHADE_DEATH = register("entity.mist_shade.death");
	// the grid inventory, heard only by its owner
	public static final SoundEvent GRID_PICKUP = register("ui.grid.pickup");
	/** Lifted out of the pack, by what it is made of (cloth is the plain rustle). */
	public static final SoundEvent GRID_PICKUP_METAL = register("ui.grid.pickup.metal");
	public static final SoundEvent GRID_PICKUP_PLATE = register("ui.grid.pickup.plate");
	public static final SoundEvent GRID_PICKUP_GRAIN = register("ui.grid.pickup.grain");
	public static final SoundEvent GRID_PICKUP_GLASS = register("ui.grid.pickup.glass");
	public static final SoundEvent GRID_PICKUP_PAPER = register("ui.grid.pickup.paper");
	public static final SoundEvent GRID_PICKUP_WOOD = register("ui.grid.pickup.wood");
	public static final SoundEvent GRID_PLACE = register("ui.grid.place");
	/** Set down in the pack, by what it is made of. */
	public static final SoundEvent GRID_PLACE_METAL = register("ui.grid.place.metal");
	public static final SoundEvent GRID_PLACE_PLATE = register("ui.grid.place.plate");
	public static final SoundEvent GRID_PLACE_CLOTH = register("ui.grid.place.cloth");
	public static final SoundEvent GRID_PLACE_GRAIN = register("ui.grid.place.grain");
	public static final SoundEvent GRID_PLACE_GLASS = register("ui.grid.place.glass");
	public static final SoundEvent GRID_PLACE_PAPER = register("ui.grid.place.paper");
	public static final SoundEvent GRID_PLACE_WOOD = register("ui.grid.place.wood");
	public static final SoundEvent GRID_ROTATE = register("ui.grid.rotate");
	public static final SoundEvent GRID_REJECT = register("ui.grid.reject");
	// putting gear on: padded cloth (N, I), plates (II and up), a backpack, a chest rig
	public static final Holder<SoundEvent> EQUIP_CLOTH = registerHolder("gear.equip.cloth");
	public static final Holder<SoundEvent> EQUIP_PLATE = registerHolder("gear.equip.plate");
	public static final SoundEvent EQUIP_BACKPACK = register("gear.equip.backpack");
	public static final SoundEvent EQUIP_RIG = register("gear.equip.rig");
	/** A mask strapped on, a breath through its filter; a hard helmet knocked on and buckled. */
	public static final SoundEvent EQUIP_MASK = register("gear.equip.mask");
	/** The night-vision goggles' switch: on, the tube whining up; off, winding down. */
	public static final SoundEvent NIGHT_VISION_ON = register("gear.night_vision.on");
	public static final SoundEvent NIGHT_VISION_OFF = register("gear.night_vision.off");
	/** Held into the stalking mode: a thump and the tube pushed high; and the mode letting go. */
	public static final SoundEvent NIGHT_VISION_STALK = register("gear.night_vision.stalk");
	public static final SoundEvent NIGHT_VISION_STALK_END = register("gear.night_vision.stalk_end");
	/** The goggles bursting on the face, and the ringing left in the ears after. */
	public static final SoundEvent NIGHT_VISION_BURST = register("gear.night_vision.burst");
	public static final SoundEvent NIGHT_VISION_CRACKLE = register("gear.night_vision.crackle");
	public static final SoundEvent FLASHBANG_BANG = register("gear.flashbang.bang");
	public static final SoundEvent FLASH_RINGING = register("gear.flash_ringing");
	public static final Holder<SoundEvent> EQUIP_HELMET = registerHolder("gear.equip.helmet");
	// rolls and dives
	public static final SoundEvent ROLL = register("player.roll");
	public static final SoundEvent DIVE = register("player.dive");
	public static final SoundEvent SLIDE = register("player.slide");
	/** 曳空: the bug let go and the silk paid out behind it; a hunter caught in the air; a bug come home to its case; its wings; the silk snapping. */
	public static final SoundEvent SKYTOW_CAST = register("player.skytow.cast");
	public static final SoundEvent SKYTOW_CATCH = register("player.skytow.catch");
	public static final SoundEvent SKYTOW_BACK = register("player.skytow.back");
	public static final SoundEvent SKYTOW_WINGS = register("player.skytow.wings");
	public static final SoundEvent SKYTOW_SNAP = register("player.skytow.snap");
	public static final SoundEvent LAND = register("player.land");
	// the body
	public static final SoundEvent LIMB_DESTROYED = register("body.limb_destroyed");
	public static final SoundEvent HEARTBEAT = register("body.heartbeat");
	// the radio at the station
	public static final SoundEvent RADIO_STATIC = register("block.radio.static");
	public static final SoundEvent RADIO_TUNE = register("block.radio.tune");
	// the shore at the title, and the Snuffer's fight and its turn into darkness
	public static final SoundEvent MUSIC_SHORE = register("music.shore");
	/** 霧岸的聲音: surf and wind heard in the shore mist, as loud as the mist is thick. */
	public static final SoundEvent AMBIENT_SHORE_MIST = register("ambient.shore_mist");
	/** The wind, as loud as the place is open to it. */
	public static final SoundEvent AMBIENT_WIND = register("ambient.wind");
	public static final SoundEvent MUSIC_KEEPER = register("music.keeper");
	public static final SoundEvent MUSIC_KEEPER_TURN = register("music.keeper_turn");
	/** A blow, a clang and a shriek, then a ringing that dies away: heard once. */
	public static final SoundEvent SCARE_STING = register("scare.sting");
	/**
	 * The thirteenth's scream when it is hurt, in three voices at once. Its own events (they play vanilla's screams) so
	 * that each hunter's client can leave it out when their scares are off.
	 */
	public static final SoundEvent THIRTEENTH_SCREAM = register("entity.thirteenth.scream");
	public static final SoundEvent THIRTEENTH_SCREAM_ECHO = register("entity.thirteenth.scream_echo");
	public static final SoundEvent THIRTEENTH_SCREAM_LOW = register("entity.thirteenth.scream_low");
	public static final SoundEvent MUSIC_KEEPER_DARK = register("music.keeper_dark");
	/** Head-on: the list's quiet tune, and for each fight a lead-in cut to its opening and the loop that takes up from it. */
	public static final SoundEvent MUSIC_DUEL_LIST = register("music.duel.list");
	public static final SoundEvent MUSIC_DUEL_SNUFFER_INTRO = register("music.duel.snuffer.intro");
	public static final SoundEvent MUSIC_DUEL_SNUFFER = register("music.duel.snuffer");
	public static final SoundEvent MUSIC_DUEL_BELL_INTRO = register("music.duel.bell.intro");
	public static final SoundEvent MUSIC_DUEL_BELL = register("music.duel.bell");
	public static final SoundEvent MUSIC_DUEL_WHEEL_INTRO = register("music.duel.wheel.intro");
	public static final SoundEvent MUSIC_DUEL_WHEEL = register("music.duel.wheel");
	public static final SoundEvent MUSIC_DUEL_APOSTLE_INTRO = register("music.duel.apostle.intro");
	public static final SoundEvent MUSIC_DUEL_APOSTLE = register("music.duel.apostle");
	public static final SoundEvent MUSIC_DUEL_VILLAGE = register("music.duel.village");
	/** 神火村: the great drum by the hall, a stick on its rim, its three strokes of welcome, and the gong for a hunter home having won. */
	public static final SoundEvent VILLAGE_DRUM = register("ambient.village.drum");
	public static final SoundEvent VILLAGE_DRUM_RIM = register("ambient.village.drum_rim");
	public static final SoundEvent VILLAGE_DRUM_ROLL = register("ambient.village.drum_roll");
	public static final SoundEvent VILLAGE_GONG = register("ambient.village.gong");
	/** Head-on's own few sounds: the list's row chosen, a fight picked, the name card struck, a fight won, a fight lost. */
	public static final SoundEvent DUEL_MOVE = register("ui.duel.move");
	public static final SoundEvent DUEL_PICK = register("ui.duel.pick");
	public static final SoundEvent DUEL_NAME = register("ui.duel.name");
	public static final SoundEvent DUEL_WON = register("ui.duel.won");
	public static final SoundEvent DUEL_LOST = register("ui.duel.lost");
	/** The sea fight: drums, low strings and brass, from the ship's first sighting to the last pirate gone. */
	public static final SoundEvent MUSIC_NAVAL = register("music.naval");
	/** The ecosystems: the Terra highlands' music, an open sky rift's, and the scar a sealed one leaves. */
	public static final SoundEvent MUSIC_TERRA = register("music.terra");
	/** The lantern fen after dark (low strings, dim lantern chimes) and the ochre spires (a plodding cello, the horn over wind-held fifths). */
	public static final SoundEvent MUSIC_FEN = register("music.fen");
	public static final SoundEvent MUSIC_SPIRES = register("music.spires");
	public static final SoundEvent MUSIC_RIFT = register("music.rift");
	public static final SoundEvent MUSIC_RIFT_SCAR = register("music.rift_scar");
	public static final SoundEvent MUSIC_ELDER = register("music.elder");
	public static final SoundEvent MUSIC_THORNCROWN = register("music.thorncrown");
	/** While it is only somewhere near; once its thorns are black; and over it when it is down. */
	public static final SoundEvent MUSIC_THORNCROWN_NEAR = register("music.thorncrown.near");
	public static final SoundEvent MUSIC_THORNCROWN_FURY = register("music.thorncrown.fury");
	public static final SoundEvent MUSIC_THORNCROWN_REQUIEM = register("music.thorncrown.requiem");
	/** The dawnmane: as it goes round somebody, as it fights, as it burns, and over it. */
	public static final SoundEvent MUSIC_DAWNMANE_NEAR = register("music.dawnmane.near");
	public static final SoundEvent MUSIC_DAWNMANE = register("music.dawnmane");
	public static final SoundEvent MUSIC_DAWNMANE_ABLAZE = register("music.dawnmane.ablaze");
	public static final SoundEvent MUSIC_DAWNMANE_REQUIEM = register("music.dawnmane.requiem");
	/** The rougeveil: while it only looks on, as it fights, with everything it has open, and over it. */
	public static final SoundEvent MUSIC_ROUGEVEIL_NEAR = register("music.rougeveil.near");
	public static final SoundEvent MUSIC_ROUGEVEIL = register("music.rougeveil");
	public static final SoundEvent MUSIC_ROUGEVEIL_BLOOM = register("music.rougeveil.bloom");
	public static final SoundEvent MUSIC_ROUGEVEIL_REQUIEM = register("music.rougeveil.requiem");
	/** The expeditions: setting out, out on one, and the way out closing. */
	public static final SoundEvent MUSIC_MUSTER = register("music.muster");
	public static final SoundEvent MUSIC_EXPEDITION = register("music.expedition");
	/** Out on the transit station: colder and higher than the dam's. */
	public static final SoundEvent MUSIC_EXPEDITION_STATION = register("music.expedition_station");
	public static final SoundEvent MUSIC_EXTRACT = register("music.extract");
	public static final SoundEvent MUSIC_BOARD = register("music.board");
	public static final SoundEvent MUSIC_BOARD_SIEGE = register("music.board.siege");
	public static final SoundEvent BOARD_OPEN = register("ui.board.open");
	public static final SoundEvent BOARD_WON = register("ui.board.won");
	public static final SoundEvent BOARD_LOST = register("ui.board.lost");
	/** Under the path of longing's end, seen or cut. */
	public static final SoundEvent MUSIC_PATH_END = register("music.path_end");
	/** Under the Mist Inn ending's last pages: the morning. */
	public static final SoundEvent MUSIC_INN_MORNING = register("music.inn_morning");
	/** Behind the content warning before the title screen: a music box, warm, until it is answered. */
	public static final SoundEvent MUSIC_CONTENT_WARNING = register("music.content_warning");
	/** The highland air, and crystal touching crystal somewhere near. */
	public static final SoundEvent AMBIENT_TERRA_LOOP = register("ambient.terra.loop");
	public static final SoundEvent AMBIENT_TERRA_ADDITIONS = register("ambient.terra.additions");
	/** The wind over the transit station's mountaintop, and now and then a power line in it or copper cooling. */
	public static final SoundEvent AMBIENT_STATION_LOOP = register("ambient.station.loop");
	public static final SoundEvent AMBIENT_STATION_ADDITIONS = register("ambient.station.additions");
	/** The lantern fen at rest: wet air, water lapping at the peat, far insects; now and then a toad or the peat letting go of bubbles. */
	public static final SoundEvent AMBIENT_FEN_LOOP = register("ambient.fen.loop");
	public static final SoundEvent AMBIENT_FEN_ADDITIONS = register("ambient.fen.additions");
	/** A dry wind between the ochre spires' chalk pillars; now and then a little chalk trickling down one. */
	public static final SoundEvent AMBIENT_SPIRES_LOOP = register("ambient.spires.loop");
	public static final SoundEvent AMBIENT_SPIRES_ADDITIONS = register("ambient.spires.additions");
	public static final SoundEvent RIFT_HOUND_HOWL = register("entity.rift_hound.howl");
	/** The lantern toad's own croaks. */
	public static final SoundEvent LANTERN_TOAD_AMBIENT = register("entity.lantern_toad.ambient");
	public static final SoundEvent LANTERN_TOAD_HURT = register("entity.lantern_toad.hurt");
	public static final SoundEvent LANTERN_TOAD_DEATH = register("entity.lantern_toad.death");
	/** The chalk tortoise drawing in, and a blow landing on its drawn-in shell. */
	public static final SoundEvent CHALK_TORTOISE_TUCK = register("entity.chalk_tortoise.tuck");
	public static final SoundEvent CHALK_TORTOISE_SHELL = register("entity.chalk_tortoise.shell");
	/** The lantern lurker's deep grunt, its death, and its lunge out of the water. */
	public static final SoundEvent LANTERN_LURKER_HURT = register("entity.lantern_lurker.hurt");
	public static final SoundEvent LANTERN_LURKER_DEATH = register("entity.lantern_lurker.death");
	public static final SoundEvent LANTERN_LURKER_LUNGE = register("entity.lantern_lurker.lunge");
	/** The chalk scorpion: grit let go overhead (its warning), its landing, its sting, its rattle and its death. */
	public static final SoundEvent CHALK_SCORPION_GRIT = register("entity.chalk_scorpion.grit");
	public static final SoundEvent CHALK_SCORPION_DROP = register("entity.chalk_scorpion.drop");
	public static final SoundEvent CHALK_SCORPION_STING = register("entity.chalk_scorpion.sting");
	public static final SoundEvent CHALK_SCORPION_HURT = register("entity.chalk_scorpion.hurt");
	public static final SoundEvent CHALK_SCORPION_DEATH = register("entity.chalk_scorpion.death");
	public static final SoundEvent OCHRE_VULTURE_CRY = register("entity.ochre_vulture.cry");
	public static final SoundEvent OCHRE_VULTURE_HISS = register("entity.ochre_vulture.hiss");
	public static final SoundEvent OCHRE_VULTURE_FLAP = register("entity.ochre_vulture.flap");
	public static final SoundEvent OCHRE_VULTURE_DIVE = register("entity.ochre_vulture.dive");
	public static final SoundEvent OCHRE_VULTURE_PECK = register("entity.ochre_vulture.peck");
	public static final SoundEvent OCHRE_VULTURE_HURT = register("entity.ochre_vulture.hurt");
	public static final SoundEvent OCHRE_VULTURE_DEATH = register("entity.ochre_vulture.death");
	/** The mist finch: a few notes from a treetop, the dry sip before a flock is off, its wings, and one struck. */
	public static final SoundEvent MIST_FINCH_SING = register("entity.mist_finch.sing");
	public static final SoundEvent MIST_FINCH_ALARM = register("entity.mist_finch.alarm");
	public static final SoundEvent MIST_FINCH_WINGS = register("entity.mist_finch.wings");
	public static final SoundEvent MIST_FINCH_HURT = register("entity.mist_finch.hurt");
	/** The salt crab: its legs over the sand as it runs, its claw shut on a finger, the sand it throws up, and one struck. */
	public static final SoundEvent SALT_CRAB_SCUTTLE = register("entity.salt_crab.scuttle");
	public static final SoundEvent BELL_LINE_RING = register("block.bell_line.ring");
	public static final SoundEvent SALT_CRAB_SNAP = register("entity.salt_crab.snap");
	public static final SoundEvent SALT_CRAB_DIG = register("entity.salt_crab.dig");
	public static final SoundEvent SALT_CRAB_HURT = register("entity.salt_crab.hurt");
	/** The wendrake: its small talk, its call, its warning, its welcome, how it eats and breathes, struck, afoot, leaping and spreading its wings. */
	public static final SoundEvent WENDRAKE_AMBIENT = register("entity.wendrake.ambient");
	public static final SoundEvent WENDRAKE_CRY = register("entity.wendrake.cry");
	public static final SoundEvent WENDRAKE_ALARM = register("entity.wendrake.alarm");
	public static final SoundEvent WENDRAKE_GREET = register("entity.wendrake.greet");
	public static final SoundEvent WENDRAKE_EAT = register("entity.wendrake.eat");
	public static final SoundEvent WENDRAKE_BREATH = register("entity.wendrake.breath");
	public static final SoundEvent WENDRAKE_HURT = register("entity.wendrake.hurt");
	public static final SoundEvent WENDRAKE_STEP = register("entity.wendrake.step");
	public static final SoundEvent WENDRAKE_LEAP = register("entity.wendrake.leap");
	public static final SoundEvent WENDRAKE_WINGS = register("entity.wendrake.wings");
	/** The whistle that calls one, cut from its own quill. */
	public static final SoundEvent QUILL_WHISTLE = register("item.quill_whistle.blow");
	/** Crickets in the grass on a dry night, and another kind that trills. */
	public static final SoundEvent INSECT_CHIRP = register("ambient.insect.chirp");
	public static final SoundEvent INSECT_TRILL = register("ambient.insect.trill");
	public static final SoundEvent DUST_STORM_GUST = register("weather.dust_storm.gust");
	public static final SoundEvent WISP_NIGHT_HUSH = register("weather.wisp_night.hush");
	public static final SoundEvent AFTERSHOCK_RUMBLE = register("weather.aftershock.rumble");

	private MistinnSounds() {
	}

	// a hunter's own voice, a man's and a girl's: synthesized
	public static final SoundEvent VOICE_MALE_HURT = register("voice.male.hurt");
	public static final SoundEvent VOICE_MALE_HURT_BAD = register("voice.male.hurt_bad");
	public static final SoundEvent VOICE_MALE_EFFORT = register("voice.male.effort");
	public static final SoundEvent VOICE_MALE_LAND = register("voice.male.land");
	public static final SoundEvent VOICE_MALE_DEATH = register("voice.male.death");
	public static final SoundEvent VOICE_MALE_BREATH = register("voice.male.breath");
	public static final SoundEvent VOICE_MALE_PANT = register("voice.male.pant");
	public static final SoundEvent VOICE_FEMALE_HURT = register("voice.female.hurt");
	public static final SoundEvent VOICE_FEMALE_HURT_BAD = register("voice.female.hurt_bad");
	public static final SoundEvent VOICE_FEMALE_EFFORT = register("voice.female.effort");
	public static final SoundEvent VOICE_FEMALE_LAND = register("voice.female.land");
	public static final SoundEvent VOICE_FEMALE_DEATH = register("voice.female.death");
	public static final SoundEvent VOICE_FEMALE_BREATH = register("voice.female.breath");
	public static final SoundEvent VOICE_FEMALE_PANT = register("voice.female.pant");

	/** The epic: the heart under its opening, the click of its screens, and its music. */
	public static final SoundEvent EPIC_HEARTBEAT = register("epic.heartbeat");
	public static final SoundEvent EPIC_CLICK = register("epic.click");
	public static final SoundEvent MUSIC_EPIC_FIELD = register("music.epic_field");
	public static final SoundEvent MUSIC_EPIC_CAPITAL = register("music.epic_capital");
	public static final SoundEvent MUSIC_EPIC_HUNT = register("music.epic_hunt");
	public static final SoundEvent MUSIC_EPIC_HELM = register("music.epic_helm");
	public static final SoundEvent MUSIC_EPIC_REVEAL = register("music.epic_reveal");
	public static final SoundEvent MUSIC_EPIC_END = register("music.epic_end");

	/** The letter: carried in on the wind, and unfolded. */
	public static final SoundEvent LETTER_ARRIVES = register("letter.arrives");
	public static final SoundEvent LETTER_OPEN = register("letter.open");
	public static final SoundEvent STILL_OPEN = register("still.open");
	public static final SoundEvent STILL_HUM = register("still.hum");
	public static final SoundEvent STILL_KEY = register("still.key");
	public static final SoundEvent STILL_GLITCH = register("still.glitch");
	public static final SoundEvent STILL_SLAP = register("still.slap");
	public static final SoundEvent STILL_REACH = register("still.reach");
	public static final SoundEvent STILL_CRUSH = register("still.crush");
	public static final SoundEvent STILL_RISE = register("still.rise");
	public static final SoundEvent STILL_ROOM = register("still.room");
	public static final SoundEvent STILL_STEP = register("still.step");
	public static final SoundEvent STILL_LAMP = register("still.lamp");
	public static final SoundEvent STILL_STING = register("still.sting");
	public static final SoundEvent STILL_SWELL = register("still.swell");
	public static final SoundEvent STILL_BONE = register("still.bone");
	public static final SoundEvent STILL_WIND = register("still.wind");
	public static final SoundEvent STILL_TURN = register("still.turn");
	public static final SoundEvent STILL_FALL = register("still.fall");
	public static final SoundEvent STILL_RUMBLE = register("still.rumble");
	public static final SoundEvent STILL_FIGHT = register("still.fight");
	public static final SoundEvent STILL_SLAM = register("still.slam");
	public static final SoundEvent STILL_CUT = register("still.cut");
	public static final SoundEvent STILL_SEVER = register("still.sever");
	public static final SoundEvent STILL_MOAN = register("still.moan");
	public static final SoundEvent STILL_GROW = register("still.grow");
	public static final SoundEvent STILL_FALLS = register("still.falls");
	public static final SoundEvent STILL_STRAIN = register("still.strain");
	public static final SoundEvent STILL_TEAR = register("still.tear");
	public static final SoundEvent STILL_SCREAM = register("still.scream");
	public static final SoundEvent STILL_SWEEP = register("still.sweep");
	public static final SoundEvent STILL_BLADE = register("still.blade");
	public static final SoundEvent STILL_THREAD = register("still.thread");
	public static final SoundEvent STILL_SNAP = register("still.snap");
	public static final SoundEvent STILL_HEART = register("still.heart");
	public static final SoundEvent STILL_BREATH = register("still.breath");

	private static SoundEvent register(final String name) {
		Identifier id = Mistinn.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	/** For the places that take a holder, such as an equippable's equip sound. */
	private static Holder<SoundEvent> registerHolder(final String name) {
		Identifier id = Mistinn.id(name);
		return Registry.registerForHolder(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void init() {
		// loading the class registers the fields above
	}
}
