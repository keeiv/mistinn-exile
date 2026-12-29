package life.shizune.mistinn.living;

import com.google.common.collect.MapMaker;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What is shot across a level finds whatever has a body in it by its parts, wherever its bones have taken them: the game
 * itself knows only the box about its trunk, and would let an arrow through its neck and stop one in the air under it.
 */
public final class Shots {
	/**
	 * Every one there is, on either side. There is hardly ever one, and then nothing here costs anything. In a world of one's
	 * own both sides have the same creature under the same number, which makes the two equal: they are told apart by being two.
	 */
	private static final Set<LivingBeast> ABROAD = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());

	private Shots() {
	}

	static void about(final LivingBeast beast) {
		ABROAD.add(beast);
	}

	static void gone(final LivingBeast beast) {
		ABROAD.remove(beast);
	}

	/** Those in this level. */
	public static List<LivingBeast> in(final Level level) {
		if (ABROAD.isEmpty()) {
			return List.of();
		}
		return ABROAD.stream().filter(beast -> beast.level() == level && !beast.isRemoved()).toList();
	}

	/** What a shot meets first on this stretch of its way, now that this is what the game has found; null for nothing. */
	public static @Nullable EntityHitResult met(final Level level, final Entity source, final Vec3 from, final Vec3 to, final Predicate<Entity> asks,
		final float margin, final @Nullable EntityHitResult found) {
		EntityHitResult first = found;
		for (LivingBeast beast : in(level)) {
			if (beast == source || !beast.allows(asks)) {
				continue;
			}
			Touch at = beast.hands().along(from, to, margin);
			if (at != null && (first == null || at.at().distanceToSqr(from) < first.getLocation().distanceToSqr(from))) {
				beast.hands().shot(at);
				first = new EntityHitResult(beast, at.at());
			}
		}
		return first;
	}
}
