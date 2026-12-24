package life.shizune.mistinn.awakening;

import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.weapon.flow.FlowRules;
import life.shizune.mistinn.weapon.flow.SpiritService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * A charge that does not begin from nothing: a share of it given beforehand to the next heavy blow, if its charge begins in time.
 * The hunter's own client knows it too, so the blow it draws is the one the server lands.
 */
public record HeadStart(Trait trait, float share, long until) {
	public static final StreamCodec<ByteBuf, HeadStart> STREAM_CODEC = StreamCodec.composite(
		Trait.STREAM_CODEC, HeadStart::trait, ByteBufCodecs.FLOAT, HeadStart::share, ByteBufCodecs.VAR_LONG, HeadStart::until, HeadStart::new);
	public static final AttachmentType<HeadStart> GIVEN = Synced.of(AttachmentRegistry.<HeadStart>create(Mistinn.id("head_start"), builder -> builder
		.syncWith(STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), STREAM_CODEC, Synced.Reach.SELF);

	/** What a whole charge comes to in a long sword's spirit. */
	private static final float SPIRIT = 50.0F;

	/** Loads the class, so the attachment is known on both sides before anyone joins. */
	public static void register() {
	}

	/** Gives the hunter this share of their next charge, begun within {@code ticks}; a better one they already have stays. */
	static void give(final ServerPlayer hunter, final Trait trait, final float share, final int ticks) {
		if (FlowRules.wields(hunter)) {
			// a long sword charges nothing: what would have been a charge is spirit
			SpiritService.gain(hunter, share * SPIRIT);
			return;
		}
		HeadStart had = hunter.getAttached(GIVEN);
		long now = hunter.level().getGameTime();
		if (had == null || had.until() < now || had.share() <= share) {
			hunter.setAttached(GIVEN, new HeadStart(trait, share, now + ticks));
		}
	}

	/** The share a charge held for {@code held} ticks was given before it began, 0 to 1; none on another weapon than what gave it. */
	public static float of(final Player hunter, final float held) {
		HeadStart given = hunter.getAttached(GIVEN);
		return given == null || !Awakening.works(hunter, given.trait()) || hunter.level().getGameTime() - held > given.until() ? 0.0F : given.share();
	}

	/** The heavy blow is let go: what it was given is spent. */
	public static void spend(final ServerPlayer hunter) {
		hunter.removeAttached(GIVEN);
	}
}
