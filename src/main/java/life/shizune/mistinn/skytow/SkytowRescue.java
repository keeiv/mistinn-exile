package life.shizune.mistinn.skytow;

import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * 曳救: a bug sent to a downed teammate bites into their gear, and the line hauls them along the ground to the hunter's
 * feet, out of the beast's way, where they can be seen to. One bug and a little stamina; the hauling stops at the feet,
 * when the line has run its time, or when someone is already seeing to them.
 */
public final class SkytowRescue {
	/** The longest a haul lasts, and how fast the body comes along the ground. */
	public static final int HAUL_TICKS = 24;
	public static final double HAUL_SPEED = 0.7;
	/** Close enough to the hunter's feet that the hauling stops. */
	public static final double HOME = 1.6;
	/** Stamina a haul costs: a body is heavier than the hunter's own. */
	public static final float COST = 8.0F;

	/** The two ends and the tick the line gives out, even if the body never gets there. */
	private record Haul(UUID rescuer, int target, int until) {
	}

	/** By the hunter being hauled. */
	private static final Map<UUID, Haul> HAULS = new HashMap<>();

	private SkytowRescue() {
	}

	/** Sends a bug to {@code casualtyId}, downed, and starts hauling them in; false when it may not. */
	public static boolean haul(final ServerPlayer rescuer, final int casualtyId) {
		if (!(rescuer.level().getEntity(casualtyId) instanceof ServerPlayer casualty) || !SkytowService.canCast(rescuer)
			|| Skytow.of(rescuer).ready() <= 0 || !StaminaService.has(rescuer, COST) || hauled(casualty) || !inReach(rescuer, casualty)) {
			return false;
		}
		life.shizune.mistinn.body.Hands.take(rescuer);
		rescuer.setAttached(Skytow.BUGS, Skytow.of(rescuer).spend(life.shizune.mistinn.comrade.ComradeSongs.rests(rescuer, SkytowService.BACK_TICKS)));
		StaminaService.spend(rescuer, COST);
		HAULS.put(casualty.getUUID(), new Haul(rescuer.getUUID(), casualtyId, rescuer.level().getServer().getTickCount() + HAUL_TICKS));
		rescuer.level().playSound(null, rescuer.blockPosition(), MistinnSounds.SKYTOW_CAST, SoundSource.PLAYERS, 0.8F, 0.85F);
		show(rescuer, casualtyId, HAUL_TICKS);
		return true;
	}

	/** The line cannot lift a body up a shaft, run through stone or take it from someone else's hands. */
	public static boolean inReach(final Player rescuer, final Player casualty) {
		DownService.Down down = DownService.get(casualty);
		return down != null && down.rescuer() < 0 && casualty.isAlive() && rescuer.level() == casualty.level()
			&& rescuer.distanceToSqr(casualty) <= SkytowService.REACH_SQR && rescuer.position().subtract(casualty.position()).horizontalDistanceSqr() >= HOME * HOME
			&& rescuer.hasLineOfSight(casualty);
	}

	private static void show(final ServerPlayer rescuer, final int casualty, final int ticks) {
		HaulPayload shown = new HaulPayload(rescuer.getId(), casualty, ticks);
		for (ServerPlayer watcher : PlayerLookup.tracking(rescuer)) {
			ServerPlayNetworking.send(watcher, shown);
		}
		ServerPlayNetworking.send(rescuer, shown);
	}

	/** Both hands are occupied until the body is in or the line lets go. */
	static boolean hauling(final ServerPlayer hunter) {
		for (Haul haul : HAULS.values()) {
			if (haul.rescuer().equals(hunter.getUUID())) {
				return true;
			}
		}
		return false;
	}

	/** Hands busy on silk can take hold only of the body at the far end. */
	public static boolean canTakeOver(final ServerPlayer hunter, final ServerPlayer casualty) {
		Haul line = HAULS.get(casualty.getUUID());
		return line != null && line.rescuer().equals(hunter.getUUID()) || !hauling(hunter);
	}

	/** Whether this hunter is being hauled in now. */
	public static boolean hauled(final ServerPlayer casualty) {
		return HAULS.containsKey(casualty.getUUID());
	}

	public static void tick(final MinecraftServer server) {
		if (HAULS.isEmpty()) {
			return;
		}
		HAULS.entrySet().removeIf(entry -> {
			Haul haul = entry.getValue();
			ServerPlayer rescuer = server.getPlayerList().getPlayer(haul.rescuer());
			if (rescuer == null) {
				return true;
			}
			ServerPlayer casualty = server.getPlayerList().getPlayer(entry.getKey());
			if (casualty == null || casualty.getId() != haul.target() || server.getTickCount() >= haul.until()
				|| !SkytowService.free(rescuer) || !SkytowService.handFree(rescuer) || !inReach(rescuer, casualty)) {
				show(rescuer, haul.target(), 0);
				return true;
			}
			Vec3 to = rescuer.position().subtract(casualty.position());
			// along the ground, lifted a hair so a step does not catch the body
			double speed = Math.min(HAUL_SPEED / to.horizontalDistance(), 0.5);
			casualty.setDeltaMovement(to.x * speed, casualty.onGround() ? 0.08 : casualty.getDeltaMovement().y, to.z * speed);
			casualty.syncVelocity = true;
			casualty.resetFallDistance();
			return false;
		});
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> HAULS.clear());
		PayloadTypeRegistry.serverboundPlay().register(AskPayload.TYPE, AskPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(HaulPayload.TYPE, HaulPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AskPayload.TYPE, (payload, context) -> haul(context.player(), payload.casualty()));
	}

	/** The client sends a bug to haul in the downed hunter {@code casualty}. */
	public record AskPayload(int casualty) implements CustomPacketPayload {
		public static final Type<AskPayload> TYPE = new Type<>(Mistinn.id("skytow_haul"));
		public static final StreamCodec<ByteBuf, AskPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, AskPayload::casualty, AskPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** {@code rescuer} hauls {@code casualty} in on a line for up to {@code ticks}: drawn by everyone near. */
	public record HaulPayload(int rescuer, int casualty, int ticks) implements CustomPacketPayload {
		public static final Type<HaulPayload> TYPE = new Type<>(Mistinn.id("skytow_hauled"));
		public static final StreamCodec<ByteBuf, HaulPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, HaulPayload::rescuer,
			ByteBufCodecs.VAR_INT, HaulPayload::casualty,
			ByteBufCodecs.VAR_INT, HaulPayload::ticks,
			HaulPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
