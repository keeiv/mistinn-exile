package life.shizune.mistinn.test;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;

/**
 * What the server has sent its clients since the count was started, by kind: the game's own packets by class, the
 * mod's and Fabric's by payload id; a bundle counts each packet in it. Counted only while switched on.
 */
public final class PacketCount {
	private static final Map<String, Integer> SENT = new HashMap<>();
	private static volatile boolean counting;

	private PacketCount() {
	}

	public static synchronized void start() {
		SENT.clear();
		counting = true;
	}

	/** Stops the count and gives the {@code top} kinds sent most, with how many of each per second over {@code seconds}. */
	public static synchronized String stop(final int top, final double seconds) {
		counting = false;
		int total = SENT.values().stream().mapToInt(Integer::intValue).sum();
		return String.format("%.0f packets/s; ", total / seconds) + SENT.entrySet().stream()
			.sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
			.limit(top)
			.map(e -> e.getKey() + " " + String.format("%.1f", e.getValue() / seconds))
			.collect(Collectors.joining(", "));
	}

	public static void sent(final Packet<?> packet) {
		if (!counting) {
			return;
		}
		if (packet instanceof BundlePacket<?> bundle) {
			for (Packet<?> inner : bundle.subPackets()) {
				sent(inner);
			}
			return;
		}
		String kind = packet instanceof ClientboundCustomPayloadPacket custom ? custom.payload().type().id().toString()
			: packet.getClass().getSimpleName();
		synchronized (PacketCount.class) {
			SENT.merge(kind, 1, Integer::sum);
		}
	}
}
