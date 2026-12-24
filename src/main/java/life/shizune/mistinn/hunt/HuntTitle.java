package life.shizune.mistinn.hunt;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 稱號: what a hunter may be called for what is in their hunt log. One is worn at a time, before the name over their head
 * and in chat, or none; it is chosen in the guide. A title is read off the log itself, so nothing else has to be kept,
 * and one worn is only shown for as long as the log still earns it.
 */
public enum HuntTitle {
	CROWNTAKER(log -> log.crowns() >= 1),
	TENFOLD(log -> log.crowns() >= 10),
	ALL_CROWNS(log -> log.crowns() >= HuntLog.crownsInAll()),
	UNSCATHED(log -> log.kinds(line -> line.unhurt() > 0) >= 1),
	TRACELESS(log -> log.kinds(line -> line.unhurt() > 0) >= 10),
	SWIFT(log -> log.kinds(HuntTitle::swift) >= 1),
	GALE(log -> log.kinds(HuntTitle::swift) >= 10),
	EVERY_QUARRY(log -> log.kinds(line -> line.quickest() > 0) >= HuntLog.crownsInAll() / 2);

	/** A hunt alone no longer than this is a swift one: four minutes. */
	public static final int SWIFT_TICKS = 4800;

	/** The title a hunter wears, by its id, or none. Seen by everyone who sees them. */
	public static final AttachmentType<String> WORN = Synced.of(AttachmentRegistry.<String>create(Mistinn.id("hunt_title"), builder -> builder
		.persistent(com.mojang.serialization.Codec.STRING)
		.copyOnDeath()
		.syncWith(ByteBufCodecs.STRING_UTF8, AttachmentSyncPredicate.all())), ByteBufCodecs.STRING_UTF8, Synced.Reach.ALL);

	private final Predicate<HuntLog.Log> earned;

	HuntTitle(final Predicate<HuntLog.Log> earned) {
		this.earned = earned;
	}

	private static boolean swift(final HuntLog.Line line) {
		return line.alone() > 0 && line.alone() <= SWIFT_TICKS;
	}

	public String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	public Component title() {
		return Component.translatable("hunt.mistinn.title." + this.id());
	}

	public boolean earned(final HuntLog.Log log) {
		return this.earned.test(log);
	}

	/** Every title this log earns, in their order. */
	public static List<HuntTitle> of(final HuntLog.Log log) {
		List<HuntTitle> all = new ArrayList<>();
		for (HuntTitle title : values()) {
			if (title.earned(log)) {
				all.add(title);
			}
		}
		return all;
	}

	/** The title this hunter wears, or null for none. */
	public static @Nullable HuntTitle worn(final Player player) {
		String id = player.getAttachedOrElse(WORN, "");
		for (HuntTitle title : values()) {
			if (title.id().equals(id)) {
				return title;
			}
		}
		return null;
	}

	/** A hunter's name with the title they wear before it, or the name alone. */
	public static Component named(final Player player, final Component name) {
		HuntTitle title = worn(player);
		return title == null ? name : Component.translatable("hunt.mistinn.titled", title.title().copy().withStyle(ChatFormatting.GOLD), name);
	}

	/** Puts on a title, or takes it off for an id that names none; one the log does not earn stays where it is. */
	public static void wear(final ServerPlayer player, final String id) {
		for (HuntTitle title : values()) {
			if (title.id().equals(id)) {
				if (title.earned(HuntLog.get(player))) {
					player.setAttached(WORN, id);
				}
				return;
			}
		}
		player.removeAttached(WORN);
	}

	/** Tells a hunter of every title one more hunt has earned them. */
	static void told(final ServerPlayer hunter, final HuntLog.Log was, final HuntLog.Log now) {
		for (HuntTitle title : values()) {
			if (title.earned(now) && !title.earned(was)) {
				hunter.sendSystemMessage(Component.translatable("message.mistinn.hunt.title", title.title()).withStyle(ChatFormatting.GOLD));
			}
		}
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(WearPayload.TYPE, WearPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(WearPayload.TYPE, (payload, context) -> wear(context.player(), payload.id()));
	}

	/** A title picked in the guide, by its id; empty for none. */
	public record WearPayload(String id) implements CustomPacketPayload {
		public static final Type<WearPayload> TYPE = new Type<>(Mistinn.id("hunt_title_wear"));
		public static final StreamCodec<ByteBuf, WearPayload> CODEC = ByteBufCodecs.stringUtf8(32).map(WearPayload::new, WearPayload::id);

		@Override
		public Type<WearPayload> type() {
			return TYPE;
		}
	}
}
