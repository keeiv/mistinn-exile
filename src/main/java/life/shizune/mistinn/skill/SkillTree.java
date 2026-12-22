package life.shizune.mistinn.skill;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The skill tree, drawn as a chart: the slide at its heart and eight roads running out from it, two for each stat. Each
 * road is a spine of ten minor nodes, one stat point apiece, so every stat can reach its cap of twenty. Along a road hang
 * its notables, bought with more salt, and at its end its capstone, which takes the whole road first. The four major
 * nodes of old, each bought with a rust god salt, sit on a spur off the fifth node of their roads. The fourth and the
 * eighth nodes of neighbouring roads are joined, so a hunter can cross from one road to the next, and a road is walked
 * both ways from wherever it is entered.
 *
 * Saved ids keep their meaning: {@code strength_1} to {@code strength_5} are still the first five strength nodes, on
 * the road their old major closes. A road's notables and capstone join the tree only once what they do is in the game.
 */
public final class SkillTree {
	/** The first node: the slide. Everything else hangs from it. */
	public static final String ROOT = "slide";
	/** Minor nodes on each of the old rows, before the old major; the spur those majors hang from. */
	public static final int BRANCH = 5;
	/** Minor nodes on each road. */
	public static final int SPINE = 10;
	/** The spine nodes joined to the same node of each neighbouring road. */
	public static final int[] RINGS = {4, 8};
	/** The major nodes closing rows: 千鈞 (strength), 初心本我 (speed), 久經沙場 (constitution), 裝備大師 (intellect). */
	public static final String THOUSAND_WEIGHT = "thousand_weight";
	public static final String BATTLE_HARDENED = "battle_hardened";
	public static final String GEAR_MASTER = "gear_master";
	public static final String TRUE_SELF = "true_self";

	/** What a node is, which sets its price and how it is drawn. */
	public enum Kind {
		/** The slide. */
		ROOT,
		/** One stat point. */
		MINOR,
		/** A named knack, bought with more salt. */
		NOTABLE,
		/** A road's capstone, or one of the old majors. */
		MAJOR
	}

	/** The eight roads, clockwise from the top of the chart. */
	public enum Road {
		/** 重擊: the charged blow. Home of 千鈞 and of strength_1 to _10. */
		HEAVY("heavy", Stat.STRENGTH, 1, THOUSAND_WEIGHT),
		/** 刀術: the light cut. */
		BLADE("blade", Stat.STRENGTH, 11, null),
		/** 身法: rolls, dodges and the slide. Home of 初心本我 and of speed_1 to _10. */
		FOOTWORK("footwork", Stat.SPEED, 1, TRUE_SELF),
		/** 疾行: running, breath and quiet feet. */
		STRIDE("stride", Stat.SPEED, 11, null),
		/** 血氣: blood, hunger and coming back. */
		BLOOD("blood", Stat.CONSTITUTION, 11, null),
		/** 筋骨: bones and the body's parts. Home of 久經沙場 and of constitution_1 to _10. */
		BONE("bone", Stat.CONSTITUTION, 1, BATTLE_HARDENED),
		/** 醫術: treatment. */
		MEDIC("medic", Stat.INTELLECT, 11, null),
		/** 匠工: gear, repair and things thrown. Home of 裝備大師 and of intellect_1 to _10. */
		CRAFT("craft", Stat.INTELLECT, 1, GEAR_MASTER);

		public final String id;
		public final Stat stat;
		/** The number of the road's first minor node within its stat. */
		public final int first;
		/** The old major on the road's spur, if it has one. */
		public final @Nullable String spur;

		Road(final String id, final Stat stat, final int first, final @Nullable String spur) {
			this.id = id;
			this.stat = stat;
			this.first = first;
			this.spur = spur;
		}

		/** The id of the road's n-th spine node, counted from 1. */
		public String minor(final int n) {
			return this.stat.id + "_" + (this.first + n - 1);
		}

		/** The road's capstone. */
		public String capstone() {
			return this.id + "_capstone";
		}

		/** Direction of the road on the chart, in radians, clockwise from straight up. */
		public double angle() {
			return this.ordinal() * Math.PI / 4.0;
		}

		/** Translation key of the road's name. */
		public String key() {
			return "skill.mistinn.road." + this.id;
		}
	}

	/**
	 * One node. {@code parents} are any-of: one learned is enough to reach it, and a node with none hangs from nothing.
	 * {@code x} and {@code y} place it on the chart, the slide at the middle. {@code rustSalt} marks the slide and the
	 * old majors, bought with a rust god salt and shared by the team.
	 */
	public record Node(String id, Kind kind, @Nullable Stat stat, @Nullable Road road, List<String> parents, float x, float y, boolean rustSalt) {
		public Node {
			parents = List.copyOf(parents);
		}

		/** The slide and the major nodes: bought whole, not for a stat point. */
		public boolean major() {
			return this.kind == Kind.ROOT || this.kind == Kind.MAJOR;
		}

		/** The first parent, the node it was drawn from, or null for the slide. */
		public @Nullable String parent() {
			return this.parents.isEmpty() ? null : this.parents.getFirst();
		}

		/** A road's capstone: it takes the whole road before it. */
		public boolean capstone() {
			return this.kind == Kind.MAJOR && !this.rustSalt;
		}

		/** Whether a hunter may forget it: whatever salt bought, and never what a rust god salt taught the team. */
		public boolean forgettable() {
			return this.kind == Kind.MINOR || this.kind == Kind.NOTABLE || this.capstone();
		}
	}

	/** A road's notables, in the order they hang along it: id and the spine node each hangs from. */
	private record Notable(String id, int from) {
	}

	/** The roads whose notables and capstone are in the game; the others show their spine only. */
	private static final Set<Road> READY = EnumSet.allOf(Road.class);
	private static final Map<Road, List<Notable>> NOTABLES = new EnumMap<>(Map.of(
		Road.HEAVY, List.of(new Notable(StrengthPerks.WIND_UP, 2), new Notable(StrengthPerks.REBOUND, 5),
			new Notable(StrengthPerks.AVALANCHE, 7), new Notable(StrengthPerks.ARMOUR_BREAK, 9)),
		Road.BLADE, List.of(new Notable(StrengthPerks.QUICK, 2), new Notable(StrengthPerks.KEEN, 5),
			new Notable(StrengthPerks.OPENING, 7), new Notable(StrengthPerks.RECOVER, 9)),
		Road.FOOTWORK, List.of(new Notable(SpeedPerks.LIGHT, 2), new Notable(SpeedPerks.READ, 5),
			new Notable(SpeedPerks.SLIDE, 7), new Notable(SpeedPerks.COUNTER, 9)),
		Road.STRIDE, List.of(new Notable(SpeedPerks.LONG_RUN, 2), new Notable(SpeedPerks.BREATH, 5),
			new Notable(SpeedPerks.SOFT, 7), new Notable(SpeedPerks.MIST, 9)),
		Road.BONE, List.of(new Notable(BodyPerks.HARD, 2), new Notable(BodyPerks.GRIT, 5),
			new Notable(BodyPerks.THICK, 7), new Notable(BodyPerks.HEART, 9)),
		Road.BLOOD, List.of(new Notable(BodyPerks.CLOT, 2), new Notable(BodyPerks.FAST, 5),
			new Notable(BodyPerks.MEND, 7), new Notable(BodyPerks.FURY, 9)),
		Road.MEDIC, List.of(new Notable(MindPerks.QUICK, 2), new Notable(MindPerks.DOSE, 5),
			new Notable(MindPerks.STEADY, 7), new Notable(MindPerks.AID, 9)),
		Road.CRAFT, List.of(new Notable(MindPerks.HANDY, 2), new Notable(MindPerks.THROW, 5),
			new Notable(MindPerks.SPARE, 7), new Notable(MindPerks.SCAVENGE, 9))));

	/** Every node, the slide first, then each road in turn. */
	public static final List<Node> NODES;
	/** The rows the guide book draws: the slide, the first five nodes of each old row and the old majors. */
	public static final List<Node> LEGACY;
	private static final Map<String, Node> BY_ID = new LinkedHashMap<>();
	private static final Map<String, List<Node>> CHILDREN = new LinkedHashMap<>();

	/** Chart units from the slide to a road's first node, and between spine nodes; how far spurs stand off. */
	private static final float START = 84.0F;
	private static final float STEP = 42.0F;
	private static final float SIDE = 34.0F;

	static {
		List<Node> nodes = new ArrayList<>();
		nodes.add(new Node(ROOT, Kind.ROOT, null, null, List.of(), 0.0F, 0.0F, true));
		Road[] roads = Road.values();
		for (Road road : roads) {
			Road left = roads[(road.ordinal() + roads.length - 1) % roads.length];
			Road right = roads[(road.ordinal() + 1) % roads.length];
			for (int n = 1; n <= SPINE; n++) {
				List<String> parents = new ArrayList<>();
				parents.add(n == 1 ? ROOT : road.minor(n - 1));
				if (n < SPINE) {
					// a road is walked both ways, so one entered from a ring can be followed back
					parents.add(road.minor(n + 1));
				}
				for (int ring : RINGS) {
					if (n == ring) {
						parents.add(left.minor(n));
						parents.add(right.minor(n));
					}
				}
				float[] at = along(road, START + STEP * (n - 1), 0.0F);
				nodes.add(new Node(road.minor(n), Kind.MINOR, road.stat, road, parents, at[0], at[1], false));
			}
			if (road.spur != null) {
				float[] at = along(road, START + STEP * (BRANCH - 1), SIDE * 1.2F);
				nodes.add(new Node(road.spur, Kind.MAJOR, road.stat, road, List.of(road.minor(BRANCH)), at[0], at[1], true));
			}
			if (READY.contains(road)) {
				List<Notable> notables = NOTABLES.getOrDefault(road, List.of());
				for (int i = 0; i < notables.size(); i++) {
					Notable notable = notables.get(i);
					float side = (i % 2 == 0 ? -SIDE : SIDE) * (road.spur != null && notable.from() == BRANCH ? -1.0F : 1.0F);
					float[] at = along(road, START + STEP * (notable.from() - 1), side);
					nodes.add(new Node(notable.id(), Kind.NOTABLE, road.stat, road, List.of(road.minor(notable.from())), at[0], at[1], false));
				}
				float[] at = along(road, START + STEP * (SPINE - 1) + STEP * 1.4F, 0.0F);
				nodes.add(new Node(road.capstone(), Kind.MAJOR, road.stat, road, List.of(road.minor(SPINE)), at[0], at[1], false));
			}
		}
		NODES = List.copyOf(nodes);
		for (Node node : NODES) {
			BY_ID.put(node.id(), node);
		}
		for (Node node : NODES) {
			for (String parent : node.parents()) {
				CHILDREN.computeIfAbsent(parent, p -> new ArrayList<>()).add(node);
			}
		}
		List<Node> legacy = new ArrayList<>();
		for (Node node : NODES) {
			if (node.kind() == Kind.ROOT || node.rustSalt()) {
				legacy.add(node);
			} else if (node.kind() == Kind.MINOR && node.road() != null && node.road().spur != null
				&& Integer.parseInt(node.id().substring(node.id().lastIndexOf('_') + 1)) <= BRANCH) {
				legacy.add(node);
			}
		}
		LEGACY = List.copyOf(legacy);
	}

	private SkillTree() {
	}

	/** A point {@code distance} out along the road and {@code side} across it (positive to the right), on the chart. */
	private static float[] along(final Road road, final float distance, final float side) {
		double a = road.angle();
		double dx = Math.sin(a);
		double dy = -Math.cos(a);
		return new float[] {(float) (dx * distance - dy * side), (float) (dy * distance + dx * side)};
	}

	public static @Nullable Node node(final String id) {
		return BY_ID.get(id);
	}

	/** The nodes that name this one among their parents. */
	public static List<Node> children(final String id) {
		return CHILDREN.getOrDefault(id, List.of());
	}

	/** Every node of a road that its capstone waits for: its spine and its notables. */
	public static List<Node> road(final Road road) {
		List<Node> out = new ArrayList<>();
		for (Node node : NODES) {
			if (node.road() == road && (node.kind() == Kind.MINOR || node.kind() == Kind.NOTABLE)) {
				out.add(node);
			}
		}
		return out;
	}

	/** Whether the road's notables and capstone are in the game yet. */
	public static boolean ready(final Road road) {
		return READY.contains(road);
	}

	/** Whether the node can be reached: it hangs from nothing, or one of its parents is learned. */
	public static boolean open(final Skills skills, final Node node) {
		if (node.parents().isEmpty()) {
			return true;
		}
		for (String parent : node.parents()) {
			if (skills.has(parent)) {
				return true;
			}
		}
		return false;
	}
}
