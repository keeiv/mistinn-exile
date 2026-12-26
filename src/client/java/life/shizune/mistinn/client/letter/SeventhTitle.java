package life.shizune.mistinn.client.letter;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.client.tier.TierText;
import life.shizune.mistinn.tier.Tier;
import life.shizune.mistinn.trial.Trial;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

/**
 * A few achievements' names are written in the seventh tier's colours, letter by letter, wherever the game shows them: on
 * the card, on the achievements screen and in the chat. Their words are only known here, where the language is. What is
 * said of them is in the last of those colours, and they have frames, boxes and cards of their own: one set for the
 * messenger, another for the hardest challenges ({@link Trial}), and the last of those has a frame nothing else has.
 */
public final class SeventhTitle {
	private static final String MESSENGER = Achievement.MESSENGER.key();
	private static final String LAST = Trial.MELLOW_WISH.key();
	/** The names on the challenges' tab, and the tab's own. */
	private static final Set<String> TRIALS = Stream.concat(Stream.of(Trial.TAB_KEY), Stream.of(Trial.values()).map(Trial::key)).collect(Collectors.toUnmodifiableSet());

	private SeventhTitle() {
	}

	/** Whether this is what is shown of one of them. */
	public static boolean of(final DisplayInfo display) {
		return names(display.title());
	}

	/** What is said of an achievement: theirs in the blue their names end on. */
	public static Component said(final DisplayInfo display) {
		return of(display) ? display.description().copy().withColor(Tier.VII.along(1.0F)) : display.description();
	}

	/** What such an achievement is drawn with in place of one of the game's own pictures. */
	public static Identifier drawn(final DisplayInfo display, final Identifier usual) {
		String name = usual.getPath().substring(usual.getPath().lastIndexOf('/') + 1);
		String title = display.title().getContents() instanceof TranslatableContents words ? words.getKey() : "";
		boolean trial = TRIALS.contains(title);
		// the messenger is only seen once it is earned; the challenges are seen before
		String done = trial && !name.endsWith("unobtained") ? "_done" : "";
		String part = name.equals("title_box") ? "box"
			: name.startsWith("box_") ? "bar" + done
			: name.contains("_frame_") ? (title.equals(LAST) ? "last" : "frame") + done : "toast";
		return Mistinn.id((trial ? "trial/" : "letter/") + part);
	}

	/** {@code text} with any of those names in it coloured; anything without it comes back as it was. */
	public static Component in(final Component text) {
		return names(text) ? coloured(text) : text;
	}

	private static boolean seventh(final String key) {
		return key.equals(MESSENGER) || TRIALS.contains(key);
	}

	private static boolean names(final Component text) {
		if (text.getContents() instanceof TranslatableContents words
			&& (seventh(words.getKey()) || Arrays.stream(words.getArgs()).anyMatch(arg -> arg instanceof Component inner && names(inner)))) {
			return true;
		}
		return text.getSiblings().stream().anyMatch(SeventhTitle::names);
	}

	private static Component coloured(final Component text) {
		MutableComponent all;
		if (text.getContents() instanceof TranslatableContents words) {
			if (seventh(words.getKey())) {
				all = TierText.run("", Component.translatable(words.getKey()).withStyle(text.getStyle()), Tier.VII);
			} else {
				Object[] args = Arrays.stream(words.getArgs()).map(arg -> arg instanceof Component inner ? coloured(inner) : arg).toArray();
				all = MutableComponent.create(new TranslatableContents(words.getKey(), words.getFallback(), args)).withStyle(text.getStyle());
			}
		} else {
			all = MutableComponent.create(text.getContents()).withStyle(text.getStyle());
		}
		text.getSiblings().forEach(sibling -> all.append(coloured(sibling)));
		return all;
	}
}
