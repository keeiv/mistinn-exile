package life.shizune.mistinn.wendrake;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Where a hunter's own wendrake is, for their own map: whether it is on its way to them, and whether it lies where it fell. */
public record Whereabouts(GlobalPos at, boolean coming, boolean downed) {
	private static final Codec<Whereabouts> CODEC = RecordCodecBuilder.create(i -> i.group(
		GlobalPos.CODEC.fieldOf("at").forGetter(Whereabouts::at),
		Codec.BOOL.optionalFieldOf("coming", false).forGetter(Whereabouts::coming),
		Codec.BOOL.optionalFieldOf("downed", false).forGetter(Whereabouts::downed)
	).apply(i, Whereabouts::new));
	private static final StreamCodec<ByteBuf, Whereabouts> STREAM_CODEC = StreamCodec.composite(
		GlobalPos.STREAM_CODEC, Whereabouts::at,
		ByteBufCodecs.BOOL, Whereabouts::coming,
		ByteBufCodecs.BOOL, Whereabouts::downed,
		Whereabouts::new);

	public static final AttachmentType<Whereabouts> WHERE = Synced.of(AttachmentRegistry.<Whereabouts>create(Mistinn.id("wendrake_whereabouts"),
		builder -> builder.persistent(CODEC).copyOnDeath().syncWith(STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), STREAM_CODEC, Synced.Reach.SELF);

	/** Known before the first hunter joins, or that one never hears of it. */
	static void register() {
	}
}
