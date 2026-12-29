package life.shizune.mistinn.comrade;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.registry.DragonEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/** One of those who come along, by themselves on a stage, doing what they are told to. */
public final class ComradeStage {
	/** What is done on it: by whom, with what, and which; and how far off what it goes to is thought to be. */
	public record Act(ComradeWho who, List<ComradeArm> arms, ComradeMove move) {
		public String name() {
			return this.move.name().toLowerCase(java.util.Locale.ROOT) + "-" + this.who.id;
		}
	}

	private ComradeStage() {
	}

	/** Every one of these that somebody does, with the arms it is done with; all there are when none is named. */
	public static List<Act> acts(final List<String> names) {
		List<Act> all = new ArrayList<>();
		for (ComradeMove move : ComradeMove.values()) {
			for (ComradeWho who : ComradeWho.values()) {
				boolean named = names.isEmpty() || names.contains(move.name()) || names.contains(move.name() + "-" + who.id);
				if (named && (move.who == null || move.who == who) && (move.arm == null || who.may(List.of(move.arm)))) {
					List<ComradeArm> arms = new ArrayList<>(List.of(move.arm != null ? move.arm : who == ComradeWho.APOSTLE ? ComradeArm.LONGSWORD : who == ComradeWho.CLARE ? ComradeArm.BOW
						: ComradeArm.SHIELD));
					if (move.arm == null && who == ComradeWho.APOSTLE) {
						arms.add(ComradeArm.GREATSWORD);
						arms.add(ComradeArm.HORN);
					}
					all.add(new Act(who, arms, move));
				}
			}
		}
		return all;
	}

	/** They step on, here, and face this way. */
	public static Comrade enters(final ServerLevel level, final Act act, final Vec3 at, final float yaw) {
		Comrade one = DragonEntities.COMRADE.create(level, EntitySpawnReason.COMMAND);
		one.snapTo(at.x, at.y, at.z, yaw, 0.0F);
		one.comes(act.who, act.arms, null);
		level.addFreshEntity(one);
		return one;
	}

	/** And do it. */
	public static void does(final Comrade one, final ComradeMove move) {
		one.begins(move, one.faces(), (float) move.nominal());
	}
}
