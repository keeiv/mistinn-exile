package life.shizune.mistinn.weapon.flow;

import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

/**
 * 練氣: what a long sword's hunter has gathered by striking. {@code gauge} is spent on spirit cuts; {@code level} is how far
 * the edge has been sharpened with them (none, white, yellow, red), each step kept until the game time {@code until} and
 * then lost one at a time. Not saved: it is a fight's, and goes with it.
 */
public record Spirit(float gauge, int level, long until) {
	public static final Spirit NONE = new Spirit(0.0F, 0, 0L);
	public static final float FULL = 100.0F;
	public static final int KEENEST = 3;
	/** How long a step of the edge is kept. */
	public static final int KEEPS = 900;
	/** What each step of the edge adds to every blow. */
	public static final double KEENER = 0.04;

	public static final StreamCodec<ByteBuf, Spirit> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.FLOAT, Spirit::gauge, ByteBufCodecs.VAR_INT, Spirit::level, ByteBufCodecs.VAR_LONG, Spirit::until, Spirit::new);
	public static final AttachmentType<Spirit> HELD = Synced.of(AttachmentRegistry.<Spirit>create(Mistinn.id("spirit"), builder -> builder
		.syncWith(STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), STREAM_CODEC, Synced.Reach.SELF);

	/** Loads the class, so the attachment is known on both sides before anyone joins. */
	public static void register() {
	}

	public static Spirit of(final Player hunter) {
		return hunter.getAttachedOrElse(HELD, NONE);
	}

	/** With this much more spirit, or less, never past either end. */
	public Spirit with(final float more) {
		return new Spirit(Math.clamp(this.gauge + more, 0.0F, FULL), this.level, this.until);
	}

	/** One step keener, or as keen as its scabbard can keep it; either way kept afresh. */
	public Spirit keener(final long now, final int most) {
		return new Spirit(this.gauge, Math.min(most, this.level + 1), now + KEEPS);
	}

	/** One step duller, the step below kept afresh. */
	public Spirit duller(final long now) {
		int left = Math.max(0, this.level - 1);
		return new Spirit(this.gauge, left, left == 0 ? 0L : now + KEEPS);
	}
}
