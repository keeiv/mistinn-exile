package life.shizune.mistinn.registry;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.residue.DeathMark;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;

/** Data kept on each player: saved with the world, sent only to that player. */
public final class MistinnAttachments {
	/** How much salt the hunter carries. */
	public static final AttachmentType<Integer> SALT = Synced.of(AttachmentRegistry.<Integer>builder()
		.persistent(Codec.INT)
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("salt")), ByteBufCodecs.VAR_INT, Synced.Reach.SELF);

	/** Where the hunter last fell, and which gravestone holds their residue. */
	public static final AttachmentType<DeathMark> DEATH_MARK = Synced.of(AttachmentRegistry.<DeathMark>builder()
		.persistent(DeathMark.CODEC)
		.syncWith(DeathMark.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("death_mark")), DeathMark.STREAM_CODEC, Synced.Reach.SELF);

	/** When 不屈 last held the hunter up, in game time; it comes again ten minutes after, death and leaving included. */
	public static final AttachmentType<Long> UNYIELDING = AttachmentRegistry.<Long>builder()
		.persistent(Codec.LONG)
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("unyielding"));

	/** Counts deaths so that only the latest gravestone can be opened. */
	public static final AttachmentType<Integer> RESIDUE_SERIAL = AttachmentRegistry.<Integer>builder()
		.persistent(Codec.INT)
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("residue_serial"));

	/** The golden bell the hunter last rested at: where they come back. */
	public static final AttachmentType<GlobalPos> BELL = Synced.of(AttachmentRegistry.<GlobalPos>builder()
		.persistent(GlobalPos.CODEC)
		.syncWith(GlobalPos.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("bell")), GlobalPos.STREAM_CODEC, Synced.Reach.SELF);

	/** Distinguishes current one-time bell claims from older saves that only stored the position. */
	public static final AttachmentType<Boolean> ONE_TIME_BELL = AttachmentRegistry.<Boolean>builder()
		.persistent(Codec.BOOL)
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("one_time_bell"));

	/** Pockets, safe box and worn backpack. Copied on death; the death handler empties all but the safe box. */
	public static final AttachmentType<GridInventory> GRID = Synced.of(AttachmentRegistry.<GridInventory>builder()
		.persistent(GridInventory.CODEC)
		.syncWith(GridInventory.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("grid")), GridInventory.STREAM_CODEC, Synced.Reach.SELF);

	/** The skill nodes the hunter has unlocked. Kept through death. */
	public static final AttachmentType<life.shizune.mistinn.skill.Skills> SKILLS = Synced.of(AttachmentRegistry.<life.shizune.mistinn.skill.Skills>builder()
		.persistent(life.shizune.mistinn.skill.Skills.CODEC)
		.syncWith(life.shizune.mistinn.skill.Skills.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("skills")), life.shizune.mistinn.skill.Skills.STREAM_CODEC, Synced.Reach.SELF);

	/**
	 * How achievements were kept before they became advancements. Only read now: a record found on a hunter is moved
	 * over when they arrive, and removed ({@code AchievementService.joined}).
	 */
	public static final AttachmentType<life.shizune.mistinn.achievement.Achievements> ACHIEVEMENTS = AttachmentRegistry.<life.shizune.mistinn.achievement.Achievements>builder()
		.persistent(life.shizune.mistinn.achievement.Achievements.CODEC)
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("achievements"));

	/** 獵物圖鑑: what the hunter has met and brought down. Kept through death, and known to the hunter's own client. */
	public static final AttachmentType<life.shizune.mistinn.bestiary.Bestiary.Record> BESTIARY = Synced.of(AttachmentRegistry.<life.shizune.mistinn.bestiary.Bestiary.Record>builder()
		.persistent(life.shizune.mistinn.bestiary.Bestiary.Record.CODEC)
		.syncWith(life.shizune.mistinn.bestiary.Bestiary.Record.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("bestiary")), life.shizune.mistinn.bestiary.Bestiary.Record.STREAM_CODEC, Synced.Reach.SELF);

	/** Health of each body part. Not copied on death: a respawned hunter is whole. */
	public static final AttachmentType<Body> BODY = Synced.of(AttachmentRegistry.<Body>builder()
		.persistent(Body.CODEC)
		.syncWith(Body.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.buildAndRegister(Mistinn.id("body")), Body.STREAM_CODEC, Synced.Reach.SELF);

	/** Bleeding, broken bones, tourniquets and splints. Not copied on death: a respawned hunter is unhurt. */
	public static final AttachmentType<life.shizune.mistinn.body.Wounds> WOUNDS = Synced.of(AttachmentRegistry.<life.shizune.mistinn.body.Wounds>builder()
		.persistent(life.shizune.mistinn.body.Wounds.CODEC)
		.syncWith(life.shizune.mistinn.body.Wounds.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.buildAndRegister(Mistinn.id("wounds")), life.shizune.mistinn.body.Wounds.STREAM_CODEC, Synced.Reach.SELF);

	/** Tier index of the worn mask (-1 for none), sent to everyone so it can be drawn on the face. */
	public static final AttachmentType<Integer> WORN_MASK = Synced.of(AttachmentRegistry.<Integer>builder()
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
		.buildAndRegister(Mistinn.id("worn_mask")), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** What is worn over the lower face (-1 for nothing; a mask's tier, or the mouth plate), sent to everyone. */
	public static final AttachmentType<Integer> WORN_MOUTH = Synced.of(AttachmentRegistry.<Integer>builder()
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
		.buildAndRegister(Mistinn.id("worn_mouth")), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** Tier index of the worn backpack (-1 for none), sent to everyone so it can be drawn on the back. */
	public static final AttachmentType<Integer> WORN_BACKPACK = Synced.of(AttachmentRegistry.<Integer>builder()
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
		.buildAndRegister(Mistinn.id("worn_backpack")), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** Tier index of the worn chest rig (-1 for none), sent to everyone so it can be drawn on the chest. */
	public static final AttachmentType<Integer> WORN_RIG = Synced.of(AttachmentRegistry.<Integer>builder()
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())
		.buildAndRegister(Mistinn.id("worn_rig")), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** Stamina, 0 to 100. Not saved: a hunter rejoins rested. */
	public static final AttachmentType<Float> STAMINA = Synced.of(AttachmentRegistry.<Float>builder()
		.syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.targetOnly())
		.buildAndRegister(Mistinn.id("stamina")), ByteBufCodecs.FLOAT, Synced.Reach.SELF);

	/** 止痛: the game time until which painkillers keep destroyed parts from being felt. */
	public static final AttachmentType<Long> PAINKILLER = Synced.of(AttachmentRegistry.<Long>builder()
		.persistent(Codec.LONG)
		.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.targetOnly())
		.buildAndRegister(Mistinn.id("painkiller")), ByteBufCodecs.VAR_LONG, Synced.Reach.SELF);

	/** Whether this hunter already received the guide; kept through death so it comes once. */
	public static final AttachmentType<Boolean> GUIDE_GIVEN = AttachmentRegistry.<Boolean>builder()
		.persistent(Codec.BOOL)
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("guide_given"));

	private MistinnAttachments() {
	}

	public static void init() {
		// loading the class registers the fields above
	}
}
