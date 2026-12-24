package life.shizune.mistinn.awakening;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** 游刃: for a moment after a light blow has landed a roll costs half; the hunter's own client asks too, before it rolls. */
public final class EasedRoll {
	/** How long the moment lasts, in ticks, and what is left of the roll's cost in it. */
	public static final int MOMENT = 15;
	public static final float COST = 0.5F;
	/** The world's time the moment ends. */
	public static final AttachmentType<Long> UNTIL = Synced.of(AttachmentRegistry.<Long>create(Mistinn.id("eased_roll"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.targetOnly())), ByteBufCodecs.VAR_LONG, Synced.Reach.SELF);

	private EasedRoll() {
	}

	/** Loads the class, so the attachment is known on both sides before anyone joins. */
	public static void register() {
	}

	static void give(final ServerPlayer hunter) {
		hunter.setAttached(UNTIL, hunter.level().getGameTime() + MOMENT);
	}

	/** What a roll costs this hunter now, of {@code cost}. */
	public static float cost(final Player hunter, final float cost) {
		Long until = hunter.getAttached(UNTIL);
		return until != null && hunter.level().getGameTime() <= until && Awakening.works(hunter, Trait.SLIP) ? cost * COST : cost;
	}

	/** The hunter has rolled: the moment is over. */
	public static void spend(final ServerPlayer hunter) {
		hunter.removeAttached(UNTIL);
	}
}
