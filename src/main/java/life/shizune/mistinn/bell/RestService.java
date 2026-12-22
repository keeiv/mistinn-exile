package life.shizune.mistinn.bell;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.registry.MistinnAttachments;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * 床與金鐘: the bell is strong and rare, the bed gentle and there every night. Whichever a hunter rested at last brings them
 * back, and the death screen lets them take the other. A night slept through mends a little by itself and has every bell
 * ready for them sooner.
 */
public final class RestService {
	/** How much sooner every bell rings again for a hunter who slept a night through. */
	public static final long NIGHT_MS = TimeUnit.MINUTES.toMillis(10);
	/** How long a hunter mended by a one-time bell waits before another of them can mend. */
	public static final long ONE_TIME_MS = TimeUnit.MINUTES.toMillis(20);
	/** The share of a whole part a night's sleep gives back to each part that can mend by itself. */
	public static final float NIGHT_SHARE = 1.0F / 3.0F;
	/** The night is over within this many ticks of the clock's morning. */
	private static final long MORNING = 100L;
	private static final long DAY = 24000L;

	/** The hunter chooses, on the death screen, where to come back: the bed, or the bell. */
	public record WakePayload(boolean bed) implements CustomPacketPayload {
		public static final Type<WakePayload> TYPE = new Type<>(Mistinn.id("wake"));
		public static final StreamCodec<ByteBuf, WakePayload> CODEC = ByteBufCodecs.BOOL.map(WakePayload::new, WakePayload::bed);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private RestService() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(WakePayload.TYPE, WakePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(WakePayload.TYPE, (payload, context) -> choose(context.player(), payload.bed()));
		ServerPlayerEvents.JOIN.register(RestService::refresh);
		EntitySleepEvents.STOP_SLEEPING.register((entity, pos) -> {
			if (entity instanceof ServerPlayer player && player.isSleepingLongEnough() && morning(player.level())) {
				slept(player);
			}
		});
	}

	public static Rest get(final ServerPlayer player) {
		return player.getAttachedOrElse(MistinnAttachments.REST, Rest.NONE);
	}

	static void set(final ServerPlayer player, final Rest rest) {
		if (!rest.equals(get(player))) {
			player.setAttached(MistinnAttachments.REST, rest);
		}
	}

	/** Whether the hunter's bell comes before their bed. */
	public static boolean bellFirst(final ServerPlayer player) {
		return player.hasAttached(MistinnAttachments.BELL) && !get(player).bedLast();
	}

	/** A bed or an anchor took the hunter in: from now on it brings them back before the bell does. */
	public static void bed(final ServerPlayer player, final GlobalPos at) {
		boolean over = bellFirst(player);
		set(player, get(player).withBed(Optional.of(at), true));
		if (over) {
			player.sendSystemMessage(Component.translatable("message.mistinn.bed.last"), false);
		}
	}

	/** What the game says of the hunter's bed now: a broken one, or a place no bed gave, is none. */
	static Rest refresh(final ServerPlayer player) {
		Rest rest = get(player);
		Rest now = rest.withBed(Optional.ofNullable(bedOf(player)), rest.bedLast());
		set(player, now);
		return now;
	}

	private static @Nullable GlobalPos bedOf(final ServerPlayer player) {
		ServerPlayer.RespawnConfig config = player.getRespawnConfig();
		return config == null || config.forced() ? null : config.respawnData().globalPos();
	}

	/** The choice made on the death screen; it means nothing from someone alive, or without both to choose from. */
	public static void choose(final ServerPlayer player, final boolean bed) {
		if (!player.isDeadOrDying() || !player.hasAttached(MistinnAttachments.BELL)) {
			return;
		}
		Rest rest = refresh(player);
		if (rest.bed().isPresent()) {
			set(player, rest.withBed(rest.bed(), bed));
		}
	}

	// ── A night's sleep ───────────────────────────────────────────

	private static boolean morning(final ServerLevel level) {
		return Math.floorMod(level.getOverworldClockTime(), DAY) < MORNING;
	}

	/** A night slept through: each part that can mend by itself does, a little, and every bell is ready sooner. */
	static void slept(final ServerPlayer player) {
		sooner(player);
		life.shizune.mistinn.food.HungerCap.settle(player);
		if (!BodyService.applies(player)) {
			return;
		}
		Body body = BodyService.get(player);
		float max = BodyService.max(player);
		for (BodyPart part : BodyPart.values()) {
			float value = body.get(part);
			if (value > 0.0F && value < max && !WoundService.drains(player, part)) {
				body = body.with(part, Math.min(max, value + max * NIGHT_SHARE));
			}
		}
		BodyService.set(player, body);
		for (BodyPart part : WoundService.knit(player)) {
			player.sendSystemMessage(Component.translatable("message.mistinn.bed.knit", WoundService.partName(part)), false);
		}
		player.sendSystemMessage(Component.translatable("message.mistinn.bed.slept", TimeUnit.MILLISECONDS.toMinutes(NIGHT_MS)), true);
	}

	/** Every bell is ready for the hunter {@link #NIGHT_MS} sooner: a night slept through, or stood through in a fog tide. */
	public static void sooner(final ServerPlayer player) {
		long now = System.currentTimeMillis();
		List<Long> nights = new ArrayList<>(get(player).nights());
		nights.removeIf(at -> now - at >= BellBlockEntity.COOLDOWN_MS);
		nights.add(now);
		set(player, get(player).withNights(nights));
	}

	/** What is left of a wait that began at {@code since} and lasts {@code length}, with the nights slept since taken off it. */
	static long left(final ServerPlayer player, final long since, final long length, final long now) {
		long slept = get(player).nights().stream().filter(at -> at > since).count();
		return Math.max(0L, since + length - slept * NIGHT_MS - now);
	}

	/** Whether a one-time bell can mend the hunter now: one after another in a fight, they cannot. */
	static boolean oneTimeMends(final ServerPlayer player, final long now) {
		return left(player, get(player).mended(), ONE_TIME_MS, now) == 0L;
	}

	// ── The bell ──────────────────────────────────────────────────

	/** Whether this very bell is the one that would bring the hunter back now. */
	static boolean bound(final ServerPlayer player, final GlobalPos bell, final boolean oneTime) {
		return bell.equals(player.getAttached(MistinnAttachments.BELL)) && bellFirst(player)
			&& player.getAttachedOrElse(MistinnAttachments.ONE_TIME_BELL, false) == oneTime;
	}

	/** Binds the hunter to a bell, which now comes before the bed. A one-time bell remembers what it stands in front of. */
	static void bind(final ServerPlayer player, final GlobalPos bell, final boolean oneTime) {
		Rest rest = get(player);
		if (!oneTime) {
			rest = rest.withBefore(Optional.empty(), false);
		} else if (!player.getAttachedOrElse(MistinnAttachments.ONE_TIME_BELL, false)) {
			rest = rest.withBefore(Optional.ofNullable(player.getAttached(MistinnAttachments.BELL)), rest.bedLast());
		}
		set(player, rest.withBed(rest.bed(), false));
		player.setAttached(MistinnAttachments.BELL, bell);
		if (oneTime) {
			player.setAttached(MistinnAttachments.ONE_TIME_BELL, true);
		} else {
			player.removeAttached(MistinnAttachments.ONE_TIME_BELL);
		}
	}

	/** The hunter's bell is gone or spent: what it stood in front of holds again. True when that is another bell. */
	static boolean release(final ServerPlayer player) {
		Rest rest = get(player);
		player.removeAttached(MistinnAttachments.ONE_TIME_BELL);
		if (rest.before().isPresent()) {
			player.setAttached(MistinnAttachments.BELL, rest.before().get());
		} else {
			player.removeAttached(MistinnAttachments.BELL);
		}
		set(player, rest.withBefore(Optional.empty(), false).withBed(rest.bed(), rest.bedLast() || rest.bedBefore()));
		return rest.before().isPresent();
	}

	/** An anchor used again says nothing by itself: when the bell had come first since, it takes the hunter back. */
	public static void anchor(final ServerPlayer player, final BlockPos pos) {
		GlobalPos here = GlobalPos.of(player.level().dimension(), pos);
		if (here.equals(bedOf(player)) && bellFirst(player)) {
			bed(player, here);
		}
	}
}
