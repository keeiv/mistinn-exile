package life.shizune.mistinn.faction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/** A village as the land has it: how far its houses, streets and fields reach, and whether anyone lives there. */
public record Village(int west, int north, int east, int south, boolean lived) implements Post {
	/** How wide a village grows at the most, for one that hunters and villagers go on building. */
	private static final int WIDEST = 256;

	public static final Codec<Village> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("west").forGetter(Village::west),
		Codec.INT.fieldOf("north").forGetter(Village::north),
		Codec.INT.fieldOf("east").forGetter(Village::east),
		Codec.INT.fieldOf("south").forGetter(Village::south),
		Codec.BOOL.fieldOf("lived").forGetter(Village::lived)
	).apply(i, Village::new));
	public static final StreamCodec<ByteBuf, Village> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, Village::west,
		ByteBufCodecs.VAR_INT, Village::north,
		ByteBufCodecs.VAR_INT, Village::east,
		ByteBufCodecs.VAR_INT, Village::south,
		ByteBufCodecs.BOOL, Village::lived,
		Village::new);

	/** Whether this column is in the village, or no more than {@code round} blocks off it. */
	public boolean covers(final double x, final double z, final double round) {
		return x >= this.west - round && x < this.east + 1 + round && z >= this.north - round && z < this.south + 1 + round;
	}

	/** Whether the two are one village: they overlap, or stand no more than {@code round} blocks apart. */
	public boolean joins(final Village other, final int round) {
		return this.west <= other.east + round && other.west <= this.east + round && this.north <= other.south + round && other.north <= this.south + round;
	}

	/** The two as one, or this one alone if that would be wider than a village is. */
	public Village with(final Village other) {
		Village both = new Village(Math.min(this.west, other.west), Math.min(this.north, other.north), Math.max(this.east, other.east), Math.max(this.south, other.south),
			this.lived || other.lived);
		return both.east - both.west > WIDEST || both.south - both.north > WIDEST ? this : both;
	}

	public Village lived(final boolean now) {
		return new Village(this.west, this.north, this.east, this.south, now);
	}

	@Override
	public long key() {
		return (long) this.middleX() << 32 | this.middleZ() & 0xFFFFFFFFL;
	}

	@Override
	public boolean same(final Post other) {
		return other instanceof Village village && village.joins(this, 0);
	}

	@Override
	public double past(final BlockPos at) {
		return Math.hypot(Math.max(0, Math.max(this.west - at.getX(), at.getX() - this.east)), Math.max(0, Math.max(this.north - at.getZ(), at.getZ() - this.south)));
	}

	@Override
	public @Nullable BlockPos somewhere(final ServerLevel level) {
		return BandGround.ground(level, level.getRandom().nextIntBetweenInclusive(this.west, this.east), level.getRandom().nextIntBetweenInclusive(this.north, this.south));
	}

	public int middleX() {
		return Math.floorDiv(this.west + this.east, 2);
	}

	public int middleZ() {
		return Math.floorDiv(this.north + this.south, 2);
	}

	/** Every square of the land it stands on, whole or in part. */
	public void squares(final BiConsumer<Integer, Integer> each) {
		for (int x = Hold.square(this.west); x <= Hold.square(this.east); x++) {
			for (int z = Hold.square(this.north); z <= Hold.square(this.south); z++) {
				each.accept(x, z);
			}
		}
	}
}
