package life.shizune.mistinn.dawn;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.wits.Way;
import life.shizune.mistinn.wits.WayTrial;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Puts the dawnmane into a state a test wants to look at, and tells what has become of it. */
public final class DawnHand {
	private DawnHand() {
	}

	/** Has it do no more than it is told. */
	public static void bides(final Dawnmane dawn, final boolean still) {
		dawn.will().alone().bides(still);
	}

	/** Full of light, and not yet burning; or as much of it as this. */
	public static void light(final Dawnmane dawn, final float much) {
		dawn.embers().gutter();
		for (int i = 0; i < 100 && !dawn.embers().has(much); i++) {
			dawn.embers().tick(2.0);
		}
	}

	public static void ignite(final Dawnmane dawn) {
		dawn.embers().ignite();
	}

	public static boolean lays(final Dawnmane dawn, final Vec3 at, final float yaw) {
		return dawn.prints().lay(at, yaw);
	}

	public static List<DawnPrint> prints(final Dawnmane dawn) {
		return List.copyOf(dawn.prints().all());
	}

	/** Sends it back to the nth of its prints. */
	public static void sendsBack(final Dawnmane dawn, final int nth) {
		DawnPrint print = dawn.prints().all().get(nth);
		double[] at = DawnSight.local(dawn.position(), dawn.getYRot(), print.position());
		dawn.aimAt(print.position().add(0.0, 1.0, 0.0));
		dawn.perform(DawnMove.RETURN);
		dawn.goes((float) (Math.hypot(at[0], at[1]) / DawnLight.FAR), (float) Math.toDegrees(Math.atan2(at[0], at[1])) / DawnLight.ROUND);
		dawn.prints().means(print, null);
	}

	/** Whether it has begun on whoever is there. */
	public static boolean fights(final Dawnmane dawn) {
		return dawn.will().alone().fights();
	}

	public static boolean calls(final Dawnmane dawn) {
		return dawn.will().pack().out();
	}

	/** Whether it has found this one, and what it is about. */
	public static String about(final Dawnmane dawn) {
		return dawn.will().mind().intent().name();
	}

	/** What it is about in a hunt that is not its own. */
	public static String minds(final Dawnmane dawn) {
		return dawn.will().errand().about().name();
	}

	/** When something of its last struck this one, or long ago. */
	public static long struckAt(final Dawnmane dawn, final Entity who) {
		return dawn.will().mind().of(who) == null ? 0L : dawn.will().mind().of(who).struckAt();
	}

	public static boolean knows(final Dawnmane dawn, final Entity who) {
		return dawn.will().mind().of(who) != null;
	}

	/** One to be set to each way of every move it strikes with from the ground, or no more than this many of each. */
	public static List<WayTrial> trials(final int most, final java.util.function.IntFunction<Dawnmane> made) {
		DawnKnows.BLOWS.learn().join();
		List<WayTrial> all = new ArrayList<>();
		for (DawnMove move : DawnMove.values()) {
			if (move.high() || move.when() == null) {
				continue;
			}
			List<Way> ways = DawnKnows.BLOWS.of(move);
			for (Way way : ways.stream().skip(Math.max(0, ways.size() / 2 - most / 2)).limit(most).toList()) {
				Dawnmane dawn = made.apply(all.size());
				bides(dawn, true);
				all.add(new WayTrial(dawn, way, () -> {
					dawn.perform(move);
					// one that is turned first is gone through as if it had been
					dawn.goes(1.0F, move.turned() ? 0.0F : 1.0F);
				}));
			}
		}
		return all;
	}
}
