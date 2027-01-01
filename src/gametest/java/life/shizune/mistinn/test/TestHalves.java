package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import net.minecraft.gametest.framework.GameTestBatch;

/**
 * The server's tests split between two machines ({@code -PtestHalf=first} on the one, {@code -PtestHalf=second} on the
 * other), so a pull request waits for half of them instead of the lot. A batch is never broken up or put in another
 * order: each holds the tests it holds in a whole run, with the same neighbours. Without the option all of them run.
 */
public final class TestHalves {
	/** How many batches the first machine takes; it also compiles and checks the style, so its tests are the fewer. */
	private static final int FIRST = 2;

	private TestHalves() {
	}

	/** The batches this run is to do, out of all there are. */
	public static List<GameTestBatch> of(final List<GameTestBatch> all) {
		String half = System.getProperty("mistinn.testhalf", "");
		// batches of one world and one environment come in the same order everywhere; of several, each machine might put
		// its own first, and the two halves would no longer make a whole
		if (!half.isEmpty() && all.stream().map(batch -> batch.environment().getRegisteredName() + " in " + batch.dimension().identifier()).distinct().count() > 1) {
			throw new IllegalStateException("the tests are of more than one environment: give their batches an order before halving them");
		}
		int cut = Math.min(FIRST, all.size());
		List<GameTestBatch> mine = switch (half) {
			case "" -> all;
			case "first" -> all.subList(0, cut);
			case "second" -> all.subList(cut, all.size());
			default -> throw new IllegalArgumentException("testHalf is first or second, not " + half);
		};
		if (mine.isEmpty()) {
			throw new IllegalStateException("the " + half + " half of the tests has none in it");
		}
		Mistinn.LOGGER.info("[mistinn tests] {} of {} batches, {} of {} tests", mine.size(), all.size(), count(mine), count(all));
		return mine;
	}

	private static int count(final List<GameTestBatch> batches) {
		return batches.stream().mapToInt(batch -> batch.gameTestInfos().size()).sum();
	}
}
