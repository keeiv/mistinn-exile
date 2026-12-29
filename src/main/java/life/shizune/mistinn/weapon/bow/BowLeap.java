package life.shizune.mistinn.weapon.bow;

import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.path.Floored;
import life.shizune.mistinn.skytow.SilkArts;
import life.shizune.mistinn.skytow.SkytowService;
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
import org.jspecify.annotations.Nullable;

/**
 * 騰空射: the bug's key with the string back. The silk takes the hunter straight up off their feet, bow and all; up there
 * the bow comes back faster, and there is time for two arrows before the ground. It costs a bug, and a moment on one
 * knee where the hunter comes down. Movement is the client's, as with a pull.
 */
public final class BowLeap {
	public static final float COST = 15.0F;
	/** Arrows there are to loose before the ground, how much faster the bow is drawn, and the ticks between the two. */
	public static final int ARROWS = 2;
	public static final float PACE = 1.35F;
	public static final int RECOVERY = 3;
	/** Ticks on one knee after it. */
	public static final int LANDING = 8;
	/** The least a leap lasts, in ticks, whatever the ground says; and how far below where it began it is only a fall. */
	private static final int LEAST = 4;
	private static final double BELOW = 1.5;

	/** One leap: how long it has gone on, where from, and the arrows left. */
	private static final class Aloft {
		private final double from;
		private int ticks;
		private int arrows = ARROWS;

		Aloft(final double from) {
			this.from = from;
		}
	}

	private static final Map<UUID, Aloft> ALOFT = new HashMap<>();
	/** The leap of the hunter whose client this is. */
	private static @Nullable Aloft here;

	private BowLeap() {
	}

	private static @Nullable Aloft of(final Player hunter) {
		return hunter instanceof ServerPlayer ? ALOFT.get(hunter.getUUID()) : hunter.isLocalPlayer() ? here : null;
	}

	public static boolean aloft(final Player hunter) {
		return of(hunter) != null;
	}

	/** Up there with nothing left to loose: the string is not taken again before the ground. */
	public static boolean spent(final Player hunter) {
		Aloft leap = of(hunter);
		return leap != null && leap.arrows <= 0;
	}

	/** An arrow has gone, or three abreast. */
	public static void loosed(final Player hunter) {
		Aloft leap = of(hunter);
		if (leap != null) {
			leap.arrows--;
		}
	}

	/** Whether this hunter could go up now, bugs aside. */
	public static boolean able(final Player hunter) {
		return BowDraw.drawing(hunter) && hunter.onGround() && !aloft(hunter) && SkytowService.free(hunter) && SkytowService.handFree(hunter)
			&& StaminaService.has(hunter, COST);
	}

	/** They leave the ground, on whichever side is asked; the draw goes on from where it was. */
	public static void begin(final Player hunter) {
		Aloft leap = new Aloft(hunter.getY());
		if (hunter instanceof ServerPlayer) {
			ALOFT.put(hunter.getUUID(), leap);
		} else {
			here = leap;
		}
		BowDraw.keep(hunter, 1.0F / PACE);
	}

	/** One tick of it, on whichever side; whether they came down on their feet in it. */
	public static boolean tick(final Player hunter) {
		Aloft leap = of(hunter);
		if (leap == null) {
			return false;
		}
		leap.ticks++;
		boolean landed = leap.ticks > LEAST && hunter.onGround();
		if (!landed && !hunter.isInWater() && !hunter.isPassenger() && !hunter.isDeadOrDying() && !Floored.bound(hunter) && hunter.getY() > leap.from - BELOW) {
			// the silk has their weight
			hunter.resetFallDistance();
			return false;
		}
		BowDraw.keep(hunter, PACE);
		if (hunter instanceof ServerPlayer) {
			ALOFT.remove(hunter.getUUID());
		} else {
			here = null;
		}
		if (landed && hunter.getMainHandItem().getItem() instanceof HuntingBowItem) {
			hunter.resetFallDistance();
			hunter.getCooldowns().addCooldown(hunter.getMainHandItem(), LANDING);
		}
		return landed;
	}

	/** On the client, a hunter who is somebody else now, or nobody. */
	public static void forget() {
		here = null;
	}

	/** The client asked for it; returns whether the silk takes them. */
	public static boolean handle(final ServerPlayer hunter) {
		if (hunter.isDeadOrDying() || !able(hunter) || !SilkArts.leap(hunter)) {
			return false;
		}
		StaminaService.spend(hunter, COST);
		begin(hunter);
		NoiseService.emit(hunter, NoiseService.Noise.ROLL);
		for (ServerPlayer watcher : PlayerLookup.tracking(hunter)) {
			ServerPlayNetworking.send(watcher, new ShownPayload(hunter.getId()));
		}
		return true;
	}

	private static void tick(final MinecraftServer server) {
		if (!ALOFT.isEmpty()) {
			server.getPlayerList().getPlayers().forEach(BowLeap::tick);
		}
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(AskPayload.TYPE, AskPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ShownPayload.TYPE, ShownPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AskPayload.TYPE, (payload, context) -> handle(context.player()));
		ServerPlayerEvents.LEAVE.register(hunter -> ALOFT.remove(hunter.getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(BowLeap::tick);
	}

	/** The client went up. */
	public record AskPayload() implements CustomPacketPayload {
		public static final Type<AskPayload> TYPE = new Type<>(Mistinn.id("bow_leap"));
		public static final StreamCodec<ByteBuf, AskPayload> CODEC = StreamCodec.unit(new AskPayload());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Shows it to everyone watching. */
	public record ShownPayload(int entity) implements CustomPacketPayload {
		public static final Type<ShownPayload> TYPE = new Type<>(Mistinn.id("bow_leap_shown"));
		public static final StreamCodec<ByteBuf, ShownPayload> CODEC = ByteBufCodecs.VAR_INT.map(ShownPayload::new, ShownPayload::entity);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
