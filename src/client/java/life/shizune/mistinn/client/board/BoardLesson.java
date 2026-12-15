package life.shizune.mistinn.client.board;

import java.util.HashSet;
import java.util.Set;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardGround;
import life.shizune.mistinn.board.BoardOrders;
import life.shizune.mistinn.board.BoardPawn;
import life.shizune.mistinn.board.BoardPost;
import life.shizune.mistinn.board.BoardSlot;
import life.shizune.mistinn.board.BoardTable;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * The board is played nothing like the rest of the game, so a hunter's first game walks them through it one thing
 * at a time, each step waiting until they have done it themselves. In every game after that there are only short
 * words now and then, when what is on the board calls for them.
 */
public final class BoardLesson {
	/** The steps of the first game, in order; the last is only read. */
	public enum Step {
		VIEW, WALK, ROAD, STRIKE, SKILL, POST, HOME, BOX, MAP, END
	}

	/** The longest a step waits to be done before the lesson goes on without it, and how long a step that is only read stays. */
	private static final int PATIENCE = 1500;
	private static final int READ = 200;
	private static final int HINT_SHOWN = 150;
	private static final int HINT_APART = 400;
	private static final int WIDE = 216;

	private static boolean teaching;
	private static int step;
	private static int stepTicks;
	private static boolean centred;
	private static boolean boxOpened;
	private static @Nullable String hint;
	private static long hintAt;
	private static final Set<String> HINTED = new HashSet<>();
	private static int idleSkill;

	private BoardLesson() {
	}

	/** A game begins: the whole lesson for someone who has never got up from one, only hints for anyone else. */
	static void begin(final Minecraft mc) {
		teaching = mc.player != null && mc.player.getAttachedOrElse(BoardOrders.GAMES, 0) == 0;
		step = 0;
		stepTicks = 0;
		centred = false;
		boxOpened = false;
		hint = null;
		hintAt = 0L;
		idleSkill = 0;
		HINTED.clear();
	}

	static boolean teaching() {
		return teaching;
	}

	public static @Nullable Step step() {
		return teaching ? Step.values()[step] : null;
	}

	/** The view was brought back over the hunter by hand. */
	static void centred() {
		centred = true;
	}

	static void boxOpened() {
		boxOpened = true;
	}

	private static boolean atHome(final Minecraft mc) {
		BlockPos heart = BoardGround.heart(BoardHud.side(mc));
		return mc.player.distanceToSqr(heart.getX() + 0.5, mc.player.getY(), heart.getZ() + 0.5) <= BoardGround.COURT * BoardGround.COURT;
	}

	private static boolean foePawnNear(final Minecraft mc, final double within) {
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (entity instanceof BoardPawn pawn && pawn.isAlive() && pawn.side() != BoardHud.side(mc) && pawn.distanceToSqr(mc.player) <= within * within) {
				return true;
			}
		}
		return false;
	}

	private static boolean done(final Minecraft mc, final BoardTable.Score score) {
		return switch (Step.values()[step]) {
			case VIEW -> BoardView.pushed >= 10.0 && centred;
			case WALK -> BoardHand.walked >= 5.0;
			case ROAD -> foePawnNear(mc, 16.0) || BoardHand.strikes > 0;
			case STRIKE -> BoardHand.strikes >= 3;
			case SKILL -> BoardHand.skills >= 1;
			case HOME -> BoardHand.homes >= 1 && atHome(mc);
			case BOX -> boxOpened || bought(score) > 0;
			case POST, MAP, END -> stepTicks >= READ;
		};
	}

	private static int bought(final BoardTable.Score score) {
		int bought = 0;
		for (BoardSlot.Buy buy : BoardSlot.Buy.values()) {
			bought += score.get(BoardTable.Score.BOUGHT + buy.ordinal());
		}
		return bought;
	}

	static void tick(final Minecraft mc) {
		// a game played alone and paused waits for the hunter, and so does the lesson
		if (mc.player == null || mc.level == null || mc.isPaused()) {
			return;
		}
		BoardTable.Score score = BoardHud.score(mc);
		if (teaching) {
			stepTicks++;
			if (done(mc, score) || stepTicks >= PATIENCE) {
				step++;
				stepTicks = 0;
				if (step == Step.ROAD.ordinal()) {
					// the hunter can look about and walk: the pawns may come now
					ClientPlayNetworking.send(new BoardOrders.OrderPayload(BoardOrders.OrderPayload.TAUGHT, -1, 0.0, 0.0));
				}
				if (step >= Step.values().length) {
					teaching = false;
					ClientPlayNetworking.send(new BoardOrders.OrderPayload(BoardOrders.OrderPayload.LEARNT, -1, 0.0, 0.0));
				}
			}
			return;
		}
		if (mc.level.getGameTime() % 20L != 0L) {
			return;
		}
		long ran = mc.level.getGameTime() - score.began();
		float whole = BoardHud.whole(mc);
		boolean home = atHome(mc);
		int cheapest = Integer.MAX_VALUE;
		for (BoardSlot.Buy buy : BoardSlot.Buy.values()) {
			int have = score.get(BoardTable.Score.BOUGHT + buy.ordinal());
			if (have < BoardSlot.Buy.TIERS) {
				cheapest = Math.min(cheapest, BoardSlot.Buy.cost(have));
			}
		}
		idleSkill = BoardHand.skills == 0 && BoardHud.rests(mc, 0) == 0 ? idleSkill + 1 : 0;
		// the first that holds and has not been given yet: one already given steps aside for those after it
		if (score.get(BoardTable.Score.PRESSED) > 0 && fresh("pressed")) {
			hint(mc, "pressed");
		} else if (whole < 0.35F && !home && fresh("low")) {
			hint(mc, "low");
		} else if (fresh("post") && underPostAlone(mc)) {
			hint(mc, "post");
		} else if (!home && score.get(BoardTable.Score.SALT) >= cheapest + 120 && fresh("rich")) {
			hint(mc, "rich");
		} else if (home && score.get(BoardTable.Score.SALT) >= cheapest && fresh("box")) {
			hint(mc, "box");
		} else if (idleSkill > 45 && fresh("skill")) {
			hint(mc, "skill");
		} else if (ran > 2400L && BoardView.pushed < 4.0 && fresh("view")) {
			hint(mc, "view");
		} else if (ran > 3600L && fresh("well")) {
			hint(mc, "well");
		} else if (ran > 6000L && fresh("table")) {
			hint(mc, "table");
		}
	}

	private static boolean fresh(final String which) {
		return !HINTED.contains(which);
	}

	/** Stood within reach of a post of the other side with none of one's own pawns under it. */
	private static boolean underPostAlone(final Minecraft mc) {
		Board.Side mine = BoardHud.side(mc);
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (entity instanceof BoardPost post && post.isAlive() && post.side() != mine && post.distanceToSqr(mc.player) <= BoardPost.REACH * BoardPost.REACH) {
				for (Entity other : mc.level.entitiesForRendering()) {
					if (other instanceof BoardPawn pawn && pawn.isAlive() && pawn.side() == mine && pawn.distanceToSqr(post) <= BoardPost.REACH * BoardPost.REACH) {
						return false;
					}
				}
				return true;
			}
		}
		return false;
	}

	private static void hint(final Minecraft mc, final String which) {
		long now = mc.level.getGameTime();
		if (now - hintAt < HINT_APART || !HINTED.add(which)) {
			return;
		}
		hint = which;
		hintAt = now;
	}

	static void draw(final GuiGraphicsExtractor g, final Minecraft mc, final Font font, final int width, final int height) {
		if (teaching) {
			String key = "board.mistinn.lesson." + Step.values()[step].name().toLowerCase(java.util.Locale.ROOT);
			box(g, font, 8, 26, Component.translatable("board.mistinn.lesson", step + 1, Step.values().length), Component.translatable(key), Component.translatable(key + ".body"),
				Step.values()[step] == Step.POST || step >= Step.MAP.ordinal() ? null : Component.translatable(key + ".do"));
			return;
		}
		if (hint != null && mc.level != null && mc.level.getGameTime() - hintAt < HINT_SHOWN) {
			box(g, font, 8, 26, null, null, Component.translatable("board.mistinn.hint." + hint), null);
		}
	}

	private static void box(final GuiGraphicsExtractor g, final Font font, final int x, final int y, final @Nullable Component over, final @Nullable Component title,
		final Component body, final @Nullable Component todo) {
		java.util.List<FormattedCharSequence> lines = font.split(body, WIDE - 14);
		java.util.List<FormattedCharSequence> doing = todo == null ? java.util.List.of() : font.split(todo, WIDE - 22);
		int tall = (title == null ? 6 : 28) + lines.size() * 10 + (doing.isEmpty() ? 0 : 6 + doing.size() * 10) + 4;
		g.fill(x - 1, y - 1, x + WIDE + 1, y + tall + 1, BoardHud.EDGE);
		g.fill(x, y, x + WIDE, y + tall, 0xE8090B10);
		g.fill(x, y, x + 2, y + tall, 0xFFE9D9A0);
		int line = y + 6;
		if (title != null) {
			g.text(font, over, x + 8, line, BoardHud.DIM);
			g.text(font, title, x + 8, line + 11, 0xFFE9D9A0);
			line += 24;
		}
		for (FormattedCharSequence each : lines) {
			g.text(font, each, x + 8, line, BoardHud.TEXT);
			line += 10;
		}
		if (!doing.isEmpty()) {
			line += 4;
			g.fill(x + 8, line - 2, x + WIDE - 6, line - 1, BoardHud.EDGE);
			line += 2;
			g.text(font, "▸", x + 8, line, 0xFF5CC46A);
			for (FormattedCharSequence each : doing) {
				g.text(font, each, x + 16, line, 0xFF5CC46A);
				line += 10;
			}
		}
	}
}
