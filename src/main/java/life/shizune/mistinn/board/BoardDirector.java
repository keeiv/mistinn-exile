package life.shizune.mistinn.board;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.board.Board.Side;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A side's eye over the whole board. Every two seconds it looks at all five roads at once (where each wave has got
 * to, which posts are being struck and by how many, who of the other side is down) and says where each of the
 * board's own pieces is wanted: keeping its road, gone to hold a post that is outnumbered, gathered to push where
 * the other side is thin, back to its own heart, or out taking a well. It sees only what stands on the board; it
 * is told nothing a hunter sat at the same side could not see for themselves.
 */
final class BoardDirector {
	/** What a piece is wanted for. */
	enum Duty {
		/** Keep its own road, with its own wave. */
		HOLD,
		/** Go to a post of its side's that is being struck by more than are there to hold it. */
		DEFEND,
		/** Go with the others down one road. */
		PUSH,
		/** Take the salt well on its half of the board. */
		WELL,
		/** Back to its own heart: the other side is in the court. */
		HEART
	}

	/** After this long (eight minutes) three pieces push together whenever nothing else needs them; after fourteen, five. */
	private static final long GATHER = 8L * 60L * 20L;
	private static final long ALL_IN = 14L * 60L * 20L;

	private BoardDirector() {
	}

	private static boolean piece(final LivingEntity unit) {
		return unit instanceof BoardPiece || unit instanceof ServerPlayer;
	}

	/** Whether a slot's piece has gone home to mend, or is waiting to come back, and so is on its way to no post. */
	private static boolean away(final BoardSlot slot) {
		BoardMind mind = slot.piece == null ? null : slot.piece.mind();
		return mind == null || mind.plan() == BoardMind.Plan.HOME || mind.plan() == BoardMind.Plan.REST;
	}

	static void think(final ServerLevel board, final Side side, final BoardGame game) {
		Side other = side.other();
		List<BoardSlot> mine = BoardPlay.slots(side);
		List<BoardSlot> free = new ArrayList<>();
		// who was sent to hold a post the last time, and to which road's
		Map<BoardSlot, Integer> sent = new HashMap<>();
		for (BoardSlot slot : mine) {
			if (slot.hunter == null) {
				if (slot.duty == Duty.DEFEND) {
					sent.put(slot, slot.dutyRoad);
				}
				slot.duty = Duty.HOLD;
				slot.dutyRoad = slot.road;
				if (BoardPlay.body(board, slot) != null) {
					free.add(slot);
				}
			}
		}
		giveWay(board, mine);

		// the other side in the court, and the heart able to be struck: everyone home
		BlockPos heart = BoardGround.heart(side);
		Vec3 at = Vec3.atBottomCenterOf(heart);
		boolean heartOpen = false;
		for (int road = 0; road < BoardGround.ROADS.size(); road++) {
			heartOpen |= BoardPlay.through(side, road);
		}
		if (heartOpen && (!BoardPlay.near(at, other, 26.0, BoardDirector::piece).isEmpty() || BoardPlay.near(at, other, 22.0, unit -> unit instanceof BoardPawn).size() >= 3)) {
			for (BoardSlot slot : free) {
				slot.duty = Duty.HEART;
			}
			return;
		}

		// a post struck by more than hold it: the nearest who can be spared go to it
		for (int road = 0; road < BoardGround.ROADS.size(); road++) {
			BoardPost post = BoardPlay.outermost(side, road);
			if (post == null) {
				continue;
			}
			int theirs = BoardPlay.near(post.position(), other, 16.0, BoardDirector::piece).size();
			int ours = BoardPlay.near(post.position(), side, 16.0, BoardDirector::piece).size();
			boolean pressed = BoardPlay.sinceStruck(post) < 100L;
			int need = theirs > 0 ? theirs - ours + (pressed ? 1 : 0) : pressed && ours == 0 ? 1 : 0;
			int wanted = road;
			// one sent here before stays while the post is still pressed and it is still wanted: once there it is among
			// those holding it, and still on the way it fills one of the places wanted, so it is neither sent back nor
			// sent for twice; one more than is wanted goes back to its road, and one gone home to mend is not on the way
			if (theirs > 0 || pressed) {
				List<BoardSlot> before = new ArrayList<>();
				for (BoardSlot slot : free) {
					Integer was = sent.get(slot);
					if (was != null && was == wanted && slot.duty == Duty.HOLD && !away(slot)) {
						before.add(slot);
					}
				}
				before.sort(Comparator.comparingDouble(slot -> BoardPlay.body(board, slot).distanceToSqr(post)));
				for (BoardSlot slot : before) {
					boolean there = BoardPlay.body(board, slot).distanceToSqr(post) <= 16.0 * 16.0;
					if (there ? need < 0 : need <= 0) {
						// let go: one already there that leaves makes the side one fewer than too many
						if (there) {
							need++;
						}
						continue;
					}
					slot.duty = Duty.DEFEND;
					slot.dutyRoad = wanted;
					free.remove(slot);
					if (!there) {
						need--;
					}
				}
			}
			free.sort(Comparator.comparingDouble(slot -> BoardPlay.body(board, slot).distanceToSqr(post)));
			for (BoardSlot slot : List.copyOf(free)) {
				if (need <= 0) {
					break;
				}
				if (slot.duty == Duty.HOLD && slot.road != wanted) {
					slot.duty = Duty.DEFEND;
					slot.dutyRoad = wanted;
					free.remove(slot);
					need--;
				}
			}
		}

		// a well the side does not hold, and nobody of the other side near it: the scout takes it
		for (BoardSlot slot : List.copyOf(free)) {
			if (slot.kind == BoardSlot.Kind.SCOUT && slot.duty == Duty.HOLD) {
				int well = slot.road < 2 ? 0 : 1;
				Vec3 there = new Vec3((well == 0 ? -1 : 1) * BoardGround.WELL_X + 0.5, BoardGround.FLOOR + 1.0, 0.5);
				if (BoardPlay.WELLS[well] != side && BoardPlay.near(there, other, 14.0, BoardDirector::piece).isEmpty()) {
					slot.duty = Duty.WELL;
					slot.dutyRoad = well;
					free.remove(slot);
				}
			}
		}

		// where the other side is thin, some go together
		long ran = BoardPlay.now() - BoardPlay.began();
		int down = 0;
		for (BoardSlot slot : BoardPlay.slots(other)) {
			if (BoardPlay.body(board, slot) == null) {
				down++;
			}
		}
		int pushers = ran > ALL_IN ? 5 : ran > GATHER || down >= 2 ? 3 : 0;
		// a hunter of this side deep in the other half is not left to push alone
		int led = -1;
		for (BoardSlot slot : mine) {
			LivingEntity body = slot.hunter == null ? null : BoardPlay.body(board, slot);
			if (body != null) {
				int road = roadOf(body.position());
				if (road >= 0 && BoardRoutes.share(BoardGround.ROADS.get(road), side, body.position()) > 0.5) {
					led = road;
					pushers = Math.max(pushers, 2);
				}
			}
		}
		if (pushers == 0 || free.isEmpty()) {
			return;
		}
		int best = led;
		if (best < 0) {
			double bestScore = -Double.MAX_VALUE;
			for (int road = 0; road < BoardGround.ROADS.size(); road++) {
				double front = BoardPlay.front(side, road);
				Vec3 head = BoardRoutes.along(BoardGround.ROADS.get(road), side, front);
				double score = (BoardPlay.through(other, road) ? 3.0 : BoardPlay.stands(other, road, BoardPost.Kind.OUTER) ? 0.0 : 1.5) + front * 2.0
					- BoardPlay.near(head, other, 18.0, BoardDirector::piece).size() * 0.7;
				if (score > bestScore) {
					bestScore = score;
					best = road;
				}
			}
		}
		int road = best;
		Vec3 head = BoardRoutes.along(BoardGround.ROADS.get(road), side, BoardPlay.front(side, road));
		free.sort(Comparator.comparingDouble(slot -> BoardPlay.body(board, slot).position().distanceToSqr(head)));
		for (int i = 0; i < Math.min(pushers, free.size()); i++) {
			free.get(i).duty = Duty.PUSH;
			free.get(i).dutyRoad = road;
		}
	}

	/** A hunter has taken a road one of the board's pieces was keeping, while another road has nobody: the piece moves over. */
	private static void giveWay(final ServerLevel board, final List<BoardSlot> mine) {
		int[] kept = new int[BoardGround.ROADS.size()];
		List<Integer> taken = new ArrayList<>();
		for (BoardSlot slot : mine) {
			if (slot.hunter == null) {
				kept[slot.road]++;
				continue;
			}
			LivingEntity body = BoardPlay.body(board, slot);
			int road = body == null ? -1 : roadOf(body.position());
			if (road >= 0) {
				kept[road]++;
				taken.add(road);
			}
		}
		for (int road : taken) {
			if (kept[road] < 2) {
				continue;
			}
			for (int empty = 0; empty < kept.length; empty++) {
				if (kept[empty] != 0) {
					continue;
				}
				for (BoardSlot slot : mine) {
					if (slot.hunter == null && slot.road == road) {
						slot.road = empty;
						slot.dutyRoad = empty;
						return;
					}
				}
			}
		}
	}

	/** The road a place is on, or -1 for somewhere that is on none (a court, a crossing far from any bend). */
	static int roadOf(final Vec3 at) {
		int best = -1;
		double bestOff = 6.0;
		for (int road = 0; road < BoardGround.ROADS.size(); road++) {
			double off = BoardRoutes.off(BoardGround.ROADS.get(road), at);
			if (off < bestOff) {
				bestOff = off;
				best = road;
			}
		}
		return best;
	}
}
