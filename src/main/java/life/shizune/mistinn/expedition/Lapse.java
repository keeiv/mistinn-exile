package life.shizune.mistinn.expedition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * 斷線: a hunter whose line drops in a ground gets the time they were gone back, up to three minutes over the whole
 * expedition. Past that the clock runs on as it always has, so logging out is still no way to wait a ground out.
 */
public final class Lapse {
	/** The most time one expedition gives back: three minutes. */
	public static final long GRACE = 20L * 60L * 3L;

	/** When the hunter dropped out (0 while they are here), and how much this expedition has already given back. */
	public record Gone(long since, long given) {
		static final Gone NONE = new Gone(0L, 0L);
		static final Codec<Gone> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("since").forGetter(Gone::since),
			Codec.LONG.fieldOf("given").forGetter(Gone::given)
		).apply(i, Gone::new));
	}

	/** Kept across sessions but not through death, which ends the expedition. */
	private static final AttachmentType<Gone> GONE = AttachmentRegistry.<Gone>create(Mistinn.id("expedition_lapse"), builder -> builder.persistent(Gone.CODEC));

	private Lapse() {
	}

	/** Loads the class, so the attachment is known before anyone joins. */
	static void init() {
	}

	/** A hunter sets out: nothing has been given back yet. */
	static void setOut(final ServerPlayer player) {
		player.removeAttached(GONE);
	}

	/** A hunter in a ground drops out: their place there is held for as long as they may still be given back. */
	public static void dropped(final ServerPlayer player, final Expedition.Away away) {
		MinecraftServer server = player.level().getServer();
		long now = server.overworld().getGameTime();
		Gone gone = player.getAttachedOrElse(GONE, Gone.NONE);
		player.setAttached(GONE, new Gone(now, gone.given()));
		Expedition.Ground standing = Expedition.ground(server, away.ground());
		if (standing.inside().containsKey(player.getUUID())) {
			Expedition.set(server, away.ground(), standing.in(player.getUUID(), away.ends() + GRACE - gone.given()));
		}
	}

	/** A hunter is back in the ground they left: what they were gone, or what is left of the grace, goes onto their clock. */
	public static Expedition.Away returned(final ServerPlayer player, final Expedition.Away away) {
		Gone gone = player.getAttachedOrElse(GONE, Gone.NONE);
		if (gone.since() == 0L) {
			return away;
		}
		MinecraftServer server = player.level().getServer();
		long back = owed(server.overworld().getGameTime() - gone.since(), gone.given());
		player.setAttached(GONE, new Gone(0L, gone.given() + back));
		Expedition.Away now = new Expedition.Away(away.ground(), away.from(), away.ends() + back, away.serial(), away.leaving());
		player.setAttached(Expedition.AWAY, now);
		Expedition.Ground standing = Expedition.ground(server, away.ground());
		if (standing.inside().containsKey(player.getUUID())) {
			Expedition.set(server, away.ground(), standing.in(player.getUUID(), now.ends()));
		}
		if (back >= 20L) {
			player.sendSystemMessage(Component.translatable("message.mistinn.expedition.returned", back / 20L).withStyle(ChatFormatting.AQUA));
		}
		return now;
	}

	/** What comes back for so long gone, when this expedition has given so much back already. */
	public static long owed(final long gone, final long given) {
		return Math.clamp(gone, 0L, Math.max(0L, GRACE - given));
	}
}
