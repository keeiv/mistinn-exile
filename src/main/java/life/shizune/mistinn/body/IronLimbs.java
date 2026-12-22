package life.shizune.mistinn.body;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 鏽錨義肢: an iron arm or leg strapped on where one was lost ({@link LostLimbs}). The limb itself
 * stays lost, with no health to it, but the iron one holds, strikes, runs, jumps and rolls; it is
 * only heavier than the one it stands in for ({@link #BURDEN}). It goes with death, as the loss does.
 */
public final class IronLimbs {
	/** How much of a dead limb's burden an iron one still is. */
	public static final double BURDEN = 0.4;
	/** What share of a whole limb it is worth to a roll. */
	public static final float STRENGTH = 0.5F;

	/** Which lost limbs have an iron one, one bit each by {@link BodyPart#ordinal()}. Seen by everyone, so it can be drawn; gone with death. */
	public static final AttachmentType<Integer> FITTED = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("iron_limbs"), builder -> builder
		.persistent(Codec.INT)
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** Which goes on first: a leg to stand on, then the arm that works. */
	private static final BodyPart[] LEGS = {BodyPart.LEFT_LEG, BodyPart.RIGHT_LEG};

	private IronLimbs() {
	}

	/** Loads the class, so {@link #FITTED} is known before anyone joins. */
	static void init() {
	}

	/** The limbs that are both lost and made good in iron. */
	public static int mask(final Player player) {
		return player.getAttachedOrElse(FITTED, 0) & LostLimbs.mask(player);
	}

	public static boolean fitted(final Player player, final BodyPart part) {
		return LostLimbs.lost(mask(player), part);
	}

	/** The body as it can be used: a lost limb with an iron one is as good as a half-spent one, not a dead one. */
	public static Body standing(final Player player) {
		Body body = BodyService.get(player);
		int mask = mask(player);
		for (BodyPart part : BodyPart.values()) {
			if (LostLimbs.lost(mask, part)) {
				body = body.with(part, BodyService.max(player) * STRENGTH);
			}
		}
		return body;
	}

	/** The lost limb an iron one would go on next; null when none is missing. */
	public static @Nullable BodyPart next(final Player player) {
		int missing = LostLimbs.missing(player);
		for (BodyPart leg : LEGS) {
			if (LostLimbs.lost(missing, leg)) {
				return leg;
			}
		}
		BodyPart working = LostLimbs.arm(player.getMainArm());
		BodyPart other = LostLimbs.arm(player.getMainArm().getOpposite());
		return LostLimbs.lost(missing, working) ? working : LostLimbs.lost(missing, other) ? other : null;
	}

	/** Straps an iron limb on where this one was lost. */
	public static void fit(final ServerPlayer player, final BodyPart part) {
		if (!LostLimbs.lost(player, part)) {
			return;
		}
		player.setAttached(FITTED, mask(player) | 1 << part.ordinal());
		BodyService.applyPenalties(player, BodyService.get(player));
	}
}
