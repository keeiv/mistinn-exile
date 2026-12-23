package life.shizune.mistinn.enemy;

import life.shizune.mistinn.terra.CrystalLizard;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** What hunters' tools work against. */
public final class Foes {
	private Foes() {
	}

	/**
	 * Whether this is a foe: one of the hostile kinds, or any other creature out for a hunter just now (a land shark, a wolf
	 * that was struck). Never a lizard a hunter has tamed.
	 */
	public static boolean is(final @Nullable Entity entity) {
		return (entity instanceof Enemy || entity instanceof Mob mob && mob.getTarget() instanceof Player) && !CrystalLizard.companion(entity);
	}
}
