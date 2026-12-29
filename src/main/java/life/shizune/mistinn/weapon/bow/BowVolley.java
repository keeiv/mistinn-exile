package life.shizune.mistinn.weapon.bow;

import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Latency;
import life.shizune.mistinn.path.Floored;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * 並射: the attack key straight after an arrow. The bow is turned on its side, three arrows go on the string together and
 * leave it abreast before the arms have come down. Each does little, all three on one flank a good deal, and it takes far
 * more breath than drawing again. Only the one in the middle has the head that was on the string; the two beside it are
 * plain arrows, if there are any left.
 */
public final class BowVolley {
	public static final float COST = 20.0F;
	/** The least stage an arrow must have left at, and for how many ticks after it the hand can go on. */
	public static final int LEAST = 2;
	public static final int WINDOW = 10;
	/** Ticks from the key to the arrows, and from them until the bow can be drawn again. */
	public static final int NOCK = 3;
	public static final int RECOVERY = 14;
	/** What each of them does of what the bow does, and how far apart they go, in degrees. */
	public static final float SHARE = 0.4F;
	public static final float APART = 3.5F;
	public static final int ANIM_TICKS = 13;

	/** Until when each hunter can go on, and when the arrows on their string go; for the hunter of this client, the first. */
	private static final Map<UUID, Long> OPEN = new HashMap<>();
	private static final Map<UUID, Long> NOCKED = new HashMap<>();
	private static long openHere;

	private BowVolley() {
	}

	/** An arrow has just gone at this stage. */
	static void after(final Player hunter, final int stage) {
		long until = stage >= LEAST ? hunter.level().getGameTime() + WINDOW : 0L;
		if (hunter instanceof ServerPlayer server) {
			OPEN.put(hunter.getUUID(), until + Latency.grace(server));
		} else {
			openHere = until;
		}
	}

	/** On the hunter's own client: whether the key is this now, and not a blow; asked once, it is spent. */
	public static boolean takes(final Player hunter) {
		boolean open = hunter.getMainHandItem().getItem() instanceof HuntingBowItem && hunter.level().getGameTime() <= openHere;
		openHere = 0L;
		return open;
	}

	/** Whether the arms are up to it. */
	public static boolean able(final Player hunter) {
		return StaminaService.applies(hunter) && StaminaService.has(hunter, COST) && !hunter.isUsingItem() && !Floored.bound(hunter) && !BowLeap.spent(hunter)
			&& hunter.getMainHandItem().getItem() instanceof HuntingBowItem;
	}

	/** The client asked for it; returns whether three go on the string. */
	public static boolean handle(final ServerPlayer hunter) {
		Long until = OPEN.remove(hunter.getUUID());
		long now = hunter.level().getGameTime();
		if (until == null || now > until || hunter.isDeadOrDying() || RollService.dodging(hunter) || !able(hunter)) {
			return false;
		}
		StaminaService.spend(hunter, COST);
		hunter.getCooldowns().addCooldown(hunter.getMainHandItem(), NOCK + RECOVERY);
		NOCKED.put(hunter.getUUID(), now + NOCK);
		HuntingBowItem.nocked(hunter);
		for (ServerPlayer watcher : PlayerLookup.tracking(hunter)) {
			ServerPlayNetworking.send(watcher, new ShownPayload(hunter.getId()));
		}
		return true;
	}

	private static void tick(final MinecraftServer server) {
		for (Iterator<Map.Entry<UUID, Long>> each = NOCKED.entrySet().iterator(); each.hasNext();) {
			Map.Entry<UUID, Long> nocked = each.next();
			ServerPlayer hunter = server.getPlayerList().getPlayer(nocked.getKey());
			if (hunter != null && hunter.level().getGameTime() < nocked.getValue()) {
				continue;
			}
			each.remove();
			// knocked down, or the bow put away meanwhile: they fall from the string
			if (hunter != null && !hunter.isDeadOrDying() && !Floored.bound(hunter) && hunter.getMainHandItem().getItem() instanceof HuntingBowItem bow) {
				bow.abreast(hunter.level(), hunter, hunter.getMainHandItem());
			}
		}
	}

	private static void forget(final ServerPlayer hunter) {
		OPEN.remove(hunter.getUUID());
		NOCKED.remove(hunter.getUUID());
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(AskPayload.TYPE, AskPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ShownPayload.TYPE, ShownPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AskPayload.TYPE, (payload, context) -> handle(context.player()));
		ServerPlayerEvents.LEAVE.register(BowVolley::forget);
		ServerTickEvents.END_SERVER_TICK.register(BowVolley::tick);
	}

	/** The client pressed for it. */
	public record AskPayload() implements CustomPacketPayload {
		public static final Type<AskPayload> TYPE = new Type<>(Mistinn.id("bow_volley"));
		public static final StreamCodec<ByteBuf, AskPayload> CODEC = StreamCodec.unit(new AskPayload());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Shows it to everyone watching. */
	public record ShownPayload(int entity) implements CustomPacketPayload {
		public static final Type<ShownPayload> TYPE = new Type<>(Mistinn.id("bow_volley_shown"));
		public static final StreamCodec<ByteBuf, ShownPayload> CODEC = ByteBufCodecs.VAR_INT.map(ShownPayload::new, ShownPayload::entity);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
