package life.shizune.mistinn.client.board;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardGround;
import life.shizune.mistinn.board.BoardOrders;
import life.shizune.mistinn.board.BoardPawn;
import life.shizune.mistinn.board.BoardPost;
import life.shizune.mistinn.board.BoardRoutes;
import life.shizune.mistinn.board.BoardService;
import life.shizune.mistinn.board.BoardSkill;
import life.shizune.mistinn.board.BoardSlot;
import life.shizune.mistinn.board.BoardTable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Everything drawn over the board for a hunter playing it from above, none of it the game's usual: how whole each
 * thing on the board is, over its head; the score along the top; the hunter's own place, its three skills and its
 * salt along the bottom; the whole field small in the corner; what has just happened down the left.
 */
public final class BoardHud {
	static final int TEXT = 0xFFEDE6D8;
	static final int DIM = 0xFFA39C8E;
	static final int PANEL = 0xD0090B10;
	static final int EDGE = 0xFF2A2E36;
	private static final int SALT = 0xFFE9D9A0;
	private static final int WHOLE = 0xFF5CC46A;
	private static final int FOE = 0xFFD9534A;
	private static final String[] KEYS = {"Q", "W", "E"};
	private static final int PANEL_W = 244;
	private static final int PANEL_H = 48;
	private static final int FEED_LINES = 8;
	private static final float MAP_SCALE = 0.42F;
	private static final int MAP_W = Math.round(BoardGround.HALF_X * 2 * MAP_SCALE);
	private static final int MAP_H = Math.round(BoardGround.HALF_Z * 2 * MAP_SCALE);

	private record Said(Component what, long when) {
	}

	private static final Deque<Said> FEED = new ArrayDeque<>();
	/** Whether the table of every place is held open. */
	static boolean table;

	private BoardHud() {
	}

	/** Something the board said: kept down the left for a while. */
	static void say(final Component what) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			return;
		}
		FEED.addLast(new Said(what, mc.level.getGameTime()));
		while (FEED.size() > 6) {
			FEED.removeFirst();
		}
	}

	static void reset() {
		FEED.clear();
		table = false;
	}

	static BoardTable.Score score(final Minecraft mc) {
		BoardTable.Score score = mc.player == null ? null : mc.player.getAttached(BoardTable.SCORE);
		return score == null ? new BoardTable.Score(java.util.List.of(), 0L) : score;
	}

	static BoardOrders.Field field(final Minecraft mc) {
		return mc.player == null ? BoardOrders.Field.NONE : mc.player.getAttachedOrElse(BoardOrders.FIELD, BoardOrders.Field.NONE);
	}

	/** How many ticks have gone by since the score was told. */
	private static int since(final Minecraft mc, final BoardTable.Score score) {
		return mc.level == null ? 0 : (int) Math.max(0L, mc.level.getGameTime() - score.began() - score.get(BoardTable.Score.TOLD));
	}

	/**
	 * How many ticks the hunter's place is still pressed for, counted down here: the score is told only once a
	 * second, and a hunter back on their feet is not kept waiting for the next telling.
	 */
	static int pressed(final Minecraft mc) {
		BoardTable.Score score = score(mc);
		return Math.max(0, score.get(BoardTable.Score.PRESSED) - since(mc, score));
	}

	/** How many ticks until one of the three skills may be done again. */
	static int rests(final Minecraft mc, final int which) {
		BoardTable.Score score = score(mc);
		return Math.max(0, score.get(BoardTable.Score.READY + which) - since(mc, score));
	}

	/** How whole the hunter's own place is, from nothing to one. */
	static float whole(final Minecraft mc) {
		BoardTable.Score score = score(mc);
		return Mth.clamp(score.get(BoardTable.Score.WHOLE) / (float) Math.max(1, score.get(BoardTable.Score.WHOLE_MOST)), 0.0F, 1.0F);
	}

	/** How whole something on the board is: a hunter's by their place, as the board tells it; anything else's its own. */
	private static float whole(final Minecraft mc, final LivingEntity living, final BoardOrders.Field field) {
		if (living == mc.player) {
			return whole(mc);
		}
		if (living instanceof net.minecraft.world.entity.player.Player) {
			for (int place = 0; place < Board.PIECES * 2; place++) {
				int at = BoardOrders.Field.PLACES + place * BoardOrders.Field.PLACE;
				if (field.numbers().size() > at + 9 && field.get(at + 6) == living.getId()) {
					return Mth.clamp(field.get(at + 9) / 100.0F, 0.0F, 1.0F);
				}
			}
		}
		return Mth.clamp(living.getHealth() / Math.max(1.0F, living.getMaxHealth()), 0.0F, 1.0F);
	}

	static Board.Side side(final Minecraft mc) {
		return Board.Side.byIndex(mc.player == null ? 0 : mc.player.getAttachedOrElse(BoardService.VIEW, BoardService.View.NONE).side());
	}

	// ── Where things are on the screen ───────────────────────────

	static int panelX(final int width) {
		return (width - PANEL_W) / 2;
	}

	static int panelY(final int height) {
		return height - PANEL_H - 4;
	}

	/** Which of the three skills a pointer is over, 3 for the way home, or -1. */
	static int skillAt(final double x, final double y, final int width, final int height) {
		int top = panelY(height) + 22;
		for (int i = 0; i < 4; i++) {
			int left = panelX(width) + 48 + i * 26;
			if (x >= left && x < left + 22 && y >= top && y < top + 22) {
				return i;
			}
		}
		return -1;
	}

	static int mapX(final int width) {
		return width - MAP_W - 6;
	}

	static int mapY(final int height) {
		return height - MAP_H - 6;
	}

	static boolean overMap(final double x, final double y, final int width, final int height) {
		return x >= mapX(width) && x < mapX(width) + MAP_W && y >= mapY(height) && y < mapY(height) + MAP_H;
	}

	/** Whether a pointer is over something drawn here and not over the board itself. */
	static boolean over(final double x, final double y, final int width, final int height) {
		return overMap(x, y, width, height)
			|| x >= panelX(width) && x < panelX(width) + PANEL_W && y >= panelY(height);
	}

	/** One's own heart is at the bottom of the small field, as it is on the screen. */
	private static boolean turned(final Minecraft mc) {
		return side(mc) == Board.Side.BELL;
	}

	private static int onMapX(final Minecraft mc, final double worldX, final int width) {
		double across = (turned(mc) ? -worldX : worldX) + BoardGround.HALF_X;
		return mapX(width) + (int) Math.round(across * MAP_SCALE);
	}

	private static int onMapY(final Minecraft mc, final double worldZ, final int height) {
		double down = (turned(mc) ? -worldZ : worldZ) + BoardGround.HALF_Z;
		return mapY(height) + (int) Math.round(down * MAP_SCALE);
	}

	/** The place on the board a point of the small field stands for. */
	static Vec3 fromMap(final Minecraft mc, final double x, final double y, final int width, final int height) {
		double worldX = (x - mapX(width)) / MAP_SCALE - BoardGround.HALF_X;
		double worldZ = (y - mapY(height)) / MAP_SCALE - BoardGround.HALF_Z;
		return turned(mc) ? new Vec3(-worldX, BoardGround.FLOOR + 1.0, -worldZ) : new Vec3(worldX, BoardGround.FLOOR + 1.0, worldZ);
	}

	// ── Drawing ──────────────────────────────────────────────────

	static void draw(final GuiGraphicsExtractor g, final Minecraft mc, final int mouseX, final int mouseY, final float partial) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		Font font = mc.font;
		int width = g.guiWidth();
		int height = g.guiHeight();
		BoardTable.Score score = score(mc);
		BoardOrders.Field field = field(mc);
		BoardService.View view = mc.player.getAttachedOrElse(BoardService.VIEW, BoardService.View.NONE);
		LivingEntity hovered = over(mouseX, mouseY, width, height) ? null : BoardHand.under(mc, mouseX, mouseY, width, height, partial);
		overHeads(g, mc, font, width, height, partial, hovered);
		top(g, mc, font, width, score);
		feed(g, mc, font, height);
		map(g, mc, width, height, field, partial);
		panel(g, mc, font, width, height, score, mouseX, mouseY);
		if (hovered != null) {
			Component name = hovered.getDisplayName();
			int w = font.width(name) + 8;
			g.fill(mouseX + 10, mouseY - 4, mouseX + 10 + w, mouseY + 9, PANEL);
			g.text(font, name, mouseX + 14, mouseY - 1, BoardHand.foe(mc, hovered) ? FOE : WHOLE);
		}
		int pressed = score.get(BoardTable.Score.PRESSED) - since(mc, score);
		if (view.stage() == BoardService.DONE) {
			boolean won = field.get(BoardOrders.Field.WON) == side(mc).ordinal() + 1;
			banner(g, font, width, height, Component.translatable(won ? "board.mistinn.won" : "board.mistinn.lost"), won ? SALT : DIM);
		} else if (pressed > 0) {
			g.fill(0, 0, width, height, 0x50000000);
			banner(g, font, width, height, Component.translatable("hud.mistinn.board.pressed", (pressed + 19) / 20), TEXT);
		} else if (score.get(BoardTable.Score.HOMING) > 0) {
			int left = Math.max(0, score.get(BoardTable.Score.HOMING) - since(mc, score));
			Component line = Component.translatable("board.mistinn.homing", String.format(Locale.ROOT, "%.1f", left / 20.0F));
			g.centeredText(font, line, width / 2, panelY(height) - 14, TEXT);
		}
		if (table) {
			places(g, mc, font, width, height, field);
		} else if (mouseX >= 0) {
			BoardLesson.draw(g, mc, font, width, height);
		}
	}

	private static void banner(final GuiGraphicsExtractor g, final Font font, final int width, final int height, final Component what, final int colour) {
		int y = height / 3;
		g.fill(0, y - 10, width, y + 28, 0x90080A0E);
		g.pose().pushMatrix();
		g.pose().translate(width / 2.0F, y);
		g.pose().scale(2.0F, 2.0F);
		g.centeredText(font, what, 0, 0, colour);
		g.pose().popMatrix();
	}

	/** How whole everything in sight is, over its head; a ring on the ground for how far a post of the other side reaches. */
	private static void overHeads(final GuiGraphicsExtractor g, final Minecraft mc, final Font font, final int width, final int height, final float partial,
		final @Nullable LivingEntity hovered) {
		Board.Side mine = side(mc);
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
				continue;
			}
			Board.Side theirs = BoardHand.sideOf(mc, entity);
			if (theirs == null) {
				continue;
			}
			Vec3 at = entity.getPosition(partial);
			if (entity instanceof BoardPost post && theirs != mine && post.kind() != BoardPost.Kind.HEART) {
				for (int i = 0; i < 48; i++) {
					double turn = Math.PI * 2.0 * i / 48.0;
					float[] dot = BoardView.screen(new Vec3(at.x + Math.cos(turn) * BoardPost.REACH, BoardGround.FLOOR + 1.05, at.z + Math.sin(turn) * BoardPost.REACH), width, height, partial);
					if (dot != null) {
						g.fill((int) dot[0], (int) dot[1], (int) dot[0] + 2, (int) dot[1] + 1, 0xB0D9534A);
					}
				}
			}
			float[] head = BoardView.screen(at.add(0.0, entity.getBbHeight() + 0.45, 0.0), width, height, partial);
			if (head == null || head[0] < -40 || head[0] > width + 40 || head[1] < -20 || head[1] > height + 20) {
				continue;
			}
			boolean pawn = entity instanceof BoardPawn;
			int half = pawn ? 7 : entity instanceof BoardPost ? 20 : 14;
			int tall = pawn ? 2 : 4;
			int x = (int) head[0] - half;
			int y = (int) head[1] - tall;
			float share = whole(mc, living, field(mc));
			g.fill(x - 1, y - 1, x + half * 2 + 1, y + tall + 1, entity == hovered || entity.getId() == BoardHand.target() ? 0xFFFFFFFF : 0xFF000000);
			g.fill(x, y, x + half * 2, y + tall, 0xFF1A1C20);
			g.fill(x, y, x + Math.round(half * 2 * share), y + tall, entity == mc.player ? WHOLE : 0xFF000000 | theirs.colour);
			if (!pawn && !(entity instanceof BoardPost) && entity != mc.player && theirs != mine) {
				g.fill(x, y + tall, x + half * 2, y + tall + 1, FOE);
			}
		}
		if (BoardHand.marked != null && mc.level.getGameTime() - BoardHand.markedAt < 12) {
			float[] dot = BoardView.screen(BoardHand.marked, width, height, partial);
			if (dot != null) {
				int grow = (int) (mc.level.getGameTime() - BoardHand.markedAt) / 2;
				g.outline((int) dot[0] - 3 - grow, (int) dot[1] - 2 - grow / 2, 6 + grow * 2, 4 + grow, BoardHand.markedFoe ? FOE : WHOLE);
			}
		}
	}

	private static void top(final GuiGraphicsExtractor g, final Minecraft mc, final Font font, final int width, final BoardTable.Score score) {
		long seconds = Math.max(0L, (mc.level.getGameTime() - score.began()) / 20L);
		Component line = Component.translatable("hud.mistinn.board.score", String.format(Locale.ROOT, "%d:%02d", seconds / 60L, seconds % 60L),
			Component.literal(String.valueOf(score.get(BoardTable.Score.POSTS))).withColor(Board.Side.LAMP.colour),
			Component.literal(String.valueOf(score.get(BoardTable.Score.POSTS + 1))).withColor(Board.Side.BELL.colour),
			Component.literal(String.valueOf(score.get(BoardTable.Score.SIDE_FELLED))).withColor(Board.Side.LAMP.colour),
			Component.literal(String.valueOf(score.get(BoardTable.Score.SIDE_FELLED + 1))).withColor(Board.Side.BELL.colour));
		int w = font.width(line) + 20;
		int x = (width - w) / 2;
		g.fill(x, 0, x + w, 15, PANEL);
		g.fill(x, 15, x + w, 16, 0xFF000000 | side(mc).colour);
		g.centeredText(font, line, width / 2, 4, TEXT);
	}

	private static void feed(final GuiGraphicsExtractor g, final Minecraft mc, final Font font, final int height) {
		long now = mc.level.getGameTime();
		FEED.removeIf(said -> now - said.when() > 160L);
		// counted in lines, not in things said: one long enough to wrap takes two or three, and the newest is kept
		java.util.List<FormattedCharSequence> lines = new java.util.ArrayList<>();
		for (Said said : FEED) {
			lines.addAll(font.split(said.what(), 190));
		}
		while (lines.size() > FEED_LINES) {
			lines.removeFirst();
		}
		int y = (panelX(g.guiWidth()) < 204 ? panelY(height) - 6 : height - 4) - lines.size() * 11;
		for (FormattedCharSequence line : lines) {
			g.fill(4, y - 1, 8 + font.width(line) + 4, y + 9, 0x80080A0E);
			g.text(font, line, 8, y, TEXT);
			y += 11;
		}
	}

	private static void map(final GuiGraphicsExtractor g, final Minecraft mc, final int width, final int height, final BoardOrders.Field field, final float partial) {
		int x = mapX(width);
		int y = mapY(height);
		g.fill(x - 2, y - 2, x + MAP_W + 2, y + MAP_H + 2, EDGE);
		g.fill(x, y, x + MAP_W, y + MAP_H, 0xF010141A);
		for (BoardGround.Road road : BoardGround.ROADS) {
			for (int step = 0; step <= 120; step++) {
				Vec3 at = BoardRoutes.along(road, Board.Side.LAMP, step / 120.0);
				int px = onMapX(mc, at.x, width);
				int py = onMapY(mc, at.z, height);
				g.fill(px, py, px + 2, py + 2, 0xFF3B4048);
			}
		}
		for (int well = -1; well <= 1; well += 2) {
			int px = onMapX(mc, well * BoardGround.WELL_X, width);
			int py = onMapY(mc, 0.0, height);
			int held = score(mc).get(BoardTable.Score.WELLS + (well < 0 ? 0 : 1));
			g.fill(px - 2, py - 2, px + 3, py + 3, held == 0 ? 0xFFDAD6CC : 0xFF000000 | Board.Side.byIndex(held - 1).colour);
			g.outline(px - 3, py - 3, 7, 7, 0xFF000000);
		}
		int posts = field.posts();
		int count = field.get(posts);
		for (int i = posts + 1; i < field.numbers().size(); i++) {
			int packed = field.get(i);
			int px = onMapX(mc, BoardOrders.Field.x(packed), width);
			int py = onMapY(mc, BoardOrders.Field.z(packed), height);
			int colour = 0xFF000000 | Board.Side.byIndex(BoardOrders.Field.side(packed)).colour;
			if (i > posts + count) {
				g.fill(px, py, px + 1, py + 1, colour);
			} else {
				int half = BoardOrders.Field.kind(packed) == BoardPost.Kind.HEART.ordinal() ? 3 : 2;
				g.fill(px - half, py - half, px + half + 1, py + half + 1, 0xFF000000);
				g.fill(px - half + 1, py - half + 1, px + half, py + half, colour);
			}
		}
		for (int place = 0; place < Board.PIECES * 2 && field.numbers().size() > BoardOrders.Field.PLACES; place++) {
			int at = BoardOrders.Field.PLACES + place * BoardOrders.Field.PLACE;
			if (field.get(at + 9) < 0) {
				continue;
			}
			boolean self = field.get(at + 6) == mc.player.getId();
			int px = onMapX(mc, self ? mc.player.getX() : field.get(at + 7), width);
			int py = onMapY(mc, self ? mc.player.getZ() : field.get(at + 8), height);
			// a place is a cross, never a square, so it is not taken for a post: the hunter's own edged in white
			int edge = self ? 0xFFFFFFFF : 0xFF000000;
			int colour = 0xFF000000 | Board.Side.byIndex(field.get(at)).colour;
			g.fill(px - 3, py - 1, px + 4, py + 2, edge);
			g.fill(px - 1, py - 3, px + 2, py + 4, edge);
			g.fill(px - 2, py, px + 3, py + 1, colour);
			g.fill(px, py - 2, px + 1, py + 3, colour);
		}
		// the ground the screen sees, corner to corner: wider at the far edge than at the near, so all four are drawn
		Vec3[] seen = {BoardView.ground(0, 0, width, height, partial), BoardView.ground(width, 0, width, height, partial),
			BoardView.ground(width, height, width, height, partial), BoardView.ground(0, height, width, height, partial)};
		for (int i = 0; i < seen.length; i++) {
			Vec3 from = seen[i];
			Vec3 to = seen[(i + 1) % seen.length];
			if (from == null || to == null) {
				continue;
			}
			int ax = onMapX(mc, from.x, width);
			int ay = onMapY(mc, from.z, height);
			int bx = onMapX(mc, to.x, width);
			int by = onMapY(mc, to.z, height);
			int steps = Mth.clamp(Math.max(Math.abs(bx - ax), Math.abs(by - ay)), 1, 400);
			for (int step = 0; step <= steps; step++) {
				int px = ax + Math.round((bx - ax) * step / (float) steps);
				int py = ay + Math.round((by - ay) * step / (float) steps);
				if (px >= x && px < x + MAP_W && py >= y && py < y + MAP_H) {
					g.fill(px, py, px + 1, py + 1, 0xC0FFFFFF);
				}
			}
		}
	}

	private static void panel(final GuiGraphicsExtractor g, final Minecraft mc, final Font font, final int width, final int height, final BoardTable.Score score,
		final int mouseX, final int mouseY) {
		int x = panelX(width);
		int y = panelY(height);
		Board.Side mine = side(mc);
		BoardSlot.Kind kind = BoardSlot.Kind.byIndex(score.get(BoardTable.Score.KIND));
		int grown = Math.max(1, score.get(BoardTable.Score.GROWN));
		g.fill(x - 1, y - 1, x + PANEL_W + 1, y + PANEL_H + 1, EDGE);
		g.fill(x, y, x + PANEL_W, y + PANEL_H, PANEL);
		// the place itself: its kind, large, on its side's colour, and how far it has grown
		g.fill(x + 4, y + 4, x + 44, y + 44, 0xFF000000 | mine.colour);
		g.fill(x + 6, y + 6, x + 42, y + 42, 0xFF14171D);
		g.pose().pushMatrix();
		Component named = Component.translatable("board.mistinn.kind." + kind.id);
		float large = Math.min(2.0F, 32.0F / Math.max(1, font.width(named)));
		g.pose().translate(x + 24.0F, y + 20.0F - 4.0F * large);
		g.pose().scale(large, large);
		g.centeredText(font, named, 0, 0, 0xFF000000 | mine.colour);
		g.pose().popMatrix();
		g.centeredText(font, Component.translatable("message.mistinn.board.grown", grown), x + 24, y + 32, TEXT);
		// how whole, and how near the next growing
		int barX = x + 48;
		int barW = PANEL_W - 54;
		float whole = whole(mc);
		g.fill(barX, y + 4, barX + barW, y + 14, 0xFF1A1C20);
		g.fill(barX, y + 4, barX + Math.round(barW * Mth.clamp(whole, 0.0F, 1.0F)), y + 14, whole < 0.3F ? FOE : WHOLE);
		g.centeredText(font, Math.round(score.get(BoardTable.Score.WHOLE) / 10.0F) + " / " + Math.round(score.get(BoardTable.Score.WHOLE_MOST) / 10.0F), barX + barW / 2, y + 5, 0xFFFFFFFF);
		float learnt = grown >= BoardSlot.TOP ? 1.0F : score.get(BoardTable.Score.LEARNT) / (float) Math.max(1, score.get(BoardTable.Score.TO_GROW));
		g.fill(barX, y + 16, barX + barW, y + 19, 0xFF1A1C20);
		g.fill(barX, y + 16, barX + Math.round(barW * Mth.clamp(learnt, 0.0F, 1.0F)), y + 19, 0xFF8C7BD8);
		int tipped = skillAt(mouseX, mouseY, width, height);
		for (int i = 0; i < 4; i++) {
			int left = barX + i * 26;
			int top = y + 22;
			boolean home = i == 3;
			BoardSkill.Skill skill = home ? null : BoardSkill.of(kind, i);
			boolean locked = skill != null && grown < skill.from();
			int rest = home ? 0 : rests(mc, i);
			g.fill(left, top, left + 22, top + 22, i == tipped ? 0xFFFFFFFF : EDGE);
			g.fill(left + 1, top + 1, left + 21, top + 21, locked ? 0xFF15171B : rest > 0 ? 0xFF22262E : 0xFF000000 | mix(mine.colour, 0x14171D, home ? 0.75F : 0.45F));
			if (rest > 0 && skill != null) {
				int cover = Math.round(20.0F * Mth.clamp(rest / (float) skill.rest(), 0.0F, 1.0F));
				g.fill(left + 1, top + 1, left + 21, top + 1 + cover, 0xC0000000);
				g.centeredText(font, String.valueOf((rest + 19) / 20), left + 11, top + 7, TEXT);
			} else {
				g.centeredText(font, home ? "B" : KEYS[i], left + 11, top + 7, locked ? 0xFF5A5650 : TEXT);
			}
			if (locked) {
				g.text(font, String.valueOf(skill.from()), left + 15, top + 13, 0xFF7A766E, false);
			}
		}
		Component salt = Component.translatable("board.mistinn.salt", score.get(BoardTable.Score.SALT));
		g.text(font, salt, x + PANEL_W - 6 - font.width(salt), y + 24, SALT);
		Component tally = Component.literal(score.get(BoardTable.Score.FELLED) + "/" + score.get(BoardTable.Score.FALLEN) + "/" + score.get(BoardTable.Score.HELPED));
		// right of the bought tiers, however large the numbers grow: drawn smaller rather than over them
		int right = x + PANEL_W - 6;
		int room = right - (barX + 108 + (BoardSlot.Buy.values().length - 1) * 9 + 7) - 3;
		float small = Math.min(1.0F, room / (float) Math.max(1, font.width(tally)));
		g.pose().pushMatrix();
		g.pose().translate(right - font.width(tally) * small, y + 35.0F + 8.0F * (1.0F - small));
		g.pose().scale(small, small);
		g.text(font, tally, 0, 0, DIM);
		g.pose().popMatrix();
		for (BoardSlot.Buy buy : BoardSlot.Buy.values()) {
			int have = score.get(BoardTable.Score.BOUGHT + buy.ordinal());
			int left = barX + 108 + buy.ordinal() * 9;
			for (int tier = 0; tier < BoardSlot.Buy.TIERS; tier++) {
				g.fill(left, y + 42 - tier * 4, left + 7, y + 44 - tier * 4, tier < have ? SALT : 0xFF2A2E36);
			}
		}
		if (tipped >= 0) {
			String key = tipped == 3 ? "board.mistinn.skill.home" : "board.mistinn.skill." + kind.id + "." + BoardSkill.of(kind, tipped).id();
			tip(g, font, x, y - 4, Component.translatable(key), Component.translatable(key + ".tip"),
				tipped < 3 ? Component.translatable("board.mistinn.skill.rest", BoardSkill.of(kind, tipped).rest() / 20, BoardSkill.of(kind, tipped).from()) : null);
		}
	}

	static int mix(final int a, final int b, final float towardsB) {
		int red = (int) Mth.lerp(towardsB, a >> 16 & 0xFF, b >> 16 & 0xFF);
		int green = (int) Mth.lerp(towardsB, a >> 8 & 0xFF, b >> 8 & 0xFF);
		int blue = (int) Mth.lerp(towardsB, a & 0xFF, b & 0xFF);
		return red << 16 | green << 8 | blue;
	}

	/** A small box of words sitting on top of a place on the screen. */
	static void tip(final GuiGraphicsExtractor g, final Font font, final int x, final int bottom, final Component title, final Component body, final @Nullable Component foot) {
		java.util.List<FormattedCharSequence> lines = font.split(body, PANEL_W - 12);
		int tall = 16 + lines.size() * 10 + (foot == null ? 0 : 11);
		int y = bottom - tall;
		g.fill(x - 1, y - 1, x + PANEL_W + 1, y + tall + 1, EDGE);
		g.fill(x, y, x + PANEL_W, y + tall, 0xF0090B10);
		g.text(font, title, x + 6, y + 4, SALT);
		int line = y + 15;
		for (FormattedCharSequence each : lines) {
			g.text(font, each, x + 6, line, TEXT);
			line += 10;
		}
		if (foot != null) {
			g.text(font, foot, x + 6, line + 1, DIM);
		}
	}

	/** Every place at the board, both sides: its kind, how far grown, what it has felled, how often it fell, whom it helped, and what it is worth. */
	private static void places(final GuiGraphicsExtractor g, final Minecraft mc, final Font font, final int width, final int height, final BoardOrders.Field field) {
		int w = 276;
		int x = (width - w) / 2;
		int y = Math.max(22, height / 2 - 96);
		g.fill(x - 1, y - 1, x + w + 1, y + 178, EDGE);
		g.fill(x, y, x + w, y + 177, 0xF0090B10);
		g.text(font, Component.translatable("board.mistinn.places"), x + 8, y + 5, DIM);
		int row = y + 18;
		for (Board.Side side : Board.Side.values()) {
			g.fill(x + 4, row, x + w - 4, row + 11, 0x60000000 | side.colour);
			g.text(font, side.title(), x + 8, row + 2, 0xFFFFFFFF);
			row += 13;
			for (int place = 0; place < Board.PIECES * 2; place++) {
				int at = BoardOrders.Field.PLACES + place * BoardOrders.Field.PLACE;
				if (field.numbers().size() <= at + 11 || field.get(at) != side.ordinal()) {
					continue;
				}
				boolean self = field.get(at + 6) == mc.player.getId();
				int colour = field.get(at + 9) < 0 ? 0xFF6A665E : self ? SALT : TEXT;
				g.text(font, Component.translatable("board.mistinn.kind." + BoardSlot.Kind.byIndex(field.get(at + 1)).id), x + 10, row, colour);
				g.text(font, Component.translatable(field.get(at + 10) == 1 ? "board.mistinn.places.hunter" : "board.mistinn.places.board"), x + 62, row, self ? SALT : DIM);
				g.text(font, Component.translatable("message.mistinn.board.grown", field.get(at + 2)), x + 118, row, colour);
				g.text(font, field.get(at + 3) + " / " + field.get(at + 4) + " / " + field.get(at + 5), x + 172, row, colour);
				String worth = String.valueOf(field.get(at + 11));
				g.text(font, worth, x + w - 10 - font.width(worth), row, SALT);
				row += 11;
			}
			row += 4;
		}
	}
}
