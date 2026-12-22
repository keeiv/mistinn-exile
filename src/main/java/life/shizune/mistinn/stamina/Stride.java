package life.shizune.mistinn.stamina;

import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.enemy.Hunted;
import life.shizune.mistinn.fix.Fleeting;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * 趕路: breath is what a fight is paid with, not a road. With nothing after the hunter and no blow given or taken for a
 * while, running costs a third, and never the last of their breath, so whatever finds them on the way finds them able
 * to swing and roll. The noise of their feet is the same.
 */
public final class Stride {
	/** What running costs on the road, against a fight. */
	public static final float ROAD = 1.0F / 3.0F;
	/** The share of a hunter's breath the road never takes. */
	public static final float KEPT = 0.4F;
	/** Ticks since the last blow, either way, before the road is quiet again. */
	public static final int QUIET = 160;

	/** When each hunter last gave or took a blow, or had something after them, in game time. */
	private static final Map<UUID, Long> STIRRED = Fleeting.byHunter();

	private Stride() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			// a fall or an empty stomach is no fight
			if (entity instanceof ServerPlayer struck && source.getEntity() != null) {
				stir(struck);
			}
			if (source.getEntity() instanceof ServerPlayer striker && striker != entity) {
				stir(striker);
			}
		});
	}

	private static void stir(final ServerPlayer player) {
		STIRRED.put(player.getUUID(), player.level().getGameTime());
	}

	/** Whether nothing is after this hunter, and no blow has fallen for a while. */
	public static boolean quiet(final ServerPlayer player) {
		long now = player.level().getGameTime();
		if (Hunted.of(player).count() > 0) {
			stir(player);
		}
		Long last = STIRRED.get(player.getUUID());
		return last == null || now - last >= QUIET || now < last;
	}

	/** A tick of running's cost for this hunter, from what it is in a fight. */
	public static float cost(final ServerPlayer player, final float cost) {
		if (!quiet(player)) {
			return cost;
		}
		return StaminaService.get(player) > StaminaService.max(player) * KEPT ? cost * ROAD : 0.0F;
	}
}
