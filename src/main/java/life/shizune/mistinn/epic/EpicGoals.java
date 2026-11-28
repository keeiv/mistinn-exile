package life.shizune.mistinn.epic;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.udasru.UdasruPlaces;
import life.shizune.mistinn.udasru.UdasruSites;
import net.minecraft.core.BlockPos;

/**
 * Where the epic asks a hunter to go now: the places its objective names, for the yellow marks on the map and the
 * minimap and the way-line under the objective. Read off the tale as it stands, so the server and every hunter's game
 * agree without being told. Heights do not matter here (the marks are on a map); each place is given at y 0.
 */
public final class EpicGoals {
	/** The great library, east in the capital, and the palace, north. */
	public static final BlockPos LIBRARY = new BlockPos(UdasruPlaces.CAPITAL.getX() + 62, 0, UdasruPlaces.CAPITAL.getZ());
	public static final BlockPos PALACE = new BlockPos(UdasruPlaces.CAPITAL.getX(), 0, UdasruPlaces.CAPITAL.getZ() - 62);
	/** Where the rift over the capital tears open (see {@link EpicService}). */
	public static final BlockPos RIFT = new BlockPos(UdasruPlaces.CAPITAL.getX() + 190, 0, UdasruPlaces.CAPITAL.getZ() + 40);
	/** How near the chain's foot a hunter must come before the mark moves on to the crown itself. */
	private static final int AT_THE_CHAIN = 24;

	private EpicGoals() {
	}

	/** The places the objective now names, nearest first, for a hunter standing at {@code x, z}; none once it is written. */
	public static List<BlockPos> of(final EpicState state, final double x, final double z) {
		List<BlockPos> goals = new ArrayList<>();
		UdasruPlaces.Tower first = UdasruPlaces.Tower.ANCHOR_HILLS;
		switch (state.at()) {
			case WAKE -> goals.add(flat(UdasruPlaces.MIST_INN));
			case FOG_WALL, FIRST_TOWER -> goals.add(new BlockPos(first.x, 0, first.z));
			case CAPITAL, GREAT_BELL -> goals.add(flat(UdasruPlaces.CAPITAL));
			case CHRONICLER, NAME -> goals.add(LIBRARY);
			case REGENT -> goals.add(PALACE);
			case BELLS -> {
				for (UdasruPlaces.GreatBell bell : UdasruPlaces.GreatBell.values()) {
					if ((state.bells() & bell.bit()) != 0) {
						continue;
					}
					if ((state.beasts() & bell.bit()) == 0) {
						// the beast first, on its own ground
						goals.add(new BlockPos(bell.x, 0, bell.z));
					} else {
						int[] shrine = UdasruSites.shrinePlace(bell);
						goals.add(new BlockPos(shrine[0], 0, shrine[1]));
					}
				}
			}
			case DEFEND -> goals.add(RIFT);
			case CROWN -> {
				// along the chain: to its foot on the shore, then out to the crown
				BlockPos foot = flat(UdasruPlaces.CHAIN_SHORE);
				boolean onIt = z > foot.getZ() - AT_THE_CHAIN;
				goals.add(onIt ? flat(UdasruPlaces.ANCHOR_CROWN) : foot);
			}
			case HELM -> goals.add(flat(UdasruPlaces.ANCHOR_CROWN));
			default -> {
			}
		}
		goals.sort((a, b) -> Double.compare(distance(a, x, z), distance(b, x, z)));
		return goals;
	}

	/** Which way a place lies, as the hunter would say it: n, ne, e, se, s, sw, w or nw. */
	public static String direction(final BlockPos goal, final double x, final double z) {
		return EpicHunts.direction(goal.getX() + 0.5 - x, goal.getZ() + 0.5 - z);
	}

	/** How far a place is, across the land. */
	public static double distance(final BlockPos goal, final double x, final double z) {
		return Math.hypot(goal.getX() + 0.5 - x, goal.getZ() + 0.5 - z);
	}

	private static BlockPos flat(final BlockPos at) {
		return new BlockPos(at.getX(), 0, at.getZ());
	}
}
