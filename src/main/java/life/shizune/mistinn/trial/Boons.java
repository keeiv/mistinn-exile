package life.shizune.mistinn.trial;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.board.Board;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.skill.SkillService;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Which of the challenges' skills ({@link Boon}) a hunter has in use: those they have earned and not laid aside. In a
 * practice world, where every hunter stands alike, none. What each does is in the class of what it changes: blows
 * ({@link BoonBlows}), harm ({@link BoonGuards}) and footing ({@link BoonSteps}).
 */
public final class Boons {
	/** Those in use, one bit each; the client asks the same question of the same number. */
	private static final AttachmentType<Integer> IN_USE = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("boons"), builder -> builder
		.copyOnDeath()
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())), ByteBufCodecs.VAR_INT, Synced.Reach.SELF);
	/** Those laid aside, by their ids. */
	private static final AttachmentType<List<String>> ASIDE = AttachmentRegistry.<List<String>>create(Mistinn.id("boons_aside"), builder -> builder
		.persistent(Codec.STRING.listOf())
		.copyOnDeath());
	/** What 圖外 puts on top of every stat. */
	private static final int PAST_THE_EDGE = 2;

	private Boons() {
	}

	static void register() {
		Objects.requireNonNull(IN_USE);
		BoonBlows.register();
		BoonGuards.register();
		BoonSteps.register();
		PayloadTypeRegistry.serverboundPlay().register(TakePayload.TYPE, TakePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(TakePayload.TYPE, (payload, context) -> take(context.player(), Boon.byId(payload.boon()), payload.up()));
		ServerPlayerEvents.AFTER_RESPAWN.register(Mistinn.RISEN, (old, hunter, alive) -> refresh(hunter));
	}

	public static boolean has(final Player player, final Boon boon) {
		return (player.getAttachedOrElse(IN_USE, 0) & boon.bit()) != 0;
	}

	/** Whether this hunter has earned it, in use or not. */
	public static boolean earned(final Player player, final Boon boon) {
		return Trials.has(player, Trial.teaching(boon));
	}

	/** Whether a hunter is somewhere none of them does anything, as either side can tell. */
	public static boolean dormant(final Player player) {
		return DuelService.practice(player.level()) || Board.is(player.level());
	}

	/** Weighs again what is in use, and brings whatever hangs on it into line. */
	public static void refresh(final ServerPlayer player) {
		int now = 0;
		if (!WorldMode.of(player.level().getServer()).drill() && !Board.is(player.level())) {
			List<String> aside = player.getAttachedOrElse(ASIDE, List.of());
			for (Boon boon : Boon.values()) {
				if (!aside.contains(boon.id) && earned(player, boon)) {
					now |= boon.bit();
				}
			}
		}
		use(player, now);
	}

	private static void use(final ServerPlayer player, final int now) {
		if (now != player.getAttachedOrElse(IN_USE, 0)) {
			player.setAttached(IN_USE, now);
			SkillService.refresh(player);
			GridService.applyWeight(player);
		}
		BoonSteps.fit(player);
	}

	/** Takes one up again, or lays it aside. */
	public static void take(final ServerPlayer player, final @Nullable Boon boon, final boolean up) {
		if (boon == null || !earned(player, boon)) {
			return;
		}
		List<String> aside = new ArrayList<>(player.getAttachedOrElse(ASIDE, List.of()));
		aside.remove(boon.id);
		if (!up) {
			aside.add(boon.id);
		}
		player.setAttached(ASIDE, List.copyOf(aside));
		refresh(player);
	}

	/** Points every stat of this hunter's has beyond the chart. */
	public static int points(final Player player) {
		return has(player, Boon.PAST_THE_EDGE) ? PAST_THE_EDGE : 0;
	}

	/** For tests: these in use and no others, however they were come by. */
	public static void only(final ServerPlayer player, final Boon... boons) {
		int now = 0;
		for (Boon boon : boons) {
			now |= boon.bit();
		}
		use(player, now);
	}

	/** The client lays one aside, or takes it up. */
	public record TakePayload(String boon, boolean up) implements CustomPacketPayload {
		public static final Type<TakePayload> TYPE = new Type<>(Mistinn.id("boon"));
		public static final StreamCodec<ByteBuf, TakePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(32), TakePayload::boon,
			ByteBufCodecs.BOOL, TakePayload::up,
			TakePayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
