package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.registry.HuntEntities;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 狩獵紀錄: the best a hunter has done against each kind of great beast: the largest and the smallest they have brought
 * down, the quickest hunt, the quickest with no other hunter's hand in it, and how many they came out of untouched by its
 * blows and its element. A hunt is timed from the first blow
 * any hunter lands on the beast to the one that brings it down, a sleep in its lair and all. Whoever is paid for a beast
 * has it in their log; nothing done on the duel ground or out of creative hands is.
 */
public final class HuntLog {
	/** The best against one kind: sizes against its ordinary one (0 for none yet), ticks (0 for none), hunts come out of untouched,
	 * the highest frenzy brought down (0 for none) and the quickest at that level. */
	public record Line(float largest, float smallest, int quickest, int alone, int unhurt, int frenzy, int frenzied) {
		public static final Line EMPTY = new Line(0.0F, 0.0F, 0, 0, 0, 0, 0);
		public static final Codec<Line> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.FLOAT.optionalFieldOf("largest", 0.0F).forGetter(Line::largest),
			Codec.FLOAT.optionalFieldOf("smallest", 0.0F).forGetter(Line::smallest),
			Codec.INT.optionalFieldOf("quickest", 0).forGetter(Line::quickest),
			Codec.INT.optionalFieldOf("alone", 0).forGetter(Line::alone),
			Codec.INT.optionalFieldOf("unhurt", 0).forGetter(Line::unhurt),
			Codec.INT.optionalFieldOf("frenzy", 0).forGetter(Line::frenzy),
			Codec.INT.optionalFieldOf("frenzied", 0).forGetter(Line::frenzied)
		).apply(i, Line::new));
		public static final StreamCodec<ByteBuf, Line> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, Line::largest,
			ByteBufCodecs.FLOAT, Line::smallest,
			ByteBufCodecs.VAR_INT, Line::quickest,
			ByteBufCodecs.VAR_INT, Line::alone,
			ByteBufCodecs.VAR_INT, Line::unhurt,
			ByteBufCodecs.VAR_INT, Line::frenzy,
			ByteBufCodecs.VAR_INT, Line::frenzied,
			Line::new);

		/** Whether one large enough, or small enough, for a gold crown is in it. */
		public boolean crownedLarge() {
			return this.largest >= GreatBeast.GOLD_LARGE;
		}

		public boolean crownedSmall() {
			return this.smallest > 0.0F && this.smallest <= GreatBeast.GOLD_SMALL;
		}

		/** This line with one more hunt in it. */
		public Line with(final float size, final int ticks, final boolean solo, final boolean scratched) {
			return new Line(Math.max(this.largest, size), this.smallest <= 0.0F ? size : Math.min(this.smallest, size),
				quicker(this.quickest, ticks), solo ? quicker(this.alone, ticks) : this.alone, this.unhurt + (scratched ? 0 : 1), this.frenzy, this.frenzied);
		}

		/** This line with one taken alive in it: there is only its size to go by. */
		Line taken(final float size) {
			return new Line(Math.max(this.largest, size), this.smallest <= 0.0F ? size : Math.min(this.smallest, size), this.quickest, this.alone, this.unhurt, this.frenzy, this.frenzied);
		}

		/** This line with a frenzied one of this level brought down in so many ticks: a higher level's time takes the place of a lower's. */
		Line frenzied(final int level, final int ticks) {
			if (level <= 0 || level < this.frenzy) {
				return this;
			}
			return new Line(this.largest, this.smallest, this.quickest, this.alone, this.unhurt, level, level > this.frenzy ? ticks : quicker(this.frenzied, ticks));
		}

		private static int quicker(final int was, final int ticks) {
			return was <= 0 ? ticks : Math.min(was, ticks);
		}
	}

	/** A hunter's whole log, by the last part of each kind's id. */
	public record Log(Map<String, Line> lines) {
		public static final Log EMPTY = new Log(Map.of());
		public static final Codec<Log> CODEC = Codec.unboundedMap(Codec.STRING, Line.CODEC).xmap(Log::new, Log::lines);
		public static final StreamCodec<ByteBuf, Log> STREAM_CODEC = ByteBufCodecs.<ByteBuf, String, Line, Map<String, Line>>map(HashMap::new,
			ByteBufCodecs.STRING_UTF8, Line.STREAM_CODEC).map(Log::new, log -> new HashMap<>(log.lines()));

		public Log {
			lines = Map.copyOf(lines);
		}

		/** What is kept of one kind: empty when none has been brought down. */
		public Line line(final String kind) {
			return this.lines.getOrDefault(kind, Line.EMPTY);
		}

		public Log with(final String kind, final Line line) {
			Map<String, Line> next = new HashMap<>(this.lines);
			next.put(kind, line);
			return new Log(next);
		}

		/** How many kinds have a line like this. */
		public int kinds(final Predicate<Line> such) {
			return (int) this.lines.values().stream().filter(such).count();
		}

		/** How many gold crowns are in it, of either end. */
		public int crowns() {
			return this.lines.values().stream().mapToInt(line -> (line.crownedLarge() ? 1 : 0) + (line.crownedSmall() ? 1 : 0)).sum();
		}
	}

	/** On a beast being hunted: when the first blow landed on it, and whom it has drawn blood from since. */
	public record Trail(long began, Set<UUID> scratched) {
		public static final Codec<Trail> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("began").forGetter(Trail::began),
			UUIDUtil.STRING_CODEC.listOf().optionalFieldOf("scratched", List.of()).forGetter(trail -> List.copyOf(trail.scratched()))
		).apply(i, (began, scratched) -> new Trail(began, Set.copyOf(scratched))));
	}

	/** Kept through death, and known to the hunter's own client for the guide. */
	public static final AttachmentType<Log> LOG = Synced.of(AttachmentRegistry.<Log>create(Mistinn.id("hunt_log"), builder -> builder
		.persistent(Log.CODEC)
		.copyOnDeath()
		.syncWith(Log.STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), Log.STREAM_CODEC, Synced.Reach.SELF);
	public static final AttachmentType<Trail> TRAIL = AttachmentRegistry.create(Mistinn.id("hunt_trail"), builder -> builder.persistent(Trail.CODEC));

	private HuntLog() {
	}

	public static Log get(final Player player) {
		return player.getAttachedOrElse(LOG, Log.EMPTY);
	}

	/** Whether the log keeps a line for this kind: every great beast there is. */
	public static boolean keeps(final EntityType<?> type) {
		return HuntKinds.of(type) != null || type == HuntEntities.CINDERBACK || type == HuntEntities.GRINDMAW;
	}

	/** How many gold crowns there are to be had: one of either end for each kind. */
	public static int crownsInAll() {
		return 2 * (HuntKinds.all().size() + 2);
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof GreatBeast beast && source.getEntity() instanceof ServerPlayer) {
				trail(beast);
			} else if (entity instanceof ServerPlayer hunter && source.getEntity() instanceof GreatBeast beast && taken > 0.0F) {
				scratched(beast, hunter);
			}
		});
	}

	/** The trail of this beast, begun now if no blow had landed on it. */
	static Trail trail(final GreatBeast beast) {
		Trail trail = beast.getAttached(TRAIL);
		if (trail == null) {
			trail = new Trail(beast.level().getGameTime(), Set.of());
			beast.setAttached(TRAIL, trail);
		}
		return trail;
	}

	/** Someone its element has caught: fire and poison bite later, and name nobody when they do. */
	static void caught(final @Nullable GreatBeast beast, final LivingEntity victim) {
		if (beast != null && victim instanceof ServerPlayer hunter) {
			scratched(beast, hunter);
		}
	}

	private static void scratched(final GreatBeast beast, final ServerPlayer hunter) {
		Trail trail = trail(beast);
		if (!trail.scratched().contains(hunter.getUUID())) {
			Set<UUID> all = new HashSet<>(trail.scratched());
			all.add(hunter.getUUID());
			beast.setAttached(TRAIL, new Trail(trail.began(), Set.copyOf(all)));
		}
	}

	/** A beast this hunter is paid for goes into their log; they are told what of it is a best, once there is one to beat. */
	static void brought(final ServerPlayer hunter, final Kill kill) {
		if (hunter.isCreative()) {
			return;
		}
		Log log = get(hunter);
		Line was = log.line(kill.kind());
		Line now = kill.caught() ? was.taken(kill.size()) : was.with(kill.size(), kill.ticks(), kill.solo(), kill.scratched());
		// one easier than the hardest they have beaten says nothing about how quickly that one falls
		if (kill.frenzy() > 0 && kill.frenzy() >= was.frenzy()) {
			now = now.frenzied(Frenzy.beaten(log, kill.kind(), kill.frenzy()), kill.ticks());
		}
		Log next = log.with(kill.kind(), now);
		hunter.setAttached(LOG, next);
		BeastSize.counted(hunter, kill.kind(), was, now);
		HuntTitle.told(hunter, log, next);
		Frenzy.told(hunter, log, next, kill);
		HuntMark.remembered(hunter, now);
		HuntPlaque.told(hunter, kill, was, now);
		if (was.quickest() <= 0) {
			return;
		}
		List<Component> bests = new ArrayList<>();
		if (now.largest() > was.largest()) {
			bests.add(Component.translatable("message.mistinn.hunt.best.largest"));
		}
		if (now.smallest() < was.smallest()) {
			bests.add(Component.translatable("message.mistinn.hunt.best.smallest"));
		}
		if (now.quickest() < was.quickest()) {
			bests.add(Component.translatable("message.mistinn.hunt.best.quickest", time(now.quickest())));
		}
		if (now.unhurt() == 1 && was.unhurt() == 0) {
			bests.add(Component.translatable("message.mistinn.hunt.best.unhurt"));
		}
		if (!bests.isEmpty()) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.hunt.best",
				ComponentUtils.formatList(bests, Component.translatable("list.mistinn.comma"), best -> best)).withStyle(ChatFormatting.AQUA));
		}
	}

	/** A hunt's length as a clock shows it: minutes and seconds. */
	public static String time(final int ticks) {
		int seconds = Math.max(1, ticks / 20);
		return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
	}
}
