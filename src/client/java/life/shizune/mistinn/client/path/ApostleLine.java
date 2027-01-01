package life.shizune.mistinn.client.path;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.client.skytow.SkytowLine;
import life.shizune.mistinn.path.ApostleLinePayload;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.RustApostle;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 3412's lines as those who watch see them. The body is carried along the same way the server takes it, tick for tick,
 * so that it is where it looks to be; the silk leaves the very hand that threw it ({@link ApostleGear.Silk}), which is
 * held out at the bug while the line is taut ({@link ApostleModel}).
 */
public final class ApostleLine {
	/** Ticks a line let go of takes to come home, and one that was cut to be gone. */
	private static final float SLACK = 6.0F;
	private static final float TORN = 9.0F;
	/** Ticks past the end of a line for which where it set them down still stands against what is heard late. */
	private static final int SETTLES = 1;
	/** The tick of 曳空・落 from which both hands are on the blade: the line is fast to the case by then, and holds them by the belt. */
	private static final float BELTED = 20.0F;
	/** The same of 曳空・大迴旋, which hangs from the arm for longer; and the tick that arm is let come down. */
	private static final float WHEEL_BELTED = 25.0F;
	private static final float WHEEL_HANGS = 23.0F;
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

	/** A line, and when it was let go of for another (game time; -1 while it is the one in hand). */
	private record Held(ApostleLinePayload line, long loosed) {
	}

	/**
	 * One line this frame: its far end, how far toward it the bug has come (0 to 1), how slack it is and how long since it
	 * was cut (0 to 1 both; -1 for never), its wing beat, and whether it runs from the belt instead of the hand.
	 */
	public record Silk(Vec3 end, float out, float slack, float torn, int wings, boolean belt) {
		/** The strand drawn when it leaves {@code from}. */
		SkytowLine.Strand strand(final Vec3 from) {
			Vec3 away = this.end.subtract(from);
			if (this.torn >= 0.0F) {
				Vec3 off = away.lengthSqr() < 1.0E-6 ? UP : away.normalize();
				Vec3 bug = this.end.add(off.scale(3.0 * this.torn)).add(0.0, 1.2 * this.torn, 0.0);
				Vec3 near = from.lerp(bug, 0.75 * this.torn);
				double sag = near.distanceTo(bug) * 0.3 * Math.sin(Math.min(1.0F, this.torn * 2.0F) * Math.PI);
				return new SkytowLine.Strand(near, bug, sag, 1.0F - this.torn, this.wings, off);
			}
			Vec3 bug = from.lerp(this.end, this.out * (1.0F - this.slack));
			double sag = from.distanceTo(bug) * (0.16 * Math.sin(this.slack * Math.PI) + 0.04 * this.slack);
			return new SkytowLine.Strand(from, bug, sag, 1.0F - this.slack, this.wings, away);
		}
	}

	private static final Map<Integer, List<Held>> LINES = new HashMap<>();

	private ApostleLine() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(ApostleLinePayload.TYPE, (payload, context) -> heard(payload));
		ClientTickEvents.END_CLIENT_TICK.register(ApostleLine::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> LINES.clear());
	}

	private static void heard(final ApostleLinePayload line) {
		List<Held> held = LINES.computeIfAbsent(line.entity(), id -> new ArrayList<>());
		// the bug that has bitten, the drop at the end of a line and its being cut are the same line still; a second bug is another
		boolean same = line.cut() || line.drop() || line.target() >= 0;
		held.removeIf(old -> same && old.loosed < 0L);
		held.replaceAll(old -> old.loosed < 0L ? new Held(old.line, line.began()) : old);
		held.add(new Held(line, -1L));
	}

	private static void tick(final Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null) {
			LINES.clear();
			return;
		}
		if (LINES.isEmpty() || mc.isPaused()) {
			return;
		}
		long now = level.getGameTime();
		LINES.values().forEach(held -> held.removeIf(line -> now - line.line.began() > 80 || line.loosed >= 0L && now - line.loosed > SLACK));
		LINES.values().removeIf(List::isEmpty);
		LINES.forEach((id, held) -> {
			ApostleLinePayload line = held.getLast().line;
			long tick = now - line.began();
			Vec3 at = tick < line.land() + SETTLES ? line.place(tick) : null;
			if (at != null && level.getEntity(id) instanceof RustApostle apostle && apostle.isAlive()) {
				apostle.getInterpolation().cancel();
				apostle.setPos(at);
			}
		});
	}

	/** Whether there is silk to be drawn from this one, wherever they are themself. */
	static boolean any(final Entity entity) {
		return LINES.containsKey(entity.getId());
	}

	/** Every line of theirs this frame. */
	static List<Silk> of(final RustApostle entity, final float partial) {
		List<Held> held = LINES.get(entity.getId());
		if (held == null) {
			return List.of();
		}
		List<Silk> drawn = new ArrayList<>(held.size());
		double now = entity.level().getGameTime() + (double) partial - 1.0;
		for (Held line : held) {
			Silk silk = silk(entity, line, now, partial);
			if (silk != null) {
				drawn.add(silk);
			}
		}
		return drawn;
	}

	private static @Nullable Silk silk(final RustApostle entity, final Held held, final double now, final float partial) {
		ApostleLinePayload line = held.line;
		float t = (float) (now - line.began());
		int wings = (int) (Math.max(0.0F, t) * 2.0F) & 1;
		if (line.cut()) {
			return t < TORN ? new Silk(line.bug(), 1.0F, 0.0F, Mth.clamp(t / TORN, 0.0F, 1.0F), wings, false) : null;
		}
		Entity bitten = line.target() < 0 ? null : entity.level().getEntity(line.target());
		Vec3 end = bitten == null ? line.bug() : bitten.getPosition(partial).add(0.0, bitten.getBbHeight() * 0.6, 0.0);
		// the drop is off the line; one that carries no one and bit no one is let go of as soon as it has missed
		float ends = held.loosed >= 0L ? held.loosed - line.began() : line.drop() ? line.pull() : line.carries() || bitten != null ? line.lasts() : line.bite();
		float slack = Mth.clamp((t - ends) / SLACK, 0.0F, 1.0F);
		if (t < line.cast() || slack >= 1.0F) {
			return null;
		}
		float out = line.bite() > line.cast() ? Mth.clamp((t - line.cast()) / (line.bite() - line.cast()), 0.0F, 1.0F) : 1.0F;
		return new Silk(end, out, slack, -1.0F, wings, line.drop() || line.up() && t >= (entity.move() == ApostleMove.TOW_WHEEL ? WHEEL_BELTED : BELTED));
	}

	/** How far the free arm is held out at the bug rather than where its take has it (0 to 1). */
	static float reach(final ApostleMove move, final float t, final Silk silk) {
		if (silk.torn >= 0.0F || silk.belt || !move.tows()) {
			return 0.0F;
		}
		life.shizune.mistinn.path.ApostleSilk.Beat beat = life.shizune.mistinn.path.ApostleSilk.beat(move);
		float out = Mth.clamp((t - beat.cast()) / 1.5F, 0.0F, 1.0F);
		// hauling, the hand goes where the haul takes it; with no weight on the line any more, back into the take
		float until = switch (move) {
			// nor can it be held to it through a turn of the whole body
			case TOW_REEL, TOW_RETURN -> beat.pull();
			case TOW_WHEEL -> WHEEL_HANGS;
			default -> beat.land() - 1.5F;
		};
		return out * (1.0F - Mth.clamp((t - until) / 2.0F, 0.0F, 1.0F)) * (1.0F - silk.slack);
	}
}
