package life.shizune.mistinn.comrade;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The three who can be asked along against the white dragon, and what each of them can bring. */
public enum ComradeWho {
	/** 3412: up to three of all the arms they have ever been taught. */
	APOSTLE("apostle", "entity.mistinn.rust_apostle", 3, 6, EnumSet.of(ComradeArm.LONGSWORD, ComradeArm.HORN, ComradeArm.GREATSWORD, ComradeArm.BLADE, ComradeArm.SPEAR,
		ComradeArm.DAGGER, ComradeArm.SCYTHE)),
	/** 晴, who keeps the hunt board: one of the two. */
	CLARE("clare", "staff.mistinn.godfire_quest", 1, 7, EnumSet.of(ComradeArm.BOW, ComradeArm.HORN)),
	/** 汀, who keeps the other: one of the two. */
	MAREN("maren", "staff.mistinn.godfire_hall", 1, 7, EnumSet.of(ComradeArm.SHIELD, ComradeArm.HORN));

	private static final ComradeWho[] ALL = values();
	public final String id;
	/** The name they already go by. */
	public final String name;
	/** How many arms they bring at most. */
	public final int most;
	/** How many ticks late they see what the dragon does. */
	public final int late;
	private final Set<ComradeArm> arms;

	ComradeWho(final String id, final String name, final int most, final int late, final Set<ComradeArm> arms) {
		this.id = id;
		this.name = name;
		this.most = most;
		this.late = late;
		this.arms = arms;
	}

	/** Whether they know how to use it. */
	public boolean knows(final ComradeArm arm) {
		return this.arms.contains(arm);
	}

	/** What of all that is asked of them they can bring: nothing they do not know, nothing twice, and no more than they carry. */
	public List<ComradeArm> brings(final List<ComradeArm> asked) {
		List<ComradeArm> all = new ArrayList<>();
		for (ComradeArm arm : asked) {
			if (this.knows(arm) && !all.contains(arm) && all.size() < this.most) {
				all.add(arm);
			}
		}
		return List.copyOf(all);
	}

	/** Whether this is something they can be asked to bring, as it stands. */
	public boolean may(final List<ComradeArm> asked) {
		return !asked.isEmpty() && this.brings(asked).equals(asked);
	}

	public static ComradeWho of(final int index) {
		return ALL[Math.clamp(index, 0, ALL.length - 1)];
	}
}
