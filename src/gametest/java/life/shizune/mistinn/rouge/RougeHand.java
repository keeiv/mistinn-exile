package life.shizune.mistinn.rouge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;
import life.shizune.mistinn.wits.Way;
import life.shizune.mistinn.wits.WayTrial;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Puts the rougeveil into a state a test wants to look at, and tells what has become of it. */
public final class RougeHand {
	private RougeHand() {
	}

	/** Has it do no more than it is told. */
	public static void bides(final Rougeveil rouge, final boolean still) {
		rouge.will().alone().bides(still);
	}

	/** So many more of its tails are open. */
	public static void opens(final Rougeveil rouge, final int tails) {
		for (int i = 0; i < tails; i++) {
			rouge.will().tails().fooled();
		}
	}

	/** All of it stands open, as it does once it has opened. */
	public static void blooms(final Rougeveil rouge) {
		rouge.will().tails().opens(rouge.will().stage());
	}

	/** Another of it here, that is at somebody there. */
	public static void others(final Rougeveil rouge, final Vec3 from, final Vec3 at) {
		RougeHollow.of(rouge, from, at, RougeMove.LUNGE);
	}

	/** What it is about in a hunt that is not its own, how often it has been found there, and the others of it that stand about. */
	public static String minds(final Rougeveil rouge) {
		return rouge.will().errand().about().name();
	}

	public static int found(final Rougeveil rouge) {
		return rouge.will().errand().found();
	}

	public static List<RougeHollow> others(final Rougeveil rouge) {
		return rouge.level().getEntitiesOfClass(RougeHollow.class, rouge.getBoundingBox().inflate(80.0), each -> !each.isRemoved());
	}

	/** Has others of it stand at these places and look at somebody, for so many ticks. */
	public static void stand(final Rougeveil rouge, final LivingEntity at, final int ticks, final Vec3... places) {
		rouge.will().hollows().stand(List.of(places), at, ticks);
	}

	/** How many moves it has begun on that were meant for somebody. */
	public static int acts(final Rougeveil rouge) {
		return rouge.will().mind().acts();
	}

	public static boolean knows(final Rougeveil rouge, final Entity who) {
		return rouge.will().mind().of(who) != null;
	}

	/** Whether it has begun on whoever is there. */
	public static boolean fights(final Rougeveil rouge) {
		return rouge.will().alone().fights();
	}

	/** When something of its last struck this one, or long ago. */
	public static long struckAt(final Rougeveil rouge, final Entity who) {
		return knows(rouge, who) ? rouge.will().mind().of(who).struckAt() : 0L;
	}

	/** Sets flowers here, to come up as its nine do. */
	public static void flowers(final Rougeveil rouge, final Vec3... at) {
		for (Vec3 each : at) {
			rouge.will().sets(each);
		}
	}

	/** Has it do this. */
	public static void shows(final Rougeveil rouge, final RougeMove move) {
		rouge.perform(move);
	}

	/** Tells whom everything it settles on is meant for, and whether it went over to that from something else. */
	public static void hears(final Rougeveil rouge, final BiConsumer<ServerPlayer, Boolean> who) {
		rouge.will().mind().tells((sight, chosen, turned, intent) -> who.accept(sight.foe().who, turned));
	}

	/** Sends it off as petals to here. */
	public static void veils(final Rougeveil rouge, final Vec3 to) {
		rouge.perform(RougeMove.VEIL);
		rouge.will().bound(to);
	}

	/** One to be set to each way of every move its body strikes with, or no more than this many of each. */
	public static List<WayTrial> trials(final int most, final IntFunction<Rougeveil> made) {
		RougeKnows.BLOWS.learn().join();
		List<WayTrial> all = new ArrayList<>();
		for (RougeMove move : RougeMove.values()) {
			if (!move.strikes()) {
				continue;
			}
			List<Way> ways = RougeKnows.BLOWS.of(move);
			for (Way way : ways.stream().skip(Math.max(0, ways.size() / 2 - most / 2)).limit(most).toList()) {
				Rougeveil rouge = made.apply(all.size());
				bides(rouge, true);
				all.add(new WayTrial(rouge, way, () -> rouge.perform(move)));
			}
		}
		return all;
	}

	/** Where each of its blows comes to somebody standing so far ahead, for whoever sets how far it is carried. */
	public static String heat() {
		RougeKnows.BLOWS.learn().join();
		StringBuilder all = new StringBuilder();
		for (RougeMove move : RougeMove.values()) {
			if (move.strikes()) {
				all.append(move).append(':');
				for (int z = 2; z <= 30; z += 1) {
					float heat = RougeKnows.BLOWS.heat(move, 0.0, z);
					all.append(heat > 0.0F ? " " + z + "=" + Math.round(heat) : "");
				}
				all.append(System.lineSeparator());
			}
		}
		return all.toString();
	}
}
