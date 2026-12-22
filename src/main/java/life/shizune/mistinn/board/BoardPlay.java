package life.shizune.mistinn.board;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import life.shizune.mistinn.board.Board.Side;
import life.shizune.mistinn.registry.MistinnEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What happens on the board while a game is played. Each side has six places ({@link BoardSlot}); the hunters sat
 * on a side take its first, and the board plays the rest ({@link BoardPiece}). Every twenty-five seconds a handful
 * of pawns is pressed at each side's gate for each of the five roads. A side wins by putting out the other's heart,
 * which can only be struck once one road lies open to it; a game not won in half an hour goes to whoever has more
 * posts standing, then to whoever felled more.
 */
final class BoardPlay {
	/** Between two handfuls of pawns, and before the first. */
	static final int WAVE = 500;
	static final int FIRST_WAVE = 160;
	/** How long a game runs at most. */
	static final long LIMIT = 30L * 60L * 20L;
	/** A side with this many pawns standing is pressed no more until some fall. */
	private static final int PAWN_CAP = 80;
	/** How long something that struck a piece is remembered as having done it. */
	static final int CALL = 50;

	static final List<BoardSlot> SLOTS = new ArrayList<>();
	static final List<BoardPost> POSTS = new ArrayList<>();
	private static final List<List<LivingEntity>> UNITS = List.of(new ArrayList<>(), new ArrayList<>());
	/** Who struck a piece of the other side, and when: a post near enough turns on them. */
	private static final Map<Integer, Long> CALLS = new HashMap<>();
	/** When each post was last struck. */
	private static final Map<Integer, Long> STRUCK = new HashMap<>();
	/** Which side holds each of the two wells (west, east), or null, and how far along taking it the side standing on it is. */
	static final Side[] WELLS = new Side[2];
	private static final int[] WELL_HELD = new int[2];
	/** Which side is taking each well just now: a side that steps in after another starts from nothing. */
	private static final Side[] WELL_BY = new Side[2];
	private static boolean playing;
	/** Whether the game just done ran out of time and went to the side ahead, its heart still lit. */
	private static boolean outOfTime;
	private static long began;
	private static long now;
	private static int waves;
	/** How many ticks the pawns have been held back for a first game's lesson. */
	private static long held;
	/** For tests: whether pawns are pressed at all. */
	static boolean pawns = true;

	private BoardPlay() {
	}

	static boolean outOfTime() {
		return outOfTime;
	}

	static boolean playing() {
		return playing;
	}

	static long now() {
		return now;
	}

	static long began() {
		return began;
	}

	// ── A game begins and ends ───────────────────────────────────

	private static final BoardSlot.Kind[] ORDER = {BoardSlot.Kind.BLADE, BoardSlot.Kind.SHIELD, BoardSlot.Kind.BOW, BoardSlot.Kind.MENDER,
		BoardSlot.Kind.GUN, BoardSlot.Kind.SCOUT};
	/** Which road each place is sent down to begin with: two to the middle, one to each of the others. */
	private static final int[] ROAD_OF = {2, 0, 1, 2, 3, 4};

	/** Sets the board for a game just begun: posts and hearts raised, every place given to a hunter or to the board. */
	static void begin(final ServerLevel board, final BoardGame game, final long time) {
		end(board);
		playing = true;
		outOfTime = false;
		began = time;
		now = time;
		waves = 0;
		held = 0L;
		BoardSkill.clear();
		POSTS.addAll(BoardPosts.raise(board));
		for (Side side : Side.values()) {
			List<UUID> hunters = new ArrayList<>();
			for (Map.Entry<UUID, Side> seat : game.seats.entrySet()) {
				if (seat.getValue() == side) {
					hunters.add(seat.getKey());
				}
			}
			for (int i = 0; i < Board.PIECES; i++) {
				BoardSlot slot = new BoardSlot(side, i, ORDER[i]);
				slot.road = ROAD_OF[i];
				slot.dutyRoad = slot.road;
				if (i < hunters.size()) {
					slot.hunter = hunters.get(i);
					BoardKind.Choice choice = game.kinds.get(slot.hunter);
					if (choice != null) {
						slot.kind = choice.kind();
					}
				}
				SLOTS.add(slot);
			}
			// two hunters who chose the same kind both keep it; the board's own pieces fill in whatever kinds are left
			List<BoardSlot.Kind> left = new ArrayList<>(List.of(ORDER));
			for (BoardSlot slot : slots(side)) {
				if (slot.hunter != null) {
					left.remove(slot.kind);
				}
			}
			for (BoardSlot slot : slots(side)) {
				if (slot.hunter == null) {
					slot.kind = left.isEmpty() ? ORDER[slot.index] : left.removeFirst();
					slot.road = ROAD_OF[List.of(ORDER).indexOf(slot.kind)];
					slot.dutyRoad = slot.road;
					press(board, slot);
				} else {
					ServerPlayer player = board.getServer().getPlayerList().getPlayer(slot.hunter);
					slot.life = slot.lifeMost();
					if (player != null) {
						BoardKind.equip(player, slot);
					}
				}
			}
		}
	}

	/** Clears what a game left: every place, every post, every count. */
	static void end(final ServerLevel board) {
		for (BoardSlot slot : SLOTS) {
			if (slot.hunter != null) {
				ServerPlayer player = board.getServer().getPlayerList().getPlayer(slot.hunter);
				if (player != null) {
					BoardSlot.strip(player);
				}
			}
		}
		forget();
	}

	/** Lets go of the game without touching anyone: done with, or gone with the world it was played in. */
	static void forget() {
		playing = false;
		SLOTS.clear();
		POSTS.clear();
		CALLS.clear();
		STRUCK.clear();
		UNITS.forEach(List::clear);
		WELLS[0] = null;
		WELLS[1] = null;
		WELL_HELD[0] = 0;
		WELL_HELD[1] = 0;
		WELL_BY[0] = null;
		WELL_BY[1] = null;
	}

	/** Presses one of the board's own pieces at its side's row. */
	private static void press(final ServerLevel board, final BoardSlot slot) {
		BoardPiece piece = MistinnEntities.BOARD_PIECE.create(board, EntitySpawnReason.EVENT);
		BlockPos at = BoardGround.press(slot.side, slot.index);
		piece.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, slot.side == Side.LAMP ? 180.0F : 0.0F, 0.0F);
		piece.become(slot);
		board.addFreshEntity(piece);
		slot.piece = piece;
		slot.pressedAt = 0L;
	}

	// ── Each tick ────────────────────────────────────────────────

	/** Goes on with the game; gives the side that has just won, or null while it is still played. */
	static @Nullable Side tick(final ServerLevel board, final BoardGame game, final long time) {
		if (!playing) {
			return null;
		}
		now = time;
		long ran = now - began;
		if (ran % 2 == 0) {
			gather(board);
		}
		if (BoardOrders.held(now)) {
			held++;
		} else if (pawns && ran - held >= FIRST_WAVE && (ran - held - FIRST_WAVE) % WAVE == 0) {
			wave(board, ran);
		}
		for (BoardSlot slot : SLOTS) {
			if (slot.hunter != null && !game.seats.containsKey(slot.hunter)) {
				// the hunter got up: the board plays their place from here, as strong as they left it
				slot.hunter = null;
				slot.pressedAt = now + 60;
			}
			if (slot.hunter == null && slot.pressedAt != 0L && now >= slot.pressedAt) {
				press(board, slot);
			}
			if (slot.hunter != null && board.getServer().getPlayerList().getPlayer(slot.hunter) instanceof ServerPlayer hunter && BoardService.playing(hunter)) {
				BoardOrders.tick(board, hunter, slot);
			}
		}
		if (ran % 20 == 0) {
			second(board);
			BoardSkill.second(board);
		}
		if (ran % 10 == 0) {
			BoardOrders.show(board);
		}
		if (ran % 40 == 0) {
			BoardDirector.think(board, Side.LAMP, game);
			BoardDirector.think(board, Side.BELL, game);
		}
		for (BoardPost post : POSTS) {
			if (post.kind() == BoardPost.Kind.HEART && !post.isAlive()) {
				return post.side().other();
			}
		}
		if (ran >= LIMIT) {
			outOfTime = true;
			return ahead();
		}
		return null;
	}

	private static void gather(final ServerLevel board) {
		UNITS.get(0).clear();
		UNITS.get(1).clear();
		for (Entity entity : board.getAllEntities()) {
			if (entity instanceof LivingEntity living && living.isAlive()) {
				Side side = BoardUnit.of(living);
				if (side != null && !(living instanceof ServerPlayer player && BoardService.pressed(player))) {
					UNITS.get(side.ordinal()).add(living);
				}
			}
		}
	}

	private static void wave(final ServerLevel board, final long ran) {
		waves++;
		double grown = 1.0 + 0.08 * (ran / 1200.0);
		for (Side side : Side.values()) {
			if (count(side, unit -> unit instanceof BoardPawn) >= PAWN_CAP) {
				continue;
			}
			for (int road = 0; road < BoardGround.ROADS.size(); road++) {
				List<BoardPawn.Kind> handful = new ArrayList<>(List.of(BoardPawn.Kind.FOOT, BoardPawn.Kind.FOOT, BoardPawn.Kind.FOOT, BoardPawn.Kind.SLING));
				if (waves % 3 == 0) {
					handful.add(0, BoardPawn.Kind.HEAVY);
				}
				// a road whose two posts have both fallen lets the other side's pawns through harder
				if (!stands(side.other(), road, BoardPost.Kind.INNER)) {
					handful.add(0, BoardPawn.Kind.HEAVY);
				}
				for (int i = 0; i < handful.size(); i++) {
					Vec3 at = BoardRoutes.along(BoardGround.ROADS.get(road), side, 0.015 + 0.012 * (handful.size() - i));
					BoardPawn pawn = MistinnEntities.BOARD_PAWN.create(board, EntitySpawnReason.EVENT);
					pawn.snapTo(at.x + (i % 2 == 0 ? 0.6 : -0.6), at.y, at.z, side == Side.LAMP ? 180.0F : 0.0F, 0.0F);
					pawn.become(side, handful.get(i), road, grown);
					board.addFreshEntity(pawn);
				}
			}
		}
	}

	/** Once a second: a trickle of salt to every place, rest for whoever stands in their own court, and the wells. */
	private static void second(final ServerLevel board) {
		for (BoardSlot slot : SLOTS) {
			slot.salt += 2;
			if (slot.hunter != null) {
				ServerPlayer hunter = board.getServer().getPlayerList().getPlayer(slot.hunter);
				if (hunter != null && BoardService.playing(hunter)) {
					BoardTable.tell(board, hunter, slot);
				}
			}
			LivingEntity body = body(board, slot);
			if (body == null) {
				continue;
			}
			BlockPos heart = BoardGround.heart(slot.side);
			if (body.distanceToSqr(heart.getX() + 0.5, body.getY(), heart.getZ() + 0.5) <= BoardGround.COURT * BoardGround.COURT) {
				BoardKind.rest(body, slot);
			}
		}
		for (int well = 0; well < 2; well++) {
			int x = (well == 0 ? -1 : 1) * BoardGround.WELL_X;
			int lamp = 0;
			int bell = 0;
			for (BoardSlot slot : SLOTS) {
				LivingEntity body = body(board, slot);
				if (body != null && body.distanceToSqr(x + 0.5, body.getY(), 0.5) <= 36.0) {
					if (slot.side == Side.LAMP) {
						lamp++;
					} else {
						bell++;
					}
				}
			}
			Side there = lamp > 0 && bell == 0 ? Side.LAMP : bell > 0 && lamp == 0 ? Side.BELL : null;
			if (there != null && there != WELLS[well]) {
				if (there != WELL_BY[well]) {
					WELL_BY[well] = there;
					WELL_HELD[well] = 0;
				}
				if (++WELL_HELD[well] >= 6) {
					WELLS[well] = there;
					WELL_HELD[well] = 0;
					tell(board, Component.translatable("message.mistinn.board.well." + (well == 0 ? "west" : "east"), there.title()).withStyle(ChatFormatting.GRAY));
				}
			} else {
				WELL_HELD[well] = 0;
			}
			if (WELLS[well] != null) {
				for (BoardSlot slot : slots(WELLS[well])) {
					slot.salt += 1;
				}
			}
		}
		CALLS.values().removeIf(when -> now - when > CALL);
	}

	// ── What the pieces ask ──────────────────────────────────────

	static List<BoardSlot> slots(final Side side) {
		List<BoardSlot> slots = new ArrayList<>();
		for (BoardSlot slot : SLOTS) {
			if (slot.side == side) {
				slots.add(slot);
			}
		}
		return slots;
	}

	/** The place a hunter or one of the board's pieces holds. */
	static @Nullable BoardSlot slotOf(final @Nullable Entity entity) {
		if (entity instanceof BoardPiece piece) {
			return piece.slot();
		}
		if (entity instanceof ServerPlayer player) {
			for (BoardSlot slot : SLOTS) {
				if (player.getUUID().equals(slot.hunter)) {
					return slot;
				}
			}
		}
		return null;
	}

	/** Whoever stands for a place just now: the hunter, or the board's piece; null while it is being pressed. */
	static @Nullable LivingEntity body(final ServerLevel board, final BoardSlot slot) {
		if (slot.hunter != null) {
			ServerPlayer player = board.getServer().getPlayerList().getPlayer(slot.hunter);
			return player != null && BoardService.playing(player) && !BoardService.pressed(player) ? player : null;
		}
		return slot.piece != null && slot.piece.isAlive() ? slot.piece : null;
	}

	static List<LivingEntity> units(final Side side) {
		return UNITS.get(side.ordinal());
	}

	static int count(final Side side, final Predicate<LivingEntity> which) {
		int count = 0;
		for (LivingEntity unit : UNITS.get(side.ordinal())) {
			if (which.test(unit)) {
				count++;
			}
		}
		return count;
	}

	/** The nearest of {@code side}'s within {@code range} of {@code from} that {@code which} lets through. */
	static @Nullable LivingEntity nearest(final Entity from, final Side side, final double range, final Predicate<LivingEntity> which) {
		LivingEntity best = null;
		double bestAway = range * range;
		for (LivingEntity unit : UNITS.get(side.ordinal())) {
			double away = unit.distanceToSqr(from);
			if (away <= bestAway && unit.isAlive() && which.test(unit)) {
				best = unit;
				bestAway = away;
			}
		}
		return best;
	}

	/** Every one of {@code side}'s within {@code range} of a place that {@code which} lets through. */
	static List<LivingEntity> near(final Vec3 at, final Side side, final double range, final Predicate<LivingEntity> which) {
		List<LivingEntity> near = new ArrayList<>();
		for (LivingEntity unit : UNITS.get(side.ordinal())) {
			if (unit.isAlive() && unit.position().distanceToSqr(at) <= range * range && which.test(unit)) {
				near.add(unit);
			}
		}
		return near;
	}

	static int pawnsNear(final Entity from, final Side side, final double range) {
		return near(from.position(), side, range, unit -> unit instanceof BoardPawn).size();
	}

	/** Whether a side's post of a kind still stands on a road. */
	static boolean stands(final Side side, final int road, final BoardPost.Kind kind) {
		for (BoardPost post : POSTS) {
			if (post.side() == side && post.road() == road && post.kind() == kind) {
				return post.isAlive();
			}
		}
		return false;
	}

	/** Whether a road lies open all the way to a side's court. */
	static boolean through(final Side side, final int road) {
		return !stands(side, road, BoardPost.Kind.OUTER) && !stands(side, road, BoardPost.Kind.INNER);
	}

	/** Whether a post can be struck yet: a road's inner one once its outer has fallen, a court's and the heart once any road is open. */
	static boolean open(final BoardPost post) {
		if (!playing || !post.isAlive()) {
			return false;
		}
		return switch (post.kind()) {
			case OUTER -> true;
			case INNER -> !stands(post.side(), post.road(), BoardPost.Kind.OUTER);
			case GUARD, HEART -> {
				for (int road = 0; road < BoardGround.ROADS.size(); road++) {
					if (through(post.side(), road)) {
						yield true;
					}
				}
				yield false;
			}
		};
	}

	/** A side's post that still stands and stands furthest out along a road, or null when both have fallen. */
	static @Nullable BoardPost outermost(final Side side, final int road) {
		BoardPost best = null;
		for (BoardPost post : POSTS) {
			if (post.side() == side && post.road() == road && post.isAlive() && (best == null || post.kind() == BoardPost.Kind.OUTER)) {
				best = post;
			}
		}
		return best;
	}

	/**
	 * Who a game out of time goes to: the side with more posts standing, then more pieces felled, then more of its
	 * heart left, then more in its places. A game even in all four (which the board has never seen) is the lamp's.
	 */
	private static Side ahead() {
		int by = Integer.compare(standing(Side.LAMP), standing(Side.BELL));
		if (by == 0) {
			by = Integer.compare(felled(Side.LAMP), felled(Side.BELL));
		}
		if (by == 0) {
			by = Float.compare(heartLeft(Side.LAMP), heartLeft(Side.BELL));
		}
		if (by == 0) {
			int lamp = 0;
			int bell = 0;
			for (BoardSlot slot : SLOTS) {
				if (slot.side == Side.LAMP) {
					lamp += slot.worth();
				} else {
					bell += slot.worth();
				}
			}
			by = Integer.compare(lamp, bell);
		}
		return by >= 0 ? Side.LAMP : Side.BELL;
	}

	static float heartLeft(final Side side) {
		for (BoardPost post : POSTS) {
			if (post.side() == side && post.kind() == BoardPost.Kind.HEART && post.isAlive()) {
				return post.getHealth() / post.getMaxHealth();
			}
		}
		return 0.0F;
	}

	static int standing(final Side side) {
		int standing = 0;
		for (BoardPost post : POSTS) {
			if (post.side() == side && post.isAlive()) {
				standing++;
			}
		}
		return standing;
	}

	static int felled(final Side side) {
		int felled = 0;
		for (BoardSlot slot : slots(side)) {
			felled += slot.felled;
		}
		return felled;
	}

	/** How far along a road a side's foremost pawn has got, as that side walks it; its outermost post's place when it has none out. */
	static double front(final Side side, final int road) {
		double front = -1.0;
		BoardGround.Road way = BoardGround.ROADS.get(road);
		for (LivingEntity unit : UNITS.get(side.ordinal())) {
			if (unit instanceof BoardPawn pawn && pawn.road() == road) {
				front = Math.max(front, BoardRoutes.share(way, side, pawn.position()));
			}
		}
		if (front < 0.0) {
			front = stands(side, road, BoardPost.Kind.OUTER) ? BoardPosts.OUTER_AT : stands(side, road, BoardPost.Kind.INNER) ? BoardPosts.INNER_AT : 0.04;
		}
		return front;
	}

	// ── Blows ────────────────────────────────────────────────────

	/** Something was struck: a post remembers when, and whoever struck a piece is remembered for the posts near. */
	static void struck(final LivingEntity victim, final @Nullable Entity by) {
		if (victim instanceof BoardPost) {
			STRUCK.put(victim.getId(), now);
		} else if (by != null && (victim instanceof BoardPiece || victim instanceof ServerPlayer) && (by instanceof BoardPiece || by instanceof ServerPlayer)) {
			CALLS.put(by.getId(), now);
		}
	}

	/** How long ago a post was last struck, in ticks. */
	static long sinceStruck(final BoardPost post) {
		Long when = STRUCK.get(post.getId());
		return when == null ? Long.MAX_VALUE : now - when;
	}

	/** A piece of the other side within a post's reach that has just struck one of the post's own. */
	static @Nullable LivingEntity calledOn(final BoardPost post, final double reach) {
		if (CALLS.isEmpty()) {
			return null;
		}
		return nearest(post, post.side().other(), reach, foe -> CALLS.containsKey(foe.getId()));
	}

	/** A line of the side's colour from one place to another: a post's bolt, a sling's stone, a shot. */
	static void bolt(final ServerLevel level, final Vec3 from, final Vec3 to, final Side side) {
		DustParticleOptions dust = new DustParticleOptions(side.colour, 1.1F);
		double length = from.distanceTo(to);
		int motes = Math.max(2, (int) (length * 2.0));
		for (int i = 0; i <= motes; i++) {
			Vec3 at = from.lerp(to, i / (double) motes);
			level.sendParticles(dust, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	/** For tests: as if the game had begun this much earlier. */
	static void age(final long ticks) {
		began -= ticks;
	}

	/** What a blow takes from a post, times: salt left standing in the damp goes soft, twice as soft every five minutes or so. */
	static float wear() {
		return 1.0F + (now - began) / 6000.0F;
	}

	/** What a blow takes from a hunter on the board, times: less than anywhere else, and less again as their place grows. */
	static float taken(final ServerPlayer player) {
		BoardSlot slot = slotOf(player);
		if (slot == null) {
			return 1.0F;
		}
		return BoardSkill.ward(player) * (float) (0.5 / (1.0 + 0.10 * (slot.grown - 1) + 0.12 * slot.bought[BoardSlot.Buy.BODY.ordinal()]));
	}

	/** How long this hunter waits to be pressed again: longer the more their place has grown. */
	static long pressTicks(final BoardGame game, final ServerPlayer player, final int base) {
		BoardSlot slot = slotOf(player);
		return slot == null ? base : wait(slot, base);
	}

	static long wait(final BoardSlot slot, final int base) {
		return Math.min(base + 40L * (slot.grown - 1), base * 5L);
	}

	static void tell(final ServerLevel board, final Component word) {
		for (ServerPlayer player : board.players()) {
			player.sendSystemMessage(word);
		}
	}
}
