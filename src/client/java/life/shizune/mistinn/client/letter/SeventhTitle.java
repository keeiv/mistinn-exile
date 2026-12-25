package life.shizune.mistinn.client.letter;

import java.util.Arrays;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.client.tier.TierText;
import life.shizune.mistinn.tier.Tier;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

/**
 * One achievement's name is written in the seventh tier's colours, letter by letter, wherever the game shows it: on its
 * card, on the achievements screen and in the chat. Its words are only known here, where the language is. What is said of
 * it is in the last of those colours, and it has a frame, a box and a card of its own.
 */
public final class SeventhTitle {
	private static final String KEY = Achievement.MESSENGER.key();

	private SeventhTitle() {
	}

	/** Whether this is what is shown of that achievement. */
	public static boolean of(final DisplayInfo display) {
		return names(display.title());
	}

	/** What is said of an achievement: that one's in the blue its name ends on. */
	public static Component said(final DisplayInfo display) {
		return of(display) ? display.description().copy().withColor(Tier.VII.along(1.0F)) : display.description();
	}

	/** What that achievement is drawn with in place of one of the game's own pictures. */
	public static Identifier drawn(final Identifier usual) {
		String name = usual.getPath().substring(usual.getPath().lastIndexOf('/') + 1);
		if (name.equals("title_box")) {
			return Mistinn.id("letter/box");
		}
		if (name.startsWith("box_")) {
			return Mistinn.id("letter/bar");
		}
		return Mistinn.id(name.contains("_frame_") ? "letter/frame" : "letter/toast");
	}

	/** {@code text} with that name in it coloured; anything without it comes back as it was. */
	public static Component in(final Component text) {
		return names(text) ? coloured(text) : text;
	}

	private static boolean names(final Component text) {
		if (text.getContents() instanceof TranslatableContents words
			&& (words.getKey().equals(KEY) || Arrays.stream(words.getArgs()).anyMatch(arg -> arg instanceof Component inner && names(inner)))) {
			return true;
		}
		return text.getSiblings().stream().anyMatch(SeventhTitle::names);
	}

	private static Component coloured(final Component text) {
		MutableComponent all;
		if (text.getContents() instanceof TranslatableContents words) {
			if (words.getKey().equals(KEY)) {
				all = TierText.run("", Component.translatable(KEY).withStyle(text.getStyle()), Tier.VII);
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
