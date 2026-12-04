package life.shizune.mistinn.cunning;

import com.mojang.serialization.Codec;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * 徵兆: a line to everyone in the world on the days the creatures learn something new, so no hunter meets a shield or
 * a roll without having been told the time for it had come. Each is said once per world, on the first day it holds;
 * a world taken up again long after hears every one it missed, in order, once someone is there to hear them.
 */
public final class Omens {
	/** The days that are marked, in order. */
	private static final int[] DAYS = {Cunning.WAKES, Cunning.ARMED, Cunning.MOVES, Cunning.OFF_HAND, Cunning.PEAK};

	/** The last marked day already told in this world. */
	public static final AttachmentType<Integer> TOLD = AttachmentRegistry.<Integer>builder()
		.persistent(Codec.INT)
		.buildAndRegister(Mistinn.id("cunning_told"));

	private Omens() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 0) {
				tell(server);
			}
		});
	}

	private static void tell(final MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		if (players.isEmpty()) {
			// told to no one is not told: it waits for someone to hear it
			return;
		}
		int day = Cunning.day(server);
		int told = overworld.getAttachedOrElse(TOLD, 0);
		int latest = told;
		for (int mark : DAYS) {
			if (mark <= told || mark > day) {
				continue;
			}
			// every line passed over is said, in order: the later days' warnings are what a hunter needs to know
			Component line = Component.translatable("cunning.mistinn.day." + mark).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
			for (ServerPlayer player : players) {
				player.sendSystemMessage(line);
			}
			latest = mark;
		}
		if (latest > told) {
			overworld.setAttached(TOLD, latest);
		}
	}
}
