package life.shizune.mistinn.medical;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.team.DownService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 替隊友處置: a hunter uses their own medicine on the teammate in front of them. It goes to the teammate when they need it;
 * when they do not, or while the hunter crouches, it is the hunter's own as ever. The two have to stay near each other
 * until it is done. One who is down is past this: they are helped up first ({@link DownService}).
 */
public final class Tending {
	/** How far apart the two may be. */
	public static final double REACH = 3.5;
	/** A button still held after a teammate was seen to does not go on to use the next one on the hunter themself. */
	private static final int SETTLE = 10;
	private static final Map<UUID, Long> SETTLING = new HashMap<>();

	private Tending() {
	}

	/** Whether this hunter can see to that one with what they hold. */
	static boolean wanted(final ServerPlayer hunter, final Player target, final ItemStack stack, final TreatmentItem item) {
		return target instanceof ServerPlayer patient && !hunter.isSecondaryUseActive() && !patient.isSpectator()
			&& TreatmentService.applies(hunter) && TreatmentService.applies(patient) && together(hunter, patient) && item.helps(patient, stack);
	}

	/** Whether the two are still near enough, and the one treated still on their feet. */
	static boolean together(final ServerPlayer hunter, final ServerPlayer patient) {
		return hunter == patient || patient.isAlive() && !patient.isRemoved() && !DownService.isDown(patient) && hunter.level() == patient.level()
			&& hunter.distanceToSqr(patient) <= REACH * REACH;
	}

	/** Tells both what is being done, so the one treated knows to stand still. */
	static void begun(final ServerPlayer hunter, final ServerPlayer patient, final ItemStack stack) {
		hunter.sendSystemMessage(Component.translatable("message.mistinn.tending.hunter", patient.getDisplayName(), stack.getHoverName())
			.withStyle(ChatFormatting.AQUA), true);
		patient.sendSystemMessage(Component.translatable("message.mistinn.tending.patient", hunter.getDisplayName(), stack.getHoverName())
			.withStyle(ChatFormatting.AQUA), true);
	}

	static void done(final ServerPlayer hunter, final ServerPlayer patient) {
		SETTLING.put(hunter.getUUID(), hunter.level().getGameTime());
		hunter.sendSystemMessage(Component.translatable("message.mistinn.tending.done", patient.getDisplayName()).withStyle(ChatFormatting.AQUA), true);
	}

	/** Whether the click is still the one a teammate was seen to with: it counts for as long as the button stays down. */
	static boolean settling(final ServerPlayer hunter) {
		Long at = SETTLING.get(hunter.getUUID());
		long now = hunter.level().getGameTime();
		if (at == null || now - at > SETTLE || now < at) {
			SETTLING.remove(hunter.getUUID());
			return false;
		}
		SETTLING.put(hunter.getUUID(), now);
		return true;
	}

	static void forget(final UUID hunter) {
		SETTLING.remove(hunter);
	}

	static void clear() {
		SETTLING.clear();
	}
}
