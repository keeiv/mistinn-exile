package life.shizune.mistinn.board;

import io.netty.buffer.ByteBuf;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * What a hunter says to the board, and what the board tells them back: sitting down (how the game is to be played
 * and which kind of piece they take), spending salt at their box, getting up; and, once a second, how the game and
 * their own place in it stand.
 */
public final class BoardTable {
	/** Asking to sit: {@code mode} is how the game is to be played, or -1 to join the one being opened. */
	public record SitPayload(int mode, int kind) implements CustomPacketPayload {
		public static final Type<SitPayload> TYPE = new Type<>(Mistinn.id("board_sit"));
		public static final StreamCodec<ByteBuf, SitPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SitPayload::mode,
			ByteBufCodecs.VAR_INT, SitPayload::kind,
			SitPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** At the box: buy the next of something (0 to 3), cross to the other side while still sitting down, or get up. */
	public record BoxPayload(int what) implements CustomPacketPayload {
		public static final int CROSS = 8;
		public static final int RISE = 9;
		public static final Type<BoxPayload> TYPE = new Type<>(Mistinn.id("board_box"));
		public static final StreamCodec<ByteBuf, BoxPayload> CODEC = ByteBufCodecs.VAR_INT.map(BoxPayload::new, BoxPayload::what);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/**
	 * How the game and a hunter's own place stand, in numbers, in this order: salt, grown, learnt, what the next
	 * growing takes, the four things bought, felled, fallen, helped, kind, posts standing (lamp, bell), pieces felled
	 * (lamp, bell), wells held (west, east: 0 nobody, 1 lamp, 2 bell), and ticks until pressed again; then when it began.
	 */
	public record Score(List<Integer> numbers, long began) {
		public static final int SALT = 0;
		public static final int GROWN = 1;
		public static final int LEARNT = 2;
		public static final int TO_GROW = 3;
		public static final int BOUGHT = 4;
		public static final int FELLED = 8;
		public static final int FALLEN = 9;
		public static final int HELPED = 10;
		public static final int KIND = 11;
		public static final int POSTS = 12;
		public static final int SIDE_FELLED = 14;
		public static final int WELLS = 16;
		public static final int PRESSED = 18;
		/** Ticks until each of the three skills may be done again, as of when this was told. */
		public static final int READY = 19;
		public static final int HOMING = 22;
		public static final int WHOLE = 23;
		public static final int WHOLE_MOST = 24;
		/** How long the game had run when this was told, in ticks. */
		public static final int TOLD = 25;
		public static final StreamCodec<ByteBuf, Score> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(32)), Score::numbers,
			ByteBufCodecs.VAR_LONG, Score::began,
			Score::new);

		public int get(final int which) {
			return which < this.numbers.size() ? this.numbers.get(which) : 0;
		}
	}

	/** Told to the hunter's own client; never saved. */
	public static final AttachmentType<Score> SCORE = Synced.of(AttachmentRegistry.<Score>builder()
		.syncWith(Score.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.buildAndRegister(Mistinn.id("board_score")), Score.STREAM_CODEC, Synced.Reach.SELF);

	private BoardTable() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(SitPayload.TYPE, SitPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(BoxPayload.TYPE, BoxPayload.CODEC);
		BoardOrders.register();
		Board.keepOthersOut();
		ServerPlayNetworking.registerGlobalReceiver(SitPayload.TYPE, (payload, context) -> sit(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(BoxPayload.TYPE, (payload, context) -> box(context.player(), payload.what()));
	}

	private static void sit(final ServerPlayer player, final SitPayload asked) {
		if (Carried.count(player, MistinnItems.SALT_PIECE) <= 0 && !player.getInventory().contains(MistinnItems.SALT_PIECE.getDefaultInstance())) {
			return;
		}
		BoardResult result = asked.mode() < 0 ? BoardService.join(player) : BoardService.open(player, Board.Mode.byIndex(asked.mode()));
		if (result == BoardResult.SEATED) {
			BoardService.choose(player, BoardSlot.Kind.byIndex(asked.kind()));
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CALCITE_PLACE, SoundSource.PLAYERS, 1.0F, 0.8F);
			return;
		}
		player.sendSystemMessage(Component.translatable("message.mistinn.board.refused." + result.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.GRAY));
	}

	private static void box(final ServerPlayer player, final int what) {
		if (what == BoxPayload.RISE) {
			BoardService.resign(player);
			return;
		}
		if (what == BoxPayload.CROSS) {
			BoardService.cross(player);
			return;
		}
		BoardSlot slot = BoardPlay.slotOf(player);
		if (slot == null || what < 0 || what >= BoardSlot.Buy.values().length || !BoardService.playing(player)) {
			return;
		}
		BlockPos heart = BoardGround.heart(slot.side);
		if (player.distanceToSqr(heart.getX() + 0.5, player.getY(), heart.getZ() + 0.5) > BoardGround.COURT * BoardGround.COURT) {
			player.sendSystemMessage(Component.translatable("message.mistinn.board.box.far").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		if (slot.bought[what] >= BoardSlot.Buy.TIERS) {
			player.sendSystemMessage(Component.translatable("board.mistinn.buy.top").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		if (slot.buy(BoardSlot.Buy.values()[what])) {
			slot.fit(player, false);
			player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 0.9F, 1.0F);
			tell((ServerLevel) player.level(), player, slot);
		} else {
			player.sendSystemMessage(Component.translatable("message.mistinn.board.box.short").withStyle(ChatFormatting.GRAY), true);
		}
	}

	/** Tells a hunter how the game and their place stand. */
	static void tell(final ServerLevel board, final ServerPlayer player, final BoardSlot slot) {
		long pressed = BoardService.pressedFor(player);
		player.setAttached(SCORE, new Score(List.of(slot.salt, slot.grown, slot.learnt, BoardSlot.toGrow(slot.grown),
			slot.bought[0], slot.bought[1], slot.bought[2], slot.bought[3], slot.felled, slot.fallen, slot.helped, slot.kind.ordinal(),
			BoardPlay.standing(Board.Side.LAMP), BoardPlay.standing(Board.Side.BELL), BoardPlay.felled(Board.Side.LAMP), BoardPlay.felled(Board.Side.BELL),
			well(0), well(1), (int) Math.max(0L, pressed), left(slot.ready[0]), left(slot.ready[1]), left(slot.ready[2]),
			slot.homeAt == 0L ? 0 : (int) Math.max(1L, slot.homeAt - BoardPlay.now()), Math.round(slot.life * 10.0F), Math.round(slot.lifeMost() * 10.0F),
			(int) (BoardPlay.now() - BoardPlay.began())), BoardPlay.began()));
	}

	private static int left(final long ready) {
		return (int) Math.max(0L, ready - BoardPlay.now());
	}

	private static int well(final int which) {
		return BoardPlay.WELLS[which] == null ? 0 : BoardPlay.WELLS[which].ordinal() + 1;
	}
}
