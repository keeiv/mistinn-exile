package life.shizune.mistinn.board;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.entity.LivingEntity;

/** The state of a game in numbers, for tests and for whoever tunes the board. */
public final class BoardTally {
	private BoardTally() {
	}

	/** How many posts (the heart among them) a side has standing. */
	public static int standing(final Board.Side side) {
		return BoardPlay.standing(side);
	}

	/** How many pieces a side has felled. */
	public static int felled(final Board.Side side) {
		return BoardPlay.felled(side);
	}

	/** How many of a side's pawns stand. */
	public static int pawns(final Board.Side side) {
		return BoardPlay.count(side, unit -> unit instanceof BoardPawn);
	}

	/** Everything a side's places are worth, and how far they have grown, added up. */
	public static int worth(final Board.Side side) {
		int worth = 0;
		for (BoardSlot slot : BoardPlay.slots(side)) {
			worth += slot.worth();
		}
		return worth;
	}

	public static int grown(final Board.Side side) {
		int grown = 0;
		for (BoardSlot slot : BoardPlay.slots(side)) {
			grown += slot.grown;
		}
		return grown;
	}

	/** The longest any of the board's pieces has stood with nothing to do, in ticks. */
	public static int idlest() {
		int idlest = 0;
		for (BoardSlot slot : BoardPlay.SLOTS) {
			if (slot.piece != null && slot.piece.isAlive() && slot.piece.mind() != null) {
				idlest = Math.max(idlest, slot.piece.mind().idle);
			}
		}
		return idlest;
	}

	/** What the board's pieces are doing just now, counted by what each has settled on. */
	public static Map<String, Integer> doing() {
		Map<BoardMind.Plan, Integer> doing = new EnumMap<>(BoardMind.Plan.class);
		for (BoardSlot slot : BoardPlay.SLOTS) {
			if (slot.piece != null && slot.piece.isAlive() && slot.piece.mind() != null) {
				doing.merge(slot.piece.mind().plan(), 1, Integer::sum);
			}
		}
		Map<String, Integer> named = new java.util.TreeMap<>();
		doing.forEach((plan, count) -> named.put(plan.name(), count));
		return named;
	}

	/** For tests: salt into a hunter's box. */
	public static void grant(final net.minecraft.server.level.ServerPlayer player, final int salt) {
		BoardSlot slot = BoardPlay.slotOf(player);
		if (slot != null) {
			slot.salt += salt;
		}
	}

	/** For tests: a hunter does one of their three skills where they stand. */
	public static boolean cast(final net.minecraft.server.level.ServerPlayer player, final int which) {
		BoardSlot slot = BoardPlay.slotOf(player);
		return slot != null && BoardSkill.cast((net.minecraft.server.level.ServerLevel) player.level(), player, slot, which, player.position());
	}

	/** For tests: the salt in a hunter's box, and whether the board has struck a blow for them yet. */
	public static int salt(final net.minecraft.server.level.ServerPlayer player) {
		BoardSlot slot = BoardPlay.slotOf(player);
		return slot == null ? 0 : slot.salt;
	}

	public static boolean struck(final net.minecraft.server.level.ServerPlayer player) {
		BoardSlot slot = BoardPlay.slotOf(player);
		return slot != null && slot.nextBlow > 0L;
	}

	/** Every place of a side in a line: its kind, what it has settled on, where it is sent and where it stands. */
	public static String places(final Board.Side side) {
		StringBuilder line = new StringBuilder();
		for (BoardSlot slot : BoardPlay.slots(side)) {
			BoardPiece piece = slot.piece;
			line.append(slot.kind.id).append(' ');
			if (piece == null || !piece.isAlive() || piece.mind() == null) {
				line.append("pressed; ");
				continue;
			}
			line.append(piece.mind().plan()).append(' ').append(slot.duty).append(slot.dutyRoad)
				.append(String.format(java.util.Locale.ROOT, " (%.0f,%.0f) %.0f/%.0f g%d s%d; ", piece.getX(), piece.getZ(), piece.getHealth(), piece.getMaxHealth(), slot.grown, slot.salt));
		}
		return line.toString();
	}

	/** Where a place's body stands, or null while it is being pressed. */
	public static net.minecraft.world.phys.@org.jspecify.annotations.Nullable Vec3 at(final Board.Side side, final int index) {
		for (BoardSlot slot : BoardPlay.slots(side)) {
			if (slot.index == index) {
				LivingEntity body = slot.piece;
				return body != null && body.isAlive() ? body.position() : null;
			}
		}
		return null;
	}

	/** For tests: how many of a side's places hunters play. */
	public static int hunters(final Board.Side side) {
		int hunters = 0;
		for (BoardSlot slot : BoardPlay.slots(side)) {
			if (slot.hunter != null) {
				hunters++;
			}
		}
		return hunters;
	}

	/** For tests: how much is left of a hunter's place, and how many pieces it has felled. */
	public static float life(final net.minecraft.server.level.ServerPlayer player) {
		BoardSlot slot = BoardPlay.slotOf(player);
		return slot == null ? -1.0F : slot.life;
	}

	public static int felledBy(final net.minecraft.server.level.ServerPlayer player) {
		BoardSlot slot = BoardPlay.slotOf(player);
		return slot == null ? -1 : slot.felled;
	}

	/** For tests: every post of a side's on one road and both its court posts fall, leaving its heart open by that road. */
	public static void breach(final net.minecraft.server.level.ServerLevel board, final Board.Side side, final int road) {
		for (BoardPost post : java.util.List.copyOf(BoardPlay.POSTS)) {
			if (post.isAlive() && post.side() == side && post.kind() != BoardPost.Kind.HEART && (post.road() == road || post.kind() == BoardPost.Kind.GUARD)) {
				post.kill(board);
			}
		}
	}

	/** For tests: the game has gone on this much longer than it has. */
	public static void age(final long ticks) {
		BoardPlay.age(ticks);
	}

	/** For tests: how much of a side's heart is left, 0 once it is out. */
	public static float heartLeft(final Board.Side side) {
		return BoardPlay.heartLeft(side);
	}

	/** For tests: pawns of {@code side} that have walked {@code road} to its end, a few steps short of the other side's heart. */
	public static void pawnsAtHeart(final net.minecraft.server.level.ServerLevel board, final Board.Side side, final int road, final int count) {
		net.minecraft.core.BlockPos heart = BoardGround.heart(side.other());
		double short3 = side == Board.Side.LAMP ? 3.0 : -3.0;
		for (int i = 0; i < count; i++) {
			BoardPawn pawn = life.shizune.mistinn.registry.MistinnEntities.BOARD_PAWN.create(board, net.minecraft.world.entity.EntitySpawnReason.EVENT);
			pawn.snapTo(heart.getX() + 0.5 + (i - count / 2) * 1.2, heart.getY(), heart.getZ() + 0.5 + short3, side == Board.Side.LAMP ? 180.0F : 0.0F, 0.0F);
			pawn.become(side, BoardPawn.Kind.FOOT, road, 1);
			pawn.walked();
			board.addFreshEntity(pawn);
		}
	}

	public static boolean heartStands(final Board.Side side) {
		for (BoardPost post : BoardPlay.POSTS) {
			if (post.side() == side && post.kind() == BoardPost.Kind.HEART) {
				return post.isAlive();
			}
		}
		return false;
	}

	/** For tests: how much a hunter's place holds whole; a hunter's place set on something, as their order would; one hunter's blow on another. */
	public static float most(final net.minecraft.server.level.ServerPlayer player) {
		BoardSlot slot = BoardPlay.slotOf(player);
		return slot == null ? -1.0F : slot.lifeMost();
	}

	public static void set(final net.minecraft.server.level.ServerPlayer player, final LivingEntity on) {
		BoardSlot slot = BoardPlay.slotOf(player);
		if (slot != null) {
			slot.target = on.getId();
		}
	}

	public static void wear(final net.minecraft.server.level.ServerPlayer victim, final net.minecraft.server.level.ServerPlayer by, final float amount) {
		BoardOrders.hit((net.minecraft.server.level.ServerLevel) victim.level(), by, victim, amount);
	}
}
