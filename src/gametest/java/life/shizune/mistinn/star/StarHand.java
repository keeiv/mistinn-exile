package life.shizune.mistinn.star;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import life.shizune.mistinn.wits.Way;
import life.shizune.mistinn.wits.WayTrial;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Puts the starwake into a state a test wants to look at, and tells what has become of it. */
public final class StarHand {
	private StarHand() {
	}

	/** Has it do no more than it is told. */
	public static void bides(final Starwake star, final boolean still) {
		star.will().bides(still);
	}

	/** Has it do this. */
	public static void shows(final Starwake star, final StarMove move) {
		star.perform(move);
	}

	/** The same from the air, as if it had gone up before; it goes this much of the way. */
	public static void soars(final Starwake star) {
		star.soars();
	}

	public static boolean fights(final Starwake star) {
		return star.will().fights();
	}

	/** How often it has been brought down out of the air. */
	public static int downs(final Starwake star) {
		return star.wounds().downs();
	}

	public static int gas(final Starwake star) {
		return star.will().gas();
	}

	/** As much as it can hold, with what is still on it. */
	public static int most(final Starwake star) {
		return star.will().most();
	}

	/** Where it is to come down, while it is gone and after. */
	public static Vec3 mark(final Starwake star) {
		return star.aimed();
	}

	/** One to be set to each way of every move its body strikes with, or no more than this many of each. */
	public static List<WayTrial> trials(final int most, final IntFunction<Starwake> made) {
		StarKnows.BLOWS.learn().join();
		List<WayTrial> all = new ArrayList<>();
		for (StarMove move : StarMove.values()) {
			if (!move.strikes() || move == StarMove.COMET) {
				continue;
			}
			List<Way> ways = StarKnows.BLOWS.of(move);
			for (Way way : ways.stream().skip(Math.max(0, ways.size() / 2 - most / 2)).limit(most).toList()) {
				Starwake star = made.apply(all.size());
				bides(star, true);
				if (move.winged()) {
					star.snapTo(star.position().add(0.0, StarMove.LOW, 0.0), star.getYRot(), 0.0F);
					star.soars();
				}
				all.add(new WayTrial(star, way, () -> star.perform(move)));
			}
		}
		return all;
	}

	/** Where each of its blows comes to somebody standing so far ahead, or so far ahead and to one side of that. */
	public static String heat() {
		StarKnows.BLOWS.learn().join();
		StringBuilder all = new StringBuilder();
		for (StarMove move : StarMove.values()) {
			if (!move.strikes() || move == StarMove.COMET || move.side(true) != move) {
				continue;
			}
			all.append(move).append(" when ").append(java.util.Arrays.toString(move.when())).append(':');
			for (int x : new int[] {-16, -12, -8, -4, 0, 4, 8, 12, 16}) {
				StringBuilder row = new StringBuilder();
				for (int z = -18; z <= 46; z += 2) {
					float heat = StarKnows.BLOWS.heat(move, x, z);
					row.append(heat > 0.0F ? " " + z + "=" + Math.round(heat) : "");
				}
				all.append(row.isEmpty() ? "" : System.lineSeparator() + "    x" + x + row);
			}
			all.append(System.lineSeparator());
		}
		return all.toString();
	}

	/** Tells whom everything it settles on is meant for. */
	public static void hears(final Starwake star, final Consumer<ServerPlayer> who) {
		star.will().mind().tells((sight, chosen, intent) -> who.accept(sight.foe().who));
	}

	/** Where it is beside somebody: to its left, and ahead. */
	public static double[] local(final Starwake star, final Vec3 at) {
		return StarSight.local(star.position(), star.getYRot(), at);
	}
}
