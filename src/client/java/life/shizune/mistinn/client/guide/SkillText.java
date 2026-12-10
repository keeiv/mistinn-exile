package life.shizune.mistinn.client.guide;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.skill.SkillTree;
import life.shizune.mistinn.skill.Skills;
import net.minecraft.network.chat.Component;

/**
 * What a skill node says of itself, for the guide book's tree and the chart alike: its name, what it gives, which road it
 * is on, what it costs, and what a click (or a right click) will do with it.
 */
public final class SkillText {
	private static final int NAME = 0xFFE8C070;
	private static final int GOOD = 0xFF9ACD70;
	private static final int BAD = 0xFFC06050;
	private static final int HINT = 0xFFA0A0A0;

	private SkillText() {
	}

	/** Translation key of a node's name: majors and notables have their own, minors are their stat and a numeral. */
	public static String nodeKey(final String id) {
		SkillTree.Node node = SkillTree.node(id);
		if (node == null || node.kind() != SkillTree.Kind.MINOR) {
			return "skill.mistinn." + id;
		}
		return "skill.mistinn.minor." + id;
	}

	/** Whether a learned node can be forgotten at all: stat points and notables, never the slide or a major. */
	public static boolean forgettable(final SkillTree.Node node) {
		return node.kind() == SkillTree.Kind.MINOR || node.kind() == SkillTree.Kind.NOTABLE;
	}

	/**
	 * The tooltip of a node. {@code buying} marks the node a first click chose, {@code forgetting} the one a first right
	 * click chose; {@code chart} adds what the chart alone can do (forget) and the road the node is on.
	 */
	public static List<Component> describe(final SkillTree.Node node, final Skills skills, final boolean buying, final boolean forgetting,
		final boolean chart) {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable(nodeKey(node.id())).withColor(NAME));
		if (node.kind() == SkillTree.Kind.MINOR) {
			lines.add(Component.translatable("gui.mistinn.guide.node.minor", Component.translatable(node.stat().key())));
		} else {
			lines.add(Component.translatable("skill.mistinn." + node.id() + ".desc"));
		}
		if (chart && node.road() != null) {
			lines.add(Component.translatable("gui.mistinn.chart.on_road", Component.translatable(node.road().key())).withColor(HINT));
		}
		if (skills.has(node.id())) {
			lines.add(Component.translatable("gui.mistinn.guide.node.learned").withColor(GOOD));
			if (chart && forgettable(node)) {
				lines.add(Component.translatable(forgetting ? "gui.mistinn.chart.forget_confirm" : "gui.mistinn.chart.forget",
					SkillService.refund(skills, node.id())).withColor(HINT));
			}
			return lines;
		}
		if (!SkillTree.open(skills, node)) {
			lines.add(Component.translatable("gui.mistinn.guide.node.locked", Component.translatable(nodeKey(node.parent()))).withColor(BAD));
			return lines;
		}
		if (node.capstone()) {
			lines.add(Component.translatable("gui.mistinn.chart.whole_road").withColor(HINT));
		}
		lines.add(node.rustSalt()
			? Component.translatable("gui.mistinn.guide.node.price_rust")
			: Component.translatable("gui.mistinn.guide.node.price", SkillService.price(skills, node.id())));
		lines.add(Component.translatable(buying ? "gui.mistinn.guide.node.confirm" : "gui.mistinn.guide.node.click").withColor(HINT));
		return lines;
	}
}
