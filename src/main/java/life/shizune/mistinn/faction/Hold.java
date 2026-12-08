package life.shizune.mistinn.faction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * A square of the land as the factions hold it: whose it was to begin with, whose it is now (nobody's, if empty), and how firmly,
 * 0 to {@link #FIRMEST}.
 */
public record Hold(int x, int z, Optional<Faction> home, Optional<Faction> owner, int strength) {
	/** How wide a square is, in blocks. */
	public static final int SIDE = 128;
	public static final int FIRMEST = 5;

	public static final Codec<Hold> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("x").forGetter(Hold::x),
		Codec.INT.fieldOf("z").forGetter(Hold::z),
		Faction.CODEC.optionalFieldOf("home").forGetter(Hold::home),
		Faction.CODEC.optionalFieldOf("owner").forGetter(Hold::owner),
		Codec.INT.fieldOf("strength").forGetter(Hold::strength)
	).apply(i, Hold::new));
	private static final StreamCodec<ByteBuf, Optional<Faction>> WHOSE = ByteBufCodecs.VAR_INT.map(
		index -> index == 0 ? Optional.empty() : Optional.of(Faction.values()[index - 1]), faction -> faction.map(f -> f.ordinal() + 1).orElse(0));
	public static final StreamCodec<ByteBuf, Hold> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, Hold::x,
		ByteBufCodecs.VAR_INT, Hold::z,
		WHOSE, Hold::home,
		WHOSE, Hold::owner,
		ByteBufCodecs.VAR_INT, Hold::strength,
		Hold::new);

	/** Taken by someone, held this firmly. */
	public Hold taken(final Faction by, final int firmly) {
		return new Hold(this.x, this.z, this.home, Optional.of(by), firmly);
	}

	/** Held more firmly, or less; with nothing left of it, it is nobody's. */
	public Hold firmer(final int by) {
		int now = Math.min(FIRMEST, this.strength + by);
		return now <= 0 ? new Hold(this.x, this.z, this.home, Optional.empty(), 0) : new Hold(this.x, this.z, this.home, this.owner, now);
	}

	public boolean heldBy(final Faction faction) {
		return this.owner.isPresent() && this.owner.get() == faction;
	}

	public int middleX() {
		return this.x * SIDE + SIDE / 2;
	}

	public int middleZ() {
		return this.z * SIDE + SIDE / 2;
	}

	public long key() {
		return key(this.x, this.z);
	}

	public static long key(final int x, final int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	/** Which square a block lies in, along one axis. */
	public static int square(final double at) {
		return Math.floorDiv(Mth.floor(at), SIDE);
	}
}
