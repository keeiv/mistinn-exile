package life.shizune.mistinn.registry;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.keeper.Snuffer;
import life.shizune.mistinn.shore.LampThrall;
import life.shizune.mistinn.shore.MistShade;
import life.shizune.mistinn.shore.SaltCorpse;
import life.shizune.mistinn.station.StationHand;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** The Lighthouse Keepers and other creatures of the forbidden zone. */
public final class MistinnEntities {
	/** What no boat, cart or portal carries off: the great ones, and those who keep a place. The great beasts need no listing. */
	public static final TagKey<EntityType<?>> RIDES_NOTHING = TagKey.create(Registries.ENTITY_TYPE, Mistinn.id("rides_nothing"));
	/** 熄燈人: tall, thin, an unlit lantern for a head. */
	public static final EntityType<Snuffer> SNUFFER = register("snuffer", EntityType.Builder.<Snuffer>of(Snuffer::new, MobCategory.MONSTER)
		.sized(0.8F, 2.7F)
		.eyeHeight(2.4F)
		.clientTrackingRange(10)
		.fireImmune());

	/** 沉鐘: a drowned bell-ringer, his head and shoulders sealed in a cracked bronze bell. */
	public static final EntityType<life.shizune.mistinn.keeper.SunkenBell> SUNKEN_BELL = register("sunken_bell",
		EntityType.Builder.<life.shizune.mistinn.keeper.SunkenBell>of(life.shizune.mistinn.keeper.SunkenBell::new, MobCategory.MONSTER)
		.sized(1.3F, 2.9F)
		.eyeHeight(2.3F)
		.clientTrackingRange(10)
		.fireImmune());

	/** 鏽輪: the great brine wheel of a dead salt works, a man chained across the yoke at its back. */
	public static final EntityType<life.shizune.mistinn.keeper.RustWheel> RUST_WHEEL = register("rust_wheel",
		EntityType.Builder.<life.shizune.mistinn.keeper.RustWheel>of(life.shizune.mistinn.keeper.RustWheel::new, MobCategory.MONSTER)
		.sized(2.6F, 3.0F)
		.eyeHeight(1.6F)
		.clientTrackingRange(10)
		.fireImmune());

	/** 鹽屍: a hunter dried in the brine, the salt crusted over them; it gets back up once. */
	public static final EntityType<SaltCorpse> SALT_CORPSE = register("salt_corpse", EntityType.Builder.<SaltCorpse>of(SaltCorpse::new, MobCategory.MONSTER)
		.notInPeaceful()
		.sized(0.6F, 1.95F)
		.eyeHeight(1.74F)
		.clientTrackingRange(8));

	/** 燈奴: a hooded lamplighter of the dead lighthouses; its lantern flares before it rushes. */
	public static final EntityType<LampThrall> LAMP_THRALL = register("lamp_thrall", EntityType.Builder.<LampThrall>of(LampThrall::new, MobCategory.MONSTER)
		.notInPeaceful()
		.sized(0.6F, 1.95F)
		.eyeHeight(1.74F)
		.clientTrackingRange(8));

	/** 霧影: the shape a lost hunter leaves in the fog; only ever met in the mist; its touch blinds. */
	public static final EntityType<MistShade> MIST_SHADE = register("mist_shade", EntityType.Builder.<MistShade>of(MistShade::new, MobCategory.MONSTER)
		.notInPeaceful()
		.sized(0.6F, 1.95F)
		.eyeHeight(1.74F)
		.clientTrackingRange(8));

	/** 鎏金燈蛾: a dusk moth drawn to carried light, met only round hunters of the gilded edition. */
	public static final EntityType<life.shizune.mistinn.shore.GiltMoth> GILT_MOTH = register("gilt_moth",
		EntityType.Builder.<life.shizune.mistinn.shore.GiltMoth>of(life.shizune.mistinn.shore.GiltMoth::new, MobCategory.MONSTER)
		.notInPeaceful()
			.sized(0.6F, 0.5F)
			.eyeHeight(0.3F)
			.clientTrackingRange(8));

	/** 霧鷺: a wary grey heron of the misted shore; seen, it goes up crying and the fog hears. Both editions meet it. */
	public static final EntityType<life.shizune.mistinn.shore.MistHeron> MIST_HERON = register("mist_heron",
		EntityType.Builder.<life.shizune.mistinn.shore.MistHeron>of(life.shizune.mistinn.shore.MistHeron::new, MobCategory.CREATURE)
			.sized(0.6F, 1.3F)
			.eyeHeight(1.2F)
			.clientTrackingRange(10));

	/** 鹽蟹: a small crab of the beaches that digs itself into the sand. */
	public static final EntityType<life.shizune.mistinn.shore.SaltCrab> SALT_CRAB = register("salt_crab",
		EntityType.Builder.<life.shizune.mistinn.shore.SaltCrab>of(life.shizune.mistinn.shore.SaltCrab::new, MobCategory.CREATURE)
			.sized(0.6F, 0.4F)
			.eyeHeight(0.35F)
			.clientTrackingRange(8));

	/** 霧雀: small birds of the treetops, singing by day; a flock goes up from whatever comes near. */
	public static final EntityType<life.shizune.mistinn.shore.MistFinch> MIST_FINCH = register("mist_finch",
		EntityType.Builder.<life.shizune.mistinn.shore.MistFinch>of(life.shizune.mistinn.shore.MistFinch::new, MobCategory.CREATURE)
			.sized(0.35F, 0.35F)
			.eyeHeight(0.25F)
			.clientTrackingRange(8));

	/** 鹽偽蜥: a lizard of the Salt Embers whose salted back hides it among the salt stalks; it bites and runs to hide again. */
	public static final EntityType<life.shizune.mistinn.deep.SaltMimic> SALT_MIMIC = register("salt_mimic",
		EntityType.Builder.<life.shizune.mistinn.deep.SaltMimic>of(life.shizune.mistinn.deep.SaltMimic::new, MobCategory.MONSTER)
		.notInPeaceful()
			.sized(0.9F, 0.55F)
			.eyeHeight(0.35F)
			.fireImmune()
			.clientTrackingRange(8));

	/** 鏽潮水母: a jellyfish of the Rust Reef drifting over the void; its chain tendrils drag a hunter down. */
	public static final EntityType<life.shizune.mistinn.deep.RustJelly> RUST_JELLY = register("rust_jelly",
		EntityType.Builder.<life.shizune.mistinn.deep.RustJelly>of(life.shizune.mistinn.deep.RustJelly::new, MobCategory.MONSTER)
		.notInPeaceful()
			.sized(0.7F, 0.55F)
			.eyeHeight(0.3F)
			.clientTrackingRange(10));

	/** 霜殼寄居蟹: a crab in a frosted bell, dug into the shore, met only round hunters of the frostsilver edition. */
	public static final EntityType<life.shizune.mistinn.shore.RimeHermit> RIME_HERMIT = register("rime_hermit",
		EntityType.Builder.<life.shizune.mistinn.shore.RimeHermit>of(life.shizune.mistinn.shore.RimeHermit::new, MobCategory.MONSTER)
		.notInPeaceful()
			.sized(0.9F, 0.8F)
			.eyeHeight(0.6F)
			.clientTrackingRange(8));

	/** The people of Rust Anchor, in the player model. */
	public static final EntityType<StationHand> STATION_HAND = register("station_hand", EntityType.Builder.<StationHand>of(StationHand::new, MobCategory.MISC)
		.sized(0.6F, 1.8F)
		.eyeHeight(1.62F)
		.clientTrackingRange(10));

	/** 3412．鏽錨使徒: the hunter as they are when no one moves them. */
	public static final EntityType<life.shizune.mistinn.path.RustApostle> RUST_APOSTLE = register("rust_apostle",
		EntityType.Builder.<life.shizune.mistinn.path.RustApostle>of(life.shizune.mistinn.path.RustApostle::new, MobCategory.MONSTER)
		.sized(0.6F, 1.8F)
		.eyeHeight(1.62F)
		.clientTrackingRange(10));

	/** 海盜: a sailor of the fog sea, in the player model. */

	public static final EntityType<life.shizune.mistinn.naval.Pirate> PIRATE = register("pirate",
		EntityType.Builder.<life.shizune.mistinn.naval.Pirate>of(life.shizune.mistinn.naval.Pirate::new, MobCategory.MONSTER)
		.sized(0.6F, 1.8F)
		.eyeHeight(1.62F)
		.clientTrackingRange(10));

	/** 土匪: they live off whoever walks past. */
	public static final EntityType<life.shizune.mistinn.faction.Bandit> BANDIT = register("bandit",
		EntityType.Builder.<life.shizune.mistinn.faction.Bandit>of(life.shizune.mistinn.faction.Bandit::new, MobCategory.MISC)
		.sized(0.6F, 1.8F)
		.eyeHeight(1.62F)
		.clientTrackingRange(10));

	/** 村民民兵: farmers and craftsfolk with what they had to hand. */
	public static final EntityType<life.shizune.mistinn.faction.FactionFighter> MILITIA = register("militia",
		EntityType.Builder.<life.shizune.mistinn.faction.FactionFighter>of(life.shizune.mistinn.faction.FactionFighter::new, MobCategory.MISC)
		.sized(0.6F, 1.95F)
		.eyeHeight(1.62F)
		.clientTrackingRange(10));

	/** 鏽錨站巡邏隊: the station's own people walking the land, who bring the fallen home. */
	public static final EntityType<life.shizune.mistinn.faction.FactionFighter> STATION_PATROL = register("station_patrol",
		EntityType.Builder.<life.shizune.mistinn.faction.FactionFighter>of(life.shizune.mistinn.faction.FactionFighter::new, MobCategory.MISC)
		.sized(0.6F, 1.8F)
		.eyeHeight(1.62F)
		.clientTrackingRange(10));

	/** 裂隙行者: a husk held together by a sky rift's light. */
	public static final EntityType<life.shizune.mistinn.rift.RiftWalker> RIFT_WALKER = register("rift_walker",
		EntityType.Builder.<life.shizune.mistinn.rift.RiftWalker>of(life.shizune.mistinn.rift.RiftWalker::new, MobCategory.MONSTER)
		.notInPeaceful()
		.sized(0.7F, 2.3F)
		.eyeHeight(2.0F)
		.clientTrackingRange(10));

	/** 裂隙使者: what comes down last out of a sky rift. */
	public static final EntityType<life.shizune.mistinn.rift.RiftHerald> RIFT_HERALD = register("rift_herald",
		EntityType.Builder.<life.shizune.mistinn.rift.RiftHerald>of(life.shizune.mistinn.rift.RiftHerald::new, MobCategory.MONSTER)
		.sized(0.9F, 2.75F)
		.eyeHeight(2.5F)
		.clientTrackingRange(12)
		.fireImmune());

	/** 裂隙獵犬: a gaunt hound lit from inside by a sky rift's light, that hunts in packs. */
	public static final EntityType<life.shizune.mistinn.rift.RiftHound> RIFT_HOUND = register("rift_hound",
		EntityType.Builder.<life.shizune.mistinn.rift.RiftHound>of(life.shizune.mistinn.rift.RiftHound::new, MobCategory.MONSTER)
		.notInPeaceful()
		.sized(0.9F, 1.15F)
		.eyeHeight(1.0F)
		.clientTrackingRange(10));

	/** 晶蜥: the small one of the lattice, a lizard of vein stone and crystal that keeps to the ground in threes. */
	public static final EntityType<life.shizune.mistinn.terra.CrystalLizard> CRYSTAL_LIZARD = register("crystal_lizard",
		EntityType.Builder.<life.shizune.mistinn.terra.CrystalLizard>of(life.shizune.mistinn.terra.CrystalLizard::new, MobCategory.MONSTER)
		.sized(0.9F, 0.55F)
		.eyeHeight(0.4F)
		.clientTrackingRange(10)
		.fireImmune());

	/** 閘衛機兵: a heavy machine the forebears left to keep the dam, kneeling at its post until woken. */
	public static final EntityType<life.shizune.mistinn.terra.GateSentry> GATE_SENTRY = register("gate_sentry",
		EntityType.Builder.<life.shizune.mistinn.terra.GateSentry>of(life.shizune.mistinn.terra.GateSentry::new, MobCategory.MONSTER)
		.sized(1.5F, 2.4F)
		.eyeHeight(2.1F)
		.clientTrackingRange(10)
		.fireImmune());

	/** 裂隙之子: what came down out of the tear over Shi-da's observatory; it hangs there, held by a tether of crystal. */
	public static final EntityType<life.shizune.mistinn.rift.RiftChild> RIFT_CHILD = register("rift_child",
		EntityType.Builder.<life.shizune.mistinn.rift.RiftChild>of(life.shizune.mistinn.rift.RiftChild::new, MobCategory.MONSTER)
		.sized(1.6F, 4.6F)
		.eyeHeight(4.0F)
		.clientTrackingRange(16)
		.fireImmune());

	/** 曳風龍: a tall runner of the open country, its two long tail plumes always streaming down the wind; a hunter's mount, and it comes back to them. */
	public static final EntityType<life.shizune.mistinn.wendrake.Wendrake> WENDRAKE = register("wendrake",
		EntityType.Builder.<life.shizune.mistinn.wendrake.Wendrake>of(life.shizune.mistinn.wendrake.Wendrake::new, MobCategory.CREATURE)
		.sized(1.25F, 1.95F)
		.eyeHeight(1.85F)
		.passengerAttachments(1.62F)
		.clientTrackingRange(10));

	/** 玉角羚: the gentle grazer of Terra's valleys, horned with jade crystal; its hide is leather. */
	public static final EntityType<life.shizune.mistinn.terra.JadeAntelope> JADE_ANTELOPE = register("jade_antelope",
		EntityType.Builder.<life.shizune.mistinn.terra.JadeAntelope>of(life.shizune.mistinn.terra.JadeAntelope::new, MobCategory.CREATURE)
		.sized(0.9F, 1.4F)
		.eyeHeight(1.45F)
		.clientTrackingRange(10));

	/** 燈背蟾: the squat toad of the lantern fens, a glowing moss sac hung over its head on a stalk. */
	public static final EntityType<life.shizune.mistinn.wild.LanternToad> LANTERN_TOAD = register("lantern_toad",
		EntityType.Builder.<life.shizune.mistinn.wild.LanternToad>of(life.shizune.mistinn.wild.LanternToad::new, MobCategory.CREATURE)
		.sized(0.6F, 0.7F)
		.eyeHeight(0.35F)
		.clientTrackingRange(10));

	/** 沼蛭: the leech that lies sunk in the fen's mire and fastens on a wading hunter's leg. */
	public static final EntityType<life.shizune.mistinn.wild.MireLeech> MIRE_LEECH = register("mire_leech",
		EntityType.Builder.<life.shizune.mistinn.wild.MireLeech>of(life.shizune.mistinn.wild.MireLeech::new, MobCategory.MONSTER)
		.notInPeaceful()
		.sized(0.45F, 0.3F)
		.eyeHeight(0.2F)
		.clientTrackingRange(8));

	/** 燈誘鯢: the giant salamander that waits in the fen's pools under a lure like a toad's lantern. */
	public static final EntityType<life.shizune.mistinn.wild.LanternLurker> LANTERN_LURKER = register("lantern_lurker",
		EntityType.Builder.<life.shizune.mistinn.wild.LanternLurker>of(life.shizune.mistinn.wild.LanternLurker::new, MobCategory.MONSTER)
		.notInPeaceful()
		.sized(1.4F, 0.7F)
		.eyeHeight(0.3F)
		.clientTrackingRange(10));

	/** 堊蠍: the scorpion that clings to the side of a chalk spire and drops on hunters who walk under it. */
	public static final EntityType<life.shizune.mistinn.wild.ChalkScorpion> CHALK_SCORPION = register("chalk_scorpion",
		EntityType.Builder.<life.shizune.mistinn.wild.ChalkScorpion>of(life.shizune.mistinn.wild.ChalkScorpion::new, MobCategory.MONSTER)
		.notInPeaceful()
		.sized(0.9F, 0.55F)
		.eyeHeight(0.35F)
		.clientTrackingRange(10));

	/** 赭鷲: the carrion bird that roosts on the chalk tops and gathers over a badly hurt hunter. */
	public static final EntityType<life.shizune.mistinn.wild.OchreVulture> OCHRE_VULTURE = register("ochre_vulture",
		EntityType.Builder.<life.shizune.mistinn.wild.OchreVulture>of(life.shizune.mistinn.wild.OchreVulture::new, MobCategory.CREATURE)
		.sized(0.9F, 0.8F)
		.eyeHeight(0.65F)
		.clientTrackingRange(12));

	/** 堊背龜: the slow tortoise of the ochre spires, its shell grown into a stub of banded chalk. */
	public static final EntityType<life.shizune.mistinn.wild.ChalkTortoise> CHALK_TORTOISE = register("chalk_tortoise",
		EntityType.Builder.<life.shizune.mistinn.wild.ChalkTortoise>of(life.shizune.mistinn.wild.ChalkTortoise::new, MobCategory.CREATURE)
		.sized(0.9F, 1.4F)
		.eyeHeight(0.4F)
		.clientTrackingRange(10));

	/** 爆裂箭、冰凍箭、電箭: arrows with heads of their own. */
	public static final EntityType<life.shizune.mistinn.weapon.ElementArrow> BLAST_ARROW = arrow("blast_arrow", life.shizune.mistinn.weapon.ElementArrow.Kind.BLAST);
	public static final EntityType<life.shizune.mistinn.weapon.ElementArrow> FROST_ARROW = arrow("frost_arrow", life.shizune.mistinn.weapon.ElementArrow.Kind.FROST);
	public static final EntityType<life.shizune.mistinn.weapon.ElementArrow> SHOCK_ARROW = arrow("shock_arrow", life.shizune.mistinn.weapon.ElementArrow.Kind.SHOCK);
	public static final EntityType<life.shizune.mistinn.weapon.ElementArrow> GILT_ARROW = arrow("gilt_arrow", life.shizune.mistinn.weapon.ElementArrow.Kind.GILT);
	public static final EntityType<life.shizune.mistinn.weapon.ElementArrow> CHIME_ARROW = arrow("chime_arrow", life.shizune.mistinn.weapon.ElementArrow.Kind.CHIME);
	/** 蝕毒箭、麻骨箭、沉眠箭: arrows steeped in something. */
	public static final EntityType<life.shizune.mistinn.weapon.ElementArrow> VENOM_ARROW = arrow("venom_arrow", life.shizune.mistinn.weapon.ElementArrow.Kind.VENOM);
	public static final EntityType<life.shizune.mistinn.weapon.ElementArrow> NUMB_ARROW = arrow("numb_arrow", life.shizune.mistinn.weapon.ElementArrow.Kind.NUMB);
	public static final EntityType<life.shizune.mistinn.weapon.ElementArrow> SLUMBER_ARROW = arrow("slumber_arrow", life.shizune.mistinn.weapon.ElementArrow.Kind.SLUMBER);
	/** The mist pine's boats, plain and with a chest. */
	public static final EntityType<net.minecraft.world.entity.vehicle.boat.Boat> MIST_PINE_BOAT = register("mist_pine_boat",
		EntityType.Builder.<net.minecraft.world.entity.vehicle.boat.Boat>of(
		(type, level) -> new net.minecraft.world.entity.vehicle.boat.Boat(type, level, () -> MistinnItems.MIST_PINE_BOAT), MobCategory.MISC)
		.noLootTable().sized(1.375F, 0.5625F).eyeHeight(0.5625F).clientTrackingRange(10));
	public static final EntityType<net.minecraft.world.entity.vehicle.boat.ChestBoat> MIST_PINE_CHEST_BOAT = register("mist_pine_chest_boat",
		EntityType.Builder.<net.minecraft.world.entity.vehicle.boat.ChestBoat>of(
		(type, level) -> new net.minecraft.world.entity.vehicle.boat.ChestBoat(type, level, () -> MistinnItems.MIST_PINE_CHEST_BOAT), MobCategory.MISC)
		.noLootTable().sized(1.375F, 0.5625F).eyeHeight(0.5625F).clientTrackingRange(10));

	/** 晶羊: a stocky sheep whose fleece grows crystal; it rams whoever strikes it. */
	public static final EntityType<life.shizune.mistinn.terra.CrystalSheep> CRYSTAL_SHEEP = register("crystal_sheep",
		EntityType.Builder.<life.shizune.mistinn.terra.CrystalSheep>of(life.shizune.mistinn.terra.CrystalSheep::new, MobCategory.CREATURE).sized(0.9F, 1.3F).eyeHeight(1.15F).clientTrackingRange(10));
	/** 陸鯊: a shark that swims through the valleys' turf, its crystal fin above it; it leaps at whoever strikes it. */
	public static final EntityType<life.shizune.mistinn.terra.LandShark> LAND_SHARK = register("land_shark",
		EntityType.Builder.<life.shizune.mistinn.terra.LandShark>of(life.shizune.mistinn.terra.LandShark::new, MobCategory.CREATURE).sized(1.2F, 0.7F).eyeHeight(0.5F).clientTrackingRange(10));

	/** 晶龍: a wyvern of living crystal that keeps the skies of a Terra highland. */
	public static final EntityType<life.shizune.mistinn.terra.CrystalDrake> CRYSTAL_DRAKE = register("crystal_drake",
		EntityType.Builder.<life.shizune.mistinn.terra.CrystalDrake>of(life.shizune.mistinn.terra.CrystalDrake::new, MobCategory.MONSTER)
		.sized(2.4F, 1.6F)
		.eyeHeight(1.3F)
		.clientTrackingRange(12)
		.fireImmune());

	/** 晶耕族: the people of the Terra valleys, in the player model. */
	public static final EntityType<life.shizune.mistinn.terra.Tiller> TILLER = register("tiller",
		EntityType.Builder.<life.shizune.mistinn.terra.Tiller>of(life.shizune.mistinn.terra.Tiller::new, MobCategory.MISC)
		.sized(0.6F, 1.8F)
		.eyeHeight(1.62F)
		.clientTrackingRange(10));

	/** 晶冠古龍: the ancient drake at the heart of a Terra highland. */
	public static final EntityType<life.shizune.mistinn.terra.CrystalElder> CRYSTAL_ELDER = register("crystal_elder",
		EntityType.Builder.<life.shizune.mistinn.terra.CrystalElder>of(life.shizune.mistinn.terra.CrystalElder::new, MobCategory.MONSTER)
		.sized(5.2F, 3.4F)
		.eyeHeight(2.8F)
		.clientTrackingRange(16)
		.fireImmune());

	/** A salt bomb, a flare or a bell lure in flight. */
	public static final EntityType<life.shizune.mistinn.tool.ThrownTool> THROWN_TOOL = register("thrown_tool",
		EntityType.Builder.<life.shizune.mistinn.tool.ThrownTool>of(life.shizune.mistinn.tool.ThrownTool::new, MobCategory.MISC)
		.sized(0.25F, 0.25F)
		.clientTrackingRange(4)
		.updateInterval(10));

	/** The hook a cunning creature's rod throws at a hunter. */
	public static final EntityType<life.shizune.mistinn.cunning.RodHook> ROD_HOOK = register("rod_hook",
		EntityType.Builder.<life.shizune.mistinn.cunning.RodHook>of(life.shizune.mistinn.cunning.RodHook::new, MobCategory.MISC)
		.sized(0.25F, 0.25F)
		.noSave()
		.clientTrackingRange(4)
		.updateInterval(2));

	/** A round shot from a ship's gun. */
	public static final EntityType<life.shizune.mistinn.naval.CannonShot> CANNON_SHOT = register("cannon_shot",
		EntityType.Builder.<life.shizune.mistinn.naval.CannonShot>of(life.shizune.mistinn.naval.CannonShot::new, MobCategory.MISC)
		.sized(0.45F, 0.45F)
		.clientTrackingRange(10)
		.updateInterval(5));

	/** A pirate ship under sail, drawn whole, coming in out of the fog. */
	public static final EntityType<life.shizune.mistinn.naval.SailingShip> SAILING_SHIP = register("sailing_ship",
		EntityType.Builder.<life.shizune.mistinn.naval.SailingShip>of(life.shizune.mistinn.naval.SailingShip::new, MobCategory.MISC)
		.sized(1.0F, 1.0F)
		.clientTrackingRange(16)
		.updateInterval(1)
		.noSave());

	/** 鹽棋的哨與主燈: what stands on the board and does not move; only the part of it that can be struck. */
	public static final EntityType<life.shizune.mistinn.board.BoardPost> BOARD_POST = register("board_post",
		EntityType.Builder.<life.shizune.mistinn.board.BoardPost>of(life.shizune.mistinn.board.BoardPost::new, MobCategory.MISC)
		.sized(1.6F, 5.0F)
		.eyeHeight(1.0F)
		.clientTrackingRange(12)
		.noSave());

	/** 鹽卒: the small pieces, sent down a road a handful at a time. */
	public static final EntityType<life.shizune.mistinn.board.BoardPawn> BOARD_PAWN = register("board_pawn",
		EntityType.Builder.<life.shizune.mistinn.board.BoardPawn>of(life.shizune.mistinn.board.BoardPawn::new, MobCategory.MISC)
		.sized(0.55F, 1.25F)
		.eyeHeight(1.0F)
		.clientTrackingRange(10)
		.noSave());

	/** 棋: one of the board's own pieces, in the player model. */
	public static final EntityType<life.shizune.mistinn.board.BoardPiece> BOARD_PIECE = register("board_piece",
		EntityType.Builder.<life.shizune.mistinn.board.BoardPiece>of(life.shizune.mistinn.board.BoardPiece::new, MobCategory.MISC)
		.sized(0.6F, 1.8F)
		.eyeHeight(1.62F)
		.clientTrackingRange(12)
		.noSave());

	private MistinnEntities() {
	}

	private static EntityType<life.shizune.mistinn.weapon.ElementArrow> arrow(final String name, final life.shizune.mistinn.weapon.ElementArrow.Kind kind) {
		return register(name, EntityType.Builder.<life.shizune.mistinn.weapon.ElementArrow>of((type, level) -> new life.shizune.mistinn.weapon.ElementArrow(type, level, kind),
			MobCategory.MISC).noLootTable().sized(0.5F, 0.5F).eyeHeight(0.13F).clientTrackingRange(4).updateInterval(20));
	}

	private static <T extends net.minecraft.world.entity.Entity> EntityType<T> register(final String name, final EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Mistinn.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void init() {
		FabricDefaultAttributeRegistry.register(SNUFFER, Snuffer.createAttributes());
		FabricDefaultAttributeRegistry.register(BOARD_POST, life.shizune.mistinn.board.BoardPost.createAttributes());
		FabricDefaultAttributeRegistry.register(BOARD_PAWN, life.shizune.mistinn.board.BoardPawn.createAttributes());
		FabricDefaultAttributeRegistry.register(BOARD_PIECE, life.shizune.mistinn.board.BoardPiece.createAttributes());
		FabricDefaultAttributeRegistry.register(SUNKEN_BELL, life.shizune.mistinn.keeper.SunkenBell.createAttributes());
		FabricDefaultAttributeRegistry.register(RUST_WHEEL, life.shizune.mistinn.keeper.RustWheel.createAttributes());
		FabricDefaultAttributeRegistry.register(STATION_HAND, StationHand.createAttributes());
		FabricDefaultAttributeRegistry.register(SALT_CORPSE, SaltCorpse.createAttributes());
		FabricDefaultAttributeRegistry.register(LAMP_THRALL, LampThrall.createAttributes());
		FabricDefaultAttributeRegistry.register(MIST_SHADE, MistShade.createAttributes());
		FabricDefaultAttributeRegistry.register(GILT_MOTH, life.shizune.mistinn.shore.GiltMoth.createAttributes());
		FabricDefaultAttributeRegistry.register(RIME_HERMIT, life.shizune.mistinn.shore.RimeHermit.createAttributes());
		FabricDefaultAttributeRegistry.register(SALT_CRAB, life.shizune.mistinn.shore.SaltCrab.createAttributes());
		FabricDefaultAttributeRegistry.register(MIST_FINCH, life.shizune.mistinn.shore.MistFinch.createAttributes());
		FabricDefaultAttributeRegistry.register(MIST_HERON, life.shizune.mistinn.shore.MistHeron.createAttributes());
		FabricDefaultAttributeRegistry.register(SALT_MIMIC, life.shizune.mistinn.deep.SaltMimic.createAttributes());
		FabricDefaultAttributeRegistry.register(RUST_JELLY, life.shizune.mistinn.deep.RustJelly.createAttributes());
		FabricDefaultAttributeRegistry.register(BANDIT, life.shizune.mistinn.faction.FactionFighter.createAttributes());
		FabricDefaultAttributeRegistry.register(MILITIA, life.shizune.mistinn.faction.FactionFighter.createAttributes());
		FabricDefaultAttributeRegistry.register(STATION_PATROL, life.shizune.mistinn.faction.FactionFighter.createPatrolAttributes());
		FabricDefaultAttributeRegistry.register(PIRATE, life.shizune.mistinn.naval.Pirate.createAttributes());
		FabricDefaultAttributeRegistry.register(RUST_APOSTLE, life.shizune.mistinn.path.RustApostle.createAttributes());
		FabricDefaultAttributeRegistry.register(RIFT_WALKER, life.shizune.mistinn.rift.RiftWalker.createAttributes());
		FabricDefaultAttributeRegistry.register(RIFT_HERALD, life.shizune.mistinn.rift.RiftHerald.createAttributes());
		FabricDefaultAttributeRegistry.register(CRYSTAL_DRAKE, life.shizune.mistinn.terra.CrystalDrake.createAttributes());
		FabricDefaultAttributeRegistry.register(TILLER, life.shizune.mistinn.terra.Tiller.createAttributes());
		FabricDefaultAttributeRegistry.register(CRYSTAL_ELDER, life.shizune.mistinn.terra.CrystalElder.createAttributes());
		FabricDefaultAttributeRegistry.register(RIFT_CHILD, life.shizune.mistinn.rift.RiftChild.createAttributes());
		FabricDefaultAttributeRegistry.register(RIFT_HOUND, life.shizune.mistinn.rift.RiftHound.createAttributes());
		FabricDefaultAttributeRegistry.register(CRYSTAL_LIZARD, life.shizune.mistinn.terra.CrystalLizard.createAttributes());
		FabricDefaultAttributeRegistry.register(GATE_SENTRY, life.shizune.mistinn.terra.GateSentry.createAttributes());
		FabricDefaultAttributeRegistry.register(WENDRAKE, life.shizune.mistinn.wendrake.Wendrake.createAttributes());
		FabricDefaultAttributeRegistry.register(JADE_ANTELOPE, life.shizune.mistinn.terra.JadeAntelope.createAttributes());
		FabricDefaultAttributeRegistry.register(LANTERN_TOAD, life.shizune.mistinn.wild.LanternToad.createAttributes());
		FabricDefaultAttributeRegistry.register(MIRE_LEECH, life.shizune.mistinn.wild.MireLeech.createAttributes());
		FabricDefaultAttributeRegistry.register(CHALK_TORTOISE, life.shizune.mistinn.wild.ChalkTortoise.createAttributes());
		FabricDefaultAttributeRegistry.register(LANTERN_LURKER, life.shizune.mistinn.wild.LanternLurker.createAttributes());
		FabricDefaultAttributeRegistry.register(CHALK_SCORPION, life.shizune.mistinn.wild.ChalkScorpion.createAttributes());
		FabricDefaultAttributeRegistry.register(OCHRE_VULTURE, life.shizune.mistinn.wild.OchreVulture.createAttributes());
		FabricDefaultAttributeRegistry.register(CRYSTAL_SHEEP, life.shizune.mistinn.terra.CrystalSheep.createAttributes());
		FabricDefaultAttributeRegistry.register(LAND_SHARK, life.shizune.mistinn.terra.LandShark.createAttributes());
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(CRYSTAL_SHEEP, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, life.shizune.mistinn.terra.CrystalSheep::checkSpawnRules);
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(LAND_SHARK, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, life.shizune.mistinn.terra.LandShark::checkSpawnRules);
		// jade-horn antelopes graze the valleys' jade turf in small herds
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(JADE_ANTELOPE, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, life.shizune.mistinn.terra.JadeAntelope::checkSpawnRules);
		// lantern toads keep to the fen's peat, and tortoises to the spires' grit
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(LANTERN_TOAD, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, life.shizune.mistinn.wild.LanternToad::checkSpawnRules);
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(MIRE_LEECH, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, life.shizune.mistinn.wild.MireLeech::checkSpawnRules);
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(CHALK_TORTOISE, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, life.shizune.mistinn.wild.ChalkTortoise::checkSpawnRules);
		// lantern lurkers lie in the fen's pools
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(LANTERN_LURKER, net.minecraft.world.entity.SpawnPlacementTypes.IN_WATER,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, life.shizune.mistinn.wild.LanternLurker::checkSpawnRules);
		// chalk scorpions come on the spires' grit by day or night, and climb the nearest pillar to wait
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(CHALK_SCORPION, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, life.shizune.mistinn.wild.ChalkScorpion::checkSpawnRules);
		// ochre vultures come by day under the open sky of the spires, and fly up to the highest chalk top near
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(OCHRE_VULTURE, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, life.shizune.mistinn.wild.OchreVulture::checkSpawnRules);
		// crystal drakes come of themselves under the open sky of a Terra highland, day or night
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(CRYSTAL_DRAKE, net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, life.shizune.mistinn.terra.CrystalDrake::checkSpawnRules);
		// rift walkers come of themselves where a rift has scarred the ground, in the dark like any monster
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(RIFT_WALKER, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules);
		// rift hounds run the scarred ground in packs, in the dark
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(RIFT_HOUND, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules);
		// crystal lizards keep to the ground of a Terra highland in threes, day or night
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(CRYSTAL_LIZARD, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, life.shizune.mistinn.terra.CrystalLizard::checkSpawnRules);
		// salt corpses walk the Salt Embers of the Nether, as they climb out of the brine on the shore
		life.shizune.mistinn.mixin.SpawnPlacementsInvoker.mistinn$register(SALT_CORPSE, net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
			net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules);
	}
}
