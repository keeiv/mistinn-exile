package life.shizune.mistinn.skytow;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;

/**
 * 曳空蟲 a hunter has about them: how many the case holds ({@code held}), and for each one still out, the ticks
 * until it comes back. A bug is spent the moment it is let go and comes home on its own clock; two let go together
 * come back together. Kept on the hunter and seen only by them, for the bugs drawn beside the stamina bar.
 */
public record Skytow(int held, List<Integer> away) {
	public static final Skytow NONE = new Skytow(0, List.of());

	public static final Codec<Skytow> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.optionalFieldOf("held", 0).forGetter(Skytow::held),
		Codec.INT.listOf().optionalFieldOf("away", List.of()).forGetter(Skytow::away)
	).apply(i, Skytow::new));

	public static final StreamCodec<ByteBuf, Skytow> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, Skytow::held,
		ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Skytow::away,
		Skytow::new
	);

	public static final AttachmentType<Skytow> BUGS = Synced.of(AttachmentRegistry.<Skytow>create(Mistinn.id("skytow"), builder -> builder
		.persistent(CODEC)
		.syncWith(STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), STREAM_CODEC, Synced.Reach.SELF);

	public Skytow {
		away = List.copyOf(away);
	}

	/** Loads the class, so the attachment is registered before any hunter joins. */
	public static void register() {
	}

	/** What the hunter has; nothing if they never carried a case. */
	public static Skytow of(final Player player) {
		return player.getAttachedOrElse(BUGS, NONE);
	}

	/** Bugs in the case now, ready to be let go. */
	public int ready() {
		return Math.max(0, this.held - this.away.size());
	}

	/** One more let go: it comes back in {@code ticks}. */
	public Skytow spend(final int ticks) {
		List<Integer> out = new ArrayList<>(this.away);
		out.add(ticks);
		return new Skytow(this.held, out);
	}

	/** The case held, or not: a bug can be out of a case the hunter has since put down, and still comes back to it. */
	public Skytow holding(final int bugs) {
		return new Skytow(bugs, this.away);
	}
}
