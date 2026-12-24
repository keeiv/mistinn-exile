package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * 狂化: a great beast driven past itself, at a level from 1 to {@link #MOST}. Each level makes it a little stronger, and
 * it never rests any less for it; at the last it fights with its head, as a 歷戰 one does ({@link BeastMind}). One is met only by a
 * hunter who has brought down its kind, a level at a time: beating one opens the next. What a hunter has learned on one
 * kind counts for the rest as well, so another kind begins no further back than {@link #BEHIND} levels.
 */
public final class Frenzy {
	public static final int MOST = 10;
	/** What each level adds to its health and to its blows. */
	public static final double HEALTH = 0.04;
	public static final float POWER = 0.03F;
	/** How far behind a hunter's highest level another kind begins. */
	public static final int BEHIND = 3;
	/** One in this many of the beasts met in the wild is frenzied, for a hunter it could be. */
	public static final int WILD_ONE_IN = 5;

	/** On a beast, its level: seen by everyone who sees it. */
	public static final AttachmentType<Integer> LEVEL = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("frenzy"), builder -> builder
		.persistent(Codec.intRange(0, MOST))
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	private Frenzy() {
	}

	/** The class is loaded, and its data registered with it. */
	public static void register() {
	}

	/** This beast's level, or 0 for one that is not frenzied. */
	public static int of(final GreatBeast beast) {
		return beast.getAttachedOrElse(LEVEL, 0);
	}

	/** Drives a beast to this level, once, as it comes into the world; its strength follows. */
	public static void drive(final GreatBeast beast, final int level) {
		int to = Mth.clamp(level, 0, MOST);
		if (to == 0 || of(beast) != 0) {
			return;
		}
		beast.setAttached(LEVEL, to);
		AttributeInstance health = beast.getAttribute(Attributes.MAX_HEALTH);
		if (health != null) {
			health.setBaseValue(health.getBaseValue() * (1.0 + HEALTH * to));
			beast.setHealth(beast.getMaxHealth());
		}
		beast.named();
	}

	/** One met in the wild may be frenzied, if the hunter it comes to has any level of its kind open: that level, or one a little under it. */
	static void wild(final GreatBeast beast, final ServerPlayer hunter) {
		int open = open(HuntLog.get(hunter), beast.kind());
		if (open > 0 && beast.mark() == BeastMark.NONE && beast.getRandom().nextInt(WILD_ONE_IN) == 0) {
			drive(beast, Math.max(1, open - beast.getRandom().nextInt(3)));
		}
	}

	/** Tells the hunter a wild one has come to that it is frenzied. */
	static void warn(final GreatBeast beast, final ServerPlayer hunter) {
		if (of(beast) > 0) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.hunt.frenzy_near", of(beast)).withStyle(ChatFormatting.RED));
		}
	}

	/** How hard its blows land against the same beast unfrenzied. */
	public static float power(final GreatBeast beast) {
		return 1.0F + POWER * of(beast);
	}

	/** The highest level of this kind a hunter may meet: 0 until they have brought one down. */
	public static int open(final HuntLog.Log log, final String kind) {
		HuntLog.Line line = log.line(kind);
		if (line.quickest() <= 0) {
			return 0;
		}
		int highest = log.lines().values().stream().mapToInt(HuntLog.Line::frenzy).max().orElse(0);
		return Math.min(MOST, Math.max(line.frenzy() + 1, highest - BEHIND + 1));
	}

	/** What beating one of this level leaves a hunter with: their next level opened, or no more than they had for one far past them. */
	static int beaten(final HuntLog.Log log, final String kind, final int level) {
		return Math.max(log.line(kind).frenzy(), Math.min(level, Math.max(1, open(log, kind))));
	}

	/** Its name with its level after it. */
	public static Component name(final int level, final Component name) {
		return level <= 0 ? name : Component.translatable("hunt.mistinn.frenzy", name, level);
	}

	/** Tells a hunter that a level has opened to them. */
	static void told(final ServerPlayer hunter, final HuntLog.Log was, final HuntLog.Log now, final GreatBeast beast) {
		int opened = open(now, beast.kind());
		if (opened > open(was, beast.kind())) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.hunt.frenzy_open", beast.getType().getDescription(), opened).withStyle(ChatFormatting.RED));
		}
	}

	/** Whether this hunter may hunt this kind at this level. */
	public static boolean may(final Player hunter, final String kind, final int level) {
		return level <= 0 || level <= open(HuntLog.get(hunter), kind);
	}
}
