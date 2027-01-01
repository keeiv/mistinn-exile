package life.shizune.mistinn.hunt;

import io.netty.buffer.ByteBuf;
import java.util.Locale;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.AtBlock;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.work.Work;
import life.shizune.mistinn.work.WorkService;
import life.shizune.mistinn.work.WorksPostBlockEntity;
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
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * 出獵: going after a beast of one's own choosing, from the hunters' ledger ({@link HuntersLedgerBlock}). Any kind a hunter
 * has brought down before can be hunted again, plain or at any level of its frenzy open to them, for a little salt that
 * goes on bait and tracks. One at a time ({@link HuntTrip}).
 */
public final class Departure {
	/** What it costs, and what each level adds. */
	public static final int FEE = 200;
	public static final int FEE_LEVEL = 20;
	/** How near the ledger one must stand. */
	public static final double AT = 8.0;

	/** What comes of asking. */
	public enum Result {
		GONE, AWAY, ELSEWHERE, UNKNOWN, CLOSED, SALT, BUSY
	}

	private Departure() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(OpenPayload.TYPE, OpenPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(AskPayload.TYPE, AskPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AskPayload.TYPE, (payload, context) -> {
			ServerPlayer hunter = context.player();
			Result result = AtBlock.is(hunter, payload.ledger(), AT, HuntBlocks.HUNTERS_LEDGER)
				? ask(hunter, payload.ledger(), payload.kind(), payload.level(), payload.chain()) : Result.AWAY;
			refuse(hunter, result);
		});
		ThornPursuit.register();
		HuntTrip.register();
		Writ.register();
		HuntPlaque.register();
		HuntChain.register();
	}

	/** Tells a hunter why they stay, if they do. */
	static void refuse(final ServerPlayer hunter, final Result result) {
		if (result != Result.GONE) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.departure." + result.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
		}
	}

	/** What it costs to set out: half as much from beside a lodge. */
	public static int fee(final int level, final int lodge) {
		int whole = FEE + FEE_LEVEL * level;
		return lodge > 0 ? whole / 2 : whole;
	}

	/** Whether a hunter may ask for this kind at this level: they have brought one down, and the level is open to them. */
	public static boolean open(final HuntLog.Log log, final String kind, final int level) {
		return log.line(kind).quickest() > 0 && level >= 0 && level <= Frenzy.open(log, kind);
	}

	/** Goes after one beast of this kind and level, or says why not. */
	public static Result ask(final ServerPlayer hunter, final String kind, final int level) {
		return ask(hunter, hunter.blockPosition(), kind, level, false);
	}

	/** Goes after a beast of this kind and level, the first of a run of them or the only one: its tracks are looked for, and paid for, or why not. */
	public static Result ask(final ServerPlayer hunter, final BlockPos ledger, final String kind, final int level, final boolean chain) {
		ServerLevel world = hunter.level();
		if (world.dimension() != Level.OVERWORLD || world.getDifficulty() == Difficulty.PEACEFUL) {
			return Result.ELSEWHERE;
		}
		Letter letter = Letter.of(kind);
		if (letter != null) {
			return letter.accept(hunter, ledger, level, chain);
		}
		HuntSpawns.Rule rule = rule(kind);
		if (rule == null) {
			return Result.UNKNOWN;
		}
		if (!open(HuntLog.get(hunter), kind, level)) {
			return Result.CLOSED;
		}
		if (HuntTrip.on(hunter)) {
			return Result.BUSY;
		}
		int fee = hunter.isCreative() ? 0 : fee(level, WorksPostBlockEntity.near(hunter.level(), ledger, Work.LODGE, WorkService.REACH));
		if (SaltService.get(hunter) < fee) {
			return Result.SALT;
		}
		SaltService.set(hunter, SaltService.get(hunter) - fee);
		HuntTrip.begin(hunter, ledger, rule, level, fee, chain);
		return Result.GONE;
	}

	static HuntSpawns.@Nullable Rule rule(final String kind) {
		return HuntSpawns.rules().stream().filter(each -> net.minecraft.world.entity.EntityType.getKey(each.type()).getPath().equals(kind)).findFirst().orElse(null);
	}

	/** The ledger at this place is open before the hunter, in this week, with a lodge this far built beside it. */
	public record OpenPayload(BlockPos ledger, int week, int lodge, boolean letter) implements CustomPacketPayload {
		public static final Type<OpenPayload> TYPE = new Type<>(Mistinn.id("hunters_ledger"));
		public static final StreamCodec<ByteBuf, OpenPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, OpenPayload::ledger, ByteBufCodecs.VAR_INT, OpenPayload::week, ByteBufCodecs.VAR_INT, OpenPayload::lodge,
			ByteBufCodecs.BOOL, OpenPayload::letter, OpenPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A hunter goes after this kind, at this level, from the ledger at this place, and perhaps after more without going home. */
	public record AskPayload(BlockPos ledger, String kind, int level, boolean chain) implements CustomPacketPayload {
		public static final Type<AskPayload> TYPE = new Type<>(Mistinn.id("hunt_departure"));
		public static final StreamCodec<ByteBuf, AskPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, AskPayload::ledger,
			ByteBufCodecs.stringUtf8(64), AskPayload::kind, ByteBufCodecs.VAR_INT, AskPayload::level, ByteBufCodecs.BOOL, AskPayload::chain, AskPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
