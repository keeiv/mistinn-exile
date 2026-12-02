package life.shizune.mistinn.story;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import static life.shizune.mistinn.story.StoryAnchor.card;
import static life.shizune.mistinn.story.StoryService.CardPayload;
import static life.shizune.mistinn.story.StoryService.hunters;
import static life.shizune.mistinn.story.StoryService.now;

/** Story cards held back until the hunter is out of danger, and shown one at a time. */
public final class StoryCards {
	private StoryCards() {
	}

	/** A card for a teammate who is fighting waits until they are not; at most this long. */
	private static final int CARD_WAIT = 3600;

	/** Between one waiting card and the next. */
	private static final int CARD_GAP = 160;

	/** A card waiting for a hunter: which, and since when. */
	private record Waiting(String card, long since) {
	}

	static final Map<UUID, ArrayDeque<Waiting>> WAITING = new HashMap<>();

	static final Map<UUID, Long> LAST_CARD = new HashMap<>();

	/** How many cards wait for a hunter, for tests. */
	public static int waiting(final ServerPlayer player) {
		ArrayDeque<Waiting> queue = WAITING.get(player.getUUID());
		return queue == null ? 0 : queue.size();
	}

	static void cardWhenCalm(final ServerPlayer player, final String card) {
		WAITING.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>()).add(new Waiting(card, player.level().getGameTime()));
	}

	/** Cards held back for hunters who were fighting: shown once they are not (or after a long while regardless). */
	static void waitingCards(final MinecraftServer server) {
		long now = server.overworld().getGameTime();
		for (ServerPlayer player : hunters.apply(server)) {
			ArrayDeque<Waiting> queue = WAITING.get(player.getUUID());
			if (queue == null || queue.isEmpty() || now - LAST_CARD.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2) < CARD_GAP) {
				continue;
			}
			Waiting next = queue.peek();
			if (calm(player) || now - next.since() > CARD_WAIT) {
				queue.poll();
				LAST_CARD.put(player.getUUID(), now);
				ServerPlayNetworking.send(player, new CardPayload(next.card()));
			}
		}
	}

	/** Whether a hunter can be shown a card without it costing them: up, unhurt for a while, nothing after them. */
	private static boolean calm(final ServerPlayer player) {
		if (!player.isAlive() || life.shizune.mistinn.team.DownService.isDown(player) || player.hurtTime > 0
			|| player.tickCount - player.getLastHurtByMobTimestamp() < 100) {
			return false;
		}
		return player.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(16.0),
			mob -> mob.isAlive() && mob.getTarget() == player).isEmpty();
	}
}
