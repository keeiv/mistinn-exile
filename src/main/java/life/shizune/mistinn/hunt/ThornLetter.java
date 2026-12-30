package life.shizune.mistinn.hunt;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.trial.Trials;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;

/** An unsigned letter kept out of the wild and the ledger, so the last crown never requires itself. */
public final class ThornLetter {
	public static final String KIND = "thorncrown";

	/** Which of its scores a hunter hears, by its number: transient and private to each, unlike the hunt log. */
	public static final AttachmentType<Integer> PURSUIT = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("thorn_pursuit"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())), ByteBufCodecs.VAR_INT, Synced.Reach.SELF);

	private ThornLetter() {
	}

	/** A session cannot carry its score to another world, even across a quick reconnect. */
	static void register() {
		ThornSpoils.register();
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> handler.getPlayer().removeAttached(PURSUIT));
	}

	public static boolean open(final ServerPlayer hunter) {
		return WorldMode.of(hunter.level().getServer()) == WorldMode.STORY && Trials.complete(hunter);
	}

	static Departure.Result accept(final ServerPlayer hunter, final BlockPos ledger, final int level, final boolean chain) {
		if (level != 0 || chain || !open(hunter)) {
			return Departure.Result.CLOSED;
		}
		if (HuntTrip.on(hunter)) {
			return Departure.Result.BUSY;
		}
		HuntSpawns.Rule rule = new HuntSpawns.Rule(HuntEntities.THORNCROWN, (world, player) -> false, HuntSpawns.Arrival.ROAM);
		HuntTrip.begin(hunter, ledger, rule, 0, 0, false);
		return Departure.Result.GONE;
	}
}
