package life.shizune.mistinn.faction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/** A camp: where its fire is, whose people keep it, and when it was last cleared of them, or {@link #KEPT} while it has not been. */
public record Camp(BlockPos fire, Faction whose, long cleared) implements Post {
	/** How far from the fire its people walk. */
	static final int ROUND = 7;
	static final long KEPT = -1L;
	/** One whose fire has been broken up: nobody comes back to it, and its square gets no other. */
	private static final long GONE = -2L;

	public static final Codec<Camp> CODEC = RecordCodecBuilder.create(i -> i.group(
		BlockPos.CODEC.fieldOf("fire").forGetter(Camp::fire),
		Faction.CODEC.fieldOf("whose").forGetter(Camp::whose),
		Codec.LONG.fieldOf("cleared").forGetter(Camp::cleared)
	).apply(i, Camp::new));
	public static final StreamCodec<ByteBuf, Camp> STREAM_CODEC = StreamCodec.composite(
		BlockPos.STREAM_CODEC, Camp::fire,
		ByteBufCodecs.VAR_INT.map(index -> Faction.values()[index], Faction::ordinal), Camp::whose,
		ByteBufCodecs.VAR_LONG, Camp::cleared,
		Camp::new);

	/** Whether nobody has driven its people off, or somebody has moved in since. */
	public boolean kept() {
		return this.cleared == KEPT;
	}

	Camp cleared(final long when) {
		return this.gone() ? this : new Camp(this.fire, this.whose, when);
	}

	/** Whether its fire has been broken up: a camp no longer, only remembered. */
	boolean gone() {
		return this.cleared == GONE;
	}

	Camp broken() {
		return new Camp(this.fire, this.whose, GONE);
	}

	/** Moved into by these. */
	Camp taken(final Faction by) {
		return new Camp(this.fire, by, KEPT);
	}

	@Override
	public long key() {
		return this.fire.asLong();
	}

	@Override
	public boolean same(final Post other) {
		return other instanceof Camp camp && camp.fire.equals(this.fire);
	}

	@Override
	public double past(final BlockPos at) {
		return Math.max(0.0, Math.hypot(at.getX() - this.fire.getX(), at.getZ() - this.fire.getZ()) - ROUND);
	}

	@Override
	public @Nullable BlockPos somewhere(final ServerLevel level) {
		RandomSource random = level.getRandom();
		BlockPos at = BandGround.ground(level, this.fire.getX() + random.nextIntBetweenInclusive(-ROUND, ROUND), this.fire.getZ() + random.nextIntBetweenInclusive(-ROUND, ROUND));
		// not on a tent, nor on the barrel
		return at == null || Math.abs(at.getY() - this.fire.getY()) > 4 || !BandGround.natural(level.getBlockState(at.below())) ? null : at;
	}
}
