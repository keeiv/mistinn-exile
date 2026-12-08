package life.shizune.mistinn.path;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.boss.PlayerAction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jspecify.annotations.Nullable;

/**
 * One tick of 3412．鏽錨使徒's mind, for those with developer mode on: the branch it took ({@code thought}) and the move that came of it
 * ({@code made}, or null), the move being carried out and how far into it, the other as they see them, what they count down, and
 * what each answer and each blow was worth when last weighed.
 */
public record ThoughtPayload(int entity, long time, Thought thought, @Nullable ApostleMove made, @Nullable ApostleMove move, int tick,
	ApostleChoice.@Nullable Situation seen, Counts counts, float health, List<Option> answers, List<Option> blows) implements CustomPacketPayload {
	public static final Type<ThoughtPayload> TYPE = new Type<>(Mistinn.id("thought"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ThoughtPayload> CODEC = StreamCodec.of((buf, payload) -> payload.write(buf), ThoughtPayload::read);

	/** What they count: what a guard is worth, the breath before the next blow, how long the other is open, the way in, and the next answer. */
	public record Counts(float guardWorth, int pause, int opening, int inside, int react) {
	}

	/** One choice as it was weighed: what it is called, what it was worth, and how likely it was to be taken, 0 to 1. */
	public record Option(String name, float worth, float odds) {
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	private void write(final RegistryFriendlyByteBuf buf) {
		buf.writeVarInt(this.entity);
		buf.writeVarLong(this.time);
		buf.writeByte(this.thought.ordinal());
		move(buf, this.made);
		move(buf, this.move);
		buf.writeVarInt(this.tick);
		buf.writeBoolean(this.seen != null);
		if (this.seen != null) {
			ApostleChoice.Situation s = this.seen;
			buf.writeFloat((float) s.distance());
			buf.writeFloat((float) s.reach());
			buf.writeBoolean(s.facing());
			buf.writeByte(s.action().ordinal());
			buf.writeFloat(s.stamina());
			buf.writeVarInt(s.sinceSwing());
			buf.writeVarInt(s.cooldown());
			buf.writeFloat((float) s.closing());
			buf.writeVarInt(s.beat());
			buf.writeBoolean(s.serious());
			buf.writeFloat((float) s.sharp());
		}
		buf.writeFloat(this.counts.guardWorth);
		buf.writeVarInt(this.counts.pause);
		buf.writeVarInt(this.counts.opening);
		buf.writeVarInt(this.counts.inside);
		buf.writeVarInt(this.counts.react);
		buf.writeFloat(this.health);
		options(buf, this.answers);
		options(buf, this.blows);
	}

	private static ThoughtPayload read(final RegistryFriendlyByteBuf buf) {
		int entity = buf.readVarInt();
		long time = buf.readVarLong();
		Thought thought = Thought.byIndex(buf.readByte());
		ApostleMove made = move(buf);
		ApostleMove move = move(buf);
		int tick = buf.readVarInt();
		ApostleChoice.Situation seen = null;
		if (buf.readBoolean()) {
			seen = new ApostleChoice.Situation(buf.readFloat(), buf.readFloat(), buf.readBoolean(), PlayerAction.values()[buf.readByte()], buf.readFloat(),
				buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readVarInt(), buf.readBoolean(), buf.readFloat());
		}
		Counts counts = new Counts(buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
		return new ThoughtPayload(entity, time, thought, made, move, tick, seen, counts, buf.readFloat(), options(buf), options(buf));
	}

	private static void move(final RegistryFriendlyByteBuf buf, final @Nullable ApostleMove move) {
		buf.writeByte(move == null ? -1 : move.ordinal());
	}

	private static @Nullable ApostleMove move(final RegistryFriendlyByteBuf buf) {
		int index = buf.readByte();
		return index < 0 ? null : ApostleMove.values()[index];
	}

	private static void options(final RegistryFriendlyByteBuf buf, final List<Option> options) {
		buf.writeByte(options.size());
		for (Option option : options) {
			buf.writeUtf(option.name);
			buf.writeFloat(option.worth);
			buf.writeFloat(option.odds);
		}
	}

	private static List<Option> options(final RegistryFriendlyByteBuf buf) {
		int size = buf.readByte();
		List<Option> out = new ArrayList<>(size);
		for (int i = 0; i < size; i++) {
			out.add(new Option(buf.readUtf(), buf.readFloat(), buf.readFloat()));
		}
		return out;
	}
}
