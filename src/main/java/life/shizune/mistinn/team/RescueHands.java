package life.shizune.mistinn.team;

import life.shizune.mistinn.skytow.SkytowRescue;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** A hunter has one pair of hands, whether kneeling, dragging a body or hauling it in on silk. */
public final class RescueHands {
	private RescueHands() {
	}

	static void register() {
		ServerPlayerEvents.LEAVE.register(RescueHands::part);
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> part(player));
	}

	/** The teammate already in these hands. The downed hunter's record is the only one kept. */
	public static @Nullable Player helping(final Player rescuer) {
		for (Player other : rescuer.level().players()) {
			DownService.Down down = DownService.get(other);
			if (down != null && down.rescuer() == rescuer.getId()) {
				return other;
			}
		}
		return null;
	}

	/** Whether the hunter can reach this body and nobody else is seeing to it. */
	public static boolean withinReach(final Player rescuer, final Player casualty) {
		DownService.Down down = DownService.get(casualty);
		return down != null && (down.rescuer() < 0 || down.rescuer() == rescuer.getId()) && casualty.isAlive()
			&& rescuer.level() == casualty.level() && rescuer.distanceToSqr(casualty) <= RescueService.REACH * RescueService.REACH
			&& rescuer.hasLineOfSight(casualty);
	}

	/** Hands may take over from a line and change their grip without letting go of the same hunter. */
	static boolean available(final ServerPlayer rescuer, final ServerPlayer casualty) {
		Player held = helping(rescuer);
		return (held == null || held == casualty) && SkytowRescue.canTakeOver(rescuer, casualty);
	}

	/** The weight comes off even if the body leaves the world or dies between ticks. */
	static void release(final ServerPlayer casualty) {
		DownService.Down down = DownService.get(casualty);
		if (down != null && down.rescuer() >= 0) {
			for (ServerPlayer hunter : casualty.level().getServer().getPlayerList().getPlayers()) {
				if (hunter.getId() == down.rescuer()) {
					RescueService.stopRescue(hunter, casualty);
					return;
				}
			}
		}
	}

	private static void part(final ServerPlayer player) {
		release(player);
		RescueService.letGo(player);
	}
}
