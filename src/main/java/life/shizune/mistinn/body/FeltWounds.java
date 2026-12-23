package life.shizune.mistinn.body;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * 看得出來的傷: which parts of a hunter's body are felt, told to everyone who sees them, so a wound shows in how they stand
 * and walk and a teammate can tell who needs a hand. What painkillers hide does not show; a lost limb and an iron one are
 * seen for what they are already.
 */
public final class FeltWounds {
	/** A bit for each part badly hurt by {@link BodyPart#ordinal()}, and one {@link #OUT} bits up for each that has given out; none when nothing is felt. */
	public static final AttachmentType<Integer> FELT = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("felt_wounds"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);
	public static final int OUT = 6;
	/** A part with less than this share of its health left is badly hurt. */
	public static final float BAD = 0.4F;
	private static final int EVERY = 5;

	private FeltWounds() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % EVERY == 0) {
				server.getPlayerList().getPlayers().forEach(FeltWounds::tell);
			}
		});
	}

	/** Tells those who see this hunter what they feel now, if it has changed. */
	public static void tell(final ServerPlayer player) {
		int felt = of(player);
		if (felt == player.getAttachedOrElse(FELT, 0)) {
			return;
		}
		if (felt == 0) {
			player.removeAttached(FELT);
		} else {
			player.setAttached(FELT, felt);
		}
	}

	/** What this hunter feels of their own body now. */
	public static int of(final Player player) {
		if (!BodyService.applies(player) || !player.isAlive()) {
			return 0;
		}
		Body body = UsableBody.of(player);
		int gone = LostLimbs.mask(player);
		int felt = 0;
		for (BodyPart part : BodyPart.values()) {
			if (LostLimbs.lost(gone, part)) {
				continue;
			}
			if (body.destroyed(part)) {
				felt |= 1 << part.ordinal() + OUT;
			} else if (UsableBody.share(player, body, part) < BAD) {
				felt |= 1 << part.ordinal();
			}
		}
		return felt;
	}
}
