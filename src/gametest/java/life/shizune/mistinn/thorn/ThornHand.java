package life.shizune.mistinn.thorn;

import java.util.List;
import life.shizune.mistinn.hunt.GreatBeast;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Puts the thorncrown into a state a test wants to look at, and tells what has become of it. */
public final class ThornHand {
	private ThornHand() {
	}

	/** All its thorns gone black at once. */
	public static void harden(final Thorncrown crown) {
		for (ThornQuarter quarter : ThornQuarter.values()) {
			crown.wounds().harden(quarter);
		}
		crown.wounds().tick();
	}

	/** One place of it black, and nothing else. */
	public static void harden(final Thorncrown crown, final ThornQuarter quarter) {
		crown.wounds().harden(quarter);
		crown.wounds().tick();
	}

	/** Has half of what it grows gone from it. */
	public static void thin(final Thorncrown crown) {
		for (ThornQuarter quarter : ThornQuarter.values()) {
			crown.wounds().thins(quarter, 0.8F);
		}
	}

	/** How much of what could grow on it is wanting, 0 to 1. */
	public static double bare(final Thorncrown crown) {
		return crown.wounds().bare();
	}

	/** Sets one of its thorns here; whether it stands. */
	public static boolean sets(final Thorncrown crown, final Vec3 at, final boolean black) {
		return crown.will().stakes.sets(at, black);
	}

	public static List<ThornStake> stakes(final Thorncrown crown) {
		return crown.will().stakes.standing();
	}

	/** Sends five of what grows on its tail from its tail to there. */
	public static void flings(final Thorncrown crown, final Vec3 at) {
		if (crown.level() instanceof ServerLevel level) {
			crown.will().stakes.flings(level, crown.where("club"), at.add(0.0, 0.6, 0.0), 5, false);
		}
	}

	/** What one that nobody has sent for is about. */
	public static String about(final Thorncrown crown) {
		return crown.errand().about().name();
	}

	public static @Nullable GreatBeast prey(final Thorncrown crown) {
		return crown.errand().prey();
	}

	/** How much is hung on its back. */
	public static int load(final Thorncrown crown) {
		return crown.will().load().count();
	}

	/** Whether anything of its, or it itself, would be saved with a world that was left now. */
	public static boolean stays(final Thorncrown crown) {
		return crown.shouldBeSaved() || crown.will().load().stays() || stakes(crown).stream().anyMatch(each -> each.getType().canSerialize());
	}

	public static @Nullable ThornScore score(final Thorncrown crown) {
		return crown.will().ears().now();
	}
}
