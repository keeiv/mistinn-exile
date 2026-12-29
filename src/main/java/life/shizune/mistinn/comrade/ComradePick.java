package life.shizune.mistinn.comrade;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

/**
 * Whom a hunter asks along, and what each is to bring. It is told again before each fight, looked over here, and kept in
 * memory only. Whoever is asked for something they cannot bring is not asked at all.
 */
public final class ComradePick {
	/** For everybody in their order, what they are to bring: nothing for one who is not asked. */
	public record Payload(List<List<Integer>> asked) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(Mistinn.id("comrades"));
		public static final StreamCodec<ByteBuf, Payload> CODEC = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(ComradeArm.values().length))
			.apply(ByteBufCodecs.list(ComradeWho.values().length)).map(Payload::new, Payload::asked);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private static final Map<UUID, Map<ComradeWho, List<ComradeArm>>> CHOSEN = new HashMap<>();

	private ComradePick() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(Payload.TYPE, Payload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Payload.TYPE, (payload, context) -> accept(context.player(), payload.asked()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CHOSEN.remove(handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> CHOSEN.clear());
	}

	/** What a client asks for, as far as it can be had. */
	public static void accept(final Player player, final List<List<Integer>> asked) {
		Map<ComradeWho, List<ComradeArm>> all = new EnumMap<>(ComradeWho.class);
		for (int i = 0; i < Math.min(asked.size(), ComradeWho.values().length); i++) {
			List<ComradeArm> arms = new ArrayList<>();
			for (int each : asked.get(i)) {
				if (each >= 0 && each < ComradeArm.values().length) {
					arms.add(ComradeArm.of(each));
				}
			}
			if (arms.size() == asked.get(i).size() && ComradeWho.of(i).may(arms)) {
				all.put(ComradeWho.of(i), List.copyOf(arms));
			}
		}
		CHOSEN.put(player.getUUID(), all);
	}

	/** Whom this hunter has asked along, with what. */
	public static Map<ComradeWho, List<ComradeArm>> of(final Player player) {
		return CHOSEN.getOrDefault(player.getUUID(), Map.of());
	}
}
