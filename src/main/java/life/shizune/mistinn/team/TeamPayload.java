package life.shizune.mistinn.team;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Where the other hunters are, sent to each hunter every {@link TeamService#REPORT_TICKS} ticks. */
public record TeamPayload(List<Member> members) implements CustomPacketPayload {
	public static final Type<TeamPayload> TYPE = new Type<>(Mistinn.id("team"));

	/** An open wound with nothing tied over it. */
	public static final int BLEEDING = 1;
	/** A broken bone with no splint on it. */
	public static final int BROKEN = 2;
	/** A part of the body that is quite gone, until a surgery kit. */
	public static final int LOST = 4;

	/**
	 * One other hunter: who, their colour, where they stand and face, how much of their health is left (0 to 1), and, when
	 * they are down, how many seconds they have before they bleed out; and what is wrong with them (see {@link #BLEEDING}).
	 */
	public record Member(UUID id, String name, int colour, Identifier dimension, double x, double z, float yaw, boolean downed, float health,
		int bleed, int hurt) {
		public static final StreamCodec<ByteBuf, Member> CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, Member::id,
			ByteBufCodecs.stringUtf8(16), Member::name,
			ByteBufCodecs.INT, Member::colour,
			Identifier.STREAM_CODEC, Member::dimension,
			ByteBufCodecs.DOUBLE, Member::x,
			ByteBufCodecs.DOUBLE, Member::z,
			ByteBufCodecs.FLOAT, Member::yaw,
			ByteBufCodecs.BOOL, Member::downed,
			ByteBufCodecs.FLOAT, Member::health,
			ByteBufCodecs.VAR_INT, Member::bleed,
			ByteBufCodecs.VAR_INT, Member::hurt,
			Member::new);
	}

	public static final StreamCodec<ByteBuf, TeamPayload> CODEC = Member.CODEC.apply(ByteBufCodecs.list(16))
		.map(TeamPayload::new, TeamPayload::members);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
