package life.shizune.mistinn.work;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** How far a work has come: which it is, how many of its stages are paid for, and what has been put towards the next. */
public record WorkSite(Work work, int stage, int salt, int shares) {
	public static final Codec<WorkSite> CODEC = RecordCodecBuilder.create(i -> i.group(
		Work.CODEC.fieldOf("work").forGetter(WorkSite::work),
		Codec.INT.optionalFieldOf("stage", 0).forGetter(WorkSite::stage),
		Codec.INT.optionalFieldOf("salt", 0).forGetter(WorkSite::salt),
		Codec.INT.optionalFieldOf("shares", 0).forGetter(WorkSite::shares)
	).apply(i, WorkSite::new));
	public static final StreamCodec<ByteBuf, WorkSite> STREAM_CODEC = StreamCodec.composite(
		Work.STREAM_CODEC, WorkSite::work, ByteBufCodecs.VAR_INT, WorkSite::stage, ByteBufCodecs.VAR_INT, WorkSite::salt, ByteBufCodecs.VAR_INT, WorkSite::shares,
		WorkSite::new);

	public WorkSite(final Work work) {
		this(work, 0, 0, 0);
	}

	public boolean whole() {
		return this.stage >= Work.STAGES;
	}

	/** How much salt the next stage still wants. */
	public int saltWanted() {
		return this.whole() ? 0 : Math.max(0, Work.salt(this.stage + 1) - this.salt);
	}

	/** And how many shares of a beast. */
	public int sharesWanted() {
		return this.whole() ? 0 : Math.max(0, Work.shares(this.stage + 1) - this.shares);
	}

	/** With this much more put in, and a stage further on if that was the last of it: what a rarer part counted for besides goes towards the next. */
	WorkSite with(final int moreSalt, final int moreShares) {
		WorkSite after = new WorkSite(this.work, this.stage, this.salt + moreSalt, this.shares + moreShares);
		if (after.whole() || after.saltWanted() > 0 || after.sharesWanted() > 0) {
			return after;
		}
		WorkSite next = new WorkSite(this.work, this.stage + 1, 0, 0);
		return next.whole() ? next : new WorkSite(this.work, next.stage, 0, after.shares - Work.shares(next.stage));
	}
}
