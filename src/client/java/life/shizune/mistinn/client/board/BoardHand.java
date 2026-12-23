package life.shizune.mistinn.client.board;

import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.board.BoardOrders;
import life.shizune.mistinn.board.BoardService;
import life.shizune.mistinn.board.BoardSkill;
import life.shizune.mistinn.board.BoardSlot;
import life.shizune.mistinn.board.BoardTable;
import life.shizune.mistinn.board.BoardUnit;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What the hunter has told their place to do, kept on their own client: where to walk, what to strike. The body
 * is walked there from here, turned the way it goes; the blows themselves are the board's to give.
 */
public final class BoardHand {
	private static final double ARRIVED = 0.35;
	private static @Nullable Vec3 goal;
	private static int target = -1;
	private static int sidestep = 1;
	private static int blocked;
	/** How far the place has been walked by the pointer, how many strikes and skills were asked for, and how often it went home: the lesson watches these. */
	static double walked;
	static int strikes;
	static int skills;
	static int homes;
	/** Where the last order landed and when, for the mark drawn there. */
	static @Nullable Vec3 marked;
	static long markedAt;
	static boolean markedFoe;

	/** Where whoever they are after stood a tick ago, and who that was. */
	private static @Nullable Vec3 foeAt;
	private static int foeSeen = -1;

	private BoardHand() {
	}

	static void reset() {
		goal = null;
		target = -1;
		walked = 0.0;
		strikes = 0;
		skills = 0;
		homes = 0;
		marked = null;
	}

	public static int target() {
		return target;
	}

	private static BoardTable.Score score(final Minecraft mc) {
		BoardTable.Score score = mc.player == null ? null : mc.player.getAttached(BoardTable.SCORE);
		return score == null ? new BoardTable.Score(java.util.List.of(), 0L) : score;
	}

	static BoardSlot.Kind kind(final Minecraft mc) {
		return BoardSlot.Kind.byIndex(score(mc).get(BoardTable.Score.KIND));
	}

	/** The side of something on the board, as this client can tell it: a unit's own, or a hunter's from what the board shows of the field. */
	static Board.@Nullable Side sideOf(final Minecraft mc, final @Nullable Entity entity) {
		if (entity == null || mc.player == null) {
			return null;
		}
		if (entity instanceof BoardUnit unit) {
			return unit.side();
		}
		if (entity == mc.player) {
			return Board.Side.byIndex(mc.player.getAttachedOrElse(BoardService.VIEW, BoardService.View.NONE).side());
		}
		BoardOrders.Field field = mc.player.getAttachedOrElse(BoardOrders.FIELD, BoardOrders.Field.NONE);
		for (int place = 0; place < Board.PIECES * 2; place++) {
			int at = BoardOrders.Field.PLACES + place * BoardOrders.Field.PLACE;
			if (field.get(at + 6) == entity.getId() && field.numbers().size() > at + 6) {
				return Board.Side.byIndex(field.get(at));
			}
		}
		return null;
	}

	/** Whether the place is set on something of the other side just now. */
	public static boolean foeTargeted(final Minecraft mc) {
		return target >= 0 && mc.level != null && foe(mc, mc.level.getEntity(target));
	}

	static boolean foe(final Minecraft mc, final @Nullable Entity entity) {
		Board.Side theirs = sideOf(mc, entity);
		return theirs != null && theirs != sideOf(mc, mc.player);
	}

	/** What a pointer on the screen is over: the nearest living thing of either side its line passes through. */
	static @Nullable LivingEntity under(final Minecraft mc, final double pointerX, final double pointerY, final int width, final int height, final float partial) {
		return under(mc, pointerX, pointerY, width, height, partial, false);
	}

	/** The same, looking only at the other side if asked: one's own pawns stood in front are no cover for what is behind them. */
	static @Nullable LivingEntity under(final Minecraft mc, final double pointerX, final double pointerY, final int width, final int height, final float partial,
		final boolean foes) {
		if (mc.level == null || mc.player == null) {
			return null;
		}
		Vec3 eye = BoardView.eye(partial);
		Vec3 end = eye.add(BoardView.ray(pointerX, pointerY, width, height).scale(120.0));
		LivingEntity best = null;
		double nearest = Double.MAX_VALUE;
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || !living.isAlive() || entity == mc.player || sideOf(mc, entity) == null || foes && !foe(mc, entity)) {
				continue;
			}
			AABB box = entity.getBoundingBox().inflate(0.45, 0.2, 0.45);
			Vec3 hit = box.clip(eye, end).orElse(null);
			if (hit != null && hit.distanceToSqr(eye) < nearest) {
				nearest = hit.distanceToSqr(eye);
				best = living;
			}
		}
		return best;
	}

	private static void send(final int what, final int on, final double x, final double z) {
		ClientPlayNetworking.send(new BoardOrders.OrderPayload(what, on, x, z));
	}

	private static void mark(final Vec3 at, final boolean onFoe) {
		Minecraft mc = Minecraft.getInstance();
		marked = at;
		markedAt = mc.level == null ? 0L : mc.level.getGameTime();
		markedFoe = onFoe;
		if (mc.level != null) {
			DustParticleOptions dust = new DustParticleOptions(onFoe ? 0xE05040 : 0x7FD08A, 1.0F);
			for (int i = 0; i < 10; i++) {
				double turn = Math.PI * 2.0 * i / 10.0;
				mc.level.addParticle(dust, at.x + Math.cos(turn) * 0.7, at.y + 0.15, at.z + Math.sin(turn) * 0.7, 0.0, 0.0, 0.0);
			}
		}
	}

	/** Go there. */
	public static void move(final Vec3 to) {
		goal = to;
		target = -1;
		send(BoardOrders.OrderPayload.MOVE, -1, to.x, to.z);
		mark(to, false);
	}

	/** Strike that, walking up to it first. */
	public static void strike(final LivingEntity foe) {
		goal = null;
		target = foe.getId();
		strikes++;
		send(BoardOrders.OrderPayload.STRIKE, foe.getId(), foe.getX(), foe.getZ());
		mark(foe.position(), true);
	}

	/** Stand where you are. */
	public static void stop() {
		goal = null;
		target = -1;
		send(BoardOrders.OrderPayload.STOP, -1, 0.0, 0.0);
	}

	/** Stand still and be taken home. */
	public static void home() {
		goal = null;
		target = -1;
		homes++;
		send(BoardOrders.OrderPayload.HOME, -1, 0.0, 0.0);
	}

	/** Do one of the three skills towards a point; gives whether it was asked for (grown enough, and rested). */
	public static boolean cast(final Minecraft mc, final int which, final Vec3 at) {
		BoardTable.Score score = score(mc);
		BoardSkill.Skill skill = BoardSkill.of(kind(mc), which);
		if (score.get(BoardTable.Score.GROWN) < skill.from() || BoardHud.rests(mc, which) > 0 || BoardHud.pressed(mc) > 0) {
			return false;
		}
		skills++;
		send(BoardOrders.OrderPayload.SKILL + which, -1, at.x, at.z);
		if (skill.shape() == BoardSkill.Shape.LEAP) {
			// the leap is the board's to make; whatever was being walked to is behind it now
			goal = null;
		}
		return true;
	}

	/**
	 * Which way to walk this tick, as a sideways and a forwards push, turning the body as it goes; null away from
	 * the board, where the hunter's own keys walk them.
	 */
	public static float @Nullable [] steer() {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (!BoardView.active() || player == null || mc.level == null) {
			return null;
		}
		float[] still = {0.0F, 0.0F};
		BoardService.View view = player.getAttachedOrElse(BoardService.VIEW, BoardService.View.NONE);
		if (view.stage() != BoardService.PLAY || BoardHud.pressed(mc) > 0) {
			goal = null;
			target = -1;
			return still;
		}
		walked += Math.sqrt(player.getDeltaMovement().horizontalDistanceSqr());
		Vec3 to = goal;
		double stopAt = ARRIVED;
		if (target >= 0) {
			Entity foe = mc.level.getEntity(target);
			if (!(foe instanceof LivingEntity living) || !living.isAlive()) {
				target = -1;
				return still;
			}
			if (foeAt != null && foeSeen == target && foeAt.distanceToSqr(foe.position()) > 64.0) {
				// beaten, and back at their own press: nobody is walked after all the way there
				target = -1;
				foeAt = null;
				return still;
			}
			foeSeen = target;
			foeAt = foe.position();
			to = foe.position();
			stopAt = Math.max(1.2, kind(mc).reach * 0.9 + foe.getBbWidth() * 0.5);
		}
		if (to == null) {
			return still;
		}
		double dx = to.x - player.getX();
		double dz = to.z - player.getZ();
		float wanted = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
		player.setYRot(Mth.approachDegrees(player.getYRot(), wanted, 40.0F));
		player.setXRot(0.0F);
		if (dx * dx + dz * dz <= stopAt * stopAt) {
			if (target < 0) {
				goal = null;
			}
			return still;
		}
		// something in the way: step round it, the same way until it is passed
		if (player.horizontalCollision) {
			if (blocked++ > 30) {
				sidestep = -sidestep;
				blocked = 0;
			}
			return new float[] {sidestep, 0.4F};
		}
		blocked = 0;
		return new float[] {0.0F, Math.abs(Mth.wrapDegrees(wanted - player.getYRot())) < 60.0F ? 1.0F : 0.0F};
	}
}
