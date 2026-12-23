package life.shizune.mistinn.board;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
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
import net.minecraft.world.damagesource.DamageSource;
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
	public static final AttachmentType<View> VIEW = Synced.of(AttachmentRegistry.<View>create(Mistinn.id("board_view"), builder -> builder
		.syncWith(View.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), View.STREAM_CODEC, Synced.Reach.SELF);
	/** Which laying of the board this world has, on the overworld: an older one is laid again. */
	public static final AttachmentType<Integer> LAID = AttachmentRegistry.<Integer>create(Mistinn.id("board_laid"), builder -> builder
		.persistent(Codec.INT));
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
	/** How far round each of the board's chunks is kept loaded: far enough that what lives in it goes on, not only its blocks. */
	private static final int AWAKE = 3;

	private static @Nullable BoardGame game;
	private static @Nullable List<Consumer<ServerLevel>> laying;
	private static int laid;
	private static boolean held;

	private BoardService() {
	}

	public static void register() {
		Seat.init();
		BoardFeats.init();
		BoardTable.register();
		ServerTickEvents.END_SERVER_TICK.register(BoardService::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			game = null;
			laying = null;
			held = false;
			BoardPlay.forget();
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			if (game != null) {
				// their place is left: when they come back they are handed their things at the door
				game.seats.remove(handler.player.getUUID());
				game.pressing.remove(handler.player.getUUID());
			}
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
			!(entity instanceof ServerPlayer player) || !Board.is(player.level()) || !Seat.taken(player) || wear(player, source, amount));
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof BoardUnit && Board.is(entity.level())) {
				BoardSpoils.fell(entity, source.getEntity());
			}
		});
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !spares(player));
		// a hunter seated before the game or after it can still die; the new body is told its place again
		net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> show(player));
	}

	/**
	 * A blow on a hunter at the board. It lands only while the game is played, never from their own side, never
	 * while they are being pressed again; and it never touches their own body: it wears down their place, and a
	 * place worn to nothing crumbles. Always false, for whoever asks whether the blow may go on to the body.
	 */
	static boolean wear(final ServerPlayer player, final DamageSource source, final float amount) {
		if (game != null && game.stage == PLAY && !game.pressing.containsKey(player.getUUID()) && BoardUnit.of(source.getEntity()) != side(player)
			&& BoardOrders.struck(player, source, amount)) {
			// paid from where the place fell, before the press carries it off
			BoardSpoils.fell(player, source.getEntity());
			crumble(player);
		}
		return false;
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

	/** Whether a hunter is being pressed again just now: out of the game for a moment, and not to be touched. */
	public static boolean pressed(final Player player) {
		return game != null && game.pressing.containsKey(player.getUUID());
	}

	/** How many ticks until a hunter being pressed again is set, or 0. */
	static long pressedFor(final ServerPlayer player) {
		Long until = game == null ? null : game.pressing.get(player.getUUID());
		return until == null ? 0L : until - player.level().getServer().overworld().getGameTime();
	}

	/** What a blow takes from this hunter, times: less on the board, the whole of it anywhere else. */
	public static float taken(final Player player) {
		return player instanceof ServerPlayer hunter && playing(hunter) ? BoardPlay.taken(hunter) : 1.0F;
	}

	/** A hunter still sitting down says which kind of piece they will play. */
	public static void choose(final ServerPlayer player, final BoardSlot.Kind kind) {
		if (game != null && game.stage == SEATING && game.seats.containsKey(player.getUUID())) {
			game.kinds.put(player.getUUID(), new BoardKind.Choice(kind));
		}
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

	private static BoardResult fit(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		if (WorldMode.of(server).drill() || player.level().dimension() != Level.OVERWORLD) {
			return BoardResult.ELSEWHERE;
		}
		if (server.overworld().getDifficulty() == Difficulty.PEACEFUL) {
			return BoardResult.PEACEFUL;
		}
		if (!player.isAlive() || player.isSpectator() || DownService.isDown(player) || player.hasAttached(Expedition.AWAY) || Seat.taken(player)) {
			return BoardResult.UNFIT;
		}
		return BoardResult.SEATED;
	}

	// ── Sitting down ─────────────────────────────────────────────

	/** {@code host} opens a game, to be played {@code mode}; the others in the world are told, and have a while to sit down. */
	public static BoardResult open(final ServerPlayer host, final Mode mode) {
		if (game != null) {
			// asking for the game being opened sits down to it; asking for another way of playing is not slipped into it
			return game.stage == SEATING && game.mode == mode ? join(host) : BoardResult.BUSY;
		}
		BoardResult fit = fit(host);
		if (fit != BoardResult.SEATED) {
			return fit;
		}
		MinecraftServer server = host.level().getServer();
		ServerLevel board = server.getLevel(Board.KEY);
		if (board == null) {
			return BoardResult.ELSEWHERE;
		}
		long now = server.overworld().getGameTime();
		List<ServerPlayer> others = new ArrayList<>();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player != host && fit(player) == BoardResult.SEATED) {
				others.add(player);
			}
		}
		boolean alone = mode == Mode.ALONE || others.isEmpty();
		game = new BoardGame(mode, host.getUUID(), now + (alone ? aloneTicks : seatingTicks));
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
		return BoardResult.SEATED;
	}

	/** {@code player} sits down to the game being opened: beside the host, or in a game played across, on the side with fewer. */
	public static BoardResult join(final ServerPlayer player) {
		if (game == null) {
			return BoardResult.NONE;
		}
		if (game.stage != SEATING || game.mode == Mode.ALONE && !game.seats.containsKey(player.getUUID())) {
			return BoardResult.BUSY;
		}
		if (game.seats.containsKey(player.getUUID())) {
			// already sat: told again where they sit, in case their own view of it was lost
			show(player);
			return BoardResult.SEATED;
		}
		BoardResult fit = fit(player);
		if (fit != BoardResult.SEATED) {
			return fit;
		}
		Side side = game.mode == Mode.ACROSS && game.count(Side.BELL) < game.count(Side.LAMP) ? Side.BELL : Side.LAMP;
		if (game.count(side) >= Board.PIECES) {
			return BoardResult.FULL;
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
		return BoardResult.SEATED;
	}

	/** Moves a hunter still sitting down to the other side, in a game played across, if it has room. */
	public static BoardResult cross(final ServerPlayer player) {
		if (game == null || game.stage != SEATING || game.mode != Mode.ACROSS) {
			return BoardResult.NONE;
		}
		Side side = game.seats.get(player.getUUID());
		if (side == null) {
			return BoardResult.NONE;
		}
		if (game.count(side.other()) >= Board.PIECES) {
			return BoardResult.FULL;
		}
		game.seats.put(player.getUUID(), side.other());
		show(player);
		return BoardResult.SEATED;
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
					board.getChunkSource().addTicketWithRadius(TICKET, new ChunkPos(cx, cz), AWAKE);
				} else {
					board.getChunkSource().removeTicketWithRadius(TICKET, new ChunkPos(cx, cz), AWAKE);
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
		if (game.seats.isEmpty() && !game.unattended) {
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
			BoardResult fit = player == null ? null : fit(player);
			if (fit != BoardResult.SEATED) {
				game.seats.remove(seat.getKey());
				if (player != null) {
					player.sendSystemMessage(Component.translatable("message.mistinn.board.refused." + fit.name().toLowerCase(java.util.Locale.ROOT)));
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
			BoardOrders.begin(game, server.getPlayerList().getPlayer(game.host), now);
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
			BlockPos at = BoardGround.press(game.seats.getOrDefault(pressed.getKey(), Side.LAMP), slot(player));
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

	/** Where a hunter is pressed: the place they were given when the game began, however many have got up since. */
	private static int slot(final ServerPlayer hunter) {
		BoardSlot held = BoardPlay.slotOf(hunter);
		return held == null ? 0 : held.index;
	}

	/** A hunter who would have died crumbles instead: whole again, in the press on their own side, for a while. */
	private static void crumble(final ServerPlayer player) {
		DuelKit.mend(player);
		if (game == null || !game.seats.containsKey(player.getUUID())) {
			return;
		}
		Side side = game.seats.get(player.getUUID());
		BlockPos at = BoardGround.press(side, slot(player));
		long now = player.level().getServer().overworld().getGameTime();
		long wait = BoardPlay.pressTicks(game, player, pressTicks);
		game.pressing.put(player.getUUID(), now + wait);
		player.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		player.setDeltaMovement(0.0, 0.0, 0.0);
		player.syncVelocity = true;
		player.sendSystemMessage(Component.translatable("message.mistinn.board.crumbled", Math.max(1L, wait / 20L)).withStyle(ChatFormatting.GRAY));
	}

	/** The game is over: {@code won}'s side put the other's heart out. Everyone looks at it a moment, then gets up. */
	static void finish(final MinecraftServer server, final Side won) {
		if (game == null || game.stage != PLAY) {
			return;
		}
		game.stage = DONE;
		game.won = won;
		BoardFeats.decided(server, game, won);
		if (server.getLevel(Board.KEY) instanceof ServerLevel board) {
			BoardOrders.decided(board, won);
		}
		game.turns = server.overworld().getGameTime() + doneTicks;
		game.pressing.clear();
		for (Map.Entry<UUID, Side> seat : game.seats.entrySet()) {
			ServerPlayer player = server.getPlayerList().getPlayer(seat.getKey());
			if (player != null) {
				show(player);
				String end = (seat.getValue() == won ? "message.mistinn.board.won" : "message.mistinn.board.lost") + (BoardPlay.outOfTime() ? ".time" : "");
				player.sendSystemMessage(Component.translatable(end, won.title()).withStyle(seat.getValue() == won ? ChatFormatting.GOLD : ChatFormatting.GRAY));
			}
		}
	}

	/** A hunter gets up from the game of their own accord, or is called away from it: handed back whole, at once. */
	public static void resign(final ServerPlayer player) {
		boolean seated = game != null && game.seats.remove(player.getUUID()) != null;
		if (seated) {
			game.pressing.remove(player.getUUID());
		}
		if (Seat.taken(player)) {
			rise(player);
		} else if (seated) {
			player.removeAttached(VIEW);
		}
	}

	private static void rise(final ServerPlayer player) {
		player.removeAttached(VIEW);
		player.removeAttached(BoardTable.SCORE);
		player.removeAttached(BoardOrders.FIELD);
		BoardSlot.strip(player);
		if (Seat.give(player)) {
			// counted after the hunter is themselves again: what is written on them during a game goes with the game
			BoardOrders.played(player, BoardFeats.pay(player));
			player.sendSystemMessage(Component.translatable("message.mistinn.board.risen").withStyle(ChatFormatting.GRAY));
		}
	}

	private static void close(final ServerLevel board) {
		BoardPlay.end(board);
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

	/** For tests: the board plays a game against itself, both sides all its own pieces. */
	public static void playItself(final MinecraftServer server) {
		ServerLevel board = server.getLevel(Board.KEY);
		if (game != null) {
			close(board);
		}
		layNow(board);
		long now = server.overworld().getGameTime();
		game = new BoardGame(Mode.ALONE, new UUID(0L, 0L), now);
		game.unattended = true;
		game.stage = PLAY;
		hold(board, true);
		sweep(board);
		BoardPlay.begin(board, game, now);
	}

	/** For tests: which side won the game just done, or null. */
	public static @Nullable Side won() {
		return game == null ? null : game.won;
	}

	/** For tests: ends the game for {@code won}. */
	public static void end(final MinecraftServer server, final Side won) {
		finish(server, won);
	}
}
