package life.shizune.mistinn.hunt;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.Fleeting;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Legs a beast's paralysis has locked: they do not jump until it lets go. It is the jump's own strength that goes, since
 * every level of the game's jump effect only ever throws whoever has it higher.
 */
public final class BeastLocks {
	private static final Identifier HOLD = Mistinn.id("beast_lock");

	private record Lock(LivingEntity victim, int until) {
	}

	private static final List<Lock> LOCKED = Fleeting.inWorld();

	private BeastLocks() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> LOCKED.removeIf(lock -> {
			boolean over = !lock.victim().isAlive() || lock.victim().isRemoved() || lock.victim().tickCount >= lock.until();
			if (over) {
				hold(lock.victim(), false);
			}
			return over;
		}));
	}

	/** Locks a victim's legs for this many ticks, or for as long as they are locked already if that is longer. */
	public static void set(final LivingEntity victim, final int ticks) {
		int until = victim.tickCount + ticks;
		for (Lock lock : LOCKED) {
			if (lock.victim() == victim && lock.until() >= until) {
				return;
			}
		}
		LOCKED.removeIf(lock -> lock.victim() == victim);
		LOCKED.add(new Lock(victim, until));
		hold(victim, true);
	}

	private static void hold(final LivingEntity victim, final boolean held) {
		AttributeInstance jump = victim.getAttribute(Attributes.JUMP_STRENGTH);
		if (jump == null) {
			return;
		}
		if (held) {
			jump.addOrUpdateTransientModifier(new AttributeModifier(HOLD, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		} else {
			jump.removeModifier(HOLD);
		}
	}
}
