package life.shizune.mistinn.team;

import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.faction.FactionFighter;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.skill.MindPerks;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Bringing a downed hunter back: who has hold of whom, kneeling beside them (F) or dragging them along (H). How long the
 * downed have left, and what a rescue comes to, is {@link DownService}'s.
 */
public final class RescueService {
	/** Ticks a rescue takes, either way: fixed, nothing shortens it. */
	public static final int RESCUE_TICKS = 10 * 20;
	/** How near a teammate must be to start a rescue, and to keep one going in place. */
	public static final double REACH = 2.5;
	/** How far behind the rescuer a dragged hunter is held, and how far they may trail before it breaks off. */
	public static final double DRAG_BEHIND = 1.1;
	public static final double DRAG_BREAK = 4.0;
	/** A rescuer dragging someone walks this much slower. */
	public static final double DRAG_SLOW = -0.4;

	private static final Identifier DRAGGING = Mistinn.id("dragging");

	private RescueService() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(RescuePayload.TYPE, RescuePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(RescuePayload.TYPE, (payload, context) -> handle(context.player(), payload));
	}

	/**
	 * {@code rescuer} starts bringing {@code casualty} back, in place or dragging them; false when they
	 * may not (too far, already helped by someone else, or not their own to move themselves).
	 */
	public static boolean startRescue(final ServerPlayer rescuer, final ServerPlayer casualty, final boolean drag) {
		DownService.Down down = DownService.get(casualty);
		if (down == null || rescuer == casualty || life.shizune.mistinn.path.Floored.bound(rescuer) || !rescuer.isAlive() || rescuer.isSpectator()
			|| !RescueHands.withinReach(rescuer, casualty) || !RescueHands.available(rescuer, casualty)) {
			return false;
		}
		life.shizune.mistinn.body.Hands.take(rescuer);
		casualty.setAttached(DownService.DOWN, down.helped(rescuer.getId(), down.progress(), drag, MindPerks.quickHands(rescuer)));
		if (drag) {
			slowDragging(rescuer);
		} else {
			stopDragging(rescuer);
		}
		return true;
	}

	/** One of the station's patrol beside a downed hunter nobody else is seeing to. */
	public static void aid(final FactionFighter helper, final ServerPlayer casualty) {
		DownService.Down down = DownService.get(casualty);
		if (down != null && down.rescuer() < 0) {
			casualty.setAttached(DownService.DOWN, down.helped(helper.getId(), down.progress(), false));
		}
	}

	/**
	 * A rescuer's key. F held starts the rescue in place, and F let go ends it (a drag goes on: the
	 * key may be let go before the server has even heard it was dragging); H starts or stops dragging.
	 */
	public static void handle(final ServerPlayer rescuer, final RescuePayload payload) {
		if (rescuer.level().getEntity(payload.casualty()) instanceof ServerPlayer casualty) {
			handle(rescuer, casualty, payload.action());
		}
	}

	/** {@link #handle(ServerPlayer, RescuePayload)} for the casualty itself. */
	public static void handle(final ServerPlayer rescuer, final ServerPlayer casualty, final int action) {
		DownService.Down down = DownService.get(casualty);
		switch (action) {
			case RescuePayload.HOLD -> startRescue(rescuer, casualty, false);
			case RescuePayload.DRAG -> {
				if (down != null && down.rescuer() == rescuer.getId() && down.dragging()) {
					stopRescue(rescuer, casualty);
				} else {
					startRescue(rescuer, casualty, true);
				}
			}
			default -> {
				if (down != null && down.rescuer() == rescuer.getId() && !down.dragging()) {
					stopRescue(rescuer, casualty);
				}
			}
		}
	}

	/** A rescuer who swings at something lets go of whoever they were helping. */
	public static void letGo(final ServerPlayer rescuer) {
		for (ServerPlayer other : rescuer.level().getServer().getPlayerList().getPlayers()) {
			letGo(rescuer, other);
		}
	}

	/** {@link #letGo(ServerPlayer)} for one casualty. */
	public static void letGo(final ServerPlayer rescuer, final ServerPlayer casualty) {
		DownService.Down down = DownService.get(casualty);
		if (down != null && down.rescuer() == rescuer.getId()) {
			stopRescue(rescuer, casualty);
		}
	}

	/** The rescuer lets go: what was done fades as fast as it was gained, so whoever takes over soon goes on from there. */
	public static void stopRescue(final ServerPlayer rescuer, final ServerPlayer casualty) {
		DownService.Down down = DownService.get(casualty);
		if (down != null && down.rescuer() == rescuer.getId()) {
			casualty.setAttached(DownService.DOWN, down.helped(-1, down.progress(), false));
			stopDragging(rescuer);
		}
	}

	/** The dragged hunter is pulled along to a point just behind the rescuer, by their own motion so it stays smooth. */
	static void drag(final ServerPlayer rescuer, final ServerPlayer casualty) {
		float yaw = rescuer.getYRot() * Mth.DEG_TO_RAD;
		Vec3 behind = rescuer.position().add(Mth.sin(yaw) * DRAG_BEHIND, 0.0, -Mth.cos(yaw) * DRAG_BEHIND);
		Vec3 pull = behind.subtract(casualty.position());
		Vec3 flat = new Vec3(pull.x, 0.0, pull.z);
		if (flat.lengthSqr() < 0.04) {
			return;
		}
		Vec3 step = flat.scale(0.35);
		if (step.length() > 0.6) {
			step = step.normalize().scale(0.6);
		}
		casualty.setDeltaMovement(step.x, casualty.getDeltaMovement().y, step.z);
		casualty.syncVelocity = true;
	}

	static void slowDragging(final ServerPlayer rescuer) {
		DownService.modifier(rescuer.getAttribute(Attributes.MOVEMENT_SPEED), DRAGGING, DRAG_SLOW);
	}

	static void stopDragging(final ServerPlayer rescuer) {
		DownService.remove(rescuer.getAttribute(Attributes.MOVEMENT_SPEED), DRAGGING);
	}

	/** A rescuer's key: hold F (start and stop), or H to start or stop dragging. */
	public record RescuePayload(int action, int casualty) implements CustomPacketPayload {
		public static final int HOLD = 0;
		public static final int RELEASE = 1;
		public static final int DRAG = 2;
		public static final Type<RescuePayload> TYPE = new Type<>(Mistinn.id("rescue"));
		public static final StreamCodec<ByteBuf, RescuePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, RescuePayload::action,
			ByteBufCodecs.VAR_INT, RescuePayload::casualty,
			RescuePayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
