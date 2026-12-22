package life.shizune.mistinn.cunning;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.enemy.ExecutionService;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * 一次一招: the creatures hunting one hunter use their tricks (a rod's cast, a charged blow, a block set down) one at a
 * time, with a breath between: a hunter can answer one thing they see coming, not four at once. A hunter who is down,
 * held by a finisher or on two lost legs is not tricked at all.
 */
public final class Budget {
	/** Ticks between two tricks at the same hunter. */
	public static final int BREATH = 40;

	/** The game time each hunter may next be tricked, by hunter. */
	private static final Map<UUID, Long> NEXT = new HashMap<>();

	private Budget() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> NEXT.clear());
	}

	/** Whether a trick may be used on this hunter now. */
	public static boolean open(final ServerPlayer hunter) {
		if (!hunter.isAlive() || !BodyService.applies(hunter) || DownService.isDown(hunter) || hunter.hasAttached(ExecutionService.SEQUENCE)
			|| ExecutionService.downed(life.shizune.mistinn.body.IronLimbs.standing(hunter))) {
			return false;
		}
		return hunter.level().getGameTime() >= NEXT.getOrDefault(hunter.getUUID(), Long.MIN_VALUE);
	}

	/** Takes the turn for a trick on this hunter, keeping the next one off for {@code ticks} past the usual breath. */
	public static boolean take(final ServerPlayer hunter, final int ticks) {
		if (!open(hunter)) {
			return false;
		}
		NEXT.put(hunter.getUUID(), hunter.level().getGameTime() + BREATH + ticks);
		return true;
	}

	/** Test hook. */
	public static void forgetAll() {
		NEXT.clear();
	}
}
