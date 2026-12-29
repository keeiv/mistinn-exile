package life.shizune.mistinn.dragon;

import io.netty.buffer.ByteBuf;
import java.util.Objects;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.Hands;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 倒地 in the fight with the white dragon: a blow that would end a hunter puts them on the ground, and they may get up again,
 * by themselves in a while or sooner by another's hand, four times. The fifth is the end of it. They can crawl, nothing
 * more is done to them while they lie there, and nothing of it is known outside this fight.
 */
public final class DragonFalls {
	/** How many times a hunter may get up again. */
	public static final int MAY = 4;
	/** How long it is before they are up by themselves, and how long another's hands take over it, in ticks. */
	public static final int ALONE = 160;
	public static final int HELPED = 30;
	/** What share of its whole health every part is brought back to, and how long nothing can touch them after. */
	private static final float SHARE = 0.35F;
	private static final float SHARE_HELPED = 0.5F;
	private static final int SAFE = 20;
	private static final int SAFE_HELPED = 30;
	/** What is left of a hunter's pace on the ground. */
	private static final double CRAWLS = -0.78;
	private static final Identifier CRAWL = Mistinn.id("dragon_downed");

	/**
	 * How it stands with a hunter: how often they have gone down, the game time they last did (0 while they are on their
	 * feet), how long they lie there if nobody comes, who has their hands on them and for how long, and until when nothing
	 * can touch them.
	 */
	public record Tally(int falls, long since, int lasts, int helper, int helped, long safe) {
		public static final StreamCodec<ByteBuf, Tally> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Tally::falls,
			ByteBufCodecs.VAR_LONG, Tally::since,
			ByteBufCodecs.VAR_INT, Tally::lasts,
			ByteBufCodecs.VAR_INT, Tally::helper,
			ByteBufCodecs.VAR_INT, Tally::helped,
			ByteBufCodecs.VAR_LONG, Tally::safe,
			Tally::new);
		public static final Tally NONE = new Tally(0, 0L, 0, -1, 0, 0L);

		public boolean down() {
			return this.since > 0L;
		}
	}

	/** Kept in memory only, and gone with the fight. */
	public static final AttachmentType<Tally> TALLY = Synced.of(AttachmentRegistry.<Tally>create(Mistinn.id("dragon_falls"), builder -> builder
		.syncWith(Tally.CODEC, AttachmentSyncPredicate.targetOnly())), Tally.CODEC, Synced.Reach.SELF);

	private DragonFalls() {
	}

	/** Loads the class with the mod, so that what is told to a client is known on both sides. */
	public static void init() {
		Objects.requireNonNull(TALLY);
	}

	public static Tally of(final Player player) {
		return player.getAttachedOrElse(TALLY, Tally.NONE);
	}

	/** Whether this fight has the hunter in its keeping: how they lie and how they get up is its own affair. */
	public static boolean keeps(final Player player) {
		return player.hasAttached(TALLY);
	}

	/** Whether nothing can touch them just now. */
	public static boolean safe(final Player player) {
		Tally tally = of(player);
		return tally.down() || player.level().getGameTime() < tally.safe();
	}

	/** Whether they lie there still, now that the fight itself is over, and nothing more is to come of a blow. */
	public static boolean holds(final ServerPlayer player) {
		if (of(player).down()) {
			falls(player);
			return true;
		}
		return false;
	}

	/** The fight begins: nobody has been down in it. */
	static void begins(final ServerPlayer player) {
		clear(player);
		player.setAttached(TALLY, Tally.NONE);
	}

	/** They have had what would have ended them. Whether they may get up from it. */
	static boolean falls(final ServerPlayer player) {
		Tally tally = of(player);
		if (!tally.down()) {
			long now = player.level().getGameTime();
			tally = new Tally(tally.falls() + 1, now, ALONE, -1, 0, 0L);
			player.setAttached(TALLY, tally);
			player.stopUsingItem();
			Hands.free(player);
			SkytowService.rest(player);
			player.setAttached(DownService.DOWN, new DownService.Down(ALONE, now, now, -1, 0, false));
			crawls(player, true);
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), MistinnSounds.LIMB_DESTROYED, SoundSource.PLAYERS, 1.0F, 0.8F);
		}
		// what was left of them is held at its last
		Body low = BodyService.get(player);
		for (BodyPart part : new BodyPart[] {BodyPart.HEAD, BodyPart.TORSO}) {
			low = low.with(part, 1.0F);
		}
		BodyService.set(player, low);
		return tally.falls() <= MAY;
	}

	static void tick(final ServerPlayer player) {
		Tally tally = of(player);
		if (!tally.down()) {
			return;
		}
		player.stopRiding();
		if (tally.falls() > MAY) {
			return;
		}
		LivingEntity helper = helper(player, tally);
		int helped = helper == null ? Math.max(0, tally.helped() - 1) : tally.helped() + 1;
		if (helped >= HELPED) {
			rises(player, SHARE_HELPED, SAFE_HELPED);
		} else if (player.level().getGameTime() - tally.since() >= tally.lasts()) {
			rises(player, SHARE, SAFE);
		} else if (helped != tally.helped() || helper == null && tally.helper() >= 0) {
			player.setAttached(TALLY, new Tally(tally.falls(), tally.since(), tally.lasts(), helper == null ? -1 : tally.helper(), helped, 0L));
		}
	}

	private static @Nullable LivingEntity helper(final ServerPlayer player, final Tally tally) {
		return tally.helper() >= 0 && player.level().getEntity(tally.helper()) instanceof LivingEntity one && one.isAlive() && one.distanceTo(player) < 3.0F ? one : null;
	}

	/** Somebody puts their hands on a hunter who is down, or takes them away again. */
	public static void helps(final ServerPlayer player, final @Nullable LivingEntity helper) {
		Tally tally = of(player);
		if (tally.down()) {
			player.setAttached(TALLY, new Tally(tally.falls(), tally.since(), tally.lasts(), helper == null ? -1 : helper.getId(), tally.helped(), 0L));
		}
	}

	/** On their feet again, with this much of them mended, not bleeding, and nothing able to touch them for a moment. */
	private static void rises(final ServerPlayer player, final float share, final int safe) {
		Tally tally = of(player);
		player.setAttached(TALLY, new Tally(tally.falls(), 0L, 0, -1, 0, player.level().getGameTime() + safe));
		stands(player);
		float whole = BodyService.max(player) * share;
		Body body = BodyService.get(player);
		for (BodyPart part : BodyPart.values()) {
			if (body.get(part) < whole && !LostLimbs.lost(player, part)) {
				body = body.with(part, whole);
			}
			if (WoundService.drains(player, part)) {
				WoundService.treat(player, part);
			}
		}
		player.clearFire();
		player.removeEffect(MobEffects.POISON);
		player.removeEffect(MobEffects.WITHER);
		BodyService.set(player, body);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 0.7F);
	}

	/** Nothing of this fight is left on them. */
	static void clear(final ServerPlayer player) {
		if (keeps(player)) {
			player.removeAttached(TALLY);
			stands(player);
		}
	}

	private static void stands(final ServerPlayer player) {
		player.removeAttached(DownService.DOWN);
		crawls(player, false);
	}

	private static void crawls(final ServerPlayer player, final boolean down) {
		bear(player.getAttribute(Attributes.MOVEMENT_SPEED), down ? CRAWLS : 0.0);
		bear(player.getAttribute(Attributes.JUMP_STRENGTH), down ? -1.0 : 0.0);
	}

	private static void bear(final @Nullable AttributeInstance of, final double amount) {
		if (of != null) {
			of.removeModifier(CRAWL);
			if (amount != 0.0) {
				of.addTransientModifier(new AttributeModifier(CRAWL, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			}
		}
	}
}
