package life.shizune.mistinn.hunt;

import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A great beast is far bigger than the box it stands in: its head, tail, wings and claws reach well past it. A swing
 * that meets none of the box but one of its parts ({@link GreatBeast#boxes}) still lands: the hunter's side sees the part
 * under the crosshair and says so ({@link Payload}), and this side checks the line from the hunter's eyes again before
 * the blow is struck.
 */
public final class BeastReach {
	/** How much farther this side lets the line run than the hunter's own reach, for the time the word took. */
	public static final double SLACK = 1.0;

	/** A hunter's swing met this beast's part, past its box. */
	public record Payload(int beast) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(Mistinn.id("beast_reach"));
		public static final StreamCodec<ByteBuf, Payload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Payload::beast, Payload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private BeastReach() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Payload.TYPE, Payload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Payload.TYPE, (payload, context) -> reach(context.player(), payload.beast()));
	}

	/** A hunter's word that their swing met this beast's part: checked again here, then struck. */
	public static void reach(final ServerPlayer player, final int id) {
		Entity entity = player.level().getEntity(id);
		if (!(entity instanceof GreatBeast beast) || !beast.isAlive() || player.isSpectator()) {
			return;
		}
		double reach = player.entityInteractionRange() + SLACK;
		if (BeastPart.reached(beast, beast.size(), beast.boxes(), player.getEyePosition(), player.getLookAngle(), reach) == null) {
			return;
		}
		player.attack(beast);
	}

	/** The great beast whose part the hunter is looking at, nearer than {@code within} blocks; null for none. */
	public static @Nullable GreatBeast aimed(final Player player, final double within) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		GreatBeast best = null;
		double nearest = within;
		for (GreatBeast beast : player.level().getEntitiesOfClass(GreatBeast.class, new AABB(eye, eye).inflate(within + 40.0), GreatBeast::isAlive)) {
			double at = BeastPart.reachedAt(beast, beast.size(), beast.boxes(), eye, look, within);
			if (at < nearest) {
				nearest = at;
				best = beast;
			}
		}
		return best;
	}
}
