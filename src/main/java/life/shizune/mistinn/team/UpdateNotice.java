package life.shizune.mistinn.team;

import com.mojang.serialization.Codec;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.registry.MistinnAttachments;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * What changed for a hunter who played before: when an update changes how an old world plays, a
 * hunter who already knew it reads a few lines about it in the chat the next time they arrive,
 * once; one who was away through many updates reads the newest few, not a wall of them. A hunter new to the world has
 * nothing to unlearn and reads none of them.
 */
public final class UpdateNotice {
	/** One update's notice: one line, {@code notice.mistinn.<id>}; the README tells the rest. */
	public record Notice(String id) {
	}

	/** What is read out on an arrival, oldest first, and how many came before it. */
	public record Reading(List<Notice> shown, int older) {
	}

	/** Every notice, oldest first. */
	public static final List<Notice> NOTICES = List.of(new Notice("coop"), new Notice("downed"), new Notice("beacons"), new Notice("quick"),
		new Notice("bags"), new Notice("enchant"), new Notice("recipes"), new Notice("bells"), new Notice("controls"), new Notice("pirates"),
		new Notice("story_shared"), new Notice("pings"), new Notice("raids"), new Notice("elites"), new Notice("tide"),
		new Notice("gear_lines"), new Notice("throwables"), new Notice("bounty"), new Notice("supply"), new Notice("rift"), new Notice("terra"),
		new Notice("achievement_tabs"), new Notice("commissions"), new Notice("expeditions"),
		new Notice("station"), new Notice("dam_vents"), new Notice("counters"), new Notice("senses"), new Notice("pressure"),
		new Notice("rift_edge"), new Notice("light"), new Notice("cunning"), new Notice("throwing"),
		new Notice("duel"), new Notice("company"), new Notice("blinded"), new Notice("factions"), new Notice("rest"),
		new Notice("treatment"), new Notice("blows"), new Notice("together"), new Notice("handy"), new Notice("hardship"),
		new Notice("silver"), new Notice("silk"), new Notice("lining"), new Notice("hunting_bow"), new Notice("white_dragon"));

	/** The most read out at once: past this, only the newest are, and the rest are counted. */
	public static final int MOST = 6;

	/** The notices this hunter has read, or was told are older. */
	public static final AttachmentType<List<String>> SEEN = AttachmentRegistry.<List<String>>create(Mistinn.id("notices_seen"), builder -> builder
		.persistent(Codec.STRING.listOf())
		.copyOnDeath());

	/** Before the guide is handed out on arrival, which is how a hunter new to the world is told apart. */
	private static final Identifier EARLY = Mistinn.id("notice_early");

	private UpdateNotice() {
	}

	public static void register() {
		ServerPlayerEvents.JOIN.addPhaseOrdering(EARLY, Event.DEFAULT_PHASE);
		ServerPlayerEvents.JOIN.register(EARLY, UpdateNotice::joined);
	}

	/** Shows the hunter what they have not read yet; a hunter who never had the guide is new and is spared all of it. */
	public static void joined(final ServerPlayer player) {
		List<String> seen = player.getAttached(SEEN);
		if (seen == null && !player.getAttachedOrElse(MistinnAttachments.GUIDE_GIVEN, false)) {
			player.setAttached(SEEN, NOTICES.stream().map(Notice::id).toList());
			return;
		}
		Reading reading = unread(seen == null ? List.of() : seen);
		int shown = reading.shown().size();
		if (reading.older() > 0) {
			player.sendSystemMessage(Component.translatable("notice.mistinn.older", reading.older()).withStyle(ChatFormatting.DARK_GRAY));
		}
		reading.shown().forEach(notice -> show(player, notice));
		if (shown > 0) {
			// last, so it is the line still on screen however many came before it
			player.sendSystemMessage(life.shizune.mistinn.text.KeyNames.say("notice.mistinn.heading", shown).withStyle(ChatFormatting.GOLD));
		}
		if (shown > 0 || seen == null) {
			Set<String> read = new LinkedHashSet<>(seen == null ? List.of() : seen);
			NOTICES.forEach(notice -> read.add(notice.id()));
			player.setAttached(SEEN, List.copyOf(read));
		}
	}

	/** What a hunter who has read {@code seen} is still to read: the newest few, and how many older ones are only counted. */
	public static Reading unread(final List<String> seen) {
		List<Notice> unread = NOTICES.stream().filter(notice -> !seen.contains(notice.id())).toList();
		int older = Math.max(0, unread.size() - MOST);
		return new Reading(unread.subList(older, unread.size()), older);
	}

	private static void show(final ServerPlayer player, final Notice notice) {
		player.sendSystemMessage(Component.literal("• ").append(life.shizune.mistinn.text.KeyNames.say("notice.mistinn." + notice.id())).withStyle(ChatFormatting.GRAY));
	}
}
