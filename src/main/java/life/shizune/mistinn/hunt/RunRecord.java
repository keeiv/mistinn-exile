package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * A hunter's best on 連續狩獵 ({@link HuntChain}): the most brought down in one run, how many runs went the whole way, the
 * hardest of those by its easiest beast, and the quickest of them in ticks.
 */
public record RunRecord(int most, int whole, int hardest, int quickest) {
	public static final RunRecord NONE = new RunRecord(0, 0, 0, 0);
	public static final Codec<RunRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("most").forGetter(RunRecord::most),
		Codec.INT.fieldOf("whole").forGetter(RunRecord::whole),
		Codec.INT.fieldOf("hardest").forGetter(RunRecord::hardest),
		Codec.INT.fieldOf("quickest").forGetter(RunRecord::quickest)
	).apply(i, RunRecord::new));
	public static final StreamCodec<ByteBuf, RunRecord> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, RunRecord::most, ByteBufCodecs.VAR_INT, RunRecord::whole, ByteBufCodecs.VAR_INT, RunRecord::hardest,
		ByteBufCodecs.VAR_INT, RunRecord::quickest, RunRecord::new);
	public static final AttachmentType<RunRecord> BEST = Synced.of(AttachmentRegistry.<RunRecord>create(Mistinn.id("run_record"), builder -> builder
		.persistent(CODEC)
		.copyOnDeath()
		.syncWith(STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), STREAM_CODEC, Synced.Reach.SELF);

	static void init() {
		// loading the class registers the attachment
	}

	public static RunRecord of(final Player hunter) {
		return hunter.getAttachedOrElse(BEST, NONE);
	}

	/** This record with one more run in it: so many wins, the easiest of them at this level, in so many ticks. */
	public RunRecord with(final int wins, final int lowest, final int ticks) {
		if (wins < HuntChain.MOST) {
			return new RunRecord(Math.max(this.most, wins), this.whole, this.hardest, this.quickest);
		}
		return new RunRecord(wins, this.whole + 1, Math.max(this.hardest, lowest), this.quickest <= 0 ? ticks : Math.min(this.quickest, ticks));
	}

	/** Whether this one is better than another in anything but how many runs there were. */
	private boolean beats(final RunRecord was) {
		return this.most > was.most || this.hardest > was.hardest || this.quickest != was.quickest;
	}

	/** Tells a hunter whose run is over what it came to, and keeps it if it was their best. */
	static void over(final ServerPlayer hunter, final int wins, final int lowest, final int ticks, final int shards) {
		if (wins <= 0) {
			return;
		}
		hunter.sendSystemMessage(Component.translatable("message.mistinn.chain.over", wins, HuntLog.time(ticks), shards).withStyle(ChatFormatting.GOLD));
		if (hunter.isCreative()) {
			return;
		}
		RunRecord was = of(hunter);
		RunRecord now = was.with(wins, lowest, ticks);
		hunter.setAttached(BEST, now);
		if (now.beats(was)) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.chain.best").withStyle(ChatFormatting.YELLOW));
		}
	}

	/** What the ledger says of it. */
	public Component told() {
		return this.whole == 0 ? Component.translatable("gui.mistinn.chain.best", this.most)
			: Component.translatable("gui.mistinn.chain.best.whole", this.whole, this.hardest, HuntLog.time(this.quickest));
	}
}
