package life.shizune.mistinn.path;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * What 3412．鏽錨使徒 is thinking, written down as it is thought and sent to whoever has developer mode on nearby. It only
 * listens: nothing here is asked twice and no dice are thrown, so the fight is the same fight whether or not anyone reads along.
 */
public final class ApostleThoughts {
	/** How far off their thoughts are still shown, in blocks. */
	private static final double HEARD = 64.0;
	/** Those with developer mode on. */
	private static final Set<UUID> READERS = new HashSet<>();

	private final RustApostle self;
	private Thought thought = Thought.APPROACH;
	private @Nullable ApostleMove made;
	private List<ThoughtPayload.Option> answers = List.of();
	private List<ThoughtPayload.Option> blows = List.of();

	ApostleThoughts(final RustApostle self) {
		this.self = self;
	}

	/** A client's developer mode, switched on or off. */
	public record ReadPayload(boolean on) implements CustomPacketPayload {
		public static final Type<ReadPayload> TYPE = new Type<>(Mistinn.id("read_thoughts"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ReadPayload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, ReadPayload::on, ReadPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(ThoughtPayload.TYPE, ThoughtPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ReadPayload.TYPE, ReadPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ReadPayload.TYPE, (payload, context) -> {
			if (payload.on()) {
				READERS.add(context.player().getUUID());
			} else {
				READERS.remove(context.player().getUUID());
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> READERS.remove(handler.getPlayer().getUUID()));
	}

	/** The branch taken, and the move that came of it, which is handed straight back. */
	@Nullable ApostleMove at(final Thought thought, final @Nullable ApostleMove made) {
		this.thought = thought;
		this.made = made;
		return made;
	}

	/** What each answer to a swing was worth, as it was weighed. */
	void answers(final double[] worth, final double sharp) {
		if (!READERS.isEmpty()) {
			List<String> names = new ArrayList<>();
			for (ApostleChoice.Answer answer : ApostleChoice.Answer.values()) {
				names.add(answer.name());
			}
			this.answers = table(names, worth, sharp);
		}
	}

	/** What each blow was worth, as it was weighed. */
	void blows(final List<ApostleMove> moves, final double[] worth, final double sharp) {
		if (!READERS.isEmpty()) {
			this.blows = table(moves.stream().map(ApostleMove::name).toList(), worth, sharp);
		}
	}

	private static List<ThoughtPayload.Option> table(final List<String> names, final double[] worth, final double sharp) {
		double[] odds = ApostleChoice.odds(worth, sharp);
		List<ThoughtPayload.Option> out = new ArrayList<>();
		for (int i = 0; i < worth.length; i++) {
			if (worth[i] > 0.0) {
				out.add(new ThoughtPayload.Option(names.get(i), (float) worth[i], (float) odds[i]));
			}
		}
		out.sort(Comparator.comparingDouble(ThoughtPayload.Option::odds).reversed());
		return List.copyOf(out);
	}

	/** Sends the tick that has just been thought through, and begins the next. */
	void turn(final ServerLevel level, final ApostleChoice.@Nullable Situation seen, final ThoughtPayload.Counts counts) {
		ApostleMove move = this.self.move();
		if (!READERS.isEmpty()) {
			ThoughtPayload payload = null;
			for (ServerPlayer player : level.players()) {
				if (READERS.contains(player.getUUID()) && player.distanceToSqr(this.self) < HEARD * HEARD) {
					if (payload == null) {
						payload = new ThoughtPayload(this.self.getId(), level.getGameTime(), this.thought, this.made, move, this.self.moveTicks, seen, counts,
							this.self.getHealth() / this.self.getMaxHealth(), this.answers, this.blows);
					}
					ServerPlayNetworking.send(player, payload);
				}
			}
		}
		this.at(move == null ? Thought.APPROACH : Thought.MOVING, null);
	}
}
