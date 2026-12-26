package life.shizune.mistinn.nemesis;

import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Where a hunter's nemesis is, told to that hunter's own maps: where it stands while it is in the world, else where it
 * was last seen, and before that where it felled them.
 */
public final class NemesisMark {
	/** How often the mark is brought up to date, and how far it has to have moved, in blocks. */
	private static final int EVERY = 20;
	private static final int MOVED = 3;

	/** Known only to the hunter whose it is; worked out afresh when they join. */
	public static final AttachmentType<GlobalPos> MARK = Synced.of(AttachmentRegistry.<GlobalPos>create(Mistinn.id("nemesis_mark"), builder -> builder
		.syncWith(GlobalPos.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), GlobalPos.STREAM_CODEC, Synced.Reach.SELF);

	private NemesisMark() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % EVERY == 0) {
				server.getPlayerList().getPlayers().forEach(player -> update(server, player));
			}
		});
	}

	/** Brings one hunter's mark up to date. */
	public static void update(final MinecraftServer server, final ServerPlayer player) {
		NemesisService.Foe foe = NemesisService.of(server, player.getUUID());
		if (foe == null) {
			player.removeAttached(MARK);
			return;
		}
		GlobalPos was = player.getAttached(MARK);
		Entity creature = find(server, foe.creature());
		if (creature != null) {
			if (was == null || !was.isCloseEnough(creature.level().dimension(), creature.blockPosition(), MOVED)) {
				player.setAttached(MARK, GlobalPos.of(creature.level().dimension(), creature.blockPosition()));
			}
		} else if (was == null) {
			player.setAttached(MARK, foe.grave());
		}
	}

	private static @org.jspecify.annotations.Nullable Entity find(final MinecraftServer server, final UUID creature) {
		for (ServerLevel level : server.getAllLevels()) {
			Entity entity = level.getEntity(creature);
			if (entity != null) {
				return entity;
			}
		}
		return null;
	}
}
