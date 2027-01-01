package life.shizune.mistinn.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;

/** What a hunter hears of the thorncrown that is about. */
public final class ThornPursuit {
	/** Which of its scores that is, by its number: transient and private to each, unlike the hunt log. */
	public static final AttachmentType<Integer> PURSUIT = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("thorn_pursuit"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())), ByteBufCodecs.VAR_INT, Synced.Reach.SELF);

	private ThornPursuit() {
	}

	/** A session cannot carry its score to another world, even across a quick reconnect. */
	static void register() {
		ThornSpoils.register();
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> handler.getPlayer().removeAttached(PURSUIT));
	}
}
