package life.shizune.mistinn.trial;

import java.util.List;
import java.util.function.Predicate;
import life.shizune.mistinn.achievement.AchievementService;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.server.advancements.AdvancementVisibilityEvaluator;

/** How the challenges stand on their tab: two rows to a road, the easier ones first, and the last past the end of them all. */
public final class TrialTab {
	private static final int ROWS = 2;
	/** How many rows there are down the tab. */
	public static final int DOWN = Trial.Road.values().length * ROWS;
	/** Halfway down them. */
	private static final float MIDDLE = 2.5F;

	private TrialTab() {
	}

	/** Whether this is the first card of the tab, which only says what the rest are. */
	public static boolean root(final AdvancementNode node) {
		return node.holder().id().equals(AchievementService.TRIALS_TAB);
	}

	/** Puts every challenge in its place, whatever place the game gave it. Any other tab is left as it is. */
	public static void place(final AdvancementNode root) {
		if (root(root)) {
			root.setLocation(0.0F, MIDDLE);
			below(root);
		}
	}

	private static void below(final AdvancementNode node) {
		for (AdvancementNode child : node.children()) {
			String path = child.holder().id().getPath();
			Trial trial = Trial.of(path.substring(path.lastIndexOf('/') + 1));
			if (trial != null) {
				put(child, trial);
			}
			below(child);
		}
	}

	private static void put(final AdvancementNode node, final Trial trial) {
		if (trial.road == null) {
			node.setLocation(Trial.Road.BLADE.trials().size() / (float) ROWS + 1.0F, MIDDLE);
			return;
		}
		List<Trial> trials = trial.road.trials();
		int at = trials.indexOf(trial);
		node.setLocation(1.0F + at / ROWS, trial.road.ordinal() * ROWS + at % ROWS);
	}

	/** Once the tab is there, all of it is. */
	public static AdvancementVisibilityEvaluator.Output seen(final AdvancementNode root, final Predicate<AdvancementNode> done,
			final AdvancementVisibilityEvaluator.Output output) {
		return root(root) && done.test(root) ? (node, visible) -> output.accept(node, true) : output;
	}
}
