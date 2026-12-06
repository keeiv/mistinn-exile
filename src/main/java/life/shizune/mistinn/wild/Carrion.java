package life.shizune.mistinn.wild;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.domain.DomainService;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 腐肉: where a creature falls in the ochre spires, the vultures know it. For a minute after a death there, any vulture
 * wheeling within sight of the spot leaves its roost's sky and circles low over it instead, so that a hunter far off sees
 * the birds turning over a place and knows something has died there.
 */
public final class Carrion {
	/** How long a death draws the vultures, in ticks, and how many places are kept at once. */
	public static final int LASTS = 1200;
	private static final int KEPT = 16;

	private record Spot(BlockPos pos, int left) {
	}

	private static final List<Spot> SPOTS = new ArrayList<>();

	private Carrion() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof OchreVulture || !(entity.level() instanceof ServerLevel level) || level != level.getServer().overworld()) {
				return;
			}
			Domain domain = DomainService.at(level.getServer(), entity.getX(), entity.getZ());
			// only what lies under the open sky: a bat smothered in a cave is nothing to a bird overhead
			if (domain != null && domain.kind() == Domain.Kind.SPIRES && level.canSeeSky(entity.blockPosition().above())) {
				fell(entity.blockPosition());
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(Carrion::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SPOTS.clear());
	}

	/** Something has fallen here. */
	public static void fell(final BlockPos pos) {
		SPOTS.add(new Spot(pos.immutable(), LASTS));
		while (SPOTS.size() > KEPT) {
			SPOTS.removeFirst();
		}
	}

	private static void tick(final MinecraftServer server) {
		for (int i = 0; i < SPOTS.size(); i++) {
			SPOTS.set(i, new Spot(SPOTS.get(i).pos(), SPOTS.get(i).left() - 1));
		}
		for (Iterator<Spot> it = SPOTS.iterator(); it.hasNext();) {
			if (it.next().left() <= 0) {
				it.remove();
			}
		}
	}

	/** What fell here has been picked clean: the place is forgotten. */
	public static void eaten(final BlockPos pos) {
		SPOTS.removeIf(spot -> spot.pos().distManhattan(pos) <= 2);
	}

	/** The nearest place something has lately fallen, within this reach across the ground, if any. */
	public static @Nullable BlockPos near(final Vec3 from, final double reach) {
		BlockPos best = null;
		double nearest = reach;
		for (Spot spot : SPOTS) {
			double d = Math.hypot(spot.pos().getX() + 0.5 - from.x, spot.pos().getZ() + 0.5 - from.z);
			if (d <= nearest) {
				nearest = d;
				best = spot.pos();
			}
		}
		return best;
	}

	/** Forgets every place, for tests. */
	public static void clear() {
		SPOTS.clear();
	}
}
