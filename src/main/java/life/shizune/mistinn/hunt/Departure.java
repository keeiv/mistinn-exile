package life.shizune.mistinn.hunt;

import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * 出獵: going after a beast of one's own choosing, from the hunters' ledger ({@link HuntersLedgerBlock}). Any kind a hunter
 * has brought down before can be hunted again, plain or at any level of its frenzy open to them, for a little salt that
 * goes on bait and tracks. One at a time: another is not looked for while the last still stands near.
 */
public final class Departure {
	/** What it costs, and what each level adds. */
	public static final int FEE = 200;
	public static final int FEE_LEVEL = 20;
	/** How near the ledger one must stand, and how near a beast called before keeps another away. */
	public static final double AT = 8.0;
	public static final double NEAR = 160.0;

	/** What comes of asking. */
	public enum Result {
		GONE, AWAY, ELSEWHERE, UNKNOWN, CLOSED, SALT, BUSY, NO_ROOM
	}

	private static final Map<UUID, UUID> OUT = new HashMap<>();

	private Departure() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(OpenPayload.TYPE, OpenPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(AskPayload.TYPE, AskPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AskPayload.TYPE, (payload, context) -> {
			ServerPlayer hunter = context.player();
			Result result = hunter.level().getBlockState(payload.ledger()).is(HuntBlocks.HUNTERS_LEDGER) && payload.ledger().closerToCenterThan(hunter.position(), AT)
				? ask(hunter, payload.kind(), payload.level()) : Result.AWAY;
			if (result != Result.GONE) {
				hunter.sendSystemMessage(Component.translatable("message.mistinn.departure." + result.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> OUT.clear());
	}

	public static int fee(final int level) {
		return FEE + FEE_LEVEL * level;
	}

	/** Whether a hunter may ask for this kind at this level: they have brought one down, and the level is open to them. */
	public static boolean open(final HuntLog.Log log, final String kind, final int level) {
		return log.line(kind).quickest() > 0 && level >= 0 && level <= Frenzy.open(log, kind);
	}

	/** Goes after a beast of this kind and level: it is found and paid for, or why not. */
	public static Result ask(final ServerPlayer hunter, final String kind, final int level) {
		ServerLevel world = hunter.level();
		if (world.dimension() != Level.OVERWORLD || world.getDifficulty() == Difficulty.PEACEFUL) {
			return Result.ELSEWHERE;
		}
		HuntSpawns.Rule rule = rule(kind);
		if (rule == null) {
			return Result.UNKNOWN;
		}
		if (!open(HuntLog.get(hunter), kind, level)) {
			return Result.CLOSED;
		}
		if (out(hunter) != null) {
			return Result.BUSY;
		}
		int fee = hunter.isCreative() ? 0 : fee(level);
		if (SaltService.get(hunter) < fee) {
			return Result.SALT;
		}
		GreatBeast beast = HuntSpawns.called(world, hunter, rule.type(), level);
		if (beast == null) {
			return Result.NO_ROOM;
		}
		SaltService.set(hunter, SaltService.get(hunter) - fee);
		OUT.put(hunter.getUUID(), beast.getUUID());
		return Result.GONE;
	}

	/** The beast this hunter is out after, if it still stands near them. */
	public static @Nullable GreatBeast out(final ServerPlayer hunter) {
		UUID id = OUT.get(hunter.getUUID());
		Entity there = id == null ? null : hunter.level().getEntity(id);
		return there instanceof GreatBeast beast && beast.isAlive() && beast.distanceTo(hunter) <= NEAR ? beast : null;
	}

	private static HuntSpawns.@Nullable Rule rule(final String kind) {
		return HuntSpawns.rules().stream().filter(each -> net.minecraft.world.entity.EntityType.getKey(each.type()).getPath().equals(kind)).findFirst().orElse(null);
	}

	/** The ledger at this place is open before the hunter. */
	public record OpenPayload(BlockPos ledger) implements CustomPacketPayload {
		public static final Type<OpenPayload> TYPE = new Type<>(Mistinn.id("hunters_ledger"));
		public static final StreamCodec<ByteBuf, OpenPayload> CODEC = BlockPos.STREAM_CODEC.map(OpenPayload::new, OpenPayload::ledger);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A hunter goes after this kind, at this level, from the ledger at this place. */
	public record AskPayload(BlockPos ledger, String kind, int level) implements CustomPacketPayload {
		public static final Type<AskPayload> TYPE = new Type<>(Mistinn.id("hunt_departure"));
		public static final StreamCodec<ByteBuf, AskPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, AskPayload::ledger,
			ByteBufCodecs.stringUtf8(64), AskPayload::kind, ByteBufCodecs.VAR_INT, AskPayload::level, AskPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
