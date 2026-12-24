package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.net.AtBlock;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * 獵令: one beast a week, by the calendar outside the game, with a name of its own and something no other of its kind has
 * ({@link WritTwist}). It is the same for everyone in the same week; how frenzied it is goes by the hunter. Going after it
 * costs nothing and may be tried until it is down, and it pays once. Last week's stays up beside this week's, and the kinds
 * come round in turn, so nobody misses one for good.
 */
public record Writ(int week, HuntSpawns.Rule quarry, WritTwist twist, int name) {
	/** How many names there are, and what one pays: shards, enough for two hearts of any kind, and salt. */
	public static final int NAMES = 12;
	public static final int SHARDS = 10;
	public static final int SALT = 1000;
	/** How many of them done are worth remembering. */
	public static final int MANY = 10;

	/** On a beast, the week of the writ it is the quarry of. */
	private static final AttachmentType<Integer> ON = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("writ"), builder -> builder
		.persistent(Codec.INT)
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_INT, Synced.Reach.ALL);

	/** The writs a hunter has been paid for: the last few weeks of them, and how many there have been. */
	public record Done(List<Integer> weeks, int count) {
		public static final Done NONE = new Done(List.of(), 0);
		public static final Codec<Done> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.listOf().optionalFieldOf("weeks", List.of()).forGetter(Done::weeks),
			Codec.INT.optionalFieldOf("count", 0).forGetter(Done::count)
		).apply(i, Done::new));
		public static final StreamCodec<ByteBuf, Done> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Done::weeks, ByteBufCodecs.VAR_INT, Done::count, Done::new);
		private static final int KEPT = 8;

		Done with(final int week) {
			List<Integer> all = new ArrayList<>(this.weeks);
			all.add(week);
			return new Done(List.copyOf(all.subList(Math.max(0, all.size() - KEPT), all.size())), this.count + 1);
		}
	}

	public static final AttachmentType<Done> DONE = Synced.of(AttachmentRegistry.<Done>create(Mistinn.id("writs_done"), builder -> builder
		.persistent(Done.CODEC)
		.copyOnDeath()
		.syncWith(Done.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), Done.STREAM_CODEC, Synced.Reach.SELF);

	/** Which week a day is in, by its number since the first of 1970: they begin on Mondays. */
	public static int week(final long day) {
		return (int) Math.floorDiv(day + 3, 7);
	}

	/** This week, the same everywhere. */
	public static int now() {
		return week(LocalDate.now(ZoneOffset.UTC).toEpochDay());
	}

	/** The writ of a week. Every kind has its turn before any comes again. */
	public static Writ of(final int week) {
		List<HuntSpawns.Rule> kinds = new ArrayList<>(HuntSpawns.rules());
		Collections.shuffle(kinds, new Random(Math.floorDiv(week, kinds.size()) * 7919L + 31L));
		Random random = new Random(week * 104729L + 17L);
		return new Writ(week, kinds.get(Math.floorMod(week, kinds.size())), WritTwist.values()[random.nextInt(WritTwist.values().length)], random.nextInt(NAMES));
	}

	/** What the beast is called. */
	public Component called(final Component kind) {
		return Component.translatable("writ.mistinn.name." + this.name, kind);
	}

	/** How frenzied it is for a hunter of this log: the furthest open to them, and never less than the first level. */
	public int level(final HuntLog.Log log) {
		int open = Frenzy.open(log, net.minecraft.world.entity.EntityType.getKey(this.quarry.type()).getPath());
		int most = log.lines().values().stream().mapToInt(HuntLog.Line::frenzy).max().orElse(0);
		return Math.clamp(Math.max(open, most - Frenzy.BEHIND), 1, Frenzy.MOST);
	}

	public static boolean done(final Player hunter, final int week) {
		return hunter.getAttachedOrElse(DONE, Done.NONE).weeks().contains(week);
	}

	/** Makes this beast, just called, the quarry of the writ. */
	public void put(final GreatBeast beast) {
		beast.setAttached(ON, this.week);
		this.twist.make(beast);
		beast.named();
	}

	/** Whether this beast is some writ's quarry with this twist. */
	static boolean twisted(final GreatBeast beast, final WritTwist twist) {
		Integer week = beast.getAttached(ON);
		return week != null && of(week).twist() == twist;
	}

	/** What this beast is called: by its writ, if it is the quarry of one. */
	static Component named(final GreatBeast beast, final Component kind) {
		Integer week = beast.getAttached(ON);
		return week == null ? kind : of(week).called(kind);
	}

	/** The week whose writ this beast is the quarry of, or null. */
	static @Nullable Integer week(final GreatBeast beast) {
		return beast.getAttached(ON);
	}

	/** Pays a hunter for the writ of this week, its quarry brought down, once: the salt now, and the shards with the rest of what it leaves. */
	static void paid(final ServerPlayer hunter, final int week, final List<ItemStack> drawn) {
		if (done(hunter, week)) {
			return;
		}
		Done done = hunter.getAttachedOrElse(DONE, Done.NONE).with(week);
		hunter.setAttached(DONE, done);
		AchievementService.grant(hunter, Achievement.WRIT_DONE);
		if (done.count() >= MANY) {
			AchievementService.grant(hunter, Achievement.WRIT_TEN);
		}
		SaltService.share(hunter, SALT);
		drawn.add(new ItemStack(HuntItems.CORE_SHARD, SHARDS));
		hunter.sendSystemMessage(Component.translatable("message.mistinn.writ.paid", SALT).withStyle(ChatFormatting.GOLD));
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(AskPayload.TYPE, AskPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AskPayload.TYPE, (payload, context) -> {
			ServerPlayer hunter = context.player();
			boolean near = AtBlock.is(hunter, payload.ledger(), Departure.AT, HuntBlocks.HUNTERS_LEDGER);
			Departure.refuse(hunter, near ? ask(hunter, payload.ledger(), payload.week()) : Departure.Result.AWAY);
		});
	}

	/** Goes after the quarry of this week's writ or last week's, or says why not. */
	public static Departure.Result ask(final ServerPlayer hunter, final BlockPos ledger, final int week) {
		if (hunter.level().dimension() != Level.OVERWORLD || hunter.level().getDifficulty() == Difficulty.PEACEFUL) {
			return Departure.Result.ELSEWHERE;
		}
		if (week > now() || week < now() - 1 || done(hunter, week)) {
			return Departure.Result.UNKNOWN;
		}
		if (HuntTrip.on(hunter)) {
			return Departure.Result.BUSY;
		}
		Writ writ = of(week);
		HuntTrip.begin(hunter, ledger, writ, writ.level(HuntLog.get(hunter)));
		return Departure.Result.GONE;
	}

	/** A hunter goes after the quarry of this week's writ, from the ledger at this place. */
	public record AskPayload(BlockPos ledger, int week) implements CustomPacketPayload {
		public static final Type<AskPayload> TYPE = new Type<>(Mistinn.id("writ_ask"));
		public static final StreamCodec<ByteBuf, AskPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, AskPayload::ledger, ByteBufCodecs.VAR_INT, AskPayload::week, AskPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}
