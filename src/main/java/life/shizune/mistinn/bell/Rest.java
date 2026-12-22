package life.shizune.mistinn.bell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * 歇腳處: where a hunter has rested besides their bell. A bed (or a respawn anchor) and a golden bell both remember a hunter,
 * and the later of the two brings them back first; the other is still there to choose on the death screen.
 *
 * <p>{@code before} is the golden bell they had when a one-time bell took them, and {@code bedBefore} whether a bed had come
 * after it: both hold again once the one-time bell has done its work. {@code nights} are the nights slept through in the last
 * hour, and {@code mended} when a one-time bell last closed their wounds, both in real time as the bells keep it.
 */
public record Rest(Optional<GlobalPos> bed, boolean bedLast, Optional<GlobalPos> before, boolean bedBefore, List<Long> nights, long mended) {
	public static final Rest NONE = new Rest(Optional.empty(), false, Optional.empty(), false, List.of(), 0L);

	public static final Codec<Rest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
		GlobalPos.CODEC.optionalFieldOf("bed").forGetter(Rest::bed),
		Codec.BOOL.optionalFieldOf("bed_last", false).forGetter(Rest::bedLast),
		GlobalPos.CODEC.optionalFieldOf("before").forGetter(Rest::before),
		Codec.BOOL.optionalFieldOf("bed_before", false).forGetter(Rest::bedBefore),
		Codec.LONG.listOf().optionalFieldOf("nights", List.of()).forGetter(Rest::nights),
		Codec.LONG.optionalFieldOf("mended", 0L).forGetter(Rest::mended)
	).apply(instance, Rest::new));

	/** All a client is told: the bed, and whether it comes before the bell. The rest is the server's to keep. */
	public static final StreamCodec<ByteBuf, Rest> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.optional(GlobalPos.STREAM_CODEC), Rest::bed,
		ByteBufCodecs.BOOL, Rest::bedLast,
		(bed, last) -> new Rest(bed, last, Optional.empty(), false, List.of(), 0L));

	public Rest {
		// without a bed there is none to come first
		bedLast = bedLast && bed.isPresent();
		nights = List.copyOf(nights);
	}

	/** The bed the hunter has now, and whether it is the later of the two. */
	public Rest withBed(final Optional<GlobalPos> now, final boolean last) {
		return new Rest(now, last, this.before, this.bedBefore, this.nights, this.mended);
	}

	/** What a one-time bell stands in front of, to be put back afterwards. */
	public Rest withBefore(final Optional<GlobalPos> bell, final boolean bedLastThen) {
		return new Rest(this.bed, this.bedLast, bell, bedLastThen, this.nights, this.mended);
	}

	public Rest withNights(final List<Long> slept) {
		return new Rest(this.bed, this.bedLast, this.before, this.bedBefore, slept, this.mended);
	}

	public Rest withMended(final long at) {
		return new Rest(this.bed, this.bedLast, this.before, this.bedBefore, this.nights, at);
	}
}
