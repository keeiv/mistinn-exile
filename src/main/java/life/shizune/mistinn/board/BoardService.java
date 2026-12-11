package life.shizune.mistinn.board;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.board.Board.Mode;
import life.shizune.mistinn.board.Board.Side;
import life.shizune.mistinn.duel.DuelKit;
import life.shizune.mistinn.expedition.Expedition;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * The game of 鹽棋 as it is sat down to and got up from. One game is played at a time. Whoever opens it says how it
 * is to be played, and the others in the world have a short while to sit down too; then everyone sat is written
 * down whole ({@link Seat}), stood on their own side of the board with empty hands, and the game is played until a
 * side's heart is put out. Nobody dies on the board: a hunter who would have only crumbles, and is pressed again on
 * their own side. However the game ends for a hunter (won, lost, given up, the world closed under it, taken away by
 * something else), they are handed back what they sat down with, where they sat down.
 */
public final class BoardService {
	/** The stages of a game. */
	public static final int IDLE = 0;
	public static final int SEATING = 1;
	public static final int PLAY = 2;
	public static final int DONE = 3;

	/** What someone who would open or join a game is told. */
	public enum Result {
		/** Sat: the count has begun, or goes on. */
		SEATED,
		/** Not somewhere a game can be sat down to: not the overworld, or a world of practice. */
		ELSEWHERE,
		/** Nothing fights anywhere on Peaceful. */
		PEACEFUL,
		/** Down, or out on an expedition. */
		UNFIT,
		/** A game is already being played. */
		BUSY,
		/** That side is full. */
		FULL,
		/** No game is open to sit down to. */
		NONE
	}

	/** What a hunter's own client is told of the game: its stage, how it is played, their side, and the time the stage turns. */
	public record View(int stage, int mode, int side, long turns) {
		public static final View NONE = new View(IDLE, 0, 0, 0L);
		public static final StreamCodec<ByteBuf, View> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, View::stage,
			ByteBufCodecs.VAR_INT, View::mode,
			ByteBufCodecs.VAR_INT, View::side,
			ByteBufCodecs.VAR_LONG, View::turns,
			View::new);
	}

	/** Told to the hunter's own client; never saved. */
	public static final AttachmentType<View> VIEW = Synced.of(AttachmentRegistry.<View>builder()
		.syncWith(View.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())
		.buildAndRegister(Mistinn.id("board_view")), View.STREAM_CODEC, Synced.Reach.SELF);
	/** Which laying of the board this world has, on the overworld: an older one is laid again. */
	public static final AttachmentType<Integer> LAID = AttachmentRegistry.<Integer>builder()
		.persistent(Codec.INT)
		.buildAndRegister(Mistinn.id("board_laid"));
	/** Keeps the whole board awake while a game is on it, so the far roads go on without anyone near; never saved. */
	public static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, Mistinn.id("board"),
		new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));

	/** The laying this copy of the mod knows; raised whenever the board's plan changes. */
	static final int LAYING = 1;
	/** How long the others have to sit down, how long a lone hunter waits, and how long the end is looked at; tests make them shorter. */
	public static int seatingTicks = 400;
	public static int aloneTicks = 60;
	public static int doneTicks = 160;
	/** How long a crumbled hunter waits to be pressed again; tests make it shorter. */
	public static int pressTicks = 120;
	private static final long BUDGET_NANOS = 20_000_000L;

	/** One game: how it is played, where it has got to, who sat down on which side, and who is being pressed again. */
	static final class Game {
		final Mode mode;
		final UUID host;
		final Map<UUID, Side> seats = new LinkedHashMap<>();
		final Map<UUID, Long> pressing = new HashMap<>();
		int stage = SEATING;
		long turns;
		@Nullable Side won;

		Game(final Mode mode, final UUID host, final long turns) {
			this.mode = mode;
			this.host = host;
			this.turns = turns;
		}

		int count(final Side side) {
			int count = 0;
			for (Side seat : this.seats.values()) {
				if (seat == side) {
					count++;
				}
			}
			return count;
		}
	}

	private static @Nullable Game game;
	private static @Nullable List<Consumer<ServerLevel>> laying;
	private static int laid;
	private static boolean held;

	private BoardService() {
	}

	public static void register() {
		Seat.init();
		ServerTickEvents.END_SERVER_TICK.register(BoardService::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			game = null;
			laying = null;
			held = false;
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			if (game != null) {
				// their place is left: when they come back they are handed their things at the door
				game.seats.remove(handler.player.getUUID());
				game.pressing.remove(handler.player.getUUID());
			}
		});
		// on the board a hunter is hurt only while the game is played, never by their own side, never while being pressed again
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (!(entity instanceof ServerPlayer player) || !Board.is(player.level()) || !Seat.taken(player)) {
				return true;
			}
			if (game == null || game.stage != PLAY || game.pressing.containsKey(player.getUUID())) {
				return false;
			}
			return !(source.getEntity() instanceof ServerPlayer other) || side(other) != side(player);
		});
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !spares(player));
	}

	// ── What everything else asks ────────────────────────────────

	/** The stage the game is at. */
	public static int stage() {
		return game == null ? IDLE : game.stage;
	}

	/** Which side a hunter sits on, or null for one not in the game. */
	public static @Nullable Side side(final Player player) {
		return game == null ? null : game.seats.get(player.getUUID());
	}

	/** Whether a hunter is at the board: sat, and on it. */
	public static boolean playing(final Player player) {
		return player instanceof ServerPlayer hunter && Board.is(hunter.level()) && Seat.taken(hunter);
	}

	/**
	 * Asked when a blow would kill: on the board it does not. The hunter crumbles and is pressed again on their own
	 * side. Returns whether they were spared.
	 */
	public static boolean spares(final ServerPlayer player) {
		if (!playing(player)) {
			return false;
		}
		crumble(player);
		return true;
	}

	private static Result fit(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		if (WorldMode.of(server).drill() || player.level().dimension() != Level.OVERWORLD) {
			return Result.ELSEWHERE;
		}
		if (server.overworld().getDifficulty() == Difficulty.PEACEFUL) {
			return Result.PEACEFUL;
		}
		if (!player.isAlive() || player.isSpectator() || DownService.isDown(player) || player.hasAttached(Expedition.AWAY) || Seat.taken(player)) {
			return Result.UNFIT;
		}
		return Result.SEATED;
	}

	// ── Sitting down ─────────────────────────────────────────────

	/** {@code host} opens a game, to be played {@code mode}; the others in the world are told, and have a while to sit down. */
	public static Result open(final ServerPlayer host, final Mode mode) {
		if (game != null) {
			return game.stage == SEATING ? join(host) : Result.BUSY;
		}
		Result fit = fit(host);
		if (fit != Result.SEATED) {
			return fit;
		}
		MinecraftServer server = host.level().getServer();
		ServerLevel board = server.getLevel(Board.KEY);
		if (board == null) {
			return Result.ELSEWHERE;
		}
		long now = server.overworld().getGameTime();
		List<ServerPlayer> others = new ArrayList<>();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player != host && fit(player) == Result.SEATED) {
				others.add(player);
			}
		}
		boolean alone = mode == Mode.ALONE || others.isEmpty();
		game = new Game(mode, host.getUUID(), now + (alone ? aloneTicks : seatingTicks));
		game.seats.put(host.getUUID(), Side.LAMP);
		lay(server);
		hold(board, true);
		show(host);
		if (!alone) {
			Component word = Component.translatable("message.mistinn.board.open." + mode.name().toLowerCase(java.util.Locale.ROOT),
				host.getDisplayName(), Math.max(1, seatingTicks / 20)).withStyle(ChatFormatting.GOLD);
			for (ServerPlayer player : others) {
				player.sendSystemMessage(word);
			}
		}
		return Result.SEATED;
	}

	/** {@code player} sits down to the game being opened: beside the host, or in a game played across, on the side with fewer. */
	public static Result join(final ServerPlayer player) {
		if (game == null) {
			return Result.NONE;
		}
		if (game.stage != SEATING || game.mode == Mode.ALONE && !game.seats.containsKey(player.getUUID())) {
			return Result.BUSY;
		}
		if (game.seats.containsKey(player.getUUID())) {
			return Result.SEATED;
		}
		Result fit = fit(player);
		if (fit != Result.SEATED) {
			return fit;
		}
		Side side = game.mode == Mode.ACROSS && game.count(Side.BELL) < game.count(Side.LAMP) ? Side.BELL : Side.LAMP;
		if (game.count(side) >= Board.PIECES) {
			return Result.FULL;
		}
		game.seats.put(player.getUUID(), side);
		show(player);
		Component word = Component.translatable("message.mistinn.board.sat", player.getDisplayName(), side.title()).withStyle(ChatFormatting.GRAY);
		for (UUID seated : game.seats.keySet()) {
			ServerPlayer other = player.level().getServer().getPlayerList().getPlayer(seated);
			if (other != null) {
				other.sendSystemMessage(word);
			}
		}
		return Result.SEATED;
	}

	/** Moves a hunter still sitting down to the other side, in a game played across, if it has room. */
	public static Result cross(final ServerPlayer player) {
		if (game == null || game.stage != SEATING || game.mode != Mode.ACROSS) {
			return Result.NONE;
		}
		Side side = game.seats.get(player.getUUID());
		if (side == null) {
			return Result.NONE;
		}
		if (game.count(side.other()) >= Board.PIECES) {
			return Result.FULL;
		}
		game.seats.put(player.getUUID(), side.other());
		show(player);
		return Result.SEATED;
	}

	private static void show(final ServerPlayer player) {
		if (game == null || !game.seats.containsKey(player.getUUID())) {
			player.removeAttached(VIEW);
			return;
		}
		player.setAttached(VIEW, new View(game.stage, game.mode.ordinal(), game.seats.get(player.getUUID()).ordinal(), game.turns));
	}

	// ── The board itself ─────────────────────────────────────────

	private static void lay(final MinecraftServer server) {
		if (laying == null && server.overworld().getAttachedOrElse(LAID, 0) != LAYING) {
			laying = BoardGround.plan();
			laid = 0;
		}
	}

	private static void hold(final ServerLevel board, final boolean on) {
		if (held == on) {
			return;
		}
		held = on;
		BoundingBox box = BoardGround.BOUNDS;
		for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
			for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
				if (on) {
					board.getChunkSource().addTicketWithRadius(TICKET, new ChunkPos(cx, cz), 1);
				} else {
					board.getChunkSource().removeTicketWithRadius(TICKET, new ChunkPos(cx, cz), 1);
				}
			}
		}
	}

	/** Takes everything that is not a hunter off the board. */
	static void sweep(final ServerLevel board) {
		for (Entity entity : board.getEntities((Entity) null, AABB.of(BoardGround.BOUNDS).inflate(16.0), e -> !(e instanceof Player))) {
			entity.discard();
		}
	}

	// ── Every tick ───────────────────────────────────────────────

	private static void tick(final MinecraftServer server) {
		ServerLevel board = server.getLevel(Board.KEY);
		if (board == null) {
			return;
		}
		long now = server.overworld().getGameTime();
		if (laying != null) {
			long until = System.nanoTime() + BUDGET_NANOS;
			while (laid < laying.size() && System.nanoTime() < until) {
				laying.get(laid++).accept(board);
			}
			if (laid >= laying.size()) {
				laying = null;
				server.overworld().setAttached(LAID, LAYING);
			}
		}
		if (server.getTickCount() % 5 == 0) {
			for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
				watch(player);
			}
		}
		if (game == null) {
			return;
		}
		if (game.seats.isEmpty()) {
			// everyone got up, or left: the board is cleared for the next game
			close(board);
			return;
		}
		switch (game.stage) {
			case SEATING -> {
				if (now >= game.turns && laying == null) {
					begin(server, board, now);
				}
			}
			case PLAY -> play(server, now);
			case DONE -> {
				if (now >= game.turns) {
					for (UUID seated : List.copyOf(game.seats.keySet())) {
						ServerPlayer player = server.getPlayerList().getPlayer(seated);
						if (player != null) {
							rise(player);
						}
					}
					close(board);
				}
			}
			default -> {
			}
		}
	}

	/** Someone with a seat who is no longer in the game, or no longer on the board, is handed their things back. */
	private static void watch(final ServerPlayer player) {
		if (!Seat.taken(player)) {
			if (Board.is(player.level()) && !player.isCreative() && player.getAbilities().mayBuild) {
				player.getAbilities().mayBuild = false;
			}
			return;
		}
		if (!player.isAlive()) {
			return;
		}
		boolean seated = game != null && game.seats.containsKey(player.getUUID());
		if (!seated || !Board.is(player.level())) {
			if (seated) {
				game.seats.remove(player.getUUID());
				game.pressing.remove(player.getUUID());
			}
			rise(player);
			return;
		}
		if (player.getAbilities().mayBuild && !player.isCreative()) {
			player.getAbilities().mayBuild = false;
		}
		if (player.getY() < BoardGround.FLOOR - 8) {
			// off the edge of everything: back to their own side
			crumble(player);
		}
	}

	private static void begin(final MinecraftServer server, final ServerLevel board, final long now) {
		sweep(board);
		game.stage = PLAY;
		game.turns = now;
		int[] placed = new int[2];
		for (Map.Entry<UUID, Side> seat : List.copyOf(game.seats.entrySet())) {
			ServerPlayer player = server.getPlayerList().getPlayer(seat.getKey());
			if (player == null || fit(player) != Result.SEATED) {
				game.seats.remove(seat.getKey());
				if (player != null) {
					player.removeAttached(VIEW);
				}
				continue;
			}
			Side side = seat.getValue();
			Seat.take(player);
			BlockPos at = BoardGround.press(side, placed[side.ordinal()]++);
			player.teleportTo(board, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), side == Side.LAMP ? 180.0F : 0.0F, 0.0F, true);
			player.getAbilities().mayBuild = false;
			show(player);
			player.sendSystemMessage(Component.translatable("message.mistinn.board.begin", side.title()).withStyle(ChatFormatting.GOLD));
		}
		if (!game.seats.isEmpty()) {
			BoardPlay.begin(board, game, now);
		}
	}

	private static void play(final MinecraftServer server, final long now) {
		for (Map.Entry<UUID, Long> pressed : List.copyOf(game.pressing.entrySet())) {
			ServerPlayer player = server.getPlayerList().getPlayer(pressed.getKey());
			if (player == null) {
				game.pressing.remove(pressed.getKey());
				continue;
			}
			BlockPos at = BoardGround.press(game.seats.getOrDefault(pressed.getKey(), Side.LAMP), slot(pressed.getKey()));
			if (now >= pressed.getValue()) {
				game.pressing.remove(pressed.getKey());
				player.sendSystemMessage(Component.translatable("message.mistinn.board.pressed").withStyle(ChatFormatting.GRAY), true);
			} else if (player.distanceToSqr(at.getX() + 0.5, at.getY(), at.getZ() + 0.5) > 2.25) {
				// not yet set: the piece stays in the press
				player.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
			}
		}
		ServerLevel board = server.getLevel(Board.KEY);
		Side won = board == null ? null : BoardPlay.tick(board, game, now);
		if (won != null) {
			finish(server, won);
		}
	}

	private static int slot(final UUID hunter) {
		int slot = 0;
		Side side = game.seats.get(hunter);
		for (Map.Entry<UUID, Side> seat : game.seats.entrySet()) {
			if (seat.getKey().equals(hunter)) {
				break;
			}
			if (seat.getValue() == side) {
				slot++;
			}
		}
		return slot;
	}

	/** A hunter who would have died crumbles instead: whole again, in the press on their own side, for a while. */
	private static void crumble(final ServerPlayer player) {
		DuelKit.mend(player);
		if (game == null || !game.seats.containsKey(player.getUUID())) {
			return;
		}
		Side side = game.seats.get(player.getUUID());
		BlockPos at = BoardGround.press(side, slot(player.getUUID()));
		long now = player.level().getServer().overworld().getGameTime();
		long wait = BoardPlay.pressTicks(game, player, pressTicks);
		game.pressing.put(player.getUUID(), now + wait);
		player.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		player.setDeltaMovement(0.0, 0.0, 0.0);
		player.syncVelocity = true;
		BoardPlay.crumbled(game, player);
		player.sendSystemMessage(Component.translatable("message.mistinn.board.crumbled", Math.max(1L, wait / 20L)).withStyle(ChatFormatting.GRAY));
	}

	/** The game is over: {@code won}'s side put the other's heart out. Everyone looks at it a moment, then gets up. */
	static void finish(final MinecraftServer server, final Side won) {
		if (game == null || game.stage != PLAY) {
			return;
		}
		game.stage = DONE;
		game.won = won;
		game.turns = server.overworld().getGameTime() + doneTicks;
		game.pressing.clear();
		for (Map.Entry<UUID, Side> seat : game.seats.entrySet()) {
			ServerPlayer player = server.getPlayerList().getPlayer(seat.getKey());
			if (player != null) {
				show(player);
				player.sendSystemMessage(Component.translatable(seat.getValue() == won ? "message.mistinn.board.won" : "message.mistinn.board.lost",
					won.title()).withStyle(seat.getValue() == won ? ChatFormatting.GOLD : ChatFormatting.GRAY));
			}
		}
	}

	/** A hunter gets up from the game of their own accord. */
	public static void resign(final ServerPlayer player) {
		if (game != null && game.seats.remove(player.getUUID()) != null) {
			game.pressing.remove(player.getUUID());
			if (Seat.taken(player)) {
				rise(player);
			} else {
				player.removeAttached(VIEW);
			}
		}
	}

	private static void rise(final ServerPlayer player) {
		player.removeAttached(VIEW);
		if (Seat.give(player)) {
			player.sendSystemMessage(Component.translatable("message.mistinn.board.risen").withStyle(ChatFormatting.GRAY));
		}
	}

	private static void close(final ServerLevel board) {
		sweep(board);
		hold(board, false);
		game = null;
	}

	// ── For tests ────────────────────────────────────────────────

	/** For tests: lays the whole board now. */
	public static void layNow(final ServerLevel board) {
		for (Consumer<ServerLevel> step : BoardGround.plan()) {
			step.accept(board);
		}
		laying = null;
		board.getServer().overworld().setAttached(LAID, LAYING);
	}

	/** For tests: ends the game for {@code won}. */
	public static void end(final MinecraftServer server, final Side won) {
		finish(server, won);
	}
}
