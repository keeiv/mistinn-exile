package life.shizune.mistinn.registry;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.bell.Rest;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.residue.DeathMark;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;

/** Data kept on each player: saved with the world, sent only to that player. */
public final class MistinnAttachments {
	/** How much salt the hunter carries. */
	public static final AttachmentType<Integer> SALT = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("salt"), builder -> builder
		.persistent(Codec.INT)
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()), ByteBufCodecs.VAR_INT, Synced.Reach.SELF);

	/** Where the hunter last fell, and which gravestone holds their residue. */
	public static final AttachmentType<DeathMark> DEATH_MARK = Synced.of(AttachmentRegistry.<DeathMark>create(Mistinn.id("death_mark"), builder -> builder
		.persistent(DeathMark.CODEC)
		.syncWith(DeathMark.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()), DeathMark.STREAM_CODEC, Synced.Reach.SELF);

	/** The kinds of gear this hunter has already taken out of an epic's pack in this world. */
	public static final AttachmentType<java.util.List<String>> PACK_OPENED = AttachmentRegistry.<java.util.List<String>>create(Mistinn.id("epic_pack_opened"), builder -> builder
		.persistent(Codec.STRING.listOf())
		.copyOnDeath());

	/** When 不屈 last held the hunter up, in game time; it comes again ten minutes after, death and leaving included. */
	public static final AttachmentType<Long> UNYIELDING = AttachmentRegistry.<Long>create(Mistinn.id("unyielding"), builder -> builder
		.persistent(Codec.LONG)
		.copyOnDeath());

	/** Counts deaths so that only the latest gravestone can be opened. */
	public static final AttachmentType<Integer> RESIDUE_SERIAL = AttachmentRegistry.<Integer>create(Mistinn.id("residue_serial"), builder -> builder
		.persistent(Codec.INT)
		.copyOnDeath());

	/** The golden bell the hunter last rested at: where they come back. */
	public static final AttachmentType<GlobalPos> BELL = Synced.of(AttachmentRegistry.<GlobalPos>create(Mistinn.id("bell"), builder -> builder
		.persistent(GlobalPos.CODEC)
		.syncWith(GlobalPos.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()), GlobalPos.STREAM_CODEC, Synced.Reach.SELF);

	/** Distinguishes current one-time bell claims from older saves that only stored the position. */
	public static final AttachmentType<Boolean> ONE_TIME_BELL = AttachmentRegistry.<Boolean>create(Mistinn.id("one_time_bell"), builder -> builder
		.persistent(Codec.BOOL)
		.copyOnDeath());

	/** The bed the hunter has, which of bed and bell came last, and what a night's sleep left them. */
	public static final AttachmentType<Rest> REST = Synced.of(AttachmentRegistry.<Rest>create(Mistinn.id("rest"), builder -> builder
		.persistent(Rest.CODEC)
		.syncWith(Rest.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()), Rest.STREAM_CODEC, Synced.Reach.SELF);

	/** Pockets, safe box and worn backpack. Copied on death; the death handler empties all but the safe box. */
	public static final AttachmentType<GridInventory> GRID = Synced.of(AttachmentRegistry.<GridInventory>create(Mistinn.id("grid"), builder -> builder
		.persistent(GridInventory.CODEC)
		.syncWith(GridInventory.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()), GridInventory.STREAM_CODEC, Synced.Reach.SELF);

	/** The skill nodes the hunter has unlocked. Kept through death. */
	public static final AttachmentType<life.shizune.mistinn.skill.Skills> SKILLS = Synced.of(AttachmentRegistry.<life.shizune.mistinn.skill.Skills>create(Mistinn.id("skills"), builder -> builder
		.persistent(life.shizune.mistinn.skill.Skills.CODEC)
		.syncWith(life.shizune.mistinn.skill.Skills.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()), life.shizune.mistinn.skill.Skills.STREAM_CODEC, Synced.Reach.SELF);

	/**
	 * How achievements were kept before they became advancements. Only read now: a record found on a hunter is moved
	 * over when they arrive, and removed ({@code AchievementService.joined}).
	 */
	public static final AttachmentType<life.shizune.mistinn.achievement.Achievements> ACHIEVEMENTS = AttachmentRegistry.<life.shizune.mistinn.achievement.Achievements>create(
			Mistinn.id("achievements"), builder -> builder
		.persistent(life.shizune.mistinn.achievement.Achievements.CODEC)
		.copyOnDeath());

	/** 獵物圖鑑: what the hunter has met and brought down. Kept through death, and known to the hunter's own client. */
	public static final AttachmentType<life.shizune.mistinn.bestiary.Bestiary.Record> BESTIARY = Synced.of(AttachmentRegistry.<life.shizune.mistinn.bestiary.Bestiary.Record>create(
			Mistinn.id("bestiary"), builder -> builder
		.persistent(life.shizune.mistinn.bestiary.Bestiary.Record.CODEC)
		.syncWith(life.shizune.mistinn.bestiary.Bestiary.Record.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()), life.shizune.mistinn.bestiary.Bestiary.Record.STREAM_CODEC, Synced.Reach.SELF);

	/** Health of each body part. Not copied on death: a respawned hunter is whole. */
	public static final AttachmentType<Body> BODY = Synced.of(AttachmentRegistry.<Body>create(Mistinn.id("body"), builder -> builder
		.persistent(Body.CODEC)
		.syncWith(Body.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), Body.STREAM_CODEC, Synced.Reach.SELF);

	/** Bleeding, broken bones, tourniquets and splints. Not copied on death: a respawned hunter is unhurt. */
	public static final AttachmentType<life.shizune.mistinn.body.Wounds> WOUNDS = Synced.of(AttachmentRegistry.<life.shizune.mistinn.body.Wounds>create(Mistinn.id("wounds"), builder -> builder
		.persistent(life.shizune.mistinn.body.Wounds.CODEC)
		.syncWith(life.shizune.mistinn.body.Wounds.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), life.shizune.mistinn.body.Wounds.STREAM_CODEC, Synced.Reach.SELF);

	/** What holds a great beast (0 for nothing, else its ailment's place and one), sent to everyone so it can be drawn locked or asleep. */
	public static final AttachmentType<Integer> BEAST_HELD = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("beast_held"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** Tier index of the worn mask (-1 for none), sent to everyone so it can be drawn on the face. */
	public static final AttachmentType<Integer> WORN_MASK = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("worn_mask"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** What is worn over the lower face (-1 for nothing; a mask's tier, or the mouth plate), sent to everyone. */
	public static final AttachmentType<Integer> WORN_MOUTH = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("worn_mouth"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** Tier index of the worn backpack (-1 for none), sent to everyone so it can be drawn on the back. */
	public static final AttachmentType<Integer> WORN_BACKPACK = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("worn_backpack"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** Tier index of the worn chest rig (-1 for none), sent to everyone so it can be drawn on the chest. */
	public static final AttachmentType<Integer> WORN_RIG = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("worn_rig"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** The owner's view of the belt. Only the grid itself is saved. */
	public static final AttachmentType<ItemStack> BELT = Synced.of(AttachmentRegistry.<ItemStack>create(Mistinn.id("belt"), builder -> builder
		.syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), ItemStack.OPTIONAL_STREAM_CODEC, Synced.Reach.SELF);

	/** Others see the case on a hunter's hip, or the tail behind it, without the stack's name and components. */
	public static final AttachmentType<Integer> WORN_CASE = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("worn_case"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** The owner's view of the scabbard at their hip, with the wear on it. */
	public static final AttachmentType<ItemStack> SCABBARD = Synced.of(AttachmentRegistry.<ItemStack>create(Mistinn.id("scabbard"), builder -> builder
		.syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), ItemStack.OPTIONAL_STREAM_CODEC, Synced.Reach.SELF);

	/** Others see what the scabbard is made of (a {@link life.shizune.mistinn.weapon.WeaponMaterial} by its number), or that there is none. */
	public static final AttachmentType<Integer> WORN_SCABBARD = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("worn_scabbard"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** The owner's view of what hangs at their neck. */
	public static final AttachmentType<ItemStack> NECKLACE = Synced.of(AttachmentRegistry.<ItemStack>create(Mistinn.id("necklace"), builder -> builder
		.syncWith(ItemStack.OPTIONAL_STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), ItemStack.OPTIONAL_STREAM_CODEC, Synced.Reach.SELF);

	/** Others see that something hangs there (0), or that nothing does (-1). */
	public static final AttachmentType<Integer> WORN_NECKLACE = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("worn_necklace"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** What of a hunter's hotbar others see hung on them, and which of it is in the hand. */
	public static final AttachmentType<life.shizune.mistinn.gear.Hung> HUNG = Synced.of(AttachmentRegistry.<life.shizune.mistinn.gear.Hung>create(Mistinn.id("hung"), builder -> builder
		.syncWith(life.shizune.mistinn.gear.Hung.STREAM_CODEC, AttachmentSyncPredicate.all())), life.shizune.mistinn.gear.Hung.STREAM_CODEC, Synced.Reach.ALL);

	/** Whether this hunter is hanging up what is in their hand, for those who see them. */
	public static final AttachmentType<Boolean> STOWING = Synced.of(AttachmentRegistry.<Boolean>create(Mistinn.id("stowing"), builder -> builder
		.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.allButTarget())), ByteBufCodecs.BOOL, Synced.Reach.ALL);

	/** Stamina, 0 to 100. Not saved: a hunter rejoins rested. */
	public static final AttachmentType<Float> STAMINA = Synced.of(AttachmentRegistry.<Float>create(Mistinn.id("stamina"), builder -> builder
		.syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.targetOnly())), ByteBufCodecs.FLOAT, Synced.Reach.SELF);

	/** 止痛: the game time until which painkillers keep destroyed parts from being felt. Death ends it. */
	public static final AttachmentType<Long> PAINKILLER = Synced.of(AttachmentRegistry.<Long>create(Mistinn.id("painkiller"), builder -> builder
		.persistent(Codec.LONG)
		.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.targetOnly())), ByteBufCodecs.VAR_LONG, Synced.Reach.SELF);

	/** Whether this hunter already received the guide; kept through death so it comes once. */
	public static final AttachmentType<Boolean> GUIDE_GIVEN = AttachmentRegistry.<Boolean>create(Mistinn.id("guide_given"), builder -> builder
		.persistent(Codec.BOOL)
		.copyOnDeath());

	/** Whether this hunter has brought a creature down with a long sword: it stands in for any one of the six branches. */
	public static final AttachmentType<Boolean> LONGSWORD_KILL = AttachmentRegistry.<Boolean>create(Mistinn.id("longsword_kill"), builder -> builder
		.persistent(Codec.BOOL)
		.copyOnDeath());

	private MistinnAttachments() {
	}

	public static void init() {
		// loading the class registers the fields above
	}
}
