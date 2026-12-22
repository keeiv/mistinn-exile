package life.shizune.mistinn.board;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * What a game of 鹽棋 leaves a hunter to remember. Nothing done on the board is an achievement while it is played,
 * so what a decided game earned is written down the moment it is decided, and handed over once the hunter has got
 * up and is themselves again. None of it pays salt: the board gives nothing a hunter could play it for.
 */
final class BoardFeats {
	/** On the overworld and saved with it: a hunter who leaves while the board is still being looked at is paid when they are back. */
	private static final AttachmentType<Map<UUID, List<String>>> OWED = AttachmentRegistry.<Map<UUID, List<String>>>create(Mistinn.id("board_owed"), builder -> builder
		.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.STRING.listOf())));

	private BoardFeats() {
	}

	/** Loads the class: what a saved world still owes is read back with it. */
	static void init() {
	}

	/** The game is decided for {@code won}: everyone still sat at it is owed what it earned them. */
	static void decided(final MinecraftServer server, final BoardGame game, final Board.Side won) {
		Map<UUID, List<String>> all = new HashMap<>(server.overworld().getAttachedOrElse(OWED, Map.of()));
		boolean faced = game.count(Board.Side.LAMP) > 0 && game.count(Board.Side.BELL) > 0;
		for (Map.Entry<UUID, Board.Side> seat : game.seats.entrySet()) {
			List<String> owed = new ArrayList<>();
			owed.add(Achievement.BOARD_GAME.id);
			if (seat.getValue() == won) {
				BoardSlot slot = held(seat.getKey());
				if (slot != null && slot.fallen == 0) {
					owed.add(Achievement.BOARD_WHOLE.id);
				}
				if (game.count(won) > 1) {
					owed.add(Achievement.BOARD_LAMP.id);
				}
				if (faced) {
					owed.add(Achievement.BOARD_ACROSS.id);
				}
			}
			all.put(seat.getKey(), List.copyOf(owed));
		}
		server.overworld().setAttached(OWED, Map.copyOf(all));
	}

	/**
	 * A hunter who has got up, and is back where they sat down, is handed what the game owed them. Gives whether they
	 * were sat at it when it was decided: a game left before then (got up from, or gone from with the connection) owes nothing.
	 */
	static boolean pay(final ServerPlayer player) {
		ServerLevel overworld = player.level().getServer().overworld();
		Map<UUID, List<String>> all = new HashMap<>(overworld.getAttachedOrElse(OWED, Map.of()));
		List<String> owed = all.remove(player.getUUID());
		if (owed == null) {
			return false;
		}
		overworld.setAttached(OWED, Map.copyOf(all));
		for (String id : owed) {
			Achievement achievement = Achievement.byId(id);
			if (achievement != null) {
				AchievementService.grant(player, achievement);
			}
		}
		return true;
	}

	private static @Nullable BoardSlot held(final UUID hunter) {
		for (BoardSlot slot : BoardPlay.SLOTS) {
			if (hunter.equals(slot.hunter)) {
				return slot;
			}
		}
		return null;
	}
}
