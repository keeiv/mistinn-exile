package life.shizune.mistinn.team;

import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.fix.Fleeting;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * A breath on the way up: creatures that turned from a downed hunter to whoever stood do not turn straight back the
 * moment they are lifted. It lasts three seconds, or until the hunter hurts something, and spares them no blow.
 */
public final class Respite {
	/** Ticks after getting up in which creatures do not pick a hunter out. */
	public static final int TICKS = 60;

	/** How far off the creatures after a hunter let go of them as they fall. */
	private static final double LOSE = 64.0;

	/** Until when each hunter is let be, in game time. */
	private static final Map<UUID, Long> UNTIL = Fleeting.byHunter();

	private Respite() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (source.getEntity() instanceof ServerPlayer striker && striker != entity) {
				UNTIL.remove(striker.getUUID());
			}
		});
	}

	/** The hunter has just been lifted to their feet. */
	static void begin(final ServerPlayer player) {
		UNTIL.put(player.getUUID(), player.level().getGameTime() + TICKS);
	}

	/** Whether this is a hunter no creature may be set on: down, or only just lifted. */
	public static boolean letBe(final @Nullable LivingEntity target) {
		return target instanceof ServerPlayer hunter && (DownService.isDown(hunter) || has(hunter));
	}

	/** The hunter has just gone down: whatever was after them lets go, and looks for whoever still stands. */
	static void lose(final ServerPlayer player) {
		for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(LOSE), mob -> mob.getTarget() == player)) {
			mob.setTarget(null);
			mob.getNavigation().stop();
		}
	}

	/** Whether creatures let this hunter be for now; always false on a client, which does not choose their prey. */
	public static boolean has(final Player player) {
		if (!(player instanceof ServerPlayer hunter)) {
			return false;
		}
		long left = UNTIL.getOrDefault(hunter.getUUID(), 0L) - hunter.level().getGameTime();
		return left > 0 && left <= TICKS;
	}
}
