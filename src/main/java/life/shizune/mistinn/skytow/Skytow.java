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
 * 曳空蟲 a hunter has about them: how many the case holds ({@code held}), for each one still out the ticks until it
 * comes back, how long a wild bug caught at a firefly bush still stays ({@code wild}, in ticks; it is one of those held
 * while it does), and how many are holding a snare line strung low ({@code strung}; they start home only when it comes
 * down). A bug is spent the moment it is let go and comes home on its own clock; two let go together come back together.
 * Kept on the hunter and seen only by them, for the bugs drawn beside the stamina bar. The bugs on a line are not
 * written to disk: lines are not kept over a restart, so after one those bugs are simply home.
 */
public record Skytow(int held, List<Integer> away, int wild, int strung) {
	public static final Skytow NONE = new Skytow(0, List.of(), 0, 0);

	public static final Codec<Skytow> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.optionalFieldOf("held", 0).forGetter(Skytow::held),
		Codec.INT.listOf().optionalFieldOf("away", List.of()).forGetter(Skytow::away),
		Codec.INT.optionalFieldOf("wild", 0).forGetter(Skytow::wild)
	).apply(i, (held, away, wild) -> new Skytow(held, away, wild, 0)));

	public static final StreamCodec<ByteBuf, Skytow> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, Skytow::held,
		ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Skytow::away,
		ByteBufCodecs.VAR_INT, Skytow::wild,
		ByteBufCodecs.VAR_INT, Skytow::strung,
		Skytow::new
	);

	/** The hunter's bugs, as they stand. A respawned hunter has them all back. */
	public static final AttachmentType<Skytow> BUGS = Synced.of(AttachmentRegistry.<Skytow>create(Mistinn.id("skytow"), builder -> builder
		.persistent(CODEC)
		.syncWith(STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), STREAM_CODEC, Synced.Reach.SELF);

	public Skytow {
		away = List.copyOf(away);
	}

	/** Bugs with none of them on a line. */
	public Skytow(final int held, final List<Integer> away, final int wild) {
		this(held, away, wild, 0);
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
		return Math.max(0, this.held - this.away.size() - this.strung);
	}

	/** One more let go: it comes back in {@code ticks}. */
	public Skytow spend(final int ticks) {
		List<Integer> out = new ArrayList<>(this.away);
		out.add(ticks);
		return new Skytow(this.held, out, this.wild, this.strung);
	}

	/** The bug let go last, its line snapped: it is {@code ticks} longer finding its way home. */
	public Skytow snapped(final int ticks) {
		if (this.away.isEmpty()) {
			return this;
		}
		List<Integer> out = new ArrayList<>(this.away);
		out.set(out.size() - 1, out.getLast() + ticks);
		return new Skytow(this.held, out, this.wild, this.strung);
	}

	/** A wild bug in the case for {@code ticks}, or for that long again if one is already there. */
	public Skytow withWild(final int ticks) {
		return new Skytow(this.held, this.away, ticks, this.strung);
	}

	/** {@code bugs} more go to hold a line. */
	public Skytow string(final int bugs) {
		return new Skytow(this.held, this.away, this.wild, this.strung + bugs);
	}

	/** A line of {@code bugs} comes down: they let go and are {@code ticks} from home. */
	public Skytow unstring(final int bugs, final int ticks) {
		List<Integer> out = new ArrayList<>(this.away);
		int freed = Math.min(bugs, this.strung);
		for (int i = 0; i < freed; i++) {
			out.add(ticks);
		}
		return new Skytow(this.held, out, this.wild, this.strung - freed);
	}
}
