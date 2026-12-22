package life.shizune.mistinn.path;

import life.shizune.mistinn.Mistinn;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A line as those who watch draw it: the game time its move {@code began}, the ticks of it at which the bug goes, bites, the
 * body goes and is there (all of them nothing: the line has just been cut), where the body was, goes from, goes to and how
 * the way bends, and the bug, or the one it bit ({@code target}; -1 for the air).
 */
public record ApostleLinePayload(int entity, int target, long began, int cast, int bite, int pull, int land, boolean drop, Vec3 at, Vec3 from, Vec3 to, Vec3 bulge, Vec3 bug)
	implements CustomPacketPayload {
	public static final Type<ApostleLinePayload> TYPE = new Type<>(Mistinn.id("apostle_line"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ApostleLinePayload> CODEC = StreamCodec.of((buf, line) -> line.write(buf), ApostleLinePayload::read);

	private void write(final RegistryFriendlyByteBuf buf) {
		buf.writeVarInt(this.entity);
		buf.writeVarInt(this.target + 1);
		buf.writeVarLong(this.began);
		for (int tick : new int[] {this.cast, this.bite, this.pull, this.land}) {
			buf.writeByte(tick);
		}
		buf.writeBoolean(this.drop);
		for (Vec3 place : new Vec3[] {this.at, this.from, this.to, this.bulge, this.bug}) {
			Vec3.STREAM_CODEC.encode(buf, place);
		}
	}

	private static ApostleLinePayload read(final RegistryFriendlyByteBuf buf) {
		return new ApostleLinePayload(buf.readVarInt(), buf.readVarInt() - 1, buf.readVarLong(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readBoolean(),
			Vec3.STREAM_CODEC.decode(buf), Vec3.STREAM_CODEC.decode(buf), Vec3.STREAM_CODEC.decode(buf), Vec3.STREAM_CODEC.decode(buf), Vec3.STREAM_CODEC.decode(buf));
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** Whether this only says that the line has been cut. */
	public boolean cut() {
		return this.land == 0;
	}

	/** Whether the body goes with it at all; the others bring something in. */
	public boolean carries() {
		return !this.from.equals(this.to);
	}

	/** Whether it goes straight up and is hung from. */
	public boolean up() {
		return this.carries() && !this.drop && this.to.y - this.from.y > 2.5 && this.bulge.lengthSqr() == 0.0;
	}

	/** The tick to which there is weight on it: hung from, until the next that is told of it. */
	public int lasts() {
		return this.up() ? this.land + 6 : this.land;
	}

	/** Where the body is at the end of this tick of the move; null while the line does not carry it. */
	public @Nullable Vec3 place(final float tick) {
		if (this.land <= this.pull || this.from.equals(this.to)) {
			return null;
		}
		if (tick < this.pull) {
			return this.at.equals(this.from) ? null : this.at.lerp(this.from, Math.clamp((tick + 1.0F) / this.pull, 0.0F, 1.0F));
		}
		double x = Math.clamp((tick - this.pull + 1.0) / (this.land - this.pull), 0.0, 1.0);
		double u = this.drop ? x * x : ApostleSilk.along(x);
		return this.from.lerp(this.to, u).add(this.bulge.scale(4.0 * u * (1.0 - u)));
	}
}
