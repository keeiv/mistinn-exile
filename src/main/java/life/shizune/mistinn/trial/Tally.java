package life.shizune.mistinn.trial;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** How far a hunter has come with each challenge that is counted ({@link Trial#goal}), kept with them and known to their client. */
public final class Tally {
	private static final StreamCodec<ByteBuf, Map<String, Integer>> STREAM_CODEC = ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT);

	private static final AttachmentType<Map<String, Integer>> COUNTS = Synced.of(AttachmentRegistry.<Map<String, Integer>>create(Mistinn.id("trial_tally"), builder -> builder
		.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT))
		.copyOnDeath()
		.syncWith(STREAM_CODEC, AttachmentSyncPredicate.targetOnly())), STREAM_CODEC, Synced.Reach.SELF);
	/** What has been done once toward the challenges that ask for one of each: a weapon's branch, a kind's crown, a name. */
	private static final AttachmentType<List<String>> MARKS = AttachmentRegistry.<List<String>>create(Mistinn.id("trial_marks"), builder -> builder
		.persistent(Codec.STRING.listOf())
		.copyOnDeath());

	private static final String BEGUN = "begun";

	private Tally() {
	}

	static void register() {
		java.util.Objects.requireNonNull(COUNTS);
	}

	public static int of(final Player player, final Trial trial) {
		return Math.min(trial.goal, player.getAttachedOrElse(COUNTS, Map.of()).getOrDefault(trial.id, 0));
	}

	/** Puts the count where it is now; the challenge is met when that is far enough. */
	public static void set(final ServerPlayer player, final Trial trial, final int count) {
		int had = of(player, trial);
		if (count != had) {
			Map<String, Integer> counts = new HashMap<>(player.getAttachedOrElse(COUNTS, Map.of()));
			if (count <= 0) {
				counts.remove(trial.id);
			} else {
				counts.put(trial.id, Math.min(count, trial.goal));
			}
			player.setAttached(COUNTS, Map.copyOf(counts));
		}
		if (count >= trial.goal) {
			Trials.met(player, trial);
			return;
		}
		Component news = news(trial, had, count);
		if (news != null && !Trials.has(player, trial)) {
			// how far along is read in passing; a long row gone is worth being able to read again
			player.sendSystemMessage(news, count > had);
		}
	}

	/** How much further along is worth a word: each of a few, and a quarter of the way for the long ones. */
	private static int stride(final Trial trial) {
		return trial.goal < 20 ? 1 : trial.goal / 4;
	}

	/** What the hunter is told when a count goes from one number to another, or null for what is not worth a word. */
	public static @Nullable Component news(final Trial trial, final int had, final int count) {
		int stride = stride(trial);
		if (trial.goal <= 1 || trial.road == null || had / stride == count / stride) {
			return null;
		}
		return count > had ? Component.translatable("message.mistinn.trial.along", Component.translatable(trial.key()), trial.progress(count)).withStyle(ChatFormatting.AQUA)
			: Component.translatable("message.mistinn.trial.broken", Component.translatable(trial.key()), trial.progress(had)).withStyle(ChatFormatting.GRAY);
	}

	static void add(final ServerPlayer player, final Trial trial, final int more) {
		if (!Trials.has(player, trial)) {
			set(player, trial, of(player, trial) + more);
		}
	}

	/** A row broken off: back to nothing, unless it was long enough already. */
	static void lose(final ServerPlayer player, final Trial trial) {
		if (of(player, trial) > 0 && !Trials.has(player, trial)) {
			set(player, trial, 0);
		}
	}

	/** One more of what a challenge asks for one each of; the same twice is once. */
	static void mark(final ServerPlayer player, final Trial trial, final String what) {
		String mark = trial.id + ":" + what;
		List<String> marks = player.getAttachedOrElse(MARKS, List.of());
		if (!marks.contains(mark)) {
			marks = new ArrayList<>(marks);
			marks.add(mark);
			player.setAttached(MARKS, List.copyOf(marks));
		}
		set(player, trial, marks(player, trial));
	}

	/** Forgets every mark toward a challenge that wants them in a row. */
	static void unmark(final ServerPlayer player, final Trial trial) {
		List<String> marks = player.getAttachedOrElse(MARKS, List.of());
		if (marks(player, trial) > 0) {
			player.setAttached(MARKS, marks.stream().filter(mark -> !mark.startsWith(trial.id + ":")).toList());
		}
		lose(player, trial);
	}

	private static int marks(final ServerPlayer player, final Trial trial) {
		return (int) player.getAttachedOrElse(MARKS, List.of()).stream().filter(mark -> mark.startsWith(trial.id + ":")).count();
	}

	/** Whether this is the first time the hunter is counted for at all; from now on it is not. */
	static boolean first(final ServerPlayer player) {
		List<String> marks = player.getAttachedOrElse(MARKS, List.of());
		if (marks.contains(BEGUN)) {
			return false;
		}
		marks = new ArrayList<>(marks);
		marks.add(BEGUN);
		player.setAttached(MARKS, List.copyOf(marks));
		return true;
	}

	/** Nothing counted yet: for tests, and with every achievement forgotten. */
	public static void clear(final ServerPlayer player) {
		player.removeAttached(COUNTS);
		player.removeAttached(MARKS);
	}
}
